"""Run the full MathAudit (64 rest clocks, 120 paw trajectories, 2400 surface checks,
15840 contact/floor/neck checks, 10 adult + 10 puppy collar checks) against every era."""
from pathlib import Path
import glob
import os
import subprocess
import sys
import zipfile

REPO = Path(__file__).resolve().parent.parent
JAVA = {
    17: Path(os.environ["JAVA17_HOME"]) / "bin",
    21: Path(os.environ["JAVA21_HOME"]) / "bin",
    25: Path(os.environ["JAVA25_HOME"]) / "bin",
}
def find_latest(pattern: str):
    hits = sorted(Path(os.path.expanduser("~")).glob(pattern))
    return str(hits[-1]) if hits else None

EXTRA_PATTERNS = [
    ".gradle/caches/modules-2/files-2.1/org.joml/joml/*/*/*.jar",
    ".gradle/caches/modules-2/files-2.1/org.slf4j/slf4j-api/*/*/*.jar",
    ".gradle/caches/modules-2/files-2.1/com.google.guava/guava/*/*/*.jar",
    ".gradle/caches/modules-2/files-2.1/it.unimi.dsi/fastutil/*/*/*.jar",
    ".gradle/caches/modules-2/files-2.1/com.mojang/datafixerupper/*/*/*.jar",
    ".gradle/caches/modules-2/files-2.1/com.mojang/brigadier/*/*/*.jar",
    ".gradle/caches/modules-2/files-2.1/com.mojang/serialization/*/*/*.jar",
    ".gradle/caches/modules-2/files-2.1/com.mojang/logging/*/*/*.jar",
    ".gradle/caches/modules-2/files-2.1/com.google.code.gson/gson/*/*/*.jar",
    ".gradle/caches/modules-2/files-2.1/org.apache.commons/commons-lang3/*/*/*.jar",
    ".gradle/caches/modules-2/files-2.1/commons-io/commons-io/*/*/*.jar",
    ".gradle/caches/modules-2/files-2.1/com.mojang/authlib/4.0.43/*/*.jar",
    ".gradle/caches/modules-2/files-2.1/io.netty/netty-codec/*/*/*.jar",
    ".gradle/caches/modules-2/files-2.1/io.netty/netty-buffer/*/*/*.jar",
    ".gradle/caches/modules-2/files-2.1/io.netty/netty-common/*/*/*.jar",
    ".gradle/caches/modules-2/files-2.1/io.netty/netty-handler/*/*/*.jar",
    ".gradle/caches/modules-2/files-2.1/io.netty/netty-transport/*/*/*.jar",
    ".gradle/caches/modules-2/files-2.1/com.google.code.findbugs/jsr305/*/*/*.jar",
    ".gradle/caches/modules-2/files-2.1/org.apache.logging.log4j/log4j-api/*/*/*.jar",
    ".gradle/caches/modules-2/files-2.1/net.minecraftforge/eventbus/*/*/*.jar",
    ".gradle/caches/modules-2/files-2.1/net.minecraftforge/fmlcore/*/*/*.jar",
]

ERAS = [
    ("1.20.1",  17, "forge"),
    ("1.21.1",  21, "forge"),
    ("1.21.2",  21, "fabric"),
    ("1.21.3",  21, "forge"),
    ("1.21.5",  21, "forge"),
    ("1.21.6",  21, "forge"),
    ("1.21.9",  21, "forge"),
    ("1.21.11", 21, "forge"),
    ("26.1",    25, "forge"),
    ("26.2",    25, "forge"),
    ("26.3",    25, "forge"),
    ("26.4",    25, "forge"),
    ("26.4.1",  25, "forge"),
]

