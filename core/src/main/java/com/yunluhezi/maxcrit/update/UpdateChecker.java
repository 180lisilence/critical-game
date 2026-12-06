package com.yunluhezi.maxcrit.update;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;

/**
 * 统一更新器客户端。
 *
 * 工作流程：
 *  1. 后台线程按 {@link #MANIFEST_URLS} 顺序拉取聚合清单，按包名找到本应用条目；
 *  2. 比对 versionCode，高于本机才回调 {@link Callback#onUpdateAvailable(UpdateInfo)}；
 *  3. 用户确认后 {@link #downloadAndInstall(UpdateInfo, Callback)} 后台下载到本地，
 *     校验 sha256（清单给了才校验），通过后交平台桥接拉起系统安装器。
 *
 * 线程约定：网络/下载在后台线程；所有回调通过 Gdx.app.postRunnable 切回 GL 主线程。
 * 清单禁用缓存，避免拿到旧版本。
 */
public class UpdateChecker {

    /**
     * 清单源，按顺序回退：全部走 HTTPS 加密传输，避免明文 HTTP 被中间人篡改清单 / 安装包地址。
     * 主源为 8443 HTTPS 反代，最后回退仓库内静态清单（随版本提交到 main 分支）。
     * 换机 / 换域名只需调整本列表，无需改动其它代码。
     */
    public static final String[] MANIFEST_URLS = {
            "https://lizyi.asia:8443/updater/manifest.json",
            "https://raw.githubusercontent.com/180lisilence/critical-game/main/updater-manifest.json"
    };

    /** 本应用包名，与 applicationId 一致。 */
    public static final String PACKAGE_NAME = "com.yunluhezi.maxcrit";

    private static final int CONNECT_TIMEOUT = 8000;
    private static final int READ_TIMEOUT = 15000;
    private static final String USER_AGENT = "maxcrit-update/1";

    private final UpdateBridge bridge;
    private Thread worker;

    public UpdateChecker(UpdateBridge bridge) {
        this.bridge = bridge;
    }

    /** 回调全部在 GL 主线程触发。 */
    public interface Callback {
        /** 有可更新版本（versionCode 更高）。 */
        void onUpdateAvailable(UpdateInfo info);

        /** 已是最新 / 清单无本应用条目 / 网络失败，不打断游戏。 */
        void onUpToDateOrUnavailable(String reason);

        /** 下载进度 0~1，state 见下载阶段说明。 */
        void onDownloadProgress(float ratio, String state);

        /** 下载并校验完成，已交安装器（或安装拉起失败）。 */
        void onInstallLaunched(boolean ok, String message);
    }

    /** 启动一次后台检查更新。 */
    public void check(final Callback cb) {
        if (worker != null && worker.isAlive()) return;
        worker = new Thread(() -> {
            try {
                UpdateInfo info = fetchManifestEntry();
                int cur = bridge != null ? bridge.getInstalledVersionCode() : 0;
                if (info == null) {
                    post(() -> cb.onUpToDateOrUnavailable("清单无本应用条目"));
                    return;
                }
                if (info.versionCode > cur) {
                    final UpdateInfo f = info;
                    post(() -> cb.onUpdateAvailable(f));
                } else {
                    post(() -> cb.onUpToDateOrUnavailable("已是最新 " + info.versionName));
                }
            } catch (Throwable t) {
                post(() -> cb.onUpToDateOrUnavailable("检查失败: " + t.getMessage()));
            }
        }, "update-check");
        worker.setDaemon(true);
        worker.start();
    }

    /** 拉清单并按包名取条目；主源失败依次回退到兜底源。 */
    private UpdateInfo fetchManifestEntry() throws Exception {
        Exception last = null;
        for (String source : MANIFEST_URLS) {
            try {
                byte[] body = httpGet(source);
                UpdateInfo info = parseEntry(body);
                if (info != null) return info;
            } catch (Exception e) {
                last = e;
            }
        }
        if (last != null) throw last;
        return null;
    }

