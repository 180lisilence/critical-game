# -*- coding: utf-8 -*-
"""GitHub 归档：OTA 仓按版本 tag 传 yunshen-<ver>-vc<code>.apk；apks 仓并入当日存档 release。"""
import json, os, sys, io, urllib.request, urllib.error, urllib.parse, hashlib
sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding='utf-8')

OWNER = "180lisilence"
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RELEASE_APK = os.path.join(ROOT, r"android\build\outputs\apk\release\android-release.apk")
ENV_FILE = r"E:\workaddress\github-token.env"

VER = "1.2.7"; CODE = 16
OTA_TAG = f"v{VER}"
OTA_ASSET = f"yunshen-{VER}-vc{CODE}.apk"
ARCH_REL = "apk-archive-2026-12-05"
ARCH_ASSET = f"3_com.yunluhezi.maxcrit_{CODE}_{VER}.apk"

TOKEN = ""
for line in open(ENV_FILE, encoding="utf-8"):
    if line.startswith("GITHUB_TOKEN="):
        TOKEN = line.strip().split("=", 1)[1].strip()
if not TOKEN:
    raise SystemExit("token missing")


def req(method, url, body=None, raw=None, ctype="application/json"):
    headers = {"Authorization": f"token {TOKEN}", "Accept": "application/vnd.github+json", "User-Agent": "maxcrit-archive"}
    data = None
    if raw is not None:
        data = raw; headers["Content-Type"] = "application/vnd.android.package-archive"
    elif body is not None:
        data = json.dumps(body).encode("utf-8"); headers["Content-Type"] = ctype
    r = urllib.request.Request(url, data=data, headers=headers, method=method)
    try:
        with urllib.request.urlopen(r, timeout=300) as resp:
            txt = resp.read(); return resp.status, (json.loads(txt) if txt else {})
    except urllib.error.HTTPError as e:
        msg = e.read().decode("utf-8", "replace"); raise SystemExit(f"{method} {url} -> HTTP {e.code}: {msg}")


def sha(p):
    h = hashlib.sha256()
    with open(p, "rb") as f:
        for c in iter(lambda: f.read(1 << 20), b""): h.update(c)
    return h.hexdigest()


def get_or_create(repo, tag, body):
    _, rels = req("GET", f"https://api.github.com/repos/{OWNER}/{repo}/releases")
    rel = next((r for r in rels if r["tag_name"] == tag), None)
    if rel is None:
        status, rel = req("POST", f"https://api.github.com/repos/{OWNER}/{repo}/releases", body=body)
        print(f"created release {repo} {rel['tag_name']} id={rel['id']}")
    else:
        print(f"reuse {repo} {rel['tag_name']} id={rel['id']}")
    return rel


def upload_asset(repo, rel, asset_name, apk_path):
    rid = rel["id"]
    for a in rel["assets"]:
        if a["name"] == asset_name:
            req("DELETE", a["url"]); print(f"  deleted old asset {asset_name}")
    raw = open(apk_path, "rb").read()
    q = urllib.parse.urlencode({"name": asset_name, "label": asset_name})
    up = f"https://uploads.github.com/repos/{OWNER}/{repo}/releases/{rid}/assets?{q}"
    _, a = req("POST", up, raw=raw)
    print(f"  asset {asset_name} size={a['size']} state={a['state']} url={a['browser_download_url']}")


if not os.path.exists(RELEASE_APK):
    raise SystemExit(f"release apk missing: {RELEASE_APK}")
print(f"local sha256={sha(RELEASE_APK)}")

ota_body = {
    "tag_name": OTA_TAG, "name": OTA_TAG, "prerelease": False, "draft": False,
    "body": ("## v1.2.7 内容池扩充\n"
             "- 怪物池新增疾翼蝠、蚀影术士、岩甲甲虫、疾风猎手，纳入轮转并同步图鉴\n"
             "- 神装新增游侠兜盔、破晓披风、炎烬战靴，补齐追猎/破晓/炎烬空缺部位\n"
             "- 属性沿用现有区间，不做数值膨胀\n"
             f"- versionCode {CODE} / versionName {VER}，沿用 release 证书签名"),
}
ota = get_or_create("yunshen-ota", OTA_TAG, ota_body)
upload_asset("yunshen-ota", ota, OTA_ASSET, RELEASE_APK)

arch = get_or_create("yunshen-apks", ARCH_REL, {
    "tag_name": ARCH_REL, "name": ARCH_REL, "prerelease": False, "draft": False,
    "body": "当日多应用历史版本归档集合。",
})
upload_asset("yunshen-apks", arch, ARCH_ASSET, RELEASE_APK)

print("DONE")
