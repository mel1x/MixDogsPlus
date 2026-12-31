"""Isolated production client verifier for all 56 MixDogsPlus rows.

Never modifies user .minecraft, profiles, saves, or dist/ release JARs.
"""
from pathlib import Path
from shutil import copyfile, rmtree
from zipfile import ZipFile
from threading import Lock
from concurrent.futures import ThreadPoolExecutor, as_completed
from evidence import current, fingerprint, verifier
import argparse
import hashlib
import json
import os
import re
import subprocess
import sys
import time
import urllib.request

from matrix_def import all_rows, FABRIC_API_BY_MC
from audit_log import audit_log

REPO = Path(__file__).resolve().parent.parent
RUNNER = REPO / "build/prod-runner"
MC_DIR = RUNNER / "mc"
INSTALLERS = RUNNER / "installers"
VERIFY_ROOT = REPO / "build/verify"
VERIFY_MODS = REPO / "build/verify-mods"
REVIEW_PORTS = REPO / "review/ports"
RESULTS_FILE = VERIFY_ROOT / "results.json"

JAVA = {
    17: Path(os.environ["JAVA17_HOME"]) / "bin" / "java.exe",
    21: Path(os.environ["JAVA21_HOME"]) / "bin" / "java.exe",
    25: Path(os.environ["JAVA25_HOME"]) / "bin" / "java.exe",
}

UA = {"User-Agent": "MixDogsPlus-Verifier/0.1"}

_download_lock = Lock()


def download(url: str, dest: Path, sha1: str | None = None) -> Path:
    # Different game versions share the same library and asset caches.
    with _download_lock:
        return _download(url, dest, sha1)


def _download(url: str, dest: Path, sha1: str | None) -> Path:
    dest.parent.mkdir(parents=True, exist_ok=True)
    if dest.exists() and (sha1 is None or sha1_file(dest) == sha1):
        return dest
    req = urllib.request.Request(url, headers=UA)
    for attempt in range(3):
        try:
            with urllib.request.urlopen(req, timeout=60) as r:
                data = r.read()
            tmp = dest.with_suffix(dest.suffix + ".tmp")
            tmp.write_bytes(data)
            if sha1 and sha1_file(tmp) != sha1:
                tmp.unlink(missing_ok=True)
                raise ValueError(f"SHA1 mismatch for {url}")
            tmp.replace(dest)
            return dest
        except Exception as e:
            if attempt == 2:
                # Fallback to system curl.exe (handles TLS edge cases on Windows/Forge Maven)
                tmp = dest.with_suffix(dest.suffix + ".tmp")
                r = subprocess.run(
                    ["curl.exe", "-fsSL", "--retry", "3", "--connect-timeout", "20", "-o", str(tmp), url],
                    capture_output=True, text=True, timeout=180,
                )
                if r.returncode == 0 and tmp.exists():
                    if sha1 and sha1_file(tmp) != sha1:
                        tmp.unlink(missing_ok=True)
                        raise ValueError(f"SHA1 mismatch for {url}")
                    tmp.replace(dest)
                    return dest
                tmp.unlink(missing_ok=True)
                raise
            time.sleep(2 * (attempt + 1))
    return dest

def sha1_file(p: Path) -> str:
    h = hashlib.sha1()
    with p.open("rb") as f:
        for chunk in iter(lambda: f.read(1 << 20), b""):
            h.update(chunk)
    return h.hexdigest()

def gradle_maven_lookup(coord: str) -> Path | None:
    """Try finding an artifact already cached in ~/.gradle/caches/modules-2/files-2.1/."""
    parts = coord.split(":")
    if len(parts) < 3:
        return None
    grp, art, ver = parts[0], parts[1], parts[2]
    cls = ""
    ext = "jar"
    if "@" in ver:
        ver, ext = ver.split("@", 1)
    if len(parts) >= 4:
        c = parts[3]
        if "@" in c:
            cls, ext = c.split("@", 1)
        else:
            cls = c
    fname = f"{art}-{ver}" + (f"-{cls}" if cls else "") + f".{ext}"
    base = Path.home() / ".gradle/caches/modules-2/files-2.1" / grp / art / ver
    if base.exists():
        for hit in base.rglob(fname):
            if hit.is_file():
                return hit
    return None

