package com.yunluhezi.maxcrit.screen;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Align;
import com.yunluhezi.maxcrit.core.MaxCritGame;
import com.yunluhezi.maxcrit.ui.UiKit;
import com.yunluhezi.maxcrit.util.Ui;

/**
 * 启动第二屏：健康 / 眩晕癫痫提示。
 *
 * 展示通用医学免责说明，需用户主动点击「我已知晓」后才进入标题页；
 * 本屏不自动跳转，返回键在启动流程内一律拦截。
 */
public class WarningScreen extends BaseScreen {

    private final SpriteBatch batch;
    private final Rectangle btnOk;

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
        this.btnOk = new Rectangle(320, 138, 640, 80);
        // 设置里开启「跳过开屏提示页」时，不再停留本屏，直接进入标题页
        if (game.saveManager != null && game.saveManager.data().skipWarning) {
            game.setScreen(new GameLogoScreen(game));
        }
    }

    @Override
    public void render(float delta) {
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

            UiKit.button(batch, btnOk, "我已知晓，进入游戏", game.assets.font, true, false);
        }

        batch.end();
    }

    @Override
    public boolean touchDown(int screenX, int screenY, int pointer, int button) {
        Vector2 w = Ui.touch(uiVp, screenX, screenY);
        if (btnOk.contains(w.x, w.y)) {
            if (game.assets != null) game.assets.playSfx("sfx_ui_confirm");
            game.setScreen(new GameLogoScreen(game));
            return true;
        }
        return true; // 启动流程内其余点击不穿透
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
