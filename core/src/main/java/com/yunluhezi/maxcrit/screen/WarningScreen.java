package com.yunluhezi.maxcrit.screen;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.Align;
import com.yunluhezi.maxcrit.core.MaxCritGame;
import com.yunluhezi.maxcrit.ui.UiKit;
import com.yunluhezi.maxcrit.util.Ui;

/**
 * 启动第二屏：健康 / 眩晕癫痫提示（加载过渡页）。
 *
 * 展示通用医学免责说明，底部为旋转圆点环 + 进度条加载动效，停留数秒后
 * 自动进入标题页；本屏不设确认按钮，返回键在启动流程内一律拦截。
 * 设置里开启「跳过开屏提示页」时，构造时即直达标题页。
 */
public class WarningScreen extends BaseScreen {

    private final SpriteBatch batch;
    private float timer = 0f;
    /** 自动转场时长（秒），留出阅读健康提示的时间。 */
    private static final float DURATION = 3.4f;
    /** 旋转圆点环点数。 */
    private static final int ORBIT = 6;

    private static final String BODY_1 =
            "极少数人在观看闪烁光影或图形时可能突发癫痫；即使没有癫痫史，游玩时也可能出现类似症状。"
          + "若您或家人有癫痫史，请在游戏前咨询医生。游玩中如出现眼痛、视觉异常、偏头痛、"
          + "痉挛或意识障碍，请立即中止游戏，并在再次游玩前咨询医生。";

    private static final String BODY_2 =
            "此外，若感到头痛、头晕眼花、恶心想吐或类似晕车，或身体部位不适、疼痛，"
          + "请立即停止游戏；中止后症状仍未减退，请及时就医。";

    public WarningScreen(MaxCritGame game) {
        super(game);
        this.batch = new SpriteBatch();
        // 设置里开启「跳过开屏提示页」时，不再停留本屏，直接进入标题页
        if (game.saveManager != null && game.saveManager.data().skipWarning) {
            game.setScreen(new GameLogoScreen(game));
        }
    }

    @Override
    public void render(float delta) {
        timer += delta;
        float progress = Math.min(1f, timer / DURATION);

        batch.setProjectionMatrix(uiVp.getCamera().combined);
        batch.begin();

        batch.setColor(0.05f, 0.02f, 0.08f, 1f);
        Ui.rect(batch, 0, 0, 1280, 720);
        batch.setColor(0.26f, 0.16f, 0.42f, 0.16f);
        Ui.circle(batch, 640, 600, 300f);

        if (game.assets != null && game.assets.font != null) {
            UiKit.drawLabel(batch, game.assets.font, "温馨提示 · 游戏前请阅读", 0, 596, 1280,
                    Align.center, UiKit.FS_HEADER, UiKit.GOLD, true);

            UiKit.textWrap(batch, game.assets.font, BODY_1 + " " + BODY_2, 160, 520, 960,
                    Align.center, 0.8f, UiKit.TEXT_LIGHT);

            // 底部加载动效：旋转圆点环
            float cx = 640f, cy = 196f, R = 42f;
            batch.setColor(0.30f, 0.18f, 0.46f, 0.18f);
            Ui.circle(batch, cx, cy, R);
            for (int i = 0; i < ORBIT; i++) {
                float ang = timer * 2.4f + (float) (i * (Math.PI * 2.0 / ORBIT));
                float px = cx + (float) Math.cos(ang) * R;
                float py = cy + (float) Math.sin(ang) * R;
                batch.setColor(UiKit.GOLD_SOFT);
                Ui.circle(batch, px, py, 5f);
            }

            // 进度条
            float barX = 340f, barY = 120f, barW = 600f, barH = 18f;
            batch.setColor(0.14f, 0.08f, 0.26f, 0.85f);
            Ui.rect(batch, barX, barY, barW, barH);
            batch.setColor(UiKit.PURPLE_SOFT);
            Ui.rect(batch, barX, barY, barW, 2f);
            Ui.rect(batch, barX, barY + barH - 2f, barW, 2f);
            Ui.rect(batch, barX, barY, 2f, barH);
            Ui.rect(batch, barX + barW - 2f, barY, 2f, barH);
            batch.setColor(UiKit.GOLD);
            Ui.rect(batch, barX + 3f, barY + 3f, Math.max(0f, barW * progress - 6f), barH - 6f);

            // 动态省略号文案
            int dots = (int) (timer * 2.5f) % 4;
            StringBuilder label = new StringBuilder("正在进入游戏");
            for (int i = 0; i < dots; i++) label.append('.');
            UiKit.drawLabel(batch, game.assets.font, label.toString(),
                    0, 84, 1280, Align.center, UiKit.FS_SMALL, UiKit.TEXT_DIM, false);
        }

        batch.end();

        if (progress >= 1f) {
            game.setScreen(new GameLogoScreen(game));
        }
    }

    @Override
    public boolean touchDown(int screenX, int screenY, int pointer, int button) {
        // 启动流程内其余点击不穿透；健康提示不提供点击跳过
        return true;
    }

    @Override
    public boolean onBackPressed() {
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
