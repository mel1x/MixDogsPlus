from pathlib import Path
from subprocess import run
from shutil import copyfile
import sys

folder = Path(sys.argv[1])
frames = sorted(folder.glob("sleep*.png"))
assert len(frames) >= 100
assert all(f.name == f"sleep{i:04d}.png" for i, f in enumerate(frames))
for name in ("nap.png", "wake.png"):
    copyfile(folder/name, Path("review")/name)
run(["ffmpeg", "-v", "error", "-y", "-framerate", "20", "-i", str(folder/"sleep%04d.png"),
     "-an", "-c:v", "libx264", "-pix_fmt", "yuv420p", "-crf", "15", "-movflags", "+faststart",
     "review/sleep.mp4"], check=True)
