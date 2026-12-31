from pathlib import Path
from subprocess import run
import sys

folder = Path(sys.argv[1] if len(sys.argv)>1 else "run/screenshots")
assert all((folder / f"dog{i:04d}.png").exists() for i in range(4238))
Path("review").mkdir(exist_ok=True)
run(["ffmpeg", "-v", "error", "-y", "-framerate", "60", "-start_number", "80",
     "-i", str(folder / "dog%04d.png"), "-frames:v", "4158", "-an", "-c:v", "libx264",
     "-pix_fmt", "yuv420p", "-crf", "15", "-movflags", "+faststart", "review/idle.mp4"], check=True)

from PIL import Image
grid = Image.new("RGB", (2000, 720))
for i, frame in enumerate([0, 1, 52, 63, 24, 35, 76, 67, 58, 49]):
    with Image.open(folder / f"dog{frame:04d}.png") as image:
        crop = image.crop((300, 0, 1100, 720))
        grid.paste(crop.resize((400, 360), Image.Resampling.LANCZOS), (i%5*400, i//5*360))
grid.save("review/idle.png")
