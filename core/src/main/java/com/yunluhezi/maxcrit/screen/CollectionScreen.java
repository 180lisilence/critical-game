package com.yunluhezi.maxcrit.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Align;
import com.yunluhezi.maxcrit.config.RoleDef;
import com.yunluhezi.maxcrit.core.MaxCritGame;
import com.yunluhezi.maxcrit.save.CollectionStats;
import com.yunluhezi.maxcrit.save.SaveManager.SaveData;
import com.yunluhezi.maxcrit.ui.UiKit;
import com.yunluhezi.maxcrit.util.Ui;

/**
 * 图鉴收集页：汇总装备 / 成就 / 角色 / 关卡收集度，怪物与技能条目总量展示。
 * 收集判定走 {@link CollectionStats} 纯数据层，便于无头自测。
 */
public class CollectionScreen extends BaseScreen {

    private final SpriteBatch batch;
    private final Rectangle btnBack = new Rectangle(36, 30, 120, 56);

    public CollectionScreen(MaxCritGame game) {
        super(game);
        this.batch = new SpriteBatch();
        Gdx.input.setInputProcessor(this);
    }

    @Override
    public void render(float delta) {
        batch.setProjectionMatrix(uiVp.getCamera().combined);
        batch.begin();

        batch.setColor(0.04f, 0.02f, 0.08f, 1f);
        Ui.rect(batch, 0, 0, 1280, 720);

        UiKit.drawLabel(batch, game.assets.font, "图 鉴 收 集", 0, 660, 1280,
                Align.center, UiKit.FS_BIG, UiKit.TEXT_LIGHT, true);

        SaveData d = game.saveManager.data();

        int row = 0;
        row = drawRow(row, "神装", CollectionStats.unlockedEquips(d),
                CollectionStats.totalEquips(game.assets.config.equips));
        row = drawRow(row, "成就", CollectionStats.unlockedAchievements(d),
                CollectionStats.totalAchievements(game.assets.config.achievements));
        row = drawRow(row, "角色", CollectionStats.unlockedRoles(d),
                CollectionStats.totalRoles(RoleDef.builtin()));
        row = drawRow(row, "关卡", CollectionStats.clearedStages(d),
                game.assets.config.stages == null ? 0 : game.assets.config.stages.size());
        row = drawRow(row, "怪物", CollectionStats.encounteredMonsters(d),
                CollectionStats.totalMonsters(game.assets.config.monsters));
        row = drawRow(row, "技能", CollectionStats.encounteredSkills(d),
                CollectionStats.totalSkills(game.assets.config.skills));

        batch.setColor(0.16f, 0.09f, 0.30f, 0.9f);
        Ui.rect(batch, btnBack.x, btnBack.y, btnBack.width, btnBack.height);
        game.assets.font.setColor(1f, 0.92f, 0.75f, 1f);
        game.assets.font.draw(batch, "返 回", btnBack.x, btnBack.y + 20f, btnBack.width, Align.center, false);

        batch.end();
    }

    /** 画一行收集进度；unlocked 传 -1 表示该类暂不统计拥有数（仅展示总量）。 */
    private int drawRow(int row, String label, int unlocked, int total) {
        float y = 560f - row * 72f;
        batch.setColor(0.09f, 0.07f, 0.14f, 0.85f);
        Ui.rect(batch, 60, y, 1160, 60);

        UiKit.text(batch, game.assets.font, label, 90, y + 20, 200,
                Align.left, UiKit.FS_BODY, UiKit.TEXT_LIGHT);

        String progress = unlocked < 0 ? "条目 " + total : unlocked + " / " + total;
        UiKit.text(batch, game.assets.font, progress, 760, y + 20, 240,
                Align.right, UiKit.FS_BODY, UiKit.GOLD);

        if (unlocked >= 0 && total > 0) {
            int pct = CollectionStats.percent(unlocked, total);
            UiKit.text(batch, game.assets.font, pct + "%", 1040, y + 20, 150,
                    Align.right, UiKit.FS_BODY, UiKit.TEXT_LIGHT);
        }
        return row + 1;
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
        if (btnBack.contains(w.x, w.y)) {
            game.assets.playSfx("sfx_ui_click");
            game.saveManager.save();
            game.setScreen(new MenuScreen(game));
            return true;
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