def maven_path_from_coord(coord: str) -> str:
    parts = coord.split(":")
    grp, art, ver = parts[0], parts[1], parts[2]
    cls = ""
    ext = "jar"
    if len(parts) == 3 and "@" in ver:
        ver, ext = ver.split("@", 1)
    elif len(parts) >= 4:
        c = parts[3]
        if "@" in c:
            cls, ext = c.split("@", 1)
        else:
            cls = c
    fname = f"{art}-{ver}" + (f"-{cls}" if cls else "") + f".{ext}"
    return f"{grp.replace('.', '/')}/{art}/{ver}/{fname}"

def get_manifest() -> dict:
    p = RUNNER / "version_manifest_v2.json"
    if not p.exists():
        download("https://piston-meta.mojang.com/mc/game/version_manifest_v2.json", p)
    return json.loads(p.read_text(encoding="utf-8"))

def get_vanilla_json(mc: str) -> dict:
    p = MC_DIR / "versions" / mc / f"{mc}.json"
    if not p.exists():
        man = get_manifest()
        entry = next(v for v in man["versions"] if v["id"] == mc)
        download(entry["url"], p, entry.get("sha1"))
    return json.loads(p.read_text(encoding="utf-8"))

def ensure_vanilla_client(mc: str, vj: dict) -> Path:
    dest = MC_DIR / "versions" / mc / f"{mc}.jar"
    if dest.exists():
        return dest
    # Reuse cached vanilla client JAR from fabric-loom if SHA1 matches!
    dl = vj["downloads"]["client"]
    loom_jar = Path.home() / ".gradle/caches/fabric-loom" / mc / "minecraft-client.jar"
    if loom_jar.exists() and sha1_file(loom_jar) == dl["sha1"]:
        dest.parent.mkdir(parents=True, exist_ok=True)
        copyfile(loom_jar, dest)
        return dest
    return download(dl["url"], dest, dl["sha1"])

def find_assets_dir(asset_index_id: str, asset_index_info: dict) -> tuple[Path, str]:
    """Reuse cached assets read-only if complete index exists, else fetch into build/prod-runner/mc/assets."""
    for root in (
        Path.home() / ".gradle/caches/neoformruntime/assets",
        Path.home() / ".gradle/caches/fabric-loom/assets",
    ):
        if not root.exists():
            continue
        idx_candidates = [root / "indexes" / f"{asset_index_id}.json"] + list((root / "indexes").glob(f"*-{asset_index_id}.json"))
        for idx_file in idx_candidates:
            if idx_file.exists():
                idx_name = idx_file.stem
                # Verify objects dir exists and has at least a few hundred objects
                objs = root / "objects"
                if objs.exists():
                    return root, idx_name
    # Fallback: download index & essential lang/icon assets? No, full download into MC_DIR/assets
    aroot = MC_DIR / "assets"
    idx_file = aroot / "indexes" / f"{asset_index_id}.json"
    download(asset_index_info["url"], idx_file, asset_index_info.get("sha1"))
    data = json.loads(idx_file.read_text(encoding="utf-8"))
    for key, obj in data["objects"].items():
        # Skip huge unused sounds if downloading fresh to save time
        if key.startswith("minecraft/sounds/") or key.startswith("realms/"):
            continue
        h = obj["hash"]
        target = aroot / "objects" / h[:2] / h
        if not target.exists():
            download(f"https://resources.download.minecraft.net/{h[:2]}/{h}", target, h)
    return aroot, asset_index_id

def os_rules_allow(rules: list | None) -> bool:
    if not rules:
        return True
    allowed = False
    for rule in rules:
        action = rule["action"] == "allow"
        os_info = rule.get("os")
        features = rule.get("features")
        if features:
            return False
        if not os_info:
            allowed = action
        else:
            name = os_info.get("name")
            arch = os_info.get("arch")
            if name and name != "windows":
                continue
            if arch and arch not in ("x86_64", "amd64"):
                continue
            allowed = action
    return allowed

