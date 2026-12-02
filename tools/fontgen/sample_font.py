from PIL import Image
from collections import Counter
import sys

p = r"E:\new-address\重生之满级暴击3\assets\ui\font\deskhan.png"
im = Image.open(p).convert("RGBA")
w, h = im.size
print("SIZE", w, h)
px = im.load()

# 四角
for name, (x, y) in {"TL": (2, 2), "TR": (w - 3, 2), "BL": (2, h - 3), "BR": (w - 3, h - 3)}.items():
    print("CORNER", name, px[x, y])

# alpha 分布
a0 = a255 = aother = 0
common = Counter()
for y in range(0, h, 3):
    for x in range(0, w, 3):
        r, g, b, a = px[x, y]
        if a == 0:
            a0 += 1
        elif a == 255:
            a255 += 1
        else:
            aother += 1
        common[(r // 24 * 24, g // 24 * 24, b // 24 * 24, a // 64 * 64)] += 1
print("ALPHA a0=%d a255=%d aother=%d" % (a0, a255, aother))
print("TOP_COLORS")
for c, n in common.most_common(12):
    print("  ", c, n)
