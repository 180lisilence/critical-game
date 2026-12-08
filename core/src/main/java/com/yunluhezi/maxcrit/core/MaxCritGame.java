package com.yunluhezi.maxcrit.core;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.yunluhezi.maxcrit.asset.GameAssets;
import com.yunluhezi.maxcrit.screen.BootErrorScreen;
import com.yunluhezi.maxcrit.screen.MenuScreen;
import com.yunluhezi.maxcrit.screen.SplashStudioScreen;

/**
 * 《重生之满级暴击》主游戏类。
 * 平台无关：core 同时供 Android 与后续 Windows(lwjgl3) 复用。
 */
public class MaxCritGame extends Game {

    /** 设计基准分辨率。 */
    public static final float DESIGN_W = 1280f;
    public static final float DESIGN_H = 720f;

    public GameAssets assets;
    public FitViewport viewport;
    /** 平台实现，用于存档读写与震动反馈。 */
    public PlatformBridge platform;
    /** 存档管理器（全局唯一）。 */
    public com.yunluhezi.maxcrit.save.SaveManager saveManager;
    /** 统一更新器客户端。 */
    public com.yunluhezi.maxcrit.update.UpdateChecker updateChecker;
    /**
     * 壳层在 create() 之前预置的更新桥。core 不直接依赖 Android 类型；
     * 解决启动器主线程早于 GL 线程 create() 注入、platform 尚未建好导致桥丢失的时序竞态。
     */
    public com.yunluhezi.maxcrit.update.UpdateBridge preloadedBridge;
    /** 启动失败时的错误信息（非空则说明启动异常）。 */
    public String bootError;

    @Override
    public void create() {
        String stage = "enter";
        try {
            Gdx.app.log("MaxCrit", "=== boot begin ===");
            stage = "viewport";
            viewport = new FitViewport(DESIGN_W, DESIGN_H);
            // create() 在 GL 线程同步加载资产期间不会渲染，先把缓冲清成深紫黑，
            // 避免加载窗口露出未初始化/上一帧残留的白色缓冲。
            Gdx.gl.glClearColor(0.05f, 0.02f, 0.08f, 1f);
            Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
            Gdx.app.log("MaxCrit", "step1 viewport ok");

            stage = "save";
            platform = new PlatformBridge(this);
            if (preloadedBridge != null) platform.setUpdateBridge(preloadedBridge);
            updateChecker = new com.yunluhezi.maxcrit.update.UpdateChecker(platform.getUpdateBridge());
            saveManager = new com.yunluhezi.maxcrit.save.SaveManager(platform);
            saveManager.load();
            Gdx.app.log("MaxCrit", "step2 save ok, marks=" + saveManager.data().echoMarks);

            stage = "assets";
            assets = new GameAssets();
            assets.load();
            Gdx.app.log("MaxCrit", "step3 assets ok, loaded=" + assets.count()
                    + " icons=" + assets.iconNames.size
                    + " uiScreens=" + assets.uiScreenNames.size
                    + " skills=" + assets.config.skills.size());

            stage = "boot";
            setScreen(new SplashStudioScreen(this));
            Gdx.app.log("MaxCrit", "=== boot ok ===");
        } catch (Throwable t) {
            // 启动期异常必须抓住：否则直接杀进程，表现为「点开就闪退」且无日志
            bootError = stage + " -> " + describe(t);
            Gdx.app.error("MaxCrit", "BOOT FAILED at " + stage + ": " + t, t);
            try {
                if (assets == null) assets = new GameAssets();
                setScreen(new BootErrorScreen(this, stage, bootError));
                Gdx.app.log("MaxCrit", "=== boot error screen shown: " + bootError);
            } catch (Throwable t2) {
                Gdx.app.error("MaxCrit", "BOOT FAILED AGAIN: " + t2, t2);
            }
        }
    }

    /** 把异常与其直接原因压成一行可读文本（BootErrorScreen 上只放得下有限宽度）。 */
    private static String describe(Throwable t) {
        if (t == null) return "(null)";
        StringBuilder sb = new StringBuilder();
        sb.append(t.getClass().getName()).append(": ").append(String.valueOf(t.getMessage()));
        Throwable c = t.getCause();
        if (c != null && c != t) {
            sb.append("\n  caused by ").append(c.getClass().getName())
              .append(": ").append(String.valueOf(c.getMessage()));
        }
        StackTraceElement[] st = t.getStackTrace();
        if (st != null) {
            for (int i = 0; i < Math.min(4, st.length); i++) {
                sb.append("\n  at ").append(st[i]);
            }
        }
        return sb.toString();
    }

    @Override
    public void render() {
        Screen s = getScreen();
        if (s == null) return;
        // 统一清屏兜底：各 Screen 的自绘背景未必铺满 letterbox 边缘、对局相机首帧
        // 视野或界面转场瞬间；若不清屏，真机缓冲初始值/上一帧残留会露出一片白。
        // 清屏色与全局深紫黑背景一致，未被背景覆盖的区域也保持深色。
        Gdx.gl.glClearColor(0.05f, 0.02f, 0.08f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        try {
            if (s instanceof com.yunluhezi.maxcrit.screen.GameScreen) {
                ((com.yunluhezi.maxcrit.screen.GameScreen) s).syncInput();
            } else if (s instanceof com.yunluhezi.maxcrit.screen.TowerScreen) {
                ((com.yunluhezi.maxcrit.screen.TowerScreen) s).syncInput();
            }
            s.render(Gdx.graphics.getDeltaTime());
        } catch (Throwable t) {
            // 单帧异常不再直接杀进程，转为日志 + 跳帧
            Gdx.app.error("MaxCrit", "render error: " + t, t);
        }
    }

    @Override
    public void resize(int width, int height) {
        // 尺寸变化由框架在任何时刻回调（旋转、键盘弹出、沉浸态切换都会触发），
        // 这里一旦抛异常会直接杀掉 GL 线程，表现为无日志闪退，故必须兜住。
        try {
            if (viewport != null) viewport.update(width, height, true);
        } catch (Throwable t) {
            Gdx.app.error("MaxCrit", "resize viewport failed: " + t, t);
        }
        try {
            Screen s = getScreen();
            if (s != null) s.resize(width, height);
        } catch (Throwable t) {
            Gdx.app.error("MaxCrit", "resize screen failed: " + t, t);
        }
    }

    /**
     * 把系统返回键的处理切回 GL 线程执行。
     * Android 的 onBackPressed 跑在 UI 线程；若在此同步 new Screen / SpriteBatch，
     * 会在非 GL 上下文创建 shader、纹理而抛 "Error compiling shader" 并被强杀。
     * 这里只拦截按键，真正的返回决策、切屏、新建 GL 资源一律 post 到 GL 线程。
     */
    public void dispatchBackPressed() {
        Gdx.app.postRunnable(new Runnable() {
            @Override public void run() {
                Screen s = getScreen();
                if (s instanceof com.yunluhezi.maxcrit.screen.BaseScreen) {
                    ((com.yunluhezi.maxcrit.screen.BaseScreen) s).onBackPressed();
                }
            }
        });
    }

    @Override
    public void pause() {
        super.pause();
        if (getScreen() instanceof com.yunluhezi.maxcrit.screen.GameScreen) {
            ((com.yunluhezi.maxcrit.screen.GameScreen) getScreen()).onPauseGame();
        }
    }
}
