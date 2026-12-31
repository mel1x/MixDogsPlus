"""Single machine-readable definition of the 56 MixDogsPlus port matrix rows."""
from dataclasses import dataclass

MOD_VERSION = "0.1.0"

FABRIC_API_BY_MC = {
    "1.20.1":  "0.92.9+1.20.1",
    "1.21.1":  "0.116.9+1.21.1",
    "1.21.2":  "0.106.1+1.21.2",
    "1.21.3":  "0.114.1+1.21.3",
    "1.21.4":  "0.119.4+1.21.4",
    "1.21.5":  "0.128.2+1.21.5",
    "1.21.6":  "0.128.2+1.21.6",
    "1.21.7":  "0.129.0+1.21.7",
    "1.21.8":  "0.136.1+1.21.8",
    "1.21.9":  "0.134.1+1.21.9",
    "1.21.10": "0.138.4+1.21.10",
    "1.21.11": "0.141.4+1.21.11",
    "26.1":    "0.145.1+26.1",
    "26.1.1":  "0.145.4+26.1.1",
    "26.1.2":  "0.154.2+26.1.2",
    "26.2":    "0.154.2+26.2",
    "26.3":    "0.161.0+26.3",
    "26.4":    "0.169.4+26.4",
    "26.4.1":  "0.169.3+26.4.1",
}

FABRIC_GROUPS = [
    ("1.20.1",  "1.20.1",       ["1.20.1"],                      "0.16.14", 17),
    ("1.21.1",  "1.21.1",       ["1.21.1"],                      "0.18.4",  21),
    ("1.21.2",  "1.21.2-1.21.4",["1.21.2", "1.21.3", "1.21.4"],  "0.18.4",  21),
    ("1.21.5",  "1.21.5",       ["1.21.5"],                      "0.18.4",  21),
    ("1.21.6",  "1.21.6-1.21.8",["1.21.6", "1.21.7", "1.21.8"],  "0.18.4",  21),
    ("1.21.9",  "1.21.9-1.21.10",["1.21.9", "1.21.10"],          "0.18.4",  21),
    ("1.21.11", "1.21.11",      ["1.21.11"],                     "0.18.4",  21),
    ("26.1",    "26.1-26.1.2",  ["26.1", "26.1.1", "26.1.2"],    "0.18.4",  25),
    ("26.2",    "26.2",         ["26.2"],                        "0.19.3",  25),
    ("26.3",    "26.3",         ["26.3"],                        "0.19.5",  25),
    ("26.4",    "26.4-26.4.1",  ["26.4", "26.4.1"],              "0.20.1",  25),
]

FORGE_VERSIONS = [
    ("1.20.1",  "47.4.32"),
    ("1.21.1",  "52.1.22"),
    ("1.21.3",  "53.1.16"),
    ("1.21.4",  "54.1.22"),
    ("1.21.5",  "55.1.18"),
    ("1.21.6",  "56.0.9"),
    ("1.21.7",  "57.0.3"),
    ("1.21.8",  "58.1.26"),
    ("1.21.9",  "59.0.5"),
    ("1.21.10", "60.1.18"),
    ("1.21.11", "61.2.6"),
    ("26.1",    "62.0.9"),
    ("26.1.1",  "63.0.2"),
    ("26.1.2",  "64.1.8"),
    ("26.2",    "65.1.10"),
    ("26.3",    "66.1.13"),
    ("26.4",    "67.0.8"),
    ("26.4.1",  "68.0.2"),
]

