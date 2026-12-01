# -*- coding: utf-8 -*-
import json, os, sys, io, urllib.request, urllib.error, urllib.parse, hashlib
sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding='utf-8')

OWNER="180lisilence"; REPO="critical-game"
ROOT=os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
DEBUG_APK=os.path.join(ROOT, r"android\build\outputs\apk\debug\android-debug.apk")
RELEASE_APK=os.path.join(ROOT, r"android\build\outputs\apk\release\android-release.apk")
ENV_FILE=r"E:\workaddress\github-token.env"

TOKEN=""
for line in open(ENV_FILE, encoding="utf-8"):
    if line.startswith("GITHUB_TOKEN="):
        TOKEN=line.strip().split("=",1)[1].strip()
if not TOKEN:
    raise SystemExit("token missing")

def req(method, url, body=None, raw=None, ctype="application/json"):
    headers={
        "Authorization": f"token {TOKEN}",
        "Accept": "application/vnd.github+json",
        "User-Agent": "maxcrit-release",
    }
    data=None
    if raw is not None:
        data=raw
        headers["Content-Type"]="application/vnd.android.package-archive"
    elif body is not None:
        data=json.dumps(body).encode("utf-8")
        headers["Content-Type"]=ctype
    r=urllib.request.Request(url, data=data, headers=headers, method=method)
    try:
        with urllib.request.urlopen(r, timeout=120) as resp:
            txt=resp.read()
            return resp.status, (json.loads(txt) if txt else {})
    except urllib.error.HTTPError as e:
        msg=e.read().decode("utf-8","replace")
        raise SystemExit(f"{method} {url} -> HTTP {e.code}: {msg}")

def sha(p):
    h=hashlib.sha256()
    with open(p,"rb") as f:
        for c in iter(lambda:f.read(1<<20), b""): h.update(c)
    return h.hexdigest()

# 1) 列出 releases，转正 v0.1.0 / v0.1.1
_, rels = req("GET", f"https://api.github.com/repos/{OWNER}/{REPO}/releases")
for r in rels:
    if r["tag_name"] in ("v0.1.0", "v0.1.1") and r["prerelease"]:
        req("PATCH", f"https://api.github.com/repos/{OWNER}/{REPO}/releases/{r['id']}",
            body={"prerelease": False})
        print(f"promoted {r['tag_name']} -> stable")

# 2) 创建 v0.1.2 正式 Release
body={
    "tag_name": "v0.1.2",
    "name": "v0.1.2",
    "prerelease": False,
    "draft": False,
    "body": "## v0.1.2\n- 兼容旧存档 CRC 校验，避免升级误判篡改丢档\n- 菜单回流补发成就/装备解锁后落盘\n- 含 8 条成就、7 条装备解锁规则与首局新手引导",
}
status, rel = req("POST", f"https://api.github.com/repos/{OWNER}/{REPO}/releases", body=body)
rid=rel["id"]
print(f"created release {rel['tag_name']} id={rid} url={rel['html_url']}")

# 3) 上传附件
assets=[
    ("maxcrit-0.1.2-release.apk", RELEASE_APK),
    ("maxcrit-0.1.2-debug.apk", DEBUG_APK),
]
for fname, path in assets:
    raw=open(path,"rb").read()
    q=urllib.parse.urlencode({"name": fname, "label": fname})
    up=f"https://uploads.github.com/repos/{OWNER}/{REPO}/releases/{rid}/assets?{q}"
    _, a = req("POST", up, raw=raw)
    print(f"asset {fname} size={a['size']} sha={sha(path)[:16]}... state={a['state']}")

# 4) 回读核验
_, rels = req("GET", f"https://api.github.com/repos/{OWNER}/{REPO}/releases")
for r in rels:
    print(f"{r['tag_name']} prerelease={r['prerelease']} assets={[x['name'] for x in r['assets']]}")
print("DONE")
