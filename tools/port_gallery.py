"""Create a local review page with direct relative links to in-game evidence."""
import csv
import json
from pathlib import Path

repo = Path(__file__).resolve().parent.parent
out = repo / "review/ports"
with (repo / "ports-matrix.csv").open(encoding="utf-8-sig") as f:
    rows = [{
        "mc": r["minecraft"], "loader": r["loader"], "version": r["loader_version"],
        "era": Path(r["video_path"]).name, "jar": r["jar_name"],
        "status": r["world_check_status"] + " / " + r["visual_check_status"]
    } for r in csv.DictReader(f)]
template = """<!doctype html>
<html lang="ru">
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>MixDogsPlus | Проверка портов</title>
<style>
*{box-sizing:border-box}body{background:#101615;color:#eef4ea;margin:0 auto;padding:26px 4%;max-width:1360px;font:16px/1.45 system-ui}
a{color:#b5e89e;text-underline-offset:4px}h1{font-size:30px;letter-spacing:-1px;margin:0}h2{font-size:21px;margin:28px 0 10px}
p{color:#b3c4bb;margin:8px 0 14px}select{background:#1b2925;color:inherit;border:1px solid #546a5f;border-radius:6px;padding:8px;font:inherit;margin:4px}
header,nav{display:flex;align-items:center;gap:18px;flex-wrap:wrap}header{justify-content:space-between}nav{margin:18px 0 8px;gap:12px}
#shots{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:14px}#shots a{position:relative;display:block}
img,video{display:block;width:100%;aspect-ratio:16/9;object-fit:contain;border-radius:8px;background:#080b0a}
span{position:absolute;top:9px;left:10px;background:#081811da;color:white;font-size:14px;padding:4px 9px;border-radius:4px}
video{max-height:70vh;aspect-ratio:auto}small{display:block;color:#aabcb2;overflow-wrap:anywhere}
@media(max-width:700px){#shots{grid-template-columns:1fr}nav{gap:6px}body{padding:14px}h1{font-size:26px}}
</style>
<header><h1>MixDogsPlus</h1><a href="armor-comparison.png">Броня до и после</a><a href="../../ports-matrix.csv">Матрица версий</a><a href="../poses.html">10 пород и 24 позы</a></header>
<nav><label>Загрузчик <select id="loader"><option value="fabric">Fabric</option><option value="forge">Forge</option><option value="neoforge">NeoForge</option></select></label>
<label>Minecraft <select id="mc"></select></label><a id="log">Лог клиента</a></nav>
<small id="info"></small>
<h2>Снимки из игры</h2>
<p id="note"></p>
<div id="shots"></div>
<h2>Анимации</h2>
<p id="source"></p>
<nav><select aria-label="Сцена" id="scene"></select><a id="open">Открыть MP4</a></nav>
<video controls muted playsinline loop preload="metadata" id="player"></video>
<p>В роликах приветствие и походка заданы сценарием. Кормление, сон и пробуждение записаны в тестовом мире. В сравнении справа показана версия 26.4.1.</p>
<script>
const rows=__ROWS__, el=id=>document.getElementById(id)
const shots=[['field','Дикие собаки'],['gear','Броня'],['nap','Сон'],['wake','Пробуждение']]
const clips=[['retriever-neck','Ретривер и ошейник'],['gaits','Походка далматина'],['interactions','Приручение и еда'],['sleep','Сон и пробуждение'],['compare-vs-26.4.1','Сравнение с 26.4.1']]
function setOptions(id,items){
 const s=el(id),old=s.value
 s.replaceChildren(...items.map(([k,v])=>new Option(v,k)))
 if(items.some(([k])=>k===old))s.value=old
}
function playScene(){
 el('open').href=el('player').src='eras/'+el('scene').dataset.era+'/'+el('scene').value+'.mp4'
}
function render(){
 const r=rows.find(r=>r.loader===el('loader').value&&r.mc===el('mc').value)
 const dir=r.loader+'/'+r.mc+'/'
 el('info').textContent=r.version+' | '+r.jar+' | '+r.status
 el('log').href=dir+'client.log'
 el('note').textContent='Нажмите на снимок для полного размера.'+(r.mc==='1.20.1'?' В этой версии волчьей брони нет.':'')
 el('shots').replaceChildren()
 for(const [file,label] of shots){
  if(file==='gear'&&r.mc==='1.20.1')continue
  const a=document.createElement('a'),t=document.createElement('span'),img=new Image()
  a.href=img.src=dir+file+'.png'
  img.alt=t.textContent=label
  a.append(img,t)
  el('shots').append(a)
 }
 el('source').textContent='Видео снято на Fabric '+r.era+'. Снимки выше относятся к выбранной версии и загрузчику.'
 el('scene').dataset.era=r.era
 setOptions('scene',r.era==='26.4.1'?clips.slice(0,-1):clips)
 playScene()
}
function versions(){
 setOptions('mc',rows.filter(r=>r.loader===el('loader').value).reverse().map(r=>[r.mc,r.mc]))
 render()
}
el('loader').onchange=versions
el('mc').onchange=render
el('scene').onchange=playScene
versions()
</script>
</html>
"""
(out / "index.html").write_text(template.replace("__ROWS__", json.dumps(rows, ensure_ascii=False)), encoding="utf-8")
