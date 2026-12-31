"""Encode era animation frames from build/verify/era-frames/ into MP4s and side-by-side comparisons vs 26.4.1."""
from pathlib import Path
import argparse
import hashlib
import subprocess
import sys

from PIL import Image, ImageDraw, ImageFont

REPO = Path(__file__).resolve().parent.parent
ERA_FRAMES = REPO / "build/verify/era-frames"
REVIEW_ERAS = REPO / "review/ports/eras"
REVIEW_PORTS = REPO / "review/ports"


SEQUENCES = [
    ("greet", "retriever-neck.mp4"),
    ("gait", "gaits.mp4"),
    ("sleep", "sleep.mp4"),
    ("bond", "interactions.mp4"),
]

REF_KEY = "fabric-26.4.1"


def load_font(size: int) -> ImageFont.ImageFont:
    for candidate in (
        r"C:\Windows\Fonts\consola.ttf",
        r"C:\Windows\Fonts\arial.ttf",
        r"C:\Windows\Fonts\segoeui.ttf",
    ):
        if Path(candidate).exists():
            try:
                return ImageFont.truetype(candidate, size)
            except OSError:
                pass
    return ImageFont.load_default()


def encode_video(inputs, filters, output):
    # Write to a sibling file so an interrupted encode preserves the previous review.
    tmp = output.with_suffix(".partial.mp4")
    cmd = ["ffmpeg", "-y", "-hide_banner", "-loglevel", "error", "-filter_complex_threads", "2",
           *inputs, *filters, "-c:v", "libx264", "-threads", "3", "-pix_fmt", "yuv420p",
           "-crf", "18", "-preset", "veryfast", "-movflags", "+faststart", str(tmp)]
    subprocess.run(cmd, check=True)
    tmp.replace(output)


def encode_sequence(frames: list[Path], out_mp4: Path, fps: int = 20) -> bool:
    if not frames:
        raise ValueError(f"No frames for {out_mp4}")
    prefix = frames[0].stem[:-4]
    if any(p.stem != f"{prefix}{i:04d}" for i, p in enumerate(frames)):
        raise ValueError(f"Missing frame in {prefix} for {out_mp4}")
    # Capturing a tick twice is possible if several ticks share a render frame.
    # Fail before replacing a clip when a busy GPU left a visibly stalled sequence.
    hashes = [hashlib.sha256(frame.read_bytes()).digest() for frame in frames]
    repeated = sum(a == b for a, b in zip(hashes, hashes[1:]))
    if repeated > len(frames) * .05 or any(len(set(hashes[i:i+4])) == 1 for i in range(len(hashes)-3)):
        raise ValueError(f"Duplicate frames in {out_mp4}: {repeated}. Repeat the capture with one client.")
    pattern = frames[0].parent / (prefix + "%04d.png")
    encode_video(["-threads", "2", "-framerate", str(fps), "-i", str(pattern)], [], out_mp4)
    return True


def make_side_by_side_video(era_dir: Path, ref_dir: Path, mc: str, out_mp4: Path, fps: int = 20) -> bool:
    inputs, graph = [], []
    font = r"fontfile='C\:/Windows/Fonts/arial.ttf'" if Path("C:/Windows/Fonts/arial.ttf").exists() else "font=Arial"
    names = ["Retriever greeting", "Dalmatian gait", "Sleep", "Taming and feeding"]
    for j, (prefix, filename) in enumerate(SEQUENCES):
        counts = [len(list(d.glob(prefix + "*.png"))) for d in (era_dir, ref_dir)]
        length = min(counts)
        if not length:
            raise ValueError(f"Missing {prefix} for {mc}")
        for side, version in enumerate((mc, "26.4.1")):
            inputs += ["-threads", "1", "-i", str(REVIEW_ERAS / version / filename)]
            # Taming takes a random number of attempts. Both clips end 169 ticks later.
            start = counts[side] - length if prefix == "bond" else 0
            i = 2 * j + side
            graph.append(f"[{i}:v]trim=start_frame={start}:end_frame={start+length},setpts=PTS-STARTPTS,"
                         f"scale=640:360,drawtext={font}:text='{version} - {names[j]}':"
                         f"x=10:y=8:fontsize=16:fontcolor=white:box=1:boxborderw=5:boxcolor=black@0.68[v{i}]")
        graph.append(f"[v{2*j}][v{2*j+1}]hstack=inputs=2:shortest=1[p{j}]")
    graph.append("[p0][p1][p2][p3]concat=n=4:v=1:a=0[comp]")
    encode_video(inputs, ["-filter_complex", ";".join(graph), "-map", "[comp]", "-r", str(fps)], out_mp4)
    return True