NEOFORGE_VERSIONS = [
    ("1.20.1",  "47.1.106"),   # shared Forge 1.20.1 SRG jar
    ("1.21.1",  "21.1.268"),
    ("1.21.2",  "21.2.1-beta"),
    ("1.21.3",  "21.3.100"),
    ("1.21.4",  "21.4.161"),
    ("1.21.5",  "21.5.101"),
    ("1.21.6",  "21.6.20-beta"),
    ("1.21.7",  "21.7.25-beta"),
    ("1.21.8",  "21.8.57"),
    ("1.21.9",  "21.9.16-beta"),
    ("1.21.10", "21.10.64"),
    ("1.21.11", "21.11.48"),
    ("26.1",    "26.1.0.19-beta"),
    ("26.1.1",  "26.1.1.15-beta"),
    ("26.1.2",  "26.1.2.130"),
    ("26.2",    "26.2.0.95"),
    ("26.3",    "26.3.0.119"),
    ("26.4",    "26.4.0.34-beta"),
    ("26.4.1",  "26.4.1.5-beta"),
]

def java_for_mc(mc: str) -> int:
    if mc.startswith("26."):
        return 25
    if mc == "1.20.1":
        return 17
    return 21

def expected_mixins(mc: str) -> int:
    if mc == "1.20.1":
        return 3
    if mc == "1.21.1":
        return 4
    return 5

def expected_major(mc: str) -> int:
    # Java 17 = 61, Java 21 = 65, Java 25 = 69
    return {17: 61, 21: 65, 25: 69}[java_for_mc(mc)]

def all_rows():
    rows = []
    for build_mc, release_name, mcs, loader_ver, jdk in FABRIC_GROUPS:
        jar_name = f"mixdogsplus-fabric-{release_name}-{MOD_VERSION}.jar"
        for mc in mcs:
            rows.append({
                "minecraft": mc,
                "loader": "fabric",
                "loader_version": loader_ver,
                "jdk": jdk,
                "dependencies": f"fabricloader>={loader_ver};fabric-api={FABRIC_API_BY_MC[mc]};java>={jdk}",
                "jar_name": jar_name,
                "source_jar": f"build/libs/{jar_name}",
                "build_mc": build_mc,
            })
    for mc, loader_ver in FORGE_VERSIONS:
        jdk = java_for_mc(mc)
        jar_name = f"mixdogsplus-forge-{mc}-{MOD_VERSION}.jar"
        rows.append({
            "minecraft": mc,
            "loader": "forge",
            "loader_version": loader_ver,
            "jdk": jdk,
            "dependencies": f"forge=[{loader_ver.split('.')[0]},);minecraft=[{mc}]",
            "jar_name": jar_name,
            "source_jar": f"forge/build/libs/{jar_name}",
            "build_mc": mc,
        })
    for mc, loader_ver in NEOFORGE_VERSIONS:
        jdk = java_for_mc(mc)
        if mc == "1.20.1":
            jar_name = f"mixdogsplus-forge-1.20.1-{MOD_VERSION}.jar"
            source_jar = f"forge/build/libs/{jar_name}"
            deps = f"neoforge=1.20.1-{loader_ver} (shared Forge 1.20.1 SRG JAR);minecraft=[1.20.1]"
        else:
            jar_name = f"mixdogsplus-neoforge-{mc}-{MOD_VERSION}.jar"
            source_jar = f"neoforge/build/libs/{jar_name}"
            neo_major_minor = ".".join(loader_ver.split(".")[:2])
            deps = f"neoforge=[{neo_major_minor},);minecraft=[{mc}]"
        rows.append({
            "minecraft": mc,
            "loader": "neoforge",
            "loader_version": loader_ver,
            "jdk": jdk,
            "dependencies": deps,
            "jar_name": jar_name,
            "source_jar": source_jar,
            "build_mc": mc,
        })
    return rows

if __name__ == "__main__":
    rows = all_rows()
    unique = sorted(set(r["jar_name"] for r in rows))
    print(f"Total rows: {len(rows)}, unique JARs: {len(unique)}")
    for loader in ("fabric", "forge", "neoforge"):
        lr = [r for r in rows if r["loader"] == loader]
        lu = set(r["jar_name"] for r in lr)
        print(f"  {loader}: {len(lr)} rows, {len(lu)} unique JARs")
