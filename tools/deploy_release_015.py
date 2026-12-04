# -*- coding: utf-8 -*-
"""59 主源投递：APK + sidecar 入 inbox，重扫清单并分离签名。

凭证只来自 deploy.local.properties / 环境变量（deploy_config），不入库、不回显。
只新增不删旧包；同名正式包已存在则中止。
"""
import paramiko, sys, io, os, json, hashlib
sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding='utf-8')
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from deploy_config import connect

BASE = "/www/wwwroot/updater"
INBOX = BASE + "/inbox"
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
LOCAL_APK = os.path.join(ROOT, r"android\build\outputs\apk\release\android-release.apk")

NO = "3"; PKG = "com.yunluhezi.maxcrit"; CODE = 15; VER = "1.2.6"; NAME = "重生之满级暴击"
SIGNER = "9c1cb7b337e9a9f07f5a8ceed6005f2de01e2125e34aa3adcab794db9206a460"
FNAME = f"{NO}_{PKG}_{CODE}_{VER}.apk"
REMOTE_APK = f"{INBOX}/{FNAME}"
REMOTE_JSON = f"{INBOX}/{FNAME[:-4]}.json"


def sha256_file(p):
    h = hashlib.sha256()
    with open(p, "rb") as f:
        for chunk in iter(lambda: f.read(1 << 20), b""):
            h.update(chunk)
    return h.hexdigest()


size = os.path.getsize(LOCAL_APK)
sha = sha256_file(LOCAL_APK)
print(f"local size={size} sha256={sha}")

side = {
    "notes": "1.2.6 真机 UI 修复：补全中文字体字符集并去黄底；校正警告/菜单/角色/图鉴/商店/背包/天赋/成就/设置/暂停/技能三选一/结算各屏行距、字号与分区；结算弹窗加高重排，修复图标压标题、末行压按钮；精简天赋与技能超长文案，消除折行叠字。",
    "force": False,
    "platform": "android",
    "name": NAME,
    "summary": "横屏肉鸽割草：符文镶嵌/天赋锻造/套装词缀/每日任务与本地战绩榜",
    "category": "游戏",
    "developer": "Yunluhezi",
    "age": "12岁+",
    "tags": ["肉鸽", "割草", "RPG"],
    "appId": NO,
    "packageName": PKG,
    "versionCode": CODE,
    "versionName": VER,
    "size": size,
    "sha256": sha,
    "signer": SIGNER,
}

c, _cfg = connect()


def run(cmd):
    i, o, e = c.exec_command(cmd, timeout=120)
    return o.read().decode("utf-8", "replace"), e.read().decode("utf-8", "replace")


out, _ = run(f"test -f {REMOTE_APK} && echo EXISTS || echo MISSING")
if "EXISTS" in out:
    print("ABORT: remote apk already exists, keep old:", REMOTE_APK)
    c.close(); sys.exit(2)

sftp = c.open_sftp()
part = REMOTE_APK + ".part"
print("uploading apk ...")
sftp.put(LOCAL_APK, part)
out, _ = run(f"stat -c %s {part}")
print("remote part size=", out.strip())
run(f"mv {part} {REMOTE_APK}")

with sftp.open(REMOTE_JSON, "w") as f:
    f.write(json.dumps(side, ensure_ascii=False, indent=1))
sftp.close()
print("sidecar written:", FNAME[:-4] + ".json")

out, _ = run(f"sha256sum {REMOTE_APK}")
print("remote sha:", out.strip())
if sha not in out:
    print("ABORT: sha mismatch"); c.close(); sys.exit(3)

print("=== scan.py ===")
o, e = run("python3 /www/wwwroot/updater/scan.py")
print(o)
if e.strip(): print("STDERR:", e)

print("=== sign.py ===")
o, e = run("python3 /www/wwwroot/updater/sign.py")
print(o)
if e.strip(): print("STDERR:", e)

print("=== verify signature ===")
o, e = run(f"openssl dgst -sha256 -verify {BASE}/keys/manifest.pub -signature {BASE}/manifest.json.sig {BASE}/manifest.json")
print(o, e)

o, _ = run(f"python3 -c \"import json;m=json.load(open('{BASE}/manifest.json'));a=[x for x in m['apps'] if x['packageName']=='{PKG}'][0];print(json.dumps(a,ensure_ascii=False,indent=2))\"")
print("=== manifest entry ===")
print(o)

c.close()
print("DONE")
