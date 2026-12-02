# -*- coding: utf-8 -*-
import json, os, sys, io, urllib.request, urllib.error, urllib.parse, hashlib
sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding='utf-8')

OWNER="180lisilence"; REPO="critical-game"
ROOT=os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RELEASE_APK=os.path.join(ROOT, r"android\build\outputs\apk\release\maxcrit-1.1-release.apk")
ENV_FILE=r"E:\workaddress\github-token.env"
TAG="v1.1"; ASSET="maxcrit-1.1-release.apk"

TOKEN=""
for line in open(ENV_FILE, encoding="utf-8"):
    if line.startswith("GITHUB_TOKEN="):
        TOKEN=line.strip().split("=",1)[1].strip()
if not TOKEN:
    raise SystemExit("token missing")

def req(method, url, body=None, raw=None, ctype="application/json"):
    headers={"Authorization":f"token {TOKEN}","Accept":"application/vnd.github+json","User-Agent":"maxcrit-release"}
    data=None
    if raw is not None:
        data=raw; headers["Content-Type"]="application/vnd.android.package-archive"
    elif body is not None:
        data=json.dumps(body).encode("utf-8"); headers["Content-Type"]=ctype
    r=urllib.request.Request(url, data=data, headers=headers, method=method)
    try:
        with urllib.request.urlopen(r, timeout=180) as resp:
            txt=resp.read(); return resp.status, (json.loads(txt) if txt else {})
    except urllib.error.HTTPError as e:
        msg=e.read().decode("utf-8","replace"); raise SystemExit(f"{method} {url} -> HTTP {e.code}: {msg}")

def sha(p):
    h=hashlib.sha256()
    with open(p,"rb") as f:
        for c in iter(lambda:f.read(1<<20), b""): h.update(c)
    return h.hexdigest()

_, rels = req("GET", f"https://api.github.com/repos/{OWNER}/{REPO}/releases")
rel = next((r for r in rels if r["tag_name"]==TAG), None)
if rel is None:
    body={
        "tag_name":TAG, "name":TAG, "prerelease":False, "draft":False,
        "body":("## v1.1 收官版本\n"
                "- 对局结束结算改为正式弹窗：汇总存活时间/等级/累计伤害/暴击次数/满级暴击/回溯印记等本局数据\n"
                "- 结算弹窗支持「再来一局」直接重开同模式，或「返回主菜单」\n"
                "- 进入应用展示项目收尾公告弹窗\n"
                "- versionCode 7 / versionName 1.1，沿用 release 证书签名"),
    }
    status, rel = req("POST", f"https://api.github.com/repos/{OWNER}/{REPO}/releases", body=body)
    print(f"created release {rel['tag_name']} id={rel['id']} url={rel['html_url']}")
else:
    print(f"reuse existing {rel['tag_name']} id={rel['id']}")

rid=rel["id"]
for a in rel["assets"]:
    if a["name"]==ASSET:
        req("DELETE", a["url"]); print("deleted old asset", ASSET)

raw=open(RELEASE_APK,"rb").read()
q=urllib.parse.urlencode({"name":ASSET,"label":ASSET})
up=f"https://uploads.github.com/repos/{OWNER}/{REPO}/releases/{rid}/assets?{q}"
_, a = req("POST", up, raw=raw)
print(f"asset {ASSET} size={a['size']} sha={sha(RELEASE_APK)[:16]}... state={a['state']}")

_, rels = req("GET", f"https://api.github.com/repos/{OWNER}/{REPO}/releases")
for r in rels:
    print(r["tag_name"], "prerelease=",r["prerelease"], "assets=",[x["name"] for x in r["assets"]])
print("DONE")
