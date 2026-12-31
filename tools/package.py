"""Validate and package all MixDogsPlus release JARs into dist/."""
from pathlib import Path
from zipfile import ZipFile
from shutil import copyfile
import hashlib
import json
import struct
import sys

from matrix_def import all_rows, expected_major, expected_mixins, MOD_VERSION

FORBIDDEN_SUBSTRINGS = (
    "verify", "demo", "WorldCheck", "BondCheck", "Sequence",
    "Audit", "SurfaceCheck", "Contact", "sources",
)

def class_major(data: bytes) -> int:
    magic, minor, major = struct.unpack(">IHH", data[:8])
    assert magic == 0xCAFEBABE
    return major

def sha256_file(path: Path) -> str:
    h = hashlib.sha256()
    with path.open("rb") as f:
        for chunk in iter(lambda: f.read(1 << 20), b""):
            h.update(chunk)
    return h.hexdigest()

def validate_jar(jar: Path, row: dict, asset_bytes: dict[str, bytes]) -> str:
    loader = row["loader"]
    mc = row["build_mc"]
    if loader == "neoforge" and mc == "1.20.1":
        # Shared Forge 1.20.1 SRG jar already validated under forge.
        return sha256_file(jar)
    meta = {
        "fabric": "fabric.mod.json",
        "forge": "META-INF/mods.toml",
        "neoforge": "META-INF/neoforge.mods.toml",
    }[loader]
    with ZipFile(jar) as z:
        assert z.testzip() is None, f"Corrupt ZIP: {jar}"
        files = z.namelist()
        assert len(set(files)) == len(files), f"Duplicate ZIP entries in {jar}"
        assert meta in files, f"Missing {meta} in {jar}"
        meta_raw = z.read(meta)
        assert b"mixdogsplus" in meta_raw, f"Missing mod id in {meta} of {jar}"
        assert MOD_VERSION.encode("ascii") in meta_raw, f"Missing version in {meta} of {jar}"
        assert b"cloth-config" not in meta_raw and b"modmenu" not in meta_raw, f"Unexpected dep in {jar}"

        for name in files:
            low = name.lower()
            for bad in FORBIDDEN_SUBSTRINGS:
                assert bad.lower() not in low, f"Forbidden entry {name} in {jar}"

        for req in ("mix/dogs/Breed.class", "mix/dogs/DogModel.class", "mix/dogs/DogRig.class",
                    "mix/dogs/Gait.class", "mix/dogs/Rest.class", "mix/dogs/SleepMath.class"):
            assert req in files, f"Missing {req} in {jar}"
        if mc == "1.20.1":
            assert "mix/dogs/DogArmor.class" not in files, f"Unexpected DogArmor in {jar}"
            assert "mix/dogs/DogArmorRig.class" not in files, f"Unexpected DogArmorRig in {jar}"
        else:
            assert "mix/dogs/DogArmor.class" in files, f"Missing DogArmor in {jar}"

        want_major = expected_major(mc)
        for name in files:
            if name.endswith(".class"):
                maj = class_major(z.read(name))
                assert maj <= want_major, f"{jar}:{name} class major {maj} > expected {want_major}"
        assert class_major(z.read("mix/dogs/Breed.class")) == want_major, (
            f"{jar}: Breed.class major != {want_major}"
        )

        config = json.loads(z.read("mixdogsplus.mixins.json"))
        assert config.get("required") is True
        assert config.get("injectors", {}).get("defaultRequire") == 1
        dye_fix = loader == "neoforge" and mc in ("1.21.2", "1.21.3")
        assert ("WolfDyeMixin" in config["client"]) == dye_fix, jar
        count = expected_mixins(mc) + int(dye_fix)
        assert len(config["client"]) == count, (
            f"{jar}: expected {count} mixins, got {config['client']}"
        )
        for mixin in config["client"]:
            assert f"mix/dogs/mixin/{mixin}.class" in files, f"Missing mixin {mixin} in {jar}"

        if loader == "fabric" and not mc.startswith("26."):
            refmap = config.get("refmap")
            if refmap:
                assert refmap in files, f"Missing Fabric refmap {refmap} in {jar}"
                rm = json.loads(z.read(refmap))
                assert rm.get("mappings"), f"Empty refmap in {jar}"
            else:
                # Modern Loom remaps Mixin annotations directly to Intermediary bytecode.
                for mixin in config["client"]:
                    raw = z.read(f"mix/dogs/mixin/{mixin}.class")
                    assert b"net/minecraft/class_" in raw, (
                        f"Expected Intermediary-remapped class refs in {jar}:{mixin}"
                    )
                    assert b"Lnet/minecraft/world/entity/animal/Wolf;" not in raw, (
                        f"Unmapped Mojmap descriptor left in {jar}:{mixin}"
                    )
                    assert b"Lnet/minecraft/world/entity/animal/wolf/Wolf;" not in raw, (
                        f"Unmapped Mojmap descriptor left in {jar}:{mixin}"
                    )
        if loader == "forge" and mc == "1.20.1":
            assert config.get("refmap") == "mixdogsplus.refmap.json", f"Missing Forge 1.20.1 refmap key in {jar}"
            assert "mixdogsplus.refmap.json" in files, f"Missing mixdogsplus.refmap.json in {jar}"
            rm = json.loads(z.read("mixdogsplus.refmap.json"))
            for mixin in config["client"]:
                assert f"mix/dogs/mixin/{mixin}" in rm.get("mappings", {}), (
                    f"Missing refmap mapping for {mixin} in {jar}"
                )

        textures = [f for f in files if f.startswith("assets/mixdogsplus/textures/") and f.endswith(".png")]
        assert len(textures) == 12 and "assets/mixdogsplus/textures/font/nap.png" in textures
        for rel, expected in asset_bytes.items():
            assert rel in files and z.read(rel) == expected, f"Asset mismatch {rel} in {jar}"

        if loader == "forge":
            assert "pack.mcmeta" in files, f"Missing pack.mcmeta in {jar}"
            assert b"MixinConfigs: mixdogsplus.mixins.json" in z.read("META-INF/MANIFEST.MF"), (
                f"Missing MixinConfigs manifest in {jar}"
            )
        if loader == "fabric":
            fmj = json.loads(meta_raw)
            assert fmj["mixins"] == ["mixdogsplus.mixins.json"], f"Bad mixins in {jar}"
            assert fmj.get("environment") == "client"
        if loader == "neoforge":
            if mc.startswith("26."):
                assert b"iconFile=" in meta_raw, f"Expected iconFile in {jar}"
            else:
                assert b"logoFile=" in meta_raw, f"Expected logoFile in {jar}"
    return sha256_file(jar)

