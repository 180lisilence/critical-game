package com.yunluhezi.maxcrit;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import androidx.core.content.FileProvider;

import com.yunluhezi.maxcrit.update.UpdateBridge;

import java.io.File;

/**
 * Android 端更新桥接实现：读取本机版本号、把下载好的 APK 交给系统安装器。
 *
 * 【安装方式】Android 不允许静默安装，这里只拉起系统包安装器，由用户确认。
 * targetSdk 34 下私有目录文件必须通过 FileProvider 暴露 content:// Uri 并授权。
 */
public class AndroidUpdateBridge implements UpdateBridge {

    private final Context context;
    /** 最近一次安装失败的可读原因，供 core 弹窗展示；成功或未失败为 null。 */
    private volatile String lastError;

    public AndroidUpdateBridge(Context context) {
        this.context = context;
    }

    @Override
    public String installError() {
        return lastError;
    }

    @Override
    public int getInstalledVersionCode() {
        try {
            PackageInfo pi = context.getPackageManager()
                    .getPackageInfo(context.getPackageName(), 0);
            return Build.VERSION.SDK_INT >= Build.VERSION_CODES.P
                    ? pi.getLongVersionCode() > Integer.MAX_VALUE
                        ? Integer.MAX_VALUE : (int) pi.getLongVersionCode()
                    : pi.versionCode;
        } catch (Throwable t) {
            return 0;
        }
    }

    @Override
    public String getInstalledVersionName() {
        try {
            PackageInfo pi = context.getPackageManager()
                    .getPackageInfo(context.getPackageName(), 0);
            return pi.versionName == null ? "" : pi.versionName;
        } catch (Throwable t) {
            return "";
        }
    }

    @Override
    public String downloadDir() {
        // 应用内部 files 目录，私有且无需存储权限
        File dir = new File(context.getFilesDir(), "update");
        if (!dir.exists()) dir.mkdirs();
        return dir.getAbsolutePath();
    }

    @Override
    public boolean installApk(String absoluteApkPath) {
        lastError = null;
        File apk = new File(absoluteApkPath);
        if (!apk.exists()) {
            lastError = "安装包文件不存在：" + absoluteApkPath;
            CrashTrap.log("install apk: file missing", new Exception(lastError));
            return false;
        }

        Uri uri;
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                uri = FileProvider.getUriForFile(context,
                        context.getPackageName() + ".fileprovider", apk);
            } else {
                uri = Uri.fromFile(apk);
            }
        } catch (Throwable t) {
            // 文件未被 FileProvider 共享路径覆盖 / authority 不匹配时走到这里
            lastError = "无法生成共享文件链接：" + t.getClass().getSimpleName()
                    + ": " + t.getMessage();
            CrashTrap.log("install apk: fileprovider", t);
            return false;
        }

        Intent intent = new Intent(Intent.ACTION_INSTALL_PACKAGE);
        intent.setData(uri);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        // 允许安装未知来源由系统安装器引导；不请求静默权限
        intent.putExtra(Intent.EXTRA_NOT_UNKNOWN_SOURCE, false);
        intent.putExtra(Intent.EXTRA_RETURN_RESULT, false);

        try {
            context.startActivity(intent);
            return true;
        } catch (android.content.ActivityNotFoundException t) {
            lastError = "系统未找到可处理该安装包的安装器";
            CrashTrap.log("install apk: no installer", t);
            return false;
        } catch (SecurityException t) {
            lastError = "缺少安装未知应用权限：" + t.getMessage();
            CrashTrap.log("install apk: security", t);
            return false;
        } catch (Throwable t) {
            lastError = "拉起安装器失败：" + t.getClass().getSimpleName()
                    + ": " + t.getMessage();
            CrashTrap.log("install apk", t);
            return false;
        }
    }
}
