package com.yunluhezi.maxcrit.screen;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.Align;
import com.yunluhezi.maxcrit.core.MaxCritGame;
import com.yunluhezi.maxcrit.ui.UiKit;
import com.yunluhezi.maxcrit.util.Ui;

/**
 * 启动第一屏：开发组 / 工作室标识。
 *
 * 深色底居中展示开发组名与副标，底部为通用健康游戏忠告；
 * 停留约 1.6 秒（或点击屏幕）后进入健康提示页。
 * 本屏不挂任何虚构版号 / ISBN / 出版单位资质，署名仅用自有开发组名。
 */
public class SplashStudioScreen extends BaseScreen {

    private final SpriteBatch batch;
    private float timer = 0f;
    /** 自动转场时长（秒）。 */
    private static final float DURATION = 1.6f;

    public SplashStudioScreen(MaxCritGame game) {
        super(game);
        this.batch = new SpriteBatch();
    }

    @Override
    public void render(float delta) {
        timer += delta;
        batch.setProjectionMatrix(uiVp.getCamera().combined);
        batch.begin();

        // 深紫黑底
        batch.setColor(0.05f, 0.02f, 0.08f, 1f);
        Ui.rect(batch, 0, 0, 1280, 720);
        // 顶部柔紫光晕
        batch.setColor(0.30f, 0.18f, 0.46f, 0.18f);
        Ui.circle(batch, 640, 560, 360f);

        if (game.assets != null && game.assets.font != null) {
            UiKit.drawLabel(batch, game.assets.font, "云麓盒子", 0, 410, 1280,
                    Align.center, UiKit.FS_TITLE, UiKit.GOLD, true);
            UiKit.drawLabel(batch, game.assets.font, "YUNLUHEZI STUDIO", 0, 350, 1280,
                    Align.center, UiKit.FS_SMALL, UiKit.TEXT_DIM, false);

            UiKit.textWrap(batch, game.assets.font,
                    "抵制不良游戏 · 拒绝盗版游戏 · 注意自我保护 · 谨防受骗上当\n"
                  + "适度游戏益脑 · 沉迷游戏伤身 · 合理安排时间 · 享受健康生活",
                    140, 150, 1000, Align.center, UiKit.FS_SMALL, UiKit.TEXT_DIM);
            UiKit.text(batch, game.assets.font, "© 2026 云麓盒子 · 重生之满级暴击",
                    0, 80, 1280, Align.center, UiKit.FS_SMALL, UiKit.TEXT_DIM);
        }

        batch.end();

        if (timer >= DURATION) {
            advance();
        }
    }

    /** 按「跳过开屏提示」设置决定下一屏：跳过则直达标题页，否则先看健康提示。 */
    private void advance() {
        if (game.saveManager != null && game.saveManager.data().skipWarning) {
            game.setScreen(new GameLogoScreen(game));
        } else {
            game.setScreen(new WarningScreen(game));
        }
    }

    @Override
    public boolean touchDown(int screenX, int screenY, int pointer, int button) {
        // 点击可提前跳过本屏
        advance();
        return true;
    }

    @Override
    public boolean onBackPressed() {
        // 启动早期拦截返回键，避免退栈退出
        return true;
    }

    @Override
    public void resize(int width, int height) {
        try {
            vp.update(width, height, true);
            uiVp.update(width, height, true);
        } catch (Throwable ignored) { }
    }

    @Override
    public void dispose() {
        try { batch.dispose(); } catch (Throwable ignored) { }
    }
}
