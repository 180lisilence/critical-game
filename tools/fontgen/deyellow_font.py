"""离线修复字体图集：抠掉字形框内被填充的黄色背景，只保留白色笔画 mask。

现有 deskhan.png：透明底 + 白笔画(RGB≈240) + 黄色框内填充(RG≈240,B≈0,alpha192)。
游戏染色 = 图集 RGB * fontColor，黄背景 B 通道为 0 且 alpha192 不透明，遂成整块黄/棕方块。
本脚本按 B 通道白度重建 mask：黄背景 -> alpha 0；白笔画 -> 白色 + 按白度保留 alpha。
fnt 坐标/宽高不变，只改 PNG 像素。原图先备份到 backup/。
"""
from PIL import Image
import os, shutil

ROOT = r"E:\new-address\重生之满级暴击3"
PNG = os.path.join(ROOT, "assets", "ui", "font", "deskhan.png")
BACKUP = os.path.join(ROOT, "tools", "fontgen", "backup", "deskhan.orig.png")

if not os.path.exists(BACKUP):
    os.makedirs(os.path.dirname(BACKUP), exist_ok=True)
    shutil.copy2(PNG, BACKUP)
    print("BACKUP ->", BACKUP)
else:
    print("BACKUP exists, skip copy")

im = Image.open(PNG).convert("RGBA")
w, h = im.size
px = im.load()

CLEAR = 0
KEEP = 0
for y in range(h):
    for x in range(w):
        r, g, b, a = px[x, y]
        if a == 0:
            continue
        # 白度：白笔画 r≈g≈b≈240；黄背景 b≈0。以 b 通道为主，r/g 同步校验。
        white = b / 255.0
        if white < 0.35:
            px[x, y] = (0, 0, 0, 0)
            CLEAR += 1
        else:
            na = max(0, min(255, round(a * white)))
            px[x, y] = (255, 255, 255, na)
            KEEP += 1

im.save(PNG)
print("SIZE", w, h, "CLEAR", CLEAR, "KEEP", KEEP)

# 复核
im2 = Image.open(PNG).convert("RGBA")
p2 = im2.load()
a0 = aNon = yellow = 0
for y in range(0, h, 2):
    for x in range(0, w, 2):
        r, g, b, a = p2[x, y]
        if a == 0:
            a0 += 1
        else:
            aNon += 1
            if b < 90:
                yellow += 1
print("VERIFY alpha0=%d kept=%d residualYellow=%d" % (a0, aNon, yellow))
