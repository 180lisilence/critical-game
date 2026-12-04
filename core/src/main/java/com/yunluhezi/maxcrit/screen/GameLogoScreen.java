package com.yunluhezi.maxcrit.screen;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Align;
import com.yunluhezi.maxcrit.core.MaxCritGame;
import com.yunluhezi.maxcrit.ui.UiKit;
import com.yunluhezi.maxcrit.util.Ui;

/**
 * 启动第三屏：游戏标题 Logo。
 *
 * 居中展示自有标题横幅与 slogan，停留约 1.4 秒（或点击）后进入校验加载页。
 */
public class GameLogoScreen extends BaseScreen {

    private final SpriteBatch batch;
    private float timer = 0f;
    private static final float DURATION = 1.4f;

    public GameLogoScreen(MaxCritGame game) {
        super(game);
        this.batch = new SpriteBatch();
    }

    @Override
    public void render(float delta) {
        timer += delta;
        batch.setProjectionMatrix(uiVp.getCamera().combined);
        batch.begin();

        batch.setColor(0.05f, 0.02f, 0.08f, 1f);
        Ui.rect(batch, 0, 0, 1280, 720);
        batch.setColor(0.30f, 0.18f, 0.46f, 0.20f);
        Ui.circle(batch, 640, 380, 340f);

        if (game.assets != null) {
            TextureRegion logo = game.assets.region("logo_title");
            if (logo != null) {
                float w = 720f, h = w * 288f / 512f;
                batch.setColor(1f, 1f, 1f, 1f);
                batch.draw(logo, (1280 - w) / 2f, 210f, w, h);
            }
            if (game.assets.font != null) {
                UiKit.drawLabel(batch, game.assets.font, "重生归零 · 暴击满级", 0, 130, 1280,
                        Align.center, UiKit.FS_BIG, UiKit.GOLD_SOFT, true);
            }
        }

        batch.end();

        if (timer >= DURATION) {
            game.setScreen(new LoadingScreen(game));
        }
    }

    @Override
    public boolean touchDown(int screenX, int screenY, int pointer, int button) {
        game.setScreen(new LoadingScreen(game));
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