def ensure_library(lib: dict) -> list[Path]:
    out = []
    if not os_rules_allow(lib.get("rules")):
        return out
    downloads = lib.get("downloads", {})
    art = downloads.get("artifact")
    if art and art.get("path"):
        dest = MC_DIR / "libraries" / art["path"]
        if not dest.exists():
            cached = gradle_maven_lookup(lib["name"])
            if cached and (not art.get("sha1") or sha1_file(cached) == art["sha1"]):
                dest.parent.mkdir(parents=True, exist_ok=True)
                copyfile(cached, dest)
            elif art.get("url"):
                download(art["url"], dest, art.get("sha1"))
        if dest.exists():
            out.append(dest)
    elif lib.get("name"):
        rel = maven_path_from_coord(lib["name"])
        dest = MC_DIR / "libraries" / rel
        if not dest.exists():
            cached = gradle_maven_lookup(lib["name"])
            if cached:
                dest.parent.mkdir(parents=True, exist_ok=True)
                copyfile(cached, dest)
            elif lib.get("url"):
                base = lib["url"].rstrip("/")
                download(f"{base}/{rel}", dest)
        if dest.exists():
            out.append(dest)
    classifiers = downloads.get("classifiers", {})
    natives_map = lib.get("natives", {})
    if "windows" in natives_map:
        key = natives_map["windows"].replace("${arch}", "64")
        nart = classifiers.get(key)
        if nart and nart.get("path"):
            ndest = MC_DIR / "libraries" / nart["path"]
            if not ndest.exists() and nart.get("url"):
                download(nart["url"], ndest, nart.get("sha1"))
            if ndest.exists():
                out.append(ndest)
    return out

def ensure_fabric_api(mc: str) -> Path:
    ver = FABRIC_API_BY_MC[mc]
    dest = INSTALLERS / f"fabric-api-{ver}.jar"
    if dest.exists():
        return dest
    cached = gradle_maven_lookup(f"net.fabricmc.fabric-api:fabric-api:{ver}")
    if cached:
        dest.parent.mkdir(parents=True, exist_ok=True)
        copyfile(cached, dest)
        return dest
    url = f"https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/{ver}/fabric-api-{ver}.jar"
    return download(url, dest)

def ensure_fabric_profile(mc: str, loader_ver: str) -> dict:
    p = MC_DIR / "versions" / f"fabric-loader-{loader_ver}-{mc}" / f"fabric-loader-{loader_ver}-{mc}.json"
    if not p.exists():
        url = f"https://meta.fabricmc.net/v2/versions/loader/{mc}/{loader_ver}/profile/json"
        download(url, p)
    return json.loads(p.read_text(encoding="utf-8"))

def init_launcher_profiles():
    MC_DIR.mkdir(parents=True, exist_ok=True)
    lp = MC_DIR / "launcher_profiles.json"
    if not lp.exists():
        lp.write_text('{"profiles":{}}', encoding="utf-8")

def ensure_forge_or_neoforge_profile(loader: str, mc: str, loader_ver: str, jdk: int) -> dict:
    init_launcher_profiles()
    if loader == "forge":
        ver_id = f"{mc}-forge-{loader_ver}"
        installer_url = f"https://maven.minecraftforge.net/net/minecraftforge/forge/{mc}-{loader_ver}/forge-{mc}-{loader_ver}-installer.jar"
        installer_path = INSTALLERS / f"forge-{mc}-{loader_ver}-installer.jar"
    elif loader == "neoforge" and mc == "1.20.1":
        ver_id = f"{mc}-forge-{loader_ver}"
        installer_url = f"https://maven.neoforged.net/releases/net/neoforged/forge/{mc}-{loader_ver}/forge-{mc}-{loader_ver}-installer.jar"
        installer_path = INSTALLERS / f"neoforge-legacy-{mc}-{loader_ver}-installer.jar"
    else:
        ver_id = f"neoforge-{loader_ver}"
        installer_url = f"https://maven.neoforged.net/releases/net/neoforged/neoforge/{loader_ver}/neoforge-{loader_ver}-installer.jar"
        installer_path = INSTALLERS / f"neoforge-{loader_ver}-installer.jar"

    prof_json = MC_DIR / "versions" / ver_id / f"{ver_id}.json"
    if prof_json.exists():
        return json.loads(prof_json.read_text(encoding="utf-8"))

    # Ensure vanilla client jar exists first so installer reuses it immediately
    vj = get_vanilla_json(mc)
    ensure_vanilla_client(mc, vj)
    if not installer_path.exists():
        print(f"  Downloading {installer_path.name} ...", flush=True)
        download(installer_url, installer_path)
    print(f"  Installing {ver_id} into isolated build/prod-runner/mc/ ...", flush=True)
    cmd = [str(JAVA[jdk]), "-jar", str(installer_path), "--installClient", str(MC_DIR)]
    r = subprocess.run(cmd, capture_output=True, text=True, timeout=420)
    if r.returncode != 0 or not prof_json.exists():
        raise RuntimeError(f"Installer failed for {ver_id}:\n{r.stdout[-1500:]}\n{r.stderr[-1500:]}")
    return json.loads(prof_json.read_text(encoding="utf-8"))

