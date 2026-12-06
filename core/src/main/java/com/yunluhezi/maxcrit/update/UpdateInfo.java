package com.yunluhezi.maxcrit.update;

/**
 * 一条可安装的更新条目（对应统一更新器 manifest.json 里本应用的条目）。
 * 字段名与服务器清单保持一致，纯数据载体。
 */
public class UpdateInfo {

    public String packageName;
    public int versionCode;
    public String versionName;
    /** APK 绝对下载地址，支持 Range 断点续传。 */
    public String url;
    /** 可选下载兜底地址（主地址失败时回退，如 GitHub Release 资产直链）。 */
    public String fallbackUrl = "";
    /** 额外镜像下载地址（主地址、兜底地址都失败后依次尝试）。 */
    public java.util.List<String> mirrorUrls = new java.util.ArrayList<>();
    /** 整包字节数；0 表示清单未给。 */
    public long size;
    /** 整包 sha256（小写十六进制）；空串表示不校验。 */
    public String sha256 = "";
    /** 更新说明，纯文本。 */
    public String notes = "";
    /** 是否强制更新。 */
    public boolean force;

    public boolean hasSha256() {
        return sha256 != null && sha256.length() == 64;
    }
}
