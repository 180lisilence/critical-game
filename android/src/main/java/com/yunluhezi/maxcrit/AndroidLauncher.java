package com.yunluhezi.maxcrit;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.WindowManager;

import com.badlogic.gdx.backends.android.AndroidApplication;
import com.badlogic.gdx.backends.android.AndroidApplicationConfiguration;
import com.yunluhezi.maxcrit.core.MaxCritGame;

/** Android 启动器：全屏沉浸 + 竖屏 + 硬件加速。 */
public class AndroidLauncher extends AndroidApplication {

    private static final String TAG = "MaxCritBoot";

    /**
     * 启动分阶段日志。闪退时靠它判断崩在 gdx 初始化前还是游戏 create() 里。
     * 同时写入外部文件目录下的 boot_trace.txt，
     * 这样**没有 logcat 也能拿到崩溃发生在哪一步**。
     */
    private static void mark(String s) {
        Log.i(TAG, "[boot] " + s);
        try {
            java.io.File dir = CrashTrap.logDir();
            if (!dir.exists()) dir.mkdirs();
            java.io.FileWriter w = new java.io.FileWriter(
                    new java.io.File(dir, "boot_trace.txt"), true);
            w.write(s + "\n");
            w.close();
        } catch (Throwable ignored) {
        }
    }

    /**
     * 【关键修复】这里必须**显式**调用 initialize。
     *
     * 反编译确认：LibGDX 1.12.1 的 AndroidApplication **没有 onCreate 方法**，
     * 它继承 android.app.Activity，父类不会替我们初始化 gdx。
     * 早期版本同时重写了 initialize(listener) 与 initialize(listener, config)，
     * 结果配置（useGL30/depth/numSamples/useWakelock 等）从未真正被应用 ——
     * 走的是父类 initialize(listener) 里 new 出来的默认配置。
     * 现在统一为：onCreate 里 super 之后，用自己的 buildConfig() 调一次 initialize。
     */
    /** 持有 game 实例，便于启动后注入平台桥接。 */
    private MaxCritGame game;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // 崩溃捕获必须在任何 gdx 代码之前就位
        CrashTrap.install(this);
        mark("onCreate enter, api=" + android.os.Build.VERSION.SDK_INT);

        super.onCreate(savedInstanceState);
        mark("super.onCreate done");

        try {
            game = new MaxCritGame();
            // 必须在 initialize（GL 线程）之前预置桥：create() 可能晚于本主线程执行，
            // 若等 attach 时再取 platform 注入，platform 尚为 null 会把桥丢掉。
            AndroidUpdateBridge bridge = new AndroidUpdateBridge(this);
            game.preloadedBridge = bridge;
            initialize(game, buildConfig());
            mark("gdx initialize done");
            attachUpdateBridge(bridge);
        } catch (Throwable t) {
            CrashTrap.log("gdx initialize", t);
            mark("gdx initialize FAILED: " + t);
            throw t;
        }

        try {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            hideSystemBars();
            mark("onCreate done");
        } catch (Throwable t) {
            // 窗口装饰失败不该让游戏崩
            CrashTrap.log("window setup", t);
        }
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) hideSystemBars();
    }

    @Override
    protected void onResume() {
        super.onResume();
        hideSystemBars();
    }

    /**
     * 系统返回键统一转发给当前 Screen 的返回钩子。
     * 消费（返回 true）则拦截默认退栈；未消费才走系统默认退出。
     * 必须在 Activity 层同步处理：BACK 先于 gdx 异步输入队列触发，仅靠 keyDown 拦不住。
     */
    @Override
    public void onBackPressed() {
        if (game != null) {
            // 拦截默认退栈；返回决策、切屏与新建 Screen/SpriteBatch 等 GL 资源一律
            // 延迟到 GL 线程执行，避免在 UI 线程编译 shader 失败而被杀进程。
            game.dispatchBackPressed();
            return;
        }
        super.onBackPressed();
    }

    private void hideSystemBars() {
        try {
            View decor = getWindow().getDecorView();
            decor.setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        } catch (Throwable t) {
            CrashTrap.log("hideSystemBars", t);
        }
    }

    /**
     * 启动后把 Android 更新桥接挂到 platform 上，并重建更新检查器。
     * 双保险：无论 GL 线程 create() 是否已跑完，preloadedBridge 都已就位；
     * 若 platform 已建好则同步补挂并重建 checker，避免持有旧的默认空桥。
     */
    private void attachUpdateBridge(AndroidUpdateBridge bridge) {
        try {
            if (game == null || bridge == null) return;
            game.preloadedBridge = bridge;
            if (game.platform != null) {
                game.platform.setUpdateBridge(bridge);
                game.updateChecker = new com.yunluhezi.maxcrit.update.UpdateChecker(bridge);
            }
            mark("update bridge attached");
        } catch (Throwable t) {
            CrashTrap.log("attach update bridge", t);
        }
    }

    /** 手动构造配置（LibGDX 1.12.1 的 AndroidApplication 已移除 createConfig 钩子）。 */
    static AndroidApplicationConfiguration buildConfig() {
        AndroidApplicationConfiguration config = new AndroidApplicationConfiguration();
        config.useAccelerometer = false;
        config.useCompass = false;
        config.useGyroscope = false;
        config.useRotationVectorSensor = false;
        config.useImmersiveMode = true;
        // 割草同屏实体多，16bit 深度缓冲足够且省内存
        config.depth = 16;
        config.stencil = 0;
        config.numSamples = 0;
        // 不自动创建唤醒锁：部分模拟器/设备会因 PowerManager 权限崩溃
        config.useWakelock = false;
        // 明确使用 GL20：模拟器上 GL30 上下文经常拿不到
        config.useGL30 = false;
        return config;
    }
}