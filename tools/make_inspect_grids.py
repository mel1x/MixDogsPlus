"""Generate temporary labeled inspection contact sheets inside build/verify/inspect/ for all 56 rows."""
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont

from matrix_def import all_rows

REPO = Path(__file__).resolve().parent.parent
REVIEW_PORTS = REPO / "review/ports"
OUT_DIR = REPO / "build/verify/inspect"


def load_font(size: int) -> ImageFont.ImageFont:
    for candidate in (
        r"C:\Windows\Fonts\consola.ttf",
        r"C:\Windows\Fonts\arial.ttf",
    ):
        if Path(candidate).exists():
            try:
                return ImageFont.truetype(candidate, size)
            except OSError:
                pass
    return ImageFont.load_default()


def build_loader_grid(loader: str, rows: list[dict]):
    cols = ("field.png", "gear.png", "nap.png", "wake.png")
    cw, ch, pad, hdr, lw = 320, 180, 4, 24, 130
    fnt = load_font(15)
    # Chunk into pages of 10 rows so images remain sharp and easy to inspect
    page_size = 10
    for p_idx in range(0, len(rows), page_size):
        chunk = rows[p_idx:p_idx + page_size]
        width = lw + len(cols) * (cw + pad) + pad
        height = hdr + len(chunk) * (ch + pad) + pad
        canvas = Image.new("RGB", (width, height), (20, 22, 26))
        draw = ImageDraw.Draw(canvas)
        for ci, cn in enumerate(cols):
            draw.text((lw + ci * (cw + pad) + 8, 4), cn, fill=(210, 230, 255), font=fnt)
        for ri, row in enumerate(chunk):
            mc = row["minecraft"]
            y = hdr + ri * (ch + pad)
            draw.text((6, y + ch // 2 - 10), f"{loader}\n{mc}", fill=(255, 255, 255), font=fnt)
            for ci, cn in enumerate(cols):
                x = lw + ci * (cw + pad)
                img_path = REVIEW_PORTS / loader / mc / cn
                if img_path.exists():
                    im = Image.open(img_path).convert("RGB").resize((cw, ch), Image.Resampling.LANCZOS)
                    canvas.paste(im, (x, y))
                else:
                    draw.rectangle((x, y, x + cw, y + ch), fill=(40, 40, 48))
                    note = "N/A (no armor)" if (mc == "1.20.1" and cn == "gear.png") else "MISSING"
                    col = (160, 160, 175) if note.startswith("N/A") else (255, 90, 90)
                    draw.text((x + 16, y + ch // 2 - 8), note, fill=col, font=fnt)
        out = OUT_DIR / f"{loader}_p{p_idx // page_size + 1}.png"
        canvas.save(out)
        print(f"Wrote {out.relative_to(REPO)} ({len(chunk)} rows)")


def main():
    OUT_DIR.mkdir(parents=True, exist_ok=True)
    rows = all_rows()
    for loader in ("fabric", "forge", "neoforge"):
        build_loader_grid(loader, [r for r in rows if r["loader"] == loader])


if __name__ == "__main__":
    main()
