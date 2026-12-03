package com.yunluhezi.maxcrit.update;

/**
 * 平台更新桥接：core 不直接碰 Android API，版本号读取与安装拉起由各端注入实现。
 * 默认空实现（桌面端 / 无更新能力环境），AndroidLauncher 覆盖。
 */
public interface UpdateBridge {

    /** 当前安装包 versionCode；取不到返回 0。 */
    int getInstalledVersionCode();

    /** 当前安装包 versionName；取不到返回 ""。 */
    String getInstalledVersionName();

    /**
     * 安装已下载好的 APK。
     * @param absoluteApkPath 本地 APK 绝对路径
     * @return true 已拉起系统安装器
     */
    boolean installApk(String absoluteApkPath);

    /** 最近一次 installApk 失败的可读原因；无失败/不支持平台返回 null。 */
    default String installError() { return null; }

    /** 下载临时目录（本地可写）；返回 null 用 core 默认 local 目录。 */
    String downloadDir();
}