def main():
    only_existing = "--partial" in sys.argv
    out = Path("dist")
    out.mkdir(exist_ok=True)
    asset_bytes = {
        p.relative_to("src/main/resources").as_posix(): p.read_bytes()
        for p in Path("src/main/resources/assets").rglob("*")
        if p.is_file()
    }
    rows = all_rows()
    seen = {}
    missing = []
    for row in rows:
        src = Path(row["source_jar"])
        name = row["jar_name"]
        if name in seen:
            continue
        if not src.exists():
            if only_existing:
                missing.append(name)
                continue
            raise FileNotFoundError(f"Missing built JAR: {src}")
        digest = validate_jar(src, row, asset_bytes)

        seen[name] = digest
        print(f"OK  {name}  {digest[:12]}  ({src.stat().st_size:,} bytes)")

    # Validate the entire selection before changing any release files.
    for row in rows:
        name = row["jar_name"]
        if name in seen and (not (out / name).exists() or sha256_file(out / name) != seen[name]):
            copyfile(row["source_jar"], out / name)
    if not only_existing:
        for existing in list(out.glob("*.jar")):
            if existing.name not in seen:
                print(f"WARNING unrelated or stale JAR retained: {existing.name}")
    print(f"Packaged {len(seen)} unique JARs" + (f" ({len(missing)} missing)" if missing else ""))

if __name__ == "__main__":
    main()