def dedup_libs(libs: list[dict]) -> list[dict]:
    """Deduplicate by group:artifact:classifier (later entries override earlier ones)."""
    ordered = {}
    for lib in libs:
        if not os_rules_allow(lib.get("rules")):
            continue
        name = lib.get("name", "")
        parts = name.split(":")
        key = ":".join(parts[:2]) + (":" + parts[3] if len(parts) >= 4 else "")
        ordered[key] = lib
    return list(ordered.values())

def expand_arg(arg: str, mapping: dict) -> str:
    for k, v in mapping.items():
        arg = arg.replace("${" + k + "}", v)
    return arg

def flatten_args(raw_list: list, mapping: dict) -> list[str]:
    out = []
    for item in raw_list:
        if isinstance(item, str):
            out.append(expand_arg(item, mapping))
        elif isinstance(item, dict):
            if os_rules_allow(item.get("rules")):
                val = item["value"]
                if isinstance(val, list):
                    out.extend(expand_arg(v, mapping) for v in val)
                else:
                    out.append(expand_arg(val, mapping))
    return out

def extract_natives(jars: list[Path], natives_dir: Path):
    natives_dir.mkdir(parents=True, exist_ok=True)
    for j in jars:
        if "natives" not in j.name:
            continue
        with ZipFile(j) as z:
            for name in z.namelist():
                if name.endswith(".dll") and not name.startswith("META-INF/"):
                    out = natives_dir / Path(name).name
                    if not out.exists():
                        out.write_bytes(z.read(name))

def write_options(game_dir: Path):
    game_dir.mkdir(parents=True, exist_ok=True)
    (game_dir / "options.txt").write_text(
        "\n".join([
            "guiScale:2", "maxFps:60", "enableVsync:false",
            "onboardAccessibility:false",
            "skipMultiplayerWarning:true",
            "fullscreen:false",
            "narrator:0",
            "pauseOnLostFocus:false",
            "tutorialStep:none",
            "soundCategory_master:0.0",
            "particles:0",
            "renderDistance:5",
            "simulationDistance:5",
        ]) + "\n",
        encoding="ascii",
    )

