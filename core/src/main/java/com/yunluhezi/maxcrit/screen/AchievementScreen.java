package com.yunluhezi.maxcrit.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Align;
import com.yunluhezi.maxcrit.config.AchievementDef;
import com.yunluhezi.maxcrit.core.MaxCritGame;
import com.yunluhezi.maxcrit.save.SaveManager.SaveData;
import com.yunluhezi.maxcrit.util.Colors;
import com.yunluhezi.maxcrit.util.Ui;

import java.util.List;

/**
 * 成就列表页：展示成就解锁状态与奖励。
 * 入口由 MenuScreen 增加按钮跳转（见 WIRING.md）。
 */
public class AchievementScreen extends BaseScreen {

    private final SpriteBatch batch;
    private final Rectangle btnBack = new Rectangle(30, 30, 120, 56);
    private final List<AchievementDef> table;

    public AchievementScreen(MaxCritGame game) {
        super(game);
        this.batch = new SpriteBatch();
        this.table = game.assets.config.achievements;
        Gdx.input.setInputProcessor(this);
    }

    @Override
    public void render(float delta) {
        batch.setProjectionMatrix(uiVp.getCamera().combined);
        batch.begin();

        batch.setColor(0.04f, 0.02f, 0.08f, 1f);
        Ui.rect(batch, 0, 0, 1280, 720);

        game.assets.font.getData().setScale(1.08f);
        game.assets.font.setColor(0.95f, 0.85f, 1f, 1f);
        game.assets.font.draw(batch, "成 就 录", 0, 650, 1280, Align.center, false);
        game.assets.font.getData().setScale(0.6f);

        SaveData d = game.saveManager.data();
        renderSummary(batch, d);

        int row = 0;
        for (AchievementDef a : table) {
            if (a == null) continue;
            float y = 440f - row * 43f;
            if (y < 88f) break;
            boolean unlocked = d.achievements != null && d.achievements.contains(a.id, false);

            batch.setColor(Colors.pick(unlocked,
                    Colors.of(0.2f, 0.3f, 0.16f, 0.92f),
                    Colors.of(0.08f, 0.07f, 0.11f, 0.8f)));
            Ui.rect(batch, 60f, y, 1160f, 40f);

            game.assets.font.setColor(Colors.pick(unlocked,
                    Colors.of(1f, 0.9f, 0.65f, 1f), Colors.of(0.4f, 0.4f, 0.45f, 1f)));
            game.assets.font.draw(batch, (unlocked ? "✓ " : "◇ ") + a.name,
                    80f, y + 26f, 360f, Align.left, false);

            game.assets.font.setColor(Colors.pick(unlocked,
                    Colors.of(0.85f, 0.88f, 0.95f, 1f), Colors.of(0.35f, 0.35f, 0.4f, 1f)));
            game.assets.font.draw(batch, a.desc, 460f, y + 26f, 460f, Align.left, false);

            String reward = rewardText(a);
            game.assets.font.setColor(0.7f, 0.85f, 1f, 1f);
            game.assets.font.draw(batch, reward, 960f, y + 26f, 240f, Align.right, false);
            row++;
        }

        batch.setColor(0.16f, 0.09f, 0.30f, 0.9f);
        Ui.rect(batch, btnBack.x, btnBack.y, btnBack.width, btnBack.height);
        game.assets.font.setColor(1f, 0.92f, 0.75f, 1f);
        game.assets.font.draw(batch, "返 回", btnBack.x, btnBack.y + 20f, btnBack.width, Align.center, false);

        batch.end();
    }

    /** 顶部汇总：本地最佳纪录 + 收集度。 */
    private void renderSummary(SpriteBatch batch, SaveData d) {
        int eqTotal = com.yunluhezi.maxcrit.save.CollectionStats.totalEquips(game.assets.config.equips);
        int eqUn = com.yunluhezi.maxcrit.save.CollectionStats.unlockedEquips(d);
        int achTotal = com.yunluhezi.maxcrit.save.CollectionStats.totalAchievements(table);
        int achUn = com.yunluhezi.maxcrit.save.CollectionStats.unlockedAchievements(d);
        int stage = com.yunluhezi.maxcrit.save.CollectionStats.clearedStages(d);

        String[] recs = com.yunluhezi.maxcrit.save.CollectionStats.bestRecords(d);
        float[] colX = {60f, 380f, 700f, 980f};
        for (int i = 0; i < recs.length; i++) {
            game.assets.font.setColor(0.75f, 0.85f, 1f, 1f);
            game.assets.font.draw(batch, recs[i], colX[i], 606f, 280f, Align.left, false);
        }

        game.assets.font.setColor(0.85f, 0.88f, 0.95f, 1f);
        game.assets.font.draw(batch, "神装 " + eqUn + "/" + eqTotal, 60f, 566f, 280f, Align.left, false);
        game.assets.font.draw(batch, "成就 " + achUn + "/" + achTotal, 380f, 566f, 280f, Align.left, false);
        game.assets.font.draw(batch, "通关 " + stage, 700f, 566f, 280f, Align.left, false);
    }

    private static String rewardText(AchievementDef a) {
        StringBuilder sb = new StringBuilder();
        if (a.rewardEcho > 0) sb.append("印记+").append(a.rewardEcho);
        if (a.rewardTalentPoint > 0) {
            if (sb.length() > 0) sb.append("  ");
            sb.append("天赋点+").append(a.rewardTalentPoint);
        }
        return sb.length() == 0 ? "—" : sb.toString();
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
