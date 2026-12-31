"""Compare the same animation phase on the previous and current rigs."""
from pathlib import Path
from subprocess import Popen, PIPE
import sys
from PIL import Image, ImageDraw, ImageFont

current=Path(sys.argv[1] if len(sys.argv)>1 else "run/screenshots")
before=Path(sys.argv[2] if len(sys.argv)>2 else "run/pre-neck-follow")
out=Path("review")
out.mkdir(exist_ok=True)
font=ImageFont.truetype("C:/Windows/Fonts/arialbd.ttf",26)
small=ImageFont.truetype("C:/Windows/Fonts/arial.ttf",23)

def encode(name, size, frames, render):
    process=Popen(["ffmpeg","-loglevel","error","-y","-f","rawvideo","-pixel_format","rgb24",
        "-video_size",size,"-framerate","30","-i","-","-an","-c:v","libx264","-crf","14",
        "-pix_fmt","yuv420p","-movflags","+faststart",str(out/name)],stdin=PIPE)
    with process.stdin:
        for i in range(frames):
            process.stdin.write(render(i).tobytes())
    if process.wait(): raise RuntimeError(name)

def pair(i):
    canvas=Image.new("RGB",(1440,720),"#102126")
    draw=ImageDraw.Draw(canvas)
    for k,(folder,title) in enumerate([(before,"До"),(current,"После")]):
        x=k*720
        with Image.open(folder/f"dog{1838+i:04d}.png") as im:
            area=im.crop((507,48,1067,528))
            canvas.paste(area.resize((700,600),Image.Resampling.LANCZOS),(10+x,64))
        draw.text((x+360,33),title,anchor="mm",font=font,fill="#f5ebe0" if k==0 else "#95dfce")
    draw.text((720,691),"Ретривер   /   Радость   /   Замедление в 2 раза",anchor="mm",font=small,fill="#c7d5d6")
    return canvas

def ten(i):
    canvas=Image.new("RGB",(1920,768),"#102126")
    draw=ImageDraw.Draw(canvas)
    breeds=["Хаски","Корги","Бигль","Овчарка","Далматин","Сиба","Ретривер","Колли","Такса","Самоед"]
    for k,name in enumerate(breeds):
        x=k%5*384
        y=k//5*384
        with Image.open(current/f"dog{4238+120*k+i:04d}.png") as im:
            crop=im.crop((402,10,1002,550))
            canvas.paste(crop.resize((376,338),Image.Resampling.LANCZOS),(x+4,y+4))
        draw.text((x+192,y+362),name,anchor="mm",font=small,fill="#f5ebe0")
    return canvas

if before.exists():
    encode("retriever-neck.mp4","1440x720",279,pair)
if (current/"dog5437.png").exists():
    encode("necks.mp4","1920x768",120,ten)
    ten(35).save(out/"necks.png")
