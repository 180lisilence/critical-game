package com.yunluhezi.maxcrit.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Align;
import com.yunluhezi.maxcrit.config.RoleDef;
import com.yunluhezi.maxcrit.core.MaxCritGame;
import com.yunluhezi.maxcrit.save.RoleSystem;
import com.yunluhezi.maxcrit.save.SaveManager.SaveData;
import com.yunluhezi.maxcrit.ui.UiKit;
import com.yunluhezi.maxcrit.util.Ui;

import java.util.ArrayList;
import java.util.List;

/**
 * 角色（职业）选择屏：展示各角色面板修正与解锁状态，仅可切换已解锁角色。
 * 解锁与选择判定走 {@link RoleSystem} 纯数据层。
 */
public class RoleScreen extends BaseScreen {

    private final SpriteBatch batch;
    private final List<RoleDef> table = new ArrayList<>();
    private final List<Rectangle> boxes = new ArrayList<>();
    private final Rectangle btnBack = new Rectangle(36, 30, 120, 56);
    private String infoText = "";

    public RoleScreen(MaxCritGame game) {
        super(game);
        this.batch = new SpriteBatch();
        table.addAll(RoleDef.builtin());
        for (int i = 0; i < table.size(); i++) {
            boxes.add(new Rectangle(60, 486f - i * 150f, 1160, 146));
        }
        Gdx.input.setInputProcessor(this);
    }

    @Override
    public void render(float delta) {
        batch.setProjectionMatrix(uiVp.getCamera().combined);
        batch.begin();

        batch.setColor(0.04f, 0.02f, 0.08f, 1f);
        Ui.rect(batch, 0, 0, 1280, 720);

        UiKit.drawLabel(batch, game.assets.font, "角 色 选 择", 0, 656, 1280,
                Align.center, UiKit.FS_BIG, UiKit.TEXT_LIGHT, true);

        SaveData d = game.saveManager.data();

        for (int i = 0; i < table.size(); i++) {
            RoleDef r = table.get(i);
            Rectangle box = boxes.get(i);
            boolean unlocked = RoleSystem.isUnlocked(d, r);
            boolean active = r.id.equals(d.selectedRole);

            Color fill = active ? new Color(0.24f, 0.18f, 0.36f, 0.92f)
                    : unlocked ? new Color(0.14f, 0.09f, 0.26f, 0.86f)
                    : new Color(0.08f, 0.07f, 0.11f, 0.78f);
            batch.setColor(fill);
            Ui.rect(batch, box.x, box.y, box.width, box.height);
            batch.setColor(active ? UiKit.GOLD_SOFT
                    : unlocked ? new Color(0.5f, 0.9f, 0.55f, 0.9f)
                    : new Color(0.45f, 0.40f, 0.58f, 0.6f));
            Ui.rect(batch, box.x, box.y, box.width, 2f);

            Color nameColor = active ? UiKit.GOLD : unlocked ? UiKit.TEXT_LIGHT : UiKit.TEXT_DIM;
            String title = r.name + (active ? "（出战中）" : "");
            UiKit.drawLabel(batch, game.assets.font, title, box.x + 24, box.y + 112, 400,
                    Align.left, UiKit.FS_BODY, nameColor, true);

            UiKit.text(batch, game.assets.font, r.desc, box.x + 24, box.y + 66, 560,
                    Align.left, UiKit.FS_SMALL, unlocked ? UiKit.TEXT_LIGHT : UiKit.TEXT_DIM);

            String stats = "生命 × " + trim(r.hpMul) + "　攻击 × " + trim(r.attackMul)
                    + (r.critRateBonus > 0 ? "　暴击 +" + (int) r.critRateBonus + "%" : "");
            UiKit.text(batch, game.assets.font, stats, box.x + 24, box.y + 24, 560,
                    Align.left, UiKit.FS_SMALL, UiKit.PURPLE);

            String state = active ? "当前出战"
                    : unlocked ? "点击切换" : "未解锁：" + RoleSystem.describeUnlock(r);
            UiKit.text(batch, game.assets.font, state, box.x + box.width - 360, box.y + 66, 330,
                    Align.right, UiKit.FS_SMALL, unlocked ? UiKit.GOLD : UiKit.TEXT_DIM);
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

    private static String trim(float v) {
        return String.valueOf(Math.round(v * 100f) / 100f);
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
                RoleDef r = table.get(i);
                SaveData d = game.saveManager.data();
                if (RoleSystem.isUnlocked(d, r)) {
                    if (RoleSystem.select(d, r)) {
                        game.assets.playSfx("sfx_ui_confirm");
                        game.saveManager.save();
                        infoText = "已切换到 " + r.name;
                    }
                } else {
                    game.assets.playSfx("sfx_ui_error");
                    infoText = "尚未解锁：" + RoleSystem.describeUnlock(r);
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