def pick_keyframe(frames: list[Path], frac: float) -> Path | None:
    if not frames:
        return None
    idx = max(0, min(len(frames) - 1, int(round((len(frames) - 1) * frac))))
    return frames[idx]


def make_side_by_side_png(era_dir: Path, ref_dir: Path, mc: str, loader: str, out_png: Path) -> bool:
    rows: list[tuple[str, Path | None, Path | None]] = [
        ("Field (wild dogs)", REVIEW_PORTS / loader / mc / "field.png", REVIEW_PORTS / "fabric" / "26.4.1" / "field.png"),
        ("Retriever Greet (neck)", pick_keyframe(sorted(era_dir.glob("greet*.png")), 0.45), pick_keyframe(sorted(ref_dir.glob("greet*.png")), 0.45)),
        ("Dalmatian Gait (trot)", pick_keyframe(sorted(era_dir.glob("gait*.png")), 0.65), pick_keyframe(sorted(ref_dir.glob("gait*.png")), 0.65)),
        ("Sleep / Nap (Z glyphs)", REVIEW_PORTS / loader / mc / "nap.png", REVIEW_PORTS / "fabric" / "26.4.1" / "nap.png"),
    ]
    valid = [(label, lp, rp) for label, lp, rp in rows if lp and lp.exists() and rp and rp.exists()]
    if not valid:
        return False

    w, h, pad, hdr = 640, 360, 4, 28
    canvas = Image.new("RGB", (w * 2 + pad * 3, len(valid) * (h + hdr) + pad * (len(valid) + 1)), (24, 24, 28))
    draw = ImageDraw.Draw(canvas)
    fnt = load_font(18)

    for r_idx, (label, lp, rp) in enumerate(valid):
        y = pad + r_idx * (h + hdr + pad)
        draw.text((pad + 6, y + 4), f"{mc} ({loader}) - {label}", fill=(255, 255, 255), font=fnt)
        draw.text((w + pad * 2 + 6, y + 4), f"26.4.1 ref (fabric) - {label}", fill=(180, 225, 255), font=fnt)
        li = Image.open(lp).convert("RGB").resize((w, h), Image.Resampling.LANCZOS)
        ri = Image.open(rp).convert("RGB").resize((w, h), Image.Resampling.LANCZOS)
        canvas.paste(li, (pad, y + hdr))
        canvas.paste(ri, (w + pad * 2, y + hdr))

    out_png.parent.mkdir(parents=True, exist_ok=True)
    canvas.save(out_png)
    return True


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--fps", type=int, default=20)
    ap.add_argument("--only", help="Comma-separated era dir names, e.g. fabric-1.20.1,fabric-1.21.3")
    args = ap.parse_args()

    if not ERA_FRAMES.exists():
        print(f"Missing {ERA_FRAMES}")
        sys.exit(1)

    era_dirs = sorted(d for d in ERA_FRAMES.iterdir() if d.is_dir())
    if args.only:
        wanted = set(x.strip() for x in args.only.split(","))
        era_dirs = [d for d in era_dirs if d.name in wanted]

    ref_dir = ERA_FRAMES / REF_KEY
    has_ref = ref_dir.exists()
    print(f"Found {len(era_dirs)} era frame dirs (ref {REF_KEY}: {'OK' if has_ref else 'MISSING'})")

    for d in sorted(era_dirs, key=lambda path: path.name != REF_KEY):
        if "-" not in d.name:
            continue
        loader, mc = d.name.split("-", 1)
        out_dir = REVIEW_ERAS / mc
        out_dir.mkdir(parents=True, exist_ok=True)
        print(f"\n=== ENCODE {d.name} -> review/ports/eras/{mc}/ ===", flush=True)
        made = []
        for prefix, mp4_name in SEQUENCES:
            frames = sorted(d.glob(f"{prefix}*.png"))
            if encode_sequence(frames, out_dir / mp4_name, fps=args.fps):
                made.append(f"{mp4_name}({len(frames)}f)")
        if has_ref and d.name != REF_KEY:
            if make_side_by_side_video(d, ref_dir, mc, out_dir / "compare-vs-26.4.1.mp4", fps=args.fps):
                made.append("compare-vs-26.4.1.mp4")
            if make_side_by_side_png(d, ref_dir, mc, loader, out_dir / "compare-vs-26.4.1.png"):
                made.append("compare-vs-26.4.1.png")
        print(f"  Made: {', '.join(made) if made else 'NONE'}", flush=True)

    print("\nDONE encoding era videos.")


if __name__ == "__main__":
    main()
