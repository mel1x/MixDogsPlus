from pathlib import Path
from hashlib import sha256

ROOT = Path(__file__).resolve().parent.parent


def verifier(row):
    mc, loader = row["minecraft"], row["loader"]
    if loader == "neoforge" and mc == "1.20.1":
        loader = "forge"
    if loader == "fabric":
        mc = row["build_mc"]
    return ROOT / "build/verify-mods" / f"verify-{loader}-{mc}-0.1.0.jar"


def fingerprint(row, mods=None, evidence=None):
    mc, loader = row["minecraft"], row["loader"]
    evidence = evidence or ROOT / "review/ports" / loader / mc
    files = [(mods or ROOT / "dist") / row["jar_name"], verifier(row)]
    if mods:
        files[1] = mods / files[1].name
    files.extend(evidence / name for name in ("client.log", "field.png", "nap.png", "wake.png"))
    if mc != "1.20.1":
        files.append(evidence / "gear.png")
    digest = sha256(str((loader, mc, row["loader_version"], row["jdk"], row["dependencies"])).encode())
    for path in files:
        if not path.is_file():
            return None
        digest.update(sha256(path.read_bytes()).digest())
    return digest.hexdigest()


def current(row, result):
    return bool(result.get("passed") and result.get("fingerprint")
                and result["fingerprint"] == fingerprint(row))
