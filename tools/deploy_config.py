# -*- coding: utf-8 -*-
"""共享部署配置读取：环境变量优先，其次本地私有 deploy.local.properties（gitignore）。

本模块不含任何口令；凭证只来自环境变量或本机被忽略的配置文件，不入库、不回显。
"""
import os
import paramiko

_PROPS_NAME = "deploy.local.properties"


def _read_props(path):
    props = {}
    if os.path.exists(path):
        with open(path, "r", encoding="utf-8") as f:
            for line in f:
                line = line.strip()
                if not line or line.startswith("#") or "=" not in line:
                    continue
                k, v = line.split("=", 1)
                props[k.strip()] = v.strip()
    return props


def load():
    base = os.path.dirname(os.path.abspath(__file__))
    props = _read_props(os.path.join(base, _PROPS_NAME))

    def get(key, default=""):
        return os.environ.get(key, props.get(key, default))

    return {
        "host": get("UPDATER_HOST"),
        "port": int(get("UPDATER_PORT", "22")),
        "user": get("UPDATER_USER"),
        "pwd": get("UPDATER_PWD"),
        "base": get("UPDATER_BASE", "/www/wwwroot/updater"),
    }


def connect():
    cfg = load()
    if not cfg["host"] or not cfg["user"]:
        raise RuntimeError("缺少更新器主机/账号配置（环境变量或 deploy.local.properties）")
    client = paramiko.SSHClient()
    client.set_missing_host_key_policy(paramiko.AutoAddPolicy())
    client.connect(cfg["host"], port=cfg["port"], username=cfg["user"],
                   password=cfg["pwd"], timeout=10)
    return client, cfg
