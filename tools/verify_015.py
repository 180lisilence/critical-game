# -*- coding: utf-8 -*-
"""只读核验 59 主源：清单条目 / 签名 / 包哈希 / inbox 现存包。不扫包、不重签、不改动远端。"""
import paramiko, sys, io, os, json, hashlib
sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding='utf-8')
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from deploy_config import connect

BASE = "/www/wwwroot/updater"
PKG = "com.yunluhezi.maxcrit"
LOCAL_APK = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))),
                        r"android\build\outputs\apk\release\android-release.apk")

c, _ = connect()

def run(cmd):
    i, o, e = c.exec_command(cmd, timeout=120)
    return o.read().decode("utf-8", "replace"), e.read().decode("utf-8", "replace")

# 1) manifest 条目
out, _ = run(f"python3 -c \"import json;m=json.load(open('{BASE}/manifest.json'));a=[x for x in m['apps'] if x['packageName']=='{PKG}'];print(json.dumps(a[0] if a else None,ensure_ascii=False,indent=2))\"")
print("=== manifest entry ===")
print(out)
entry = json.loads(out)

# 2) 验签
o, e = run(f"openssl dgst -sha256 -verify {BASE}/keys/manifest.pub -signature {BASE}/manifest.json.sig {BASE}/manifest.json")
print("=== verify signature ===")
print(o.strip(), e.strip())

# 3) inbox 现存 maxcrit 包
o, _ = run(f"ls -1 {BASE}/inbox/ | grep '{PKG}' || true")
print("=== inbox maxcrit packages ===")
print(o.strip())

# 4) 远端包 sha 与本地比对
if entry:
    remote_name = os.path.basename(entry["url"])
    o, _ = run(f"sha256sum {BASE}/inbox/{remote_name}")
    remote_sha = o.strip().split()[0] if o.strip() else ""
    local_sha = hashlib.sha256(open(LOCAL_APK, "rb").read()).hexdigest()
    print(f"remote sha256={remote_sha}")
    print(f"local  sha256={local_sha}")
    print("sha match:", remote_sha == local_sha == entry["sha256"])
    print("size match:", entry["size"] == os.path.getsize(LOCAL_APK))

c.close()