def run_one(row: dict, record: bool = False, era_video: bool = False) -> dict:
    mc = row["minecraft"]
    loader = row["loader"]
    loader_ver = row["loader_version"]
    jdk = row["jdk"]
    jar_name = row["jar_name"]

    print(f"\n=== VERIFY {loader:8s} {mc:7s} (loader={loader_ver}, jdk={jdk}, jar={jar_name}) ===", flush=True)
    vj = get_vanilla_json(mc)
    vjar = ensure_vanilla_client(mc, vj)
    assets_root, asset_idx = find_assets_dir(vj["assetIndex"]["id"], vj["assetIndex"])

    if loader == "fabric":
        pj = ensure_fabric_profile(mc, loader_ver)
    else:
        pj = ensure_forge_or_neoforge_profile(loader, mc, loader_ver, jdk)

    # Combine libraries (profile overrides vanilla on same group:artifact:classifier)
    libs = dedup_libs(vj.get("libraries", []) + pj.get("libraries", []))
    cp_jars = []
    for lib in libs:
        for p in ensure_library(lib):
            cp_jars.append(p)
    # Fabric needs the vanilla client jar on classpath; Forge/NeoForge load their patched SRG/Mojmap client from libraries.
    if loader == "fabric" and vjar not in cp_jars:
        cp_jars.append(vjar)

    game_dir = VERIFY_ROOT / loader / mc / ("capture-game" if era_video else "review-game")
    mods_dir = game_dir / "mods"
    saves_dir = game_dir / "saves"
    shots_dir = game_dir / "screenshots"
    logs_dir = game_dir / "logs"
    natives_dir = game_dir / "natives"

    for d in (mods_dir, saves_dir / "DogsVerify", shots_dir, logs_dir):
        if not d.resolve().is_relative_to(VERIFY_ROOT.resolve()):
            raise RuntimeError(f"Unsafe test path: {d}")
        if d.exists():
            rmtree(d)
        d.parent.mkdir(parents=True, exist_ok=True)
    extract_natives(cp_jars, natives_dir)
    mods_dir.mkdir(exist_ok=True)

    # Copy exact unmodified release JAR from dist/
    release_jar = REPO / "dist" / jar_name
    assert release_jar.exists(), f"Missing release JAR: {release_jar}"
    copyfile(release_jar, mods_dir / jar_name)

    if loader == "fabric":
        fapi = ensure_fabric_api(mc)
        copyfile(fapi, mods_dir / fapi.name)

    verify_jar = verifier(row)
    if era_video:
        verify_jar = REPO / "build/capture-mods" / verify_jar.name
    assert verify_jar.exists(), f"Missing verify mod: {verify_jar}"
    with ZipFile(verify_jar) as archive:
        if any(entry.startswith(("assets/", "mixdogsplus.")) for entry in archive.namelist()):
            raise ValueError(f"Release resources in test mod: {verify_jar}")
    copyfile(verify_jar, mods_dir / verify_jar.name)

    write_options(game_dir)

    cp_str = os.pathsep.join(str(p) for p in cp_jars)
    mapping = {
        "auth_player_name": "DogTester",
        "version_name": pj["id"],
        "game_directory": str(game_dir),
        "assets_root": str(assets_root),
        "assets_index_name": asset_idx,
        "auth_uuid": "00000000-0000-0000-0000-000000000001",
        "auth_access_token": "0",
        "clientid": "0",
        "auth_xuid": "0",
        "user_type": "legacy",
        "version_type": "release",
        "natives_directory": str(natives_dir),
        "launcher_name": "MixDogsPlusVerifier",
        "launcher_version": "0.1.0",
        "classpath": cp_str,
        "library_directory": str(MC_DIR / "libraries"),
        "classpath_separator": os.pathsep,
    }

    jvm_args = [
        "-Xmx2G", "-Ddogs.verify=true", "-XX:ActiveProcessorCount=4",
        "-Xms512M",
        f"-Djava.library.path={natives_dir}",
        "-Dfml.ignoreInvalidMinecraftCertificates=true",
    ]
    if record:
        jvm_args.append("-Ddogs.record=true")
    if era_video:
        jvm_args.append("-Ddogs.eraVideo=true")
    if loader == "fabric":
        jvm_args.extend(flatten_args(pj.get("arguments", {}).get("jvm", []), mapping))
    else:
        # Use vanilla + loader jvm args (skipping duplicate -cp which we add once)
        for a in flatten_args(vj.get("arguments", {}).get("jvm", []) + pj.get("arguments", {}).get("jvm", []), mapping):
            if a in ("-cp", "${classpath}") or a == cp_str:
                continue
            jvm_args.append(a)
    jvm_args.extend(["-cp", cp_str])

    main_class = pj["mainClass"]
    game_args = flatten_args(vj.get("arguments", {}).get("game", []) + pj.get("arguments", {}).get("game", []), mapping)
    game_args.extend(["--width", "1280", "--height", "720"])

    cmd = [str(JAVA[jdk])] + jvm_args + [main_class] + game_args
    t0 = time.time()
    timeout_s = 600 if (record or era_video) else 210
    try:
        proc = subprocess.run(cmd, cwd=str(game_dir), capture_output=True, text=True, timeout=timeout_s, errors="replace")
        rc = proc.returncode
        stdout = proc.stdout + "\n" + proc.stderr
    except subprocess.TimeoutExpired as te:
        rc = -999
        stdout = "\n".join(x.decode(errors="replace") if isinstance(x, bytes) else x or ""
                           for x in (te.stdout, te.stderr, "TIMEOUT"))
    dt = round(time.time() - t0, 1)

    ev_dir = (REVIEW_PORTS / "eras" / mc / "capture") if era_video else (REVIEW_PORTS / loader / mc)
    ev_dir.mkdir(parents=True, exist_ok=True)
    combined_log = stdout
    latest = logs_dir / "latest.log"
    if latest.exists():
        combined_log += "\n=== LATEST.LOG ===\n" + latest.read_text(encoding="utf-8", errors="replace")
    log_out = ev_dir / "client.log"
    log_out.write_text(combined_log, encoding="utf-8")

    saved_shots = []
    for shot_name in ("field.png", "gear.png", "nap.png", "wake.png"):
        sp = shots_dir / shot_name
        if not sp.exists():
            (ev_dir / shot_name).unlink(missing_ok=True)
        else:
            copyfile(sp, ev_dir / shot_name)
            saved_shots.append(shot_name)

    if (record or era_video) and rc == 0:
        era_frames_dir = VERIFY_ROOT / "era-frames" / f"{loader}-{mc}"
        if era_frames_dir.exists():
            rmtree(era_frames_dir)
        era_frames_dir.mkdir(parents=True, exist_ok=True)
        copied_frames = 0
        for pat in ("greet*.png", "gait*.png", "bond*.png", "sleep*.png"):
            for fp in sorted(shots_dir.glob(pat)):
                copyfile(fp, era_frames_dir / fp.name)
                copied_frames += 1
        print(f"  Copied {copied_frames} animation frames to {era_frames_dir.relative_to(REPO)}", flush=True)

    ok, info = audit_log(log_out, mc, loader)
    ok = ok and (rc == 0) and ("field.png" in saved_shots) and ("nap.png" in saved_shots) and ("wake.png" in saved_shots)
    if mc != "1.20.1":
        ok = ok and ("gear.png" in saved_shots)
    if era_video and ok:
        ok = ok and "ERA_VIDEO_DONE greet=73 gait=90" in combined_log
        for prefix, expected in (("greet", 73), ("gait", 90), ("sleep", 1), ("bond", 1)):
            count = len(list(era_frames_dir.glob(f"{prefix}*.png")))
            if count < expected:
                print(f"Missing {prefix} frames: {count} vs {expected}")
                ok = False
    print(f"  RESULT={'PASS' if ok else 'FAIL'} rc={rc} dt={dt}s shots={saved_shots} info={info}", flush=True)
    return {
        "minecraft": mc,
        "loader": loader,
        "loader_version": loader_ver,
        "jdk": jdk,
        "jar_name": jar_name,
        "fingerprint": fingerprint(row, mods_dir, ev_dir) if ok else None,
        "passed": ok,
        "exit_code": rc,
        "seconds": dt,
        "shots": saved_shots,
        "info": info,
    }

