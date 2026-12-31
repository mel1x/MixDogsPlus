"""Self-contained comparison of the 960 poses captured by -Paudit."""
from pathlib import Path
from PIL import Image
import sys, io, base64, json

folder = Path(sys.argv[1] if len(sys.argv)>1 else "run/screenshots")
frames = []
for i in range(960):
    with Image.open(folder / f"dog{i:04d}.png") as img:
        crop = img.crop((192, 0, 1088, 624))
        buf = io.BytesIO()
        crop.convert("RGB").save(buf, "WEBP", quality=91, method=1)
        frames.append(base64.b64encode(buf.getvalue()).decode("ascii"))

page = """<!doctype html><html lang="ru"><meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1"><title>MixDogsPlus / 26.4.1</title>
<style>
body{font:16px system-ui;background:#102126;color:#f6f4e9;margin:3vw auto;max-width:1500px;padding:0 3vw}
header,nav{display:flex;flex-wrap:wrap;align-items:center;gap:10px}header{justify-content:space-between}
h1{font-size:24px}small{color:#97beba}select,button{padding:10px 15px;background:#233a40;color:inherit;border:none;border-radius:6px;font:inherit;cursor:pointer}
button[aria-pressed=true]{background:#f6ba65;color:#102126}
main{display:grid;grid-template-columns:repeat(auto-fit,minmax(min(100%,460px),1fr));gap:14px;margin:16px 0}
figure{margin:0;background:#192b32;border-radius:10px;overflow:hidden;position:relative}
figure::after{content:'';position:absolute;inset:0 auto auto 0;width:13%;aspect-ratio:1.5;background:#192b32}figcaption{background:#233a40;padding:12px 18px}img{width:100%;display:block}
</style>
<header><h1>MixDogsPlus <small>/ 26.4.1</small></h1><small>Кадры из Minecraft / Fabric</small></header>
<nav><select id="dog" aria-label="Порода"></select><select id="action" aria-label="Поза"></select>
<button id="angles">Четыре ракурса</button><button id="all">Сравнить породы</button>
<select id="angle" aria-label="Ракурс"></select></nav>
<main></main><p><small>Клавиши влево и вправо меняют позу, вверх и вниз меняют породу. Последний ракурс показывает щенка.</small></p>
<script>
const frames=FRAMES;
const breeds="Хаски,Корги,Бигль,Овчарка,Далматин,Сиба,Ретривер,Колли,Такса,Самоед".split(",");
const poses="Прислушивается,Зевает,Переставляет лапы,Встряхивает ушами,Дремлет,Принюхивается,Наблюдает,Радуется,Шаг,Рысь,Плавание,Прыжок,Садится,Дает лапу,Ест,Приручение,Злится,Поворот головы,Стряхивает воду,В покое,Просыпается,Разгон,Входит в воду,Ест сидя".split(",");
const views=["Сбоку","Спереди","Сзади","Щенок"];
const [dog,action,angle]=document.querySelectorAll("select");
const [angles,all]=document.querySelectorAll("button");
let compare=false;
for(const [el,values] of [[dog,breeds],[action,poses],[angle,views]]) {
 values.forEach((text,i)=>el.add(new Option(text,i)));
 el.onchange=render;
}
function render(){
 dog.hidden=compare;angle.hidden=!compare;
 angles.setAttribute("aria-pressed",!compare);all.setAttribute("aria-pressed",compare);
 document.querySelector("main").replaceChildren(...(compare?breeds:views).map((text,i)=>{
 const d=compare?i:+dog.value, a=compare?+angle.value:i;
 const fig=document.createElement("figure"),img=new Image(),cap=document.createElement("figcaption");
 img.src="data:image/webp;base64,"+frames[a*240+action.value*10+d];
 img.alt=breeds[d]+" / "+poses[action.value]+" / "+views[a];cap.textContent=text;
 fig.append(img,cap);return fig;
 }));
}
angles.onclick=()=>{compare=false;render()};all.onclick=()=>{compare=true;render()};
document.onkeydown=e=>{
 if(!e.key.startsWith("Arrow")||e.target.tagName==="SELECT")return;
 const el=["ArrowUp","ArrowDown"].includes(e.key)?(compare?angle:dog):action;
 el.selectedIndex=(el.selectedIndex+(["ArrowUp","ArrowLeft"].includes(e.key)?-1:1)+el.length)%el.length;
 e.preventDefault();render();
};
action.selectedIndex=4;render();
</script></html>"""
Path("review/poses.html").write_text(page.replace("FRAMES",json.dumps(frames)),encoding="utf8")
