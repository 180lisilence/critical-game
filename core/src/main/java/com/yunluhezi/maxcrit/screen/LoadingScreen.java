package com.yunluhezi.maxcrit.screen;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.Align;
import com.yunluhezi.maxcrit.core.MaxCritGame;
import com.yunluhezi.maxcrit.ui.UiKit;
import com.yunluhezi.maxcrit.util.Ui;

/**
 * 启动第四屏：版本 / 资源校验加载。
 *
 * 深色星空底 + 进度条，分两阶段推进：先校验版本信息，再做资源完整性校验；
 * 进度到 100% 后进入主菜单。真实存档与资产已在 game.create() 同步就绪，
 * 本屏为可视化过渡，不阻塞额外 IO。
 */
public class LoadingScreen extends BaseScreen {

    private final SpriteBatch batch;
    private float timer = 0f;
    private static final float DURATION = 2.2f;

    /** 确定性星点：(x, y, r, 亮度)，避免每帧分配与随机抖动。 */
    private static final int STARS = 42;
    private final float[] sx = new float[STARS];
    private final float[] sy = new float[STARS];
    private final float[] sr = new float[STARS];
    private final float[] sa = new float[STARS];

    public LoadingScreen(MaxCritGame game) {
        super(game);
        this.batch = new SpriteBatch();
        for (int i = 0; i < STARS; i++) {
            // 线性同余铺开，位置确定、不依赖 java.util.Random
            long v = (long) (i + 1) * 2654435761L;
            sx[i] = (v % 1280);
            sy[i] = ((v >> 3) % 720);
            sr[i] = 1.5f + (i % 3) * 0.8f;
            sa[i] = 0.25f + (i % 4) * 0.15f;
        }
    }

    @Override
    public void render(float delta) {
        timer += delta;
        float progress = Math.min(1f, timer / DURATION);

        batch.setProjectionMatrix(uiVp.getCamera().combined);
        batch.begin();

        // 深紫黑底
        batch.setColor(0.05f, 0.02f, 0.08f, 1f);
        Ui.rect(batch, 0, 0, 1280, 720);
        // 背景星点
        for (int i = 0; i < STARS; i++) {
            batch.setColor(0.80f, 0.82f, 1f, sa[i]);
            Ui.circle(batch, sx[i], sy[i], sr[i]);
        }
        // 中央光晕
        batch.setColor(0.30f, 0.18f, 0.46f, 0.18f);
        Ui.circle(batch, 640, 360, 300f);

        if (game.assets != null && game.assets.font != null) {
            boolean stageVersion = progress < 0.45f;
            String stage = stageVersion ? "校验版本信息" : "资源完整性校验中";
            int pct = Math.round(progress * 100f);

            // 进度条槽
            float barX = 340f, barY = 300f, barW = 600f, barH = 28f;
            batch.setColor(0.14f, 0.08f, 0.26f, 0.85f);
            Ui.rect(batch, barX, barY, barW, barH);
            batch.setColor(UiKit.PURPLE_SOFT);
            Ui.rect(batch, barX, barY, barW, 2f);
            Ui.rect(batch, barX, barY + barH - 2f, barW, 2f);
            Ui.rect(batch, barX, barY, 2f, barH);
            Ui.rect(batch, barX + barW - 2f, barY, 2f, barH);
            // 进度填充
            float fillW = barW * progress;
            batch.setColor(UiKit.GOLD);
            Ui.rect(batch, barX + 3f, barY + 3f, Math.max(0f, fillW - 6f), barH - 6f);

            UiKit.drawLabel(batch, game.assets.font, stage + " " + pct + "%",
                    0, 250, 1280, Align.center, UiKit.FS_BODY, UiKit.TEXT_LIGHT, true);
        }

        batch.end();

        if (progress >= 1f) {
            game.setScreen(new MenuScreen(game));
        }
    }

    @Override
    public boolean onBackPressed() {
        // 加载完成前拦截返回键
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
