from pathlib import Path
from subprocess import run

frames = Path("run/screenshots")
assert all((frames / f"dog{i:04d}.png").exists() for i in range(1800))
Path("review").mkdir(exist_ok=True)
source = str(frames / "dog%04d.png")
ffmpeg = ["ffmpeg", "-v", "error", "-y"]
encode = ["-an", "-c:v", "libx264", "-pix_fmt", "yuv420p", "-crf", "15", "-movflags", "+faststart"]
run(ffmpeg + ["-framerate", "30", "-i", source, "-frames:v", "1800"] +
    encode + ["review/gaits.mp4"], check=True)

# The same six seconds for all dogs, played at half speed.
inputs, filters = [], []
for i in range(10):
    inputs += ["-threads", "2", "-framerate", "15", "-start_number", str(180*i), "-i", source]
    filters.append(f"[{i}:v]crop=960:720:160:0,drawbox=0:0:145:70:0x192b32:t=fill,"
                   f"drawbox=930:0:30:70:0x192b32:t=fill,scale=384:288[v{i}]")
filters.append("".join(f"[v{i}]" for i in range(10)) + "xstack=inputs=10:grid=5x2:shortest=1")
run(ffmpeg + inputs + ["-filter_complex", ";".join(filters), "-frames:v", "180"] +
    encode + ["review/gaits-slow.mp4"], check=True)
