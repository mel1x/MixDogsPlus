"""Generate ports-matrix.csv (56 data rows) from real dist/ JARs and build/verify/results.json."""
from pathlib import Path
from evidence import current
import csv
import hashlib
import json

from matrix_def import all_rows

REPO = Path(__file__).resolve().parent.parent
DIST = REPO / "dist"
RESULTS_FILE = REPO / "build/verify/results.json"
REVIEW_PORTS = REPO / "review/ports"
REVIEW_ERAS = REPO / "review/ports/eras"
OUT_CSV = REPO / "ports-matrix.csv"

HEADER = [
    "minecraft",
    "loader",
    "loader_version",
    "jdk",
    "dependencies",
    "jar_name",
    "sha256",
    "build_status",
    "dev_run_status",
    "release_run_status",
    "world_check_status",
    "visual_check_status",
    "screenshot_path",
    "log_path",
    "video_path",
    "known_differences",
]

# Representative render era video folder for each Minecraft version
def era_video_for(mc: str) -> str:
    if mc == "1.20.1":
        era = "1.20.1"
    elif mc == "1.21.1":
        era = "1.21.1"
    elif mc in ("1.21.2", "1.21.3", "1.21.4"):
        era = "1.21.3"
    elif mc == "1.21.5":
        era = "1.21.5"
    elif mc in ("1.21.6", "1.21.7", "1.21.8"):
        era = "1.21.6"
    elif mc in ("1.21.9", "1.21.10"):
        era = "1.21.9"
    elif mc == "1.21.11":
        era = "1.21.11"
    elif mc in ("26.1", "26.1.1", "26.1.2"):
        era = "26.1"
    else:
        era = "26.4.1"
    rel = f"review/ports/eras/{era}/"
    p = REVIEW_ERAS / era
    return rel if p.exists() and any(p.glob("*.mp4")) else ""


def sha256_file(p: Path) -> str:
    h = hashlib.sha256()
    with p.open("rb") as f:
        for chunk in iter(lambda: f.read(1 << 20), b""):
            h.update(chunk)
    return h.hexdigest()


def main():
    results = json.loads(RESULTS_FILE.read_text(encoding="utf-8")) if RESULTS_FILE.exists() else {}
    review = REVIEW_PORTS / "visual-review.json"
    visual = json.loads(review.read_text(encoding="utf-8")) if review.exists() else {}
    rows = all_rows()
    assert len(rows) == 56, f"Expected 56 rows, got {len(rows)}"

    sha_cache = {}
    out_rows = []
    for r in rows:
        mc = r["minecraft"]
        loader = r["loader"]
        key = f"{loader}:{mc}"
        jar_path = DIST / r["jar_name"]
        assert jar_path.exists(), f"Missing JAR in dist/: {jar_path}"
        if r["jar_name"] not in sha_cache:
            sha_cache[r["jar_name"]] = sha256_file(jar_path)
        sha = sha_cache[r["jar_name"]]

        res = results.get(key, {})
        passed = current(r, res)
        info = res.get("info", {})

        ev_dir = REVIEW_PORTS / loader / mc
        shot_rel = f"review/ports/{loader}/{mc}/field.png" if (ev_dir / "field.png").exists() else ""
        log_rel = f"review/ports/{loader}/{mc}/client.log" if (ev_dir / "client.log").exists() else ""
        vid_rel = era_video_for(mc)

        build_status = "собрано"
        # Distinguish dev runs (only 26.4 Fabric had -Pdemo=1 -Paudit refactor run; others verified via release JAR)
        if loader == "fabric" and mc == "26.4":
            dev_run_status = "демо и аудит до пересборки"
        else:
            dev_run_status = "не запускался"

        if passed:
            release_run_status = "запущено"
            world_ok = all([
                info.get("mod_loaded"),
                info.get("multi_ok"),
                info.get("bond_spawn"),
                info.get("bond_tamed"),
                info.get("bond_chew"),
                info.get("armor_ok"),
                info.get("nap_ok"),
                info.get("wake_ok"),
                info.get("bond_done"),
            ])
            world_check_status = "проверено в мире" if world_ok else "запущено"
            visual_check_status = "визуально проверено" if visual.get(key) == res["fingerprint"] else "ожидает просмотра"
        else:
            release_run_status = "заблокировано"
            world_check_status = "заблокировано"
            visual_check_status = "заблокировано"

        notes = []
        if mc == "1.20.1":
            notes.append("Волчья броня отсутствует в ванильной 1.20.1 (пропущена намеренно)")
            notes.append("Исправлен знак оси X камеры в SleepLetters для отображения голубых Z")
        if loader == "neoforge" and mc == "1.20.1":
            notes.append("Общий SRG JAR с Forge 1.20.1, запущен на настоящем NeoForge 1.20.1-47.1.106")
        if loader == "forge" and mc == "1.21.3":
            notes.append("В логе есть стороннее предупреждение самого Forge: forge:bucket_milk#inventory (к моду не относится)")
        if loader == "neoforge" and mc in ("1.21.2", "1.21.3"):
            notes.append("Исправлен черный оттенок неокрашенной волчьей брони (WolfDyeMixin)")
            notes.append("В логе есть стороннее предупреждение самого NeoForge: neoforge:bucket_milk#inventory (к моду не относится)")
        if loader == "fabric" and mc == "1.21.5":
            notes.append("Отдельный JAR из-за смены возвращаемого типа Font.drawInBatch: int (1.21.5) -> void (1.21.6+)")
        if loader == "fabric" and mc in ("1.21.9", "1.21.10"):
            notes.append("Разделено с 1.21.11 из-за переноса RenderTypes, Identifier и animal.wolf.WolfModel")
        if loader == "fabric" and mc == "1.21.11":
            notes.append("Отдельный JAR: RenderTypes.entityCutoutNoCull, Identifier, animal.wolf.WolfModel")
        if mc in ("26.2", "26.3", "26.4", "26.4.1"):
            notes.append("Оттенок травы тестового плоского мира отличается из-за createTestWorldDimensions")
        if mc in ("1.21.2", "1.21.3", "1.21.4", "1.21.5", "1.21.6", "1.21.7", "1.21.8"):
            notes.append("В EntityRenderState нет lightCoords (используется @LIGHT_COORDS_EXPR@=0)")
        if vid_rel:
            notes.append("Демонстрация на Fabric " + Path(vid_rel).name)
        if not passed:
            err = res.get("error") or ("нет актуальной проверки" if res.get("passed") else "") or str(res.get("info", {}).get("findings") or res.get("exit_code"))
            notes.append(f"Ошибка проверки: {err}")
        notes.append("Мультиплеер: клиентская совместимость с ванильным сервером по дизайну (удаленный сервер не тестировался)")

        out_rows.append([
            mc,
            loader,
            r["loader_version"],
            str(r["jdk"]),
            r["dependencies"],
            r["jar_name"],
            sha,
            build_status,
            dev_run_status,
            release_run_status,
            world_check_status,
            visual_check_status,
            shot_rel,
            log_rel,
            vid_rel,
            "; ".join(notes),
        ])

    with OUT_CSV.open("w", newline="", encoding="utf-8") as f:
        w = csv.writer(f)
        w.writerow(HEADER)
        w.writerows(out_rows)

    passed_count = sum(1 for r in out_rows if r[9] == "запущено")
    print(f"Wrote {OUT_CSV.relative_to(REPO)} ({len(out_rows)} data rows, {len(sha_cache)} unique JARs, passed={passed_count}/56)")


if __name__ == "__main__":
    main()
