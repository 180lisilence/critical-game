# -*- coding: utf-8 -*-
import paramiko, sys, io, os, json, hashlib
sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding='utf-8')

HOST="206.187.214.190"; USER="root"; PWD="LIli186137lc"
BASE="/www/wwwroot/updater"
INBOX=BASE+"/inbox"
LOCAL_APK=r"E:\new-address\重生之满级暴击3\android\build\outputs\apk\release\maxcrit-1.0.1-release.apk"

NO="3"; PKG="com.yunluhezi.maxcrit"; CODE=6; VER="1.0.1"; NAME="重生之满级暴击"
FNAME=f"{NO}_{PKG}_{CODE}_{VER}.apk"
REMOTE_APK=f"{INBOX}/{FNAME}"
REMOTE_JSON=f"{INBOX}/{FNAME[:-4]}.json"

def sha256_file(p):
    h=hashlib.sha256()
    with open(p,"rb") as f:
        for chunk in iter(lambda:f.read(1<<20), b""): h.update(chunk)
    return h.hexdigest()

size=os.path.getsize(LOCAL_APK)
sha=sha256_file(LOCAL_APK)
print(f"local size={size} sha256={sha}")

side={
    "notes": "1.0.1 视觉与布局修复：适配横屏显示；拉开菜单/背包/对局与爬塔结算/天赋详情/三选一卡片/HUD 多行行距；调整背包套装框与符文按钮间距；天赋屏背景解耦消除路线图叠字；字体图集去除方块底纹，染色显示更干净。",
    "force": False,
    "versionCode": CODE,
    "versionName": VER,
    "sha256": sha,
}

c=paramiko.SSHClient(); c.set_missing_host_key_policy(paramiko.AutoAddPolicy())
c.connect(HOST,port=22,username=USER,password=PWD,timeout=10)

def run(cmd):
    i,o,e=c.exec_command(cmd,timeout=60)
    return o.read().decode("utf-8","replace"), e.read().decode("utf-8","replace")

run(f"cp {BASE}/apps.json {BASE}/apps.json.bak 2>/dev/null; cp {BASE}/manifest.json {BASE}/manifest.json.bak 2>/dev/null; echo ok")

apps_raw,_=run(f"cat {BASE}/apps.json")
apps=json.loads(apps_raw) if apps_raw.strip() else {}
apps[PKG]={"no": int(NO), "name": NAME}
apps_new=json.dumps(apps,ensure_ascii=False,indent=2)
sftp=c.open_sftp()
with sftp.open(f"{BASE}/apps.json","w") as f:
    f.write(apps_new)
print("apps.json updated:", apps[PKG])

part=REMOTE_APK+".part"
print("uploading apk ...")
sftp.put(LOCAL_APK, part)
out,_=run(f"stat -c %s {part}")
print("remote part size=", out.strip())
run(f"mv {part} {REMOTE_APK}")

with sftp.open(REMOTE_JSON,"w") as f:
    f.write(json.dumps(side,ensure_ascii=False,indent=2))
sftp.close()

print("=== run scan ===")
o,e=run("python3 /www/wwwroot/updater/scan.py")
print(o)
if e.strip(): print("STDERR:", e)

o,_=run(f"cat {INBOX}/{FNAME[:-4]}.json")
print("=== sidecar ===")
print(o)

o,_=run(f"ls -la {INBOX}/{NO}_*maxcrit*")
print("=== inbox 3 号 ===")
print(o)

o,_=run(f"python3 -c \"import json;m=json.load(open('{BASE}/manifest.json'));a=[x for x in m['apps'] if x['packageName']=='{PKG}'][0];print(json.dumps(a,ensure_ascii=False,indent=2))\"")
print("=== manifest entry ===")
print(o)

c.close()
print("DONE")
