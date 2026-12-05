# -*- coding: utf-8 -*-
"""59 主源投递 vc22/1.2.13：APK + sidecar 入 inbox，重扫清单并分离签名。

凭证只来自本机私钥 ~/.ssh/yz-ecs.pem，不入库、不回显。只新增不删旧包；同名正式包已存在则中止。
"""
import paramiko, sys, io, os, json, hashlib
sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding='utf-8')

BASE = "/www/wwwroot/updater"
INBOX = BASE + "/inbox"
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
LOCAL_APK = os.path.join(ROOT, r"android\build\outputs\apk\release\android-release.apk")

NO = "3"; PKG = "com.yunluhezi.maxcrit"; CODE = 22; VER = "1.2.13"; NAME = "重生之满级暴击"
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
    "notes": "1.2.13 界面与设置：公告更名「更新公告」；设置新增更新公告、自动更新、跳过开屏提示三个开关；修复角色/天赋/背包多屏标题与卡片、底部按钮叠压，列表与状态列分行避让；启动链按开关直达提示页。",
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

k = os.path.expanduser(r'~/.ssh/yz-ecs.pem')
c = paramiko.SSHClient()
c.set_missing_host_key_policy(paramiko.AutoAddPolicy())
pk = paramiko.RSAKey.from_private_key_file(k)
c.connect('59.110.105.227', port=22, username='root', pkey=pk, timeout=12)


def run(cmd):
    i, o, e = c.exec_command(cmd, timeout=180)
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
