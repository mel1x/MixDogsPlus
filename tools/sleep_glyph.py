from pathlib import Path
from PIL import Image
import json

root=Path("src/main/resources/assets/mixdogsplus")
(root/"font").mkdir(exist_ok=True)
(root/"textures/font").mkdir(exist_ok=True)
# The outside ink and bottom edge stay visible against clouds and foliage.
glyph=[
"..#########.",
".#wwwwwwwww#",
".#wwwwwwwww#",
"..####wwwwb#",
"....#wwwbb#.",
"...#wwwbb#..",
"..#wwwbb#...",
".#wwwbb####.",
"#wwwwwwwwww#",
"#bbbbbbbbbb#",
".##########.",
"............"]
im=Image.new("RGBA",(12,12))
for y,line in enumerate(glyph):
    for x,c in enumerate(line):
        if c!=".":
            im.putpixel((x,y),{"#":(48,54,97,255),"w":(240,251,255,255),"b":(146,202,255,255)}[c])
im.save(root/"textures/font/nap.png")
(root/"font/nap.json").write_text(json.dumps({"providers":[{"type":"bitmap","file":"mixdogsplus:font/nap.png","ascent":10,"height":12,"chars":["Z"]}]},indent=2)+"\n")
