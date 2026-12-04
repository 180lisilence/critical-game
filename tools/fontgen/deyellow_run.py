from PIL import Image
import os
ROOT=r"E:\new-address\17重生之满级暴击"
PNG=os.path.join(ROOT,"assets","ui","font","deskhan.png")
im=Image.open(PNG).convert("RGBA"); w,h=im.size; px=im.load()
CLEAR=KEEP=0
for y in range(h):
    for x in range(w):
        r,g,b,a=px[x,y]
        if a==0: continue
        white=b/255.0
        if white<0.35:
            px[x,y]=(0,0,0,0); CLEAR+=1
        else:
            na=max(0,min(255,round(a*white)))
            px[x,y]=(255,255,255,na); KEEP+=1
im.save(PNG)
im2=Image.open(PNG).convert("RGBA"); p2=im2.load(); a0=an=yl=0
for y in range(0,h,2):
    for x in range(0,w,2):
        r,g,b,a=p2[x,y]
        if a==0: a0+=1
        else:
            an+=1
            if b<90: yl+=1
print("SIZE",w,h,"CLEAR",CLEAR,"KEEP",KEEP,"VERIFY alpha0",a0,"kept",an,"resYellow",yl)
