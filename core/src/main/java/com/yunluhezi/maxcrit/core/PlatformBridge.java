package com.yunluhezi.maxcrit.core;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.Json;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.math.MathUtils;
import com.yunluhezi.maxcrit.update.UpdateBridge;

/**
 * 平台桥接：把「读档路径 / 震动 / 版本号 / 安装」等平台差异隔离出去，core 内部不直接碰 Android API。
 */
public class PlatformBridge {

    private final MaxCritGame game;
    private final Json json = new Json();
    private final JsonReader reader = new JsonReader();
    private String savePath = "maxcrit_save.json";

    /** 更新桥接实现；默认空实现，Android 端由启动器覆盖注入。 */
    private UpdateBridge updateBridge = new UpdateBridge() {
        @Override public int getInstalledVersionCode() { return 0; }
        @Override public String getInstalledVersionName() { return ""; }
        @Override public boolean installApk(String absoluteApkPath) { return false; }
        @Override public String installError() { return "当前平台无应用内安装能力（非 Android 环境）"; }
        @Override public String downloadDir() { return null; }
    };

    public PlatformBridge(MaxCritGame game) {
        this.game = game;
    }

    public void setUpdateBridge(UpdateBridge bridge) {
        if (bridge != null) this.updateBridge = bridge;
    }

    public UpdateBridge getUpdateBridge() {
        return updateBridge;
    }

    public void setSavePath(String p) {
        this.savePath = p;
    }

    public String getSavePath() {
        return savePath;
    }

    public boolean fileExists() {
        if (Gdx.files == null) return new java.io.File(savePath).exists();
        return Gdx.files.local(savePath).exists();
    }

    public String readRaw() {
        if (Gdx.files == null) {
            java.io.File f = new java.io.File(savePath);
            if (!f.exists()) return null;
            try {
                return new String(java.nio.file.Files.readAllBytes(f.toPath()),
                        java.nio.charset.StandardCharsets.UTF_8);
            } catch (Exception e) {
                return null;
            }
        }
        FileHandle f = Gdx.files.local(savePath);
        if (!f.exists()) return null;
        return f.readString("UTF-8");
    }

    public void writeRaw(String content) {
        if (Gdx.files == null) {
            try {
                java.nio.file.Files.write(new java.io.File(savePath).toPath(),
                        content.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            } catch (Exception ignored) {
            }
            return;
        }
        Gdx.files.local(savePath).writeString(content, false, "UTF-8");
    }

    public Json getJson() {
        return json;
    }

    public JsonReader getReader() {
        return reader;
    }

    /** 轻震动反馈；无对应能力时静默忽略。 */
    public void vibrate(long millis) {
        // Android 端由 AndroidLauncher 注入实现，core 默认空实现
    }

    public void log(String msg) {
        if (Gdx.app == null) {
            System.err.println("[MaxCrit] " + msg);
            return;
        }
        Gdx.app.log("MaxCrit", msg);
    }
}
