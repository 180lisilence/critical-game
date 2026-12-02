from PIL import Image
import os
ROOT = r"E:\new-address\重生之满级暴击3"
src = os.path.join(ROOT, "assets", "ui", "font", "deskhan.png")
out = os.path.join(ROOT, "docs", "font_preview.png")
os.makedirs(os.path.dirname(out), exist_ok=True)
fg = Image.open(src).convert("RGBA")
bg = Image.new("RGBA", fg.size, (20, 10, 34, 255))
bg.alpha_composite(fg)
bg.convert("RGB").save(out)
print("PREVIEW", out, fg.size)
