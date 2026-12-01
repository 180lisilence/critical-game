# -*- coding: utf-8 -*-
import paramiko, sys, io
sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding='utf-8')
HOST="206.187.214.190"; USER="root"; PWD="LIli186137lc"
c=paramiko.SSHClient(); c.set_missing_host_key_policy(paramiko.AutoAddPolicy())
c.connect(HOST,port=22,username=USER,password=PWD,timeout=10)
i,o,e=c.exec_command("cd /www/wwwroot/updater && python3 scan.py 2>&1",timeout=120)
print(o.read().decode("utf-8","replace"))
print("[err]", e.read().decode("utf-8","replace")[:500])
i,o,e=c.exec_command("python3 -c \"import json;d=json.load(open('/www/wwwroot/updater/manifest.json'));[print(a['no'],a['packageName'],a['versionCode'],a['versionName'],a['size'],a['url']) for a in d['apps'] if a['no']==3]\"",timeout=30)
print("=== manifest 3 号条目 ===")
print(o.read().decode("utf-8","replace"))
c.close()
