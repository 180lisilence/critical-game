# -*- coding: utf-8 -*-
import paramiko, sys, io, os, json, hashlib
sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding='utf-8')

HOST="206.187.214.190"; USER="root"; PWD="LIli186137lc"
BASE="/www/wwwroot/updater"
INBOX=BASE+"/inbox"
LOCAL_APK=r"E:\new-address\重生之满级暴击3\android\build\outputs\apk\debug\android-debug.apk"

NO="3"; PKG="com.yunluhezi.maxcrit"; CODE=1; VER="0.1.0"; NAME="重生之满级暴击"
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
    "notes": "0.1.0 首版接入统一更新器：主菜单后台检查更新，支持下载校验与拉起系统安装器。",
    "force": False,
    "versionCode": CODE,
    "versionName": VER,
    "sha256": sha,
}

c=paramiko.SSHClient(); c.set_missing_host_key_policy(paramiko.AutoAddPolicy())
c.connect(HOST,port=22,username=USER,password=PWD,timeout=10)

def run(cmd):
    i,o,e=c.exec_command(cmd,timeout=30)
    out=o.read().decode("utf-8","replace"); err=e.read().decode("utf-8","replace")
    return out,err

# 0. 备份现有 apps.json / manifest
run(f"cp {BASE}/apps.json {BASE}/apps.json.bak 2>/dev/null; cp {BASE}/manifest.json {BASE}/manifest.json.bak 2>/dev/null; echo ok")

# 1. 读 apps.json，登记 3 号
apps_raw,_=run(f"cat {BASE}/apps.json")
apps=json.loads(apps_raw) if apps_raw.strip() else {}
apps[PKG]={"no": int(NO), "name": NAME}
# 写回（保持缩进 2）
apps_new=json.dumps(apps,ensure_ascii=False,indent=2)
sftp=c.open_sftp()
with sftp.open(f"{BASE}/apps.json","w") as f:
    f.write(apps_new)
print("apps.json updated:", apps[PKG])

# 2. 上传 APK（先传 .part 再改名，避免扫描到半成品）
part=REMOTE_APK+".part"
print("uploading apk ...")
sftp.put(LOCAL_APK, part)
# 校验远端大小
out,_=run(f"stat -c %s {part}")
print("remote part size=", out.strip())
run(f"mv {part} {REMOTE_APK}")

# 3. 写 sidecar json
with sftp.open(REMOTE_JSON,"w") as f:
    f.write(json.dumps(side,ensure_ascii=False,indent=2))
sftp.close()

# 4. 列 inbox 确认
out,_=run(f"ls -la {INBOX}/{NO}_*")
print("=== inbox 3 号 ===")
print(out)

c.close()
print("DONE stage1")
