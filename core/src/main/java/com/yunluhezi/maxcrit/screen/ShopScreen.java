package com.yunluhezi.maxcrit.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Align;
import com.yunluhezi.maxcrit.config.ShopDef;
import com.yunluhezi.maxcrit.core.MaxCritGame;
import com.yunluhezi.maxcrit.save.SaveManager.SaveData;
import com.yunluhezi.maxcrit.save.ShopSystem;
import com.yunluhezi.maxcrit.ui.UiKit;
import com.yunluhezi.maxcrit.util.Colors;
import com.yunluhezi.maxcrit.util.Ui;

import java.util.ArrayList;
import java.util.List;

/**
 * 商店屏：金币 / 回溯印记兑换装备与天赋点。
 * 购买扣费与解锁由 {@link ShopSystem} 完成，本屏只负责展示与点击。
 */
public class ShopScreen extends BaseScreen {

    private final SpriteBatch batch;
    private final List<ShopDef> table = new ArrayList<>();
    private final List<Rectangle> boxes = new ArrayList<>();
    private final Rectangle btnBack = new Rectangle(36, 30, 120, 56);
    private String infoText = "";

    public ShopScreen(MaxCritGame game) {
        super(game);
        this.batch = new SpriteBatch();
        table.addAll(ShopDef.builtin());
        for (int i = 0; i < table.size(); i++) {
            boxes.add(new Rectangle(60, 486f - i * 62f, 1160, 56));
        }
        Gdx.input.setInputProcessor(this);
    }

    @Override
    public void render(float delta) {
        batch.setProjectionMatrix(uiVp.getCamera().combined);
        batch.begin();

        batch.setColor(0.04f, 0.02f, 0.08f, 1f);
        Ui.rect(batch, 0, 0, 1280, 720);

        UiKit.drawLabel(batch, game.assets.font, "商 店", 0, 656, 1280,
                Align.center, UiKit.FS_BIG, UiKit.TEXT_LIGHT, true);

        SaveData d = game.saveManager.data();
        UiKit.text(batch, game.assets.font, "金币 " + d.gold + "　　印记 " + d.echoMarks,
                60, 614, 400, Align.left, UiKit.FS_BODY, UiKit.GOLD);

        for (int i = 0; i < table.size(); i++) {
            ShopDef s = table.get(i);
            Rectangle r = boxes.get(i);
            boolean owned = ShopSystem.owned(d, s);
            boolean affordable = ShopSystem.balance(d, s) >= s.price;

            batch.setColor(Colors.pick(owned,
                    Colors.of(0.2f, 0.3f, 0.16f, 0.92f),
                    Colors.of(0.09f, 0.07f, 0.14f, 0.85f)));
            Ui.rect(batch, r.x, r.y, r.width, r.height);
            batch.setColor(owned ? new com.badlogic.gdx.graphics.Color(0.5f, 0.9f, 0.55f, 0.9f)
                    : affordable ? UiKit.GOLD_SOFT : new com.badlogic.gdx.graphics.Color(0.45f, 0.40f, 0.58f, 0.6f));
            Ui.rect(batch, r.x, r.y, r.width, 2f);

            UiKit.drawLabel(batch, game.assets.font, s.name, r.x + 20, r.y + 30, 300,
                    Align.left, UiKit.FS_BODY, owned ? new com.badlogic.gdx.graphics.Color(0.65f, 1f, 0.65f, 1f)
                    : UiKit.TEXT_LIGHT, true);
            UiKit.text(batch, game.assets.font, s.desc, r.x + 340, r.y + 30, 500,
                    Align.left, UiKit.FS_SMALL, UiKit.TEXT_LIGHT);

            String priceText = owned ? "已拥有" : s.price + ("echo".equals(s.currency) ? " 印记" : " 金币");
            UiKit.text(batch, game.assets.font, priceText, r.x + r.width - 240, r.y + 30, 210,
                    Align.right, UiKit.FS_BODY, owned ? new com.badlogic.gdx.graphics.Color(0.65f, 1f, 0.65f, 1f)
                    : affordable ? UiKit.GOLD : UiKit.TEXT_DIM);
        }

        if (!infoText.isEmpty()) {
            UiKit.text(batch, game.assets.font, infoText, 180, 96, 920,
                    Align.center, UiKit.FS_SMALL, UiKit.GOLD);
        }

        batch.setColor(0.16f, 0.09f, 0.30f, 0.9f);
        Ui.rect(batch, btnBack.x, btnBack.y, btnBack.width, btnBack.height);
        game.assets.font.setColor(1f, 0.92f, 0.75f, 1f);
        game.assets.font.draw(batch, "返 回", btnBack.x, btnBack.y + 20f, btnBack.width, Align.center, false);

        batch.end();
    }

    @Override
    public boolean onBackPressed() {
        game.saveManager.save();
        game.setScreen(new MenuScreen(game));
        return true;
    }

    @Override
    public boolean touchDown(int screenX, int screenY, int pointer, int button) {
        Vector2 w = Ui.touch(uiVp, screenX, screenY);
        float x = w.x, y = w.y;

        if (btnBack.contains(x, y)) {
            game.assets.playSfx("sfx_ui_click");
            game.saveManager.save();
            game.setScreen(new MenuScreen(game));
            return true;
        }

        for (int i = 0; i < table.size(); i++) {
            if (boxes.get(i).contains(x, y)) {
                ShopDef s = table.get(i);
                SaveData d = game.saveManager.data();
                ShopSystem.Result res = ShopSystem.purchase(d, s);
                switch (res) {
                    case OK:
                        game.assets.playSfx("sfx_shop_buy");
                        game.saveManager.save();
                        infoText = "兑换成功：" + s.name;
                        break;
                    case ALREADY_OWNED:
                        game.assets.playSfx("sfx_ui_error");
                        infoText = "已拥有：" + s.name;
                        break;
                    case INSUFFICIENT:
                        game.assets.playSfx("sfx_ui_error");
                        infoText = "货币不足：需要 " + s.price + ("echo".equals(s.currency) ? " 印记" : " 金币");
                        break;
                    default:
                        infoText = "商品未知";
                }
                return true;
            }
        }
        return true;
    }

    @Override
    public void resize(int width, int height) {
        vp.update(width, height, true);
        uiVp.update(width, height, true);
    }

    @Override
    public void dispose() {
        batch.dispose();
    }
}