def find_mc_jar(mc: str, src: str) -> Path:
    if src == "forge":
        base = REPO / "forge/.gradle/mavenizer/repo/net/minecraftforge/forge"
        matches = sorted(base.glob(f"{mc}-*/*.jar"))
        for j in matches:
            if j.name.endswith("-sources.jar") or j.name.endswith("-javadoc.jar"):
                continue
            with zipfile.ZipFile(j) as z:
                if any(n.endswith("/Wolf.class") for n in z.namelist()):
                    return j
    # Fabric loom cache Mojmap merged jar
    loom_base = Path(os.path.expanduser("~")) / ".gradle/caches/fabric-loom/minecraftMaven/net/minecraft"
    for sub in ("minecraft-merged-deobf", "minecraft-merged"):
        for j in sorted((loom_base / sub).glob(f"{mc}*/**/*.jar")):
            if j.name.endswith("-sources.jar"):
                continue
            with zipfile.ZipFile(j) as z:
                if any(n.endswith("/ModelPart.class") for n in z.namelist()):
                    return j
    # Local loom cache in version dir
    for j in sorted((REPO / "versions" / mc / ".gradle/loom-cache").rglob("*.jar")):
        if "sources" in j.name:
            continue
        try:
            with zipfile.ZipFile(j) as z:
                if any(n.endswith("/ModelPart.class") for n in z.namelist()):
                    return j
        except Exception:
            pass
    raise FileNotFoundError(f"Could not find Mojmap jar for {mc} ({src})")

def extra_for_mc(mc: str):
    out = [p for pat in EXTRA_PATTERNS if "authlib" not in pat and "datafixerupper" not in pat and (p := find_latest(pat))]
    if mc == "1.20.1":
        auth_pat = ".gradle/caches/modules-2/files-2.1/com.mojang/authlib/4.*/*/*.jar"
        dfu_pat = ".gradle/caches/modules-2/files-2.1/com.mojang/datafixerupper/6.*/*/*.jar"
    elif mc in ("1.21.1", "1.21.2", "1.21.3", "1.21.4", "1.21.5", "1.21.6", "1.21.7", "1.21.8"):
        auth_pat = ".gradle/caches/modules-2/files-2.1/com.mojang/authlib/6.*/*/*.jar"
        dfu_pat = ".gradle/caches/modules-2/files-2.1/com.mojang/datafixerupper/8.*/*/*.jar"
    elif mc in ("1.21.9", "1.21.10"):
        auth_pat = ".gradle/caches/modules-2/files-2.1/com.mojang/authlib/7.*/*/*.jar"
        dfu_pat = ".gradle/caches/modules-2/files-2.1/com.mojang/datafixerupper/8.*/*/*.jar"
    else:
        auth_pat = ".gradle/caches/modules-2/files-2.1/com.mojang/authlib/*/*/*.jar"
        dfu_pat = ".gradle/caches/modules-2/files-2.1/com.mojang/datafixerupper/*/*/*.jar"
    for pat in (auth_pat, dfu_pat):
        p = find_latest(pat)
        if p:
            out.append(p)
    return out

def main():
    out_log = REPO / "review/ports/math-audit.log"
    out_log.parent.mkdir(parents=True, exist_ok=True)
    lines = []
    failed = []
    audit_src = REPO / "src/audit/java/mix/dogs/MathAudit.java"
    for mc, jdk, src in ERAS:
        extra = extra_for_mc(mc)
        classes = (REPO / "forge/versions" / mc / "build/classes/java/main") if src == "forge" else (REPO / "versions" / mc / "build/classes/java/main")
        mc_jar = find_mc_jar(mc, src)
        work = REPO / "build/math-audit" / mc
        work.mkdir(parents=True, exist_ok=True)
        cp = os.pathsep.join([str(classes), str(mc_jar)] + extra)
        javac = JAVA[jdk] / "javac.exe"
        java = JAVA[jdk] / "java.exe"
        c = subprocess.run([str(javac), "--release", str(jdk), "-encoding", "UTF-8", "-cp", cp, "-d", str(work), str(audit_src)], capture_output=True, text=True)
        if c.returncode != 0:
            msg = f"FAIL compile {mc}: {c.stderr.strip()}"
            print(msg)
            lines.append(msg)
            failed.append(mc)
            continue
        r = subprocess.run([str(java), "-cp", str(work) + os.pathsep + cp, "mix.dogs.MathAudit"], capture_output=True, text=True)
        header = f"=== MATH AUDIT {mc} ({src}, JDK {jdk}) EXIT={r.returncode} ==="
        print(header)
        lines.append(header)
        body = (r.stdout + r.stderr).strip()
        for l in body.splitlines():
            print("  " + l)
            lines.append("  " + l)
        if r.returncode != 0 or "Checked 15840 poses" not in r.stdout or "overlapping face pairs by breed: []" not in r.stdout:
            failed.append(mc)

    out_log.write_text("\n".join(lines) + "\n", encoding="utf-8")
    print(f"Saved {out_log} | failed={failed}")
    sys.exit(1 if failed else 0)

if __name__ == "__main__":
    main()
