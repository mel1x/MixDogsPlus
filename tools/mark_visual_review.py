"""Bind explicit review decisions to the exact artifacts and images inspected."""
import argparse
import json

from audit_log import audit_log
from evidence import ROOT, current
from matrix_def import all_rows


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("loader", choices=("fabric", "forge", "neoforge"))
    parser.add_argument("versions", nargs="*", help="Default: all versions of this loader")
    parser.add_argument("--reviewed", action="store_true", required=True,
                        help="Confirm you inspected field, armor (where supported), nap and wake screenshots")
    args = parser.parse_args()
    ports = ROOT / "review/ports"
    target = ports / "visual-review.json"
    reviews = json.loads(target.read_text(encoding="utf-8")) if target.is_file() else {}
    results = json.loads((ROOT / "build/verify/results.json").read_text(encoding="utf-8"))
    accepted = set()
    for row in all_rows():
        mc, loader = row["minecraft"], row["loader"]
        if loader != args.loader or (args.versions and mc not in args.versions):
            continue
        key = f"{loader}:{mc}"
        result = results.get(key, {})
        if not current(row, result) or not audit_log(ports / loader / mc / "client.log", mc, loader)[0]:
            raise SystemExit(f"Stale or missing verification: {key}")
        reviews[key] = result["fingerprint"]
        accepted.add(mc)
    if set(args.versions) - accepted:
        parser.error("Unknown Minecraft version for this loader")
    target.write_text(json.dumps(reviews, indent=2, sort_keys=True) + "\n", encoding="utf-8")
    print(f"Recorded review of {len(accepted)} {args.loader} runs")


if __name__ == "__main__":
    main()
