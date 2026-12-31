# Походки десяти пород

На шаге после задней лапы на землю встает передняя с той же стороны, затем пара с другой стороны. На рыси опора идет по диагонали. Ступня держится горизонтально при опоре и сгибается при переносе. При смене темпа цикл продолжается без сброса. Ориентир для доли опоры в цикле (67% на шаге и 43% на рыси в игре) взят из [исследования движений немецких овчарок](https://www.frontiersin.org/journals/veterinary-science/articles/10.3389/fvets.2021.709966/full).

Для общих названий выбраны близкие по внешности породы. Ссылки ведут на стандарты Royal Kennel Club. Углы, амплитуды и частота реакций подобраны для пропорций моделей. На большой скорости частота шагов ограничена, поэтому у щенков и коротконогих собак возможно проскальзывание. Обнюхивание визуальное и не меняет маршрут волка.

| Ориентир | Что видно в игре |
| --- | --- |
| [Хаски](https://www.royalkennelclub.com/breed-standards/working/siberian-husky/) | При интересе хвост серпом. На рыси голова тянется вперед, лапы ставятся ближе к средней линии. |
| [Корги пемброк](https://www.royalkennelclub.com/breed-standards/pastoral/welsh-corgi-pembroke/) | Частые шаги с небольшим подъемом лап. |
| [Бигль](https://www.royalkennelclub.com/breed-standards/hound/beagle/) | Водит носом из стороны в сторону, держит хвост высоко. |
| [Немецкая овчарка](https://www.royalkennelclub.com/breed-standards/pastoral/german-shepherd-dog/) | Длинная диагональная рысь, вытянутая шея и низкий хвост. |
| [Далматин](https://www.royalkennelclub.com/breed-standards/utility/dalmatian/) | Длинный упругий шаг, легкое движение ушей. |
| [Сиба-ину](https://www.royalkennelclub.com/breed-standards/utility/japanese-shiba-inu/) | Быстрый перенос лап, голова поднята, хвост кольцом. |
| [Золотистый ретривер](https://www.royalkennelclub.com/breed-standards/gundog/retriever-golden/) | Широкий шаг, хвост почти в линию со спиной, заметный взмах при интересе. |
| [Бордер-колли](https://www.royalkennelclub.com/breed-standards/pastoral/border-collie/) | Лапы идут низко, корпус наклонен вперед, хвост опущен. |
| [Гладкошерстная такса](https://www.royalkennelclub.com/breed-standards/hound/dachshund-smooth-haired/) | Короткий шаг, минимум вертикальной качки, нос близко к земле при обнюхивании. |
| [Самоед](https://www.royalkennelclub.com/breed-standards/pastoral/samoyed/) | В покое может опустить хвост, в движении закидывает его на спину чуть вбок. |

Для записи нужны JDK 25, Python, Pillow и FFmpeg.

~~~powershell
.\gradlew.bat :26.4:runClient -Pdemo=1800 -Pgaits
py tools/gaits.py
~~~
