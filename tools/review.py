"""Package the Minecraft captures after runClient -Pdemo=970."""
from pathlib import Path
from shutil import copyfile
from subprocess import run
from PIL import Image

shots = Path("run/screenshots")
out = Path("review")
(out/"portraits").mkdir(parents=True,exist_ok=True)
names = "husky corgi beagle shepherd dalmatian shiba retriever collie dachshund samoyed".split()
for i in range(970):
    with Image.open(shots/f"dog{i:04}.png") as frame:
        assert frame.size==(1280,720)
        frame.verify()

sheet = Image.new("RGB",(5*400,2*396),"#102028")
for i,name in enumerate(names):
    file=shots/f"dog{i:04}.png"
    copyfile(file,out/"portraits"/f"{i+1:02}-{name}.png")
    with Image.open(file) as im:
        tile=im.crop((296,8,1016,720)).resize((395,391),Image.Resampling.LANCZOS)
        sheet.paste(tile,((i%5)*400,(i//5)*396))
sheet.save(out/"dogs.png")
run(["ffmpeg","-loglevel","error","-y","-framerate","24","-start_number","10",
     "-i",str(shots/"dog%04d.png"),"-frames:v","960","-c:v","libx264","-crf","15",
     "-pix_fmt","yuv420p","-movflags","+faststart",str(out/"MixDogsPlus.mp4")],check=True)