    /** 解析单份清单 JSON，匹配本应用条目。 */
    private UpdateInfo parseEntry(byte[] body) throws Exception {
        JsonValue root = new JsonReader().parse(new String(body, "UTF-8"));
        JsonValue apps = root.get("apps");
        if (apps == null || !apps.isArray()) return null;
        for (JsonValue v : apps) {
            String pkg = v.getString("packageName", v.getString("id", ""));
            if (PACKAGE_NAME.equals(pkg)) {
                UpdateInfo info = new UpdateInfo();
                info.packageName = pkg;
                info.versionCode = v.getInt("versionCode", 0);
                info.versionName = v.getString("versionName", "");
                info.url = v.getString("url", "");
                info.fallbackUrl = v.getString("fallbackUrl", "");
                JsonValue mirrors = v.get("mirrorUrls");
                if (mirrors != null && mirrors.isArray()) {
                    for (JsonValue m : mirrors) {
                        String mu = m.asString();
                        if (mu != null && !mu.isEmpty()) info.mirrorUrls.add(mu);
                    }
                }
                info.size = v.getLong("size", 0L);
                info.sha256 = v.getString("sha256", "").toLowerCase();
                info.notes = v.getString("notes", "");
                info.force = v.getBoolean("force", false);
                return info;
            }
        }
        return null;
    }

    /** 下载并安装。后台线程执行，进度/结果回主线程。 */
    public void downloadAndInstall(final UpdateInfo info, final Callback cb) {
        if (info == null || info.url == null || info.url.isEmpty()) {
            cb.onInstallLaunched(false, "下载地址为空");
            return;
        }
        Thread t = new Thread(() -> {
            File apkFile = null;
            try {
                File dir = resolveDownloadDir();
                dir.mkdirs();
                String safeName = "update_" + info.versionCode + "_"
                        + info.versionName.replaceAll("[^A-Za-z0-9._-]", "_") + ".apk";
                apkFile = new File(dir, safeName);
                File part = new File(dir, safeName + ".part");

                java.util.List<String> sources = new java.util.ArrayList<>();
                java.util.Set<String> seen = new java.util.HashSet<>();
                addSource(sources, seen, info.url);
                addSource(sources, seen, info.fallbackUrl);
                if (info.mirrorUrls != null) {
                    for (String m : info.mirrorUrls) addSource(sources, seen, m);
                }
                if (sources.isEmpty()) throw new IllegalStateException("无可用下载地址");

                Exception lastErr = null;
                boolean downloaded = false;
                for (int i = 0; i < sources.size(); i++) {
                    final int idx = i;
                    String src = sources.get(i);
                    try {
                        post(() -> cb.onDownloadProgress(0f, idx == 0 ? "开始下载" : "切换备用下载"));
                        downloadTo(src, part, info.size, ratio ->
                                post(() -> cb.onDownloadProgress(ratio, "下载中")));
                        downloaded = true;
                        break;
                    } catch (Exception e) {
                        lastErr = e;
                        if (part.exists()) part.delete();
                    }
                }
                if (!downloaded) {
                    throw lastErr != null ? lastErr : new IllegalStateException("所有下载源均失败");
                }

                // sha256 校验（清单给了才做）
                if (info.hasSha256()) {
                    post(() -> cb.onDownloadProgress(1f, "校验完整性"));
                    String actual = sha256(part);
                    if (!actual.equals(info.sha256)) {
                        part.delete();
                        post(() -> cb.onInstallLaunched(false, "校验失败：哈希不一致"));
                        return;
                    }
                }
                if (apkFile.exists()) apkFile.delete();
                if (!part.renameTo(apkFile)) {
                    // 跨目录/占用时拷贝兜底
                    copyFile(part, apkFile);
                    part.delete();
                }

                post(() -> cb.onDownloadProgress(1f, "准备安装"));
                boolean ok = bridge != null && bridge.installApk(apkFile.getAbsolutePath());
                String reason;
                if (ok) {
                    reason = "已拉起系统安装器";
                } else if (bridge != null && bridge.installError() != null) {
                    reason = bridge.installError();
                } else {
                    reason = "当前平台不支持安装";
                }
                post(() -> cb.onInstallLaunched(ok, reason));
            } catch (Throwable e) {
                if (apkFile != null) apkFile.delete();
                post(() -> cb.onInstallLaunched(false, "下载失败: " + e.getMessage()));
            }
        }, "update-download");
        t.setDaemon(true);
        t.start();
    }

