"""Pack client screenshots from the Fabric DogsTest run at one frame per tick."""
from pathlib import Path
import re
from subprocess import run
from PIL import Image, ImageDraw, ImageFont
import sys

log=Path(sys.argv[1]).read_text(encoding="utf-8",errors="replace")
assert "BOND_DONE ate=true" in log and "BOND_ARMOR 1 minecraft:wolf_armor" in log
tame=int(re.search(r"BOND_TAMED .*? n=(\d+)",log)[1])-72
base=Path("run/screenshots")
out=Path("review")
out.mkdir(exist_ok=True)
for k in range(tame+183):
    with Image.open(base/f"bond{k:04d}.png") as im:
        im.verify()
panel=Image.new("RGB",(1448,492),"#14262c")
font=ImageFont.truetype("C:/Windows/Fonts/arialbd.ttf",21)
draw=ImageDraw.Draw(panel)
for i,(frame,label) in enumerate([(9,"Дикий хаски"),(tame+4,"Приручение"),(tame+112,"Кормление"),(tame+154,"В броне")]):
    im=Image.open(base/f"bond{frame:04d}.png")
    tile=im.crop((340,0,940,720)).resize((356,427),Image.Resampling.LANCZOS)
    panel.paste(tile,(i*362+3,3))
    draw.text((i*362+181,460),label,font=font,fill="#f5efdc",anchor="mm")
panel.save(out/"stages.png")
run(["ffmpeg","-loglevel","error","-y","-framerate","20","-i",str(base/"bond%04d.png"),
     "-frames:v",str(tame+183),"-c:v","libx264","-crf","15","-pix_fmt","yuv420p",
     "-movflags","+faststart",str(out/"interactions.mp4")],check=True)
print("Tamed at",tame/20,"seconds")