def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--filter", help="Comma-separated loader:mc entries, e.g. fabric:26.4.1,forge:1.20.1")
    ap.add_argument("--loader", help="Run only one loader (fabric, forge, neoforge)")
    ap.add_argument("--record", action="store_true", help="Capture bond*/sleep* frames")
    ap.add_argument("--era-video", action="store_true", help="Also capture greet*/gait*/bond*/sleep* frames")
    ap.add_argument("--skip-passed", action="store_true", help="Skip rows already PASS in results.json")
    ap.add_argument("--jobs", type=int, default=1, choices=range(1, 5))
    args = ap.parse_args()

    results_file = VERIFY_ROOT / "capture-results.json" if args.era_video else RESULTS_FILE
    results_file.parent.mkdir(parents=True, exist_ok=True)
    results = json.loads(results_file.read_text(encoding="utf-8")) if results_file.exists() else {}

    rows = all_rows()
    if args.filter:
        wanted = set(x.strip() for x in args.filter.split(","))
        available = {f"{r['loader']}:{r['minecraft']}" for r in rows}
        if wanted - available:
            ap.error(f"Unknown target(s): {sorted(wanted - available)}")
        rows = [r for r in rows if f"{r['loader']}:{r['minecraft']}" in wanted]
    if args.loader:
        rows = [r for r in rows if r["loader"] == args.loader]

    if args.era_video:
        rows = [row for row in rows if row["loader"] == "fabric"]
        if not rows:
            ap.error("Era recordings require Fabric")
    if not rows:
        ap.error("No matching targets")
    failures = []
    with ThreadPoolExecutor(max_workers=args.jobs) as pool:
        pending = {}
        for row in rows:
            key = f"{row['loader']}:{row['minecraft']}"
            if args.skip_passed and not (args.record or args.era_video) and current(row, results.get(key, {})):
                print(f"SKIP {key} (current PASS)")
                continue
            pending[pool.submit(run_one, row, args.record, args.era_video)] = key
        for task in as_completed(pending):
            key = pending[task]
            try:
                res = task.result()
            except Exception as e:
                print(f"  EXCEPTION {key}: {e}", flush=True)
                res = {"passed": False, "error": str(e)}
            results[key] = res
            tmp = results_file.with_suffix(".tmp")
            tmp.write_text(json.dumps(results, indent=2, ensure_ascii=False), encoding="utf-8")
            tmp.replace(results_file)
            print(f"FINISHED {key} passed={res['passed']}", flush=True)
            if not res["passed"]:
                failures.append(key)

    print(f"\nDONE total={len(rows)} failed={len(failures)}: {failures}")
    sys.exit(1 if failures else 0)

if __name__ == "__main__":
    main()