    // ===================== 内部工具 =====================

    private File resolveDownloadDir() {
        String dir = bridge != null ? bridge.downloadDir() : null;
        if (dir != null && !dir.isEmpty()) return new File(dir);
        File local = Gdx.files.local("update").file();
        return local;
    }

    private static void addSource(java.util.List<String> out, java.util.Set<String> seen, String url) {
        if (url == null || url.isEmpty()) return;
        if (seen.add(url)) out.add(url);
    }

    private interface Progress { void on(float ratio); }

    /** 清单 / 下载仅允许 HTTPS，拒绝明文 HTTP，防止中间人篡改更新包地址。 */
    private static void requireHttps(String urlStr) {
        if (urlStr == null || !urlStr.startsWith("https://")) {
            throw new SecurityException("仅允许 HTTPS 地址，拒绝明文连接: " + urlStr);
        }
    }

    private long downloadTo(String urlStr, File dest, long expectSize, Progress p) throws Exception {
        requireHttps(urlStr);
        HttpURLConnection conn = null;
        try {
            URL url = new URL(urlStr);
            conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(CONNECT_TIMEOUT);
            conn.setReadTimeout(READ_TIMEOUT);
            conn.setRequestProperty("User-Agent", USER_AGENT);
            conn.setRequestProperty("Cache-Control", "no-store");
            conn.setInstanceFollowRedirects(true);
            int code = conn.getResponseCode();
            if (code != HttpURLConnection.HTTP_OK && code != HttpURLConnection.HTTP_PARTIAL) {
                throw new IllegalStateException("HTTP " + code);
            }
            long len = conn.getContentLengthLong();
            if (len <= 0) len = expectSize;

            try (InputStream in = conn.getInputStream();
                 FileOutputStream out = new FileOutputStream(dest)) {
                byte[] buf = new byte[1 << 17];
                long done = 0;
                int n;
                while ((n = in.read(buf)) != -1) {
                    out.write(buf, 0, n);
                    done += n;
                    if (len > 0) p.on(Math.min(1f, (float) done / len));
                }
                out.flush();
                return done;
            }
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private static void copyFile(File src, File dst) throws Exception {
        try (InputStream in = new java.io.FileInputStream(src);
             FileOutputStream out = new FileOutputStream(dst)) {
            byte[] buf = new byte[1 << 16];
            int n;
            while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
        }
    }

    private static String sha256(File f) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        try (InputStream in = new java.io.FileInputStream(f)) {
            byte[] buf = new byte[1 << 16];
            int n;
            while ((n = in.read(buf)) != -1) md.update(buf, 0, n);
        }
        byte[] d = md.digest();
        StringBuilder sb = new StringBuilder();
        for (byte b : d) sb.append(String.format("%02x", b));
        return sb.toString();
    }

    private static byte[] httpGet(String urlStr) throws Exception {
        HttpURLConnection conn = null;
        requireHttps(urlStr);
        try {
            URL url = new URL(urlStr);
            conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(CONNECT_TIMEOUT);
            conn.setReadTimeout(READ_TIMEOUT);
            conn.setRequestProperty("User-Agent", USER_AGENT);
            conn.setRequestProperty("Cache-Control", "no-store");
            conn.setInstanceFollowRedirects(true);
            int code = conn.getResponseCode();
            if (code != HttpURLConnection.HTTP_OK) throw new IllegalStateException("HTTP " + code);
            try (InputStream in = conn.getInputStream();
                 java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream()) {
                byte[] buf = new byte[1 << 16];
                int n;
                while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
                return out.toByteArray();
            }
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private static void post(Runnable r) {
        Gdx.app.postRunnable(r);
    }
}
