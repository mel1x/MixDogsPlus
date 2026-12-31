"""Strict log auditor for MixDogsPlus production client verification runs."""
from pathlib import Path
import re
import sys

ERROR_PATTERNS = [
    (r"MixinApplyError|MixinTransformerError|InjectionError|InvalidInjectionException", "MIXIN_ERROR"),
    (r"Critical injection failure", "MIXIN_CRITICAL"),
    (r"Missing texture|Unable to load texture|Failed to load texture", "MISSING_TEXTURE"),
    (r"Unable to load font|Couldn't load font|Unknown font|Failed to load.*nap\.json", "FONT_ERROR"),
    (r"NoSuchMethodError|NoSuchFieldError|NoClassDefFoundError|ClassNotFoundException|IncompatibleClassChangeError|VerifyError|AbstractMethodError", "LINKAGE_ERROR"),
    (r"Crash report|Game crashed|Exception in thread \"Render thread\"|FATAL", "CRASH"),
    (r"BOND_TIMEOUT", "BOND_TIMEOUT"),
]

# Ignore harmless launcher/auth/EOS/Realms noise that happens in offline test runs
IGNORE_LINE_PATTERNS = [
    r"EOSOverlayVkLayer",
    r"Could not authorize you against Realms",
    r"Failed to parse into SignedJWT",
    r"MinecraftServicesSignalingService",
    r"Invalid session",
    r"Failed to verify authentication",
    r"OpenAL",
    r"narrator",
    r"Error reading options",
    r"telemetry",
    r"Missing textures in model (?:neo)?forge:bucket_milk#inventory",
]

def audit_log(log_path: Path, mc: str, loader: str) -> tuple[bool, dict]:
    text = log_path.read_text(encoding="utf-8", errors="replace")
    findings = []
    for line in text.splitlines():
        if any(re.search(ig, line, re.IGNORECASE) for ig in IGNORE_LINE_PATTERNS):
            continue
        for pat, kind in ERROR_PATTERNS:
            if re.search(pat, line):
                # Ignore ClassNotFoundException from optional mods or loader discovery
                if kind == "LINKAGE_ERROR" and ("mix/dogs" not in line and "mixdogsplus" not in line and "net/minecraft" not in line and "net.minecraft" not in line and "com/mojang" not in line):
                    continue
                findings.append((kind, line.strip()[:240]))

    mod_loaded = bool(re.search(r"mixdogsplus.*0\.1\.0|Loading.*mixdogsplus|Mod ID:\s*'mixdogsplus'", text, re.IGNORECASE))
    wolf = "00000001-0000-0002-0000-00030000000a HUSKY"
    bond_spawn = f"BOND_SPAWN {wolf} collar=null" in text
    bond_tamed = bool(re.search(rf"BOND_TAMED {wolf} collar=red n=\d+ event=[0-9]\b", text))
    bond_chew = bool(re.search(r"BOND_CHEW [0-3] health=", text))
    bond_done = "BOND_DONE ate=true" in text
    multi_ok = "MULTI_DOGS_OK" in text
    armor_ok = ("BOND_ARMOR_SKIPPED" in text) if mc == "1.20.1" else ("BOND_ARMOR wolf_armor HUSKY" in text)
    nap_ok = "REST_NAP" in text
    wake_ok = "REST_WAKE" in text
    error_free = len(findings) == 0

    ok = all([error_free, mod_loaded, bond_spawn, bond_tamed, bond_chew, bond_done, multi_ok, armor_ok, nap_ok, wake_ok])
    return ok, {
        "error_free": error_free,
        "findings": findings[:20],
        "mod_loaded": mod_loaded,
        "multi_ok": multi_ok,
        "bond_spawn": bond_spawn,
        "bond_tamed": bond_tamed,
        "bond_chew": bond_chew,
        "armor_ok": armor_ok,
        "nap_ok": nap_ok,
        "wake_ok": wake_ok,
        "bond_done": bond_done,
    }

if __name__ == "__main__":
    p = Path(sys.argv[1])
    mc = sys.argv[2]
    loader = sys.argv[3]
    ok, info = audit_log(p, mc, loader)
    print(("PASS" if ok else "FAIL"), info)
    sys.exit(0 if ok else 1)
