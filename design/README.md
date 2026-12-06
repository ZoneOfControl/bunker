# Фірмовий стиль «Укриття №17»

Скрипти, якими згенеровано логотип, іконки й сорочку карток.

- `stencil.py` — трафаретний напис (Oswald Bold, розширений, з розрізами в К, Р, Т, Я).
- `brand.py` — логотип `logo.png` і іконки (веб, Mac) з ефектом фарби з балончика.
- `cardback.py` — сорочка карток `card_back.png`.
- `androidicon.py` — адаптивна іконка Android (`ic_fg.xml`, `ic_bg.xml`).

Потрібно: `pip install fonttools skia-pathops cairosvg`, `rsvg-convert`, і `Oswald-700.ttf`
(статичний екземпляр із Google Fonts: `fonttools varLib.instancer "Oswald[wght].ttf" wght=700`).

Шрифти в застосунку (Oswald, Rubik, Rubik Glitch) — під ліцензією SIL Open Font License 1.1,
урізані до латиниці й кирилиці. Іконки категорій — Material Icons (Apache 2.0).
