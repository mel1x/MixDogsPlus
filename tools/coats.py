"""Paint the cuboid UV islands used by DogModel. Run from the project root."""
from pathlib import Path
from random import Random
from PIL import Image

out = Path("src/main/resources/assets/mixdogsplus/textures")
# base, saddle, bib, brow, iris, front mask from top down
coats = {
    "husky": ("8796a5 394357 f4f3ea c7d1dd 64ccff", ["11111111","10011001","12200221","21000012","22200222","22222222","22222222"]),
    "corgi": ("db893e a95528 fff1d8 ffc068 88452a", ["00022000","00222000","03322030","00022000","20222202","22222222","22222222"]),
    "beagle": ("bb6837 342b2f fff1de f29848 94522c", ["00000000","00022000","03322033","00022000","00022000","02222220","22222222"]),
    "shepherd": ("bd7b41 322c30 704630 e8ab61 b86828", ["11111111","11000011","03300330","01011010","00111100","01111110","10111101"]),
    "dalmatian": ("f8f5ed 322e35 fff9ef e2ded6 875137", ["00000110","01100010","11100000","11100000","01000011","00000010","00000000"]),
    "shiba": ("da7537 a94424 ffe5bb fff1cf 7b3e25", ["00000000","00000000","03300330","00000000","20000002","22222222","22222222"]),
    "retriever": ("e6ab54 bc702f ffda8c ffd574 834021", ["00000000","00030000","03300330","00000000","00000000","00222200","02222220"]),
    "collie": ("30303b 201f27 fff5e7 c48152 589cba", ["11122111","10022001","03022030","00022000","30022003","03222230","22222222"]),
    "dachshund": ("3c2927 261f24 b05b2b ed9849 9b5124", ["11111111","10000001","03300330","00000000","20000002","22200222","22222222"]),
    "samoyed": ("fff8ec e4d6c8 fffffa f1e7d9 57392b", ["00000000","00000000","03300330","00000000","20000002","22222222","22222222"]),
}

for name, (colors, mask) in coats.items():
    rng = Random(name)
    im = Image.new("RGBA",(128,80))
    base, dark, light, brow, iris = palette = colors.split()
    def paint(x,y,w,h,color,noise=0):
        for j in range(y,y+h):
            for i in range(x,x+w):
                shade = rng.randint(-noise,noise)
                im.putpixel((i,j),tuple(max(0,min(255,int(color[k:k+2],16)+shade)) for k in (0,2,4))+(255,))
    paint(0,0,128,80,base,8)
    if name in ("husky","shepherd","collie","beagle","dachshund"):
        paint(0,16,51,15,dark,9)
        for x in range(51):
            paint(x,31,1,rng.randrange(2,6),dark,9)
        paint(0,0,28,6,dark,7)
    if name=="dalmatian":
        for x0,y0,w,h,n in [(0,16,47,23,49),(52,16,30,12,11),(0,0,27,5,6),(0,44,25,9,6)]:
            for _ in range(n):
                x,y=rng.randrange(w)+x0,rng.randrange(h)+y0
                paint(x,y,rng.randint(1,3),rng.randint(1,2),dark,6)
                paint(x,y+1,1,1,dark)
    if name not in ("dalmatian","dachshund","shepherd","retriever"):
        paint(0,37,50,4,light,6)
    for y,row in enumerate(mask):
        for x,index in enumerate(row):
            paint(6+x,6+y,1,1,palette[int(index)],4)
    for x in (0,14):
        if name not in ("dalmatian","retriever"):
            paint(x,11,6,2,light,6)
    paint(32,0,16,8,dark if name=="shepherd" else light,6)
    paint(32,8,16,7,dark if name=="shepherd" else light,5)
    paint(72,58,18,6,"462126",3)
    paint(82,44,6,5,light,8)
    paint(82,46,6,1,"".join(f"{int(light[k:k+2],16)*4//5:02x}" for k in (0,2,4)),4)
    paint(94,44,8,5,"473b3b",4)
    paint(16,48,8,5,base,6)
    paint(50,0,16,12,dark if name not in ("corgi","beagle","shiba","retriever") else base,7)
    if name in ("husky","corgi","shepherd","shiba","collie","samoyed"):
        paint(53,3,1,3,"e89e86" if name!="shepherd" else "916059",7)
    paint(68,0,9,6,"211d24",4)
    paint(69,1,1,1,"49434a")
    paint(80,0,8,6,"ed7e80",4)
    paint(90,0,7,6,"18141b")
    paint(98,0,6,6,"ffffff")
    paint(106,0,7,6,iris)
    paint(57,21,11,10,light,7)
    paint(48,58,22,10,base,7)
    paint(51,61,8,7,light,7)
    paint(74,67,16,7,light,7)
    paint(88,15,24,12,base,7)
    paint(92,19,7,8,light,6)
    paint(0,50,9,6,base,6)
    paint(32,44,13,7,light,6)
    paint(64,44,12,8,light,7)
    paint(24,60,24,12,light if name not in ("shepherd","dachshund") else dark,7)
    if name in ("husky","collie","shepherd"):
        paint(0,60,22,12,dark,7)
    if name=="dalmatian":
        for x,y in [(1,32),(6,30),(10,34),(3,35),(22,33),(28,30),(31,35),(54,25),(72,24),(60,27),(64,22),(49,49)]:
            paint(x,y,2,2,dark,6)
            paint(x+1,y+2,1,1,dark)
    if name=="shepherd":
        paint(0,31,12,2,dark,7)
    if name=="retriever":
        paint(0,30,12,1,brow,8)
    if name=="collie":
        paint(8,30,5,7,light,8)
    for x in (58,60,63,65):
        paint(x,28,1,rng.randint(1,3),light,9)
    im.paste((0,0,0,0),(88,28,122,36))
    im.paste((0,0,0,0),(122,28,128,36))
    im.save(out/(name+".png"))

im = Image.new("RGBA",(128,80))
paint(88,28,34,8,"f7f7f7",7)
paint(88,34,34,1,"b6b6b6")
paint(122,28,6,6,"ffffff")
im.save(out/"collar.png")
