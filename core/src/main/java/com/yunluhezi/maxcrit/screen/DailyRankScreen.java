package com.yunluhezi.maxcrit.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Align;
import com.yunluhezi.maxcrit.config.DailyDef;
import com.yunluhezi.maxcrit.core.MaxCritGame;
import com.yunluhezi.maxcrit.save.DailySystem;
import com.yunluhezi.maxcrit.save.RankSystem;
import com.yunluhezi.maxcrit.save.SaveManager.SaveData;
import com.yunluhezi.maxcrit.ui.UiKit;
import com.yunluhezi.maxcrit.util.Ui;

import java.util.List;

/**
 * 每日任务 + 本地战绩榜合一屏（纯本地，不联网）。
 * 任务达成后点击行一次性领取奖励；战绩榜按伤害降序只读展示。
 */
public class DailyRankScreen extends BaseScreen {

    private final SpriteBatch batch;
    private final List<DailyDef> table;
    private final List<Rectangle> taskBoxes = new java.util.ArrayList<>();
    private final Rectangle btnBack = new Rectangle(36, 30, 120, 56);
    private String infoText = "";

    private static final float TASK_Y0 = 542f;
    private static final float TASK_H = 96f;

    public DailyRankScreen(MaxCritGame game) {
        super(game);
        this.batch = new SpriteBatch();
        this.table = DailyDef.builtin();
        for (int i = 0; i < table.size(); i++) {
            taskBoxes.add(new Rectangle(60, TASK_Y0 - i * TASK_H, 1160, TASK_H - 8f));
        }
        // 进入屏即按自然日刷新基线与领取记录
        DailySystem.refresh(game.saveManager.data(), table);
        Gdx.input.setInputProcessor(this);
    }

    @Override
    public void render(float delta) {
        batch.setProjectionMatrix(uiVp.getCamera().combined);
        batch.begin();

        batch.setColor(0.04f, 0.02f, 0.08f, 1f);
        Ui.rect(batch, 0, 0, 1280, 720);

        UiKit.drawLabel(batch, game.assets.font, "每日任务 · 战绩榜", 0, 688, 1280,
                Align.center, UiKit.FS_BIG, UiKit.TEXT_LIGHT, true);

        SaveData d = game.saveManager.data();

        // ---- 每日任务 ----
        for (int i = 0; i < table.size(); i++) {
            DailyDef def = table.get(i);
            Rectangle box = taskBoxes.get(i);
            boolean done = DailySystem.isDone(d, def);
            boolean claimed = DailySystem.isClaimed(d, def);
            float progress = DailySystem.progress(d, def);

            Color fill = claimed ? new Color(0.08f, 0.07f, 0.11f, 0.78f)
                    : done ? new Color(0.20f, 0.16f, 0.10f, 0.92f)
                    : new Color(0.12f, 0.09f, 0.22f, 0.86f);
            batch.setColor(fill);
            Ui.rect(batch, box.x, box.y, box.width, box.height);

            Color nameColor = claimed ? UiKit.TEXT_DIM : done ? UiKit.GOLD : UiKit.TEXT_LIGHT;
            // 主行：名称（左）→ 进度（左）→ 奖励（右对齐）→ 状态（最右独立段）
            UiKit.drawLabel(batch, game.assets.font, def.name, box.x + 24, box.y + 58, 200,
                    Align.left, UiKit.FS_BODY, nameColor, true);

            String prog = "进度 " + (int) Math.min(progress, def.target) + "/" + (int) def.target;
            UiKit.text(batch, game.assets.font, prog, box.x + 280, box.y + 58, 210,
                    Align.left, UiKit.FS_SMALL, UiKit.TEXT_DIM);

            String state = claimed ? "已领取" : done ? "点击领取" : "未达成";
            // 奖励段右对齐到状态列左侧，状态段最右独立，二者预留间距不叠压
            UiKit.text(batch, game.assets.font, rewardText(def),
                    box.x + 470, box.y + 58, 470,
                    Align.right, UiKit.FS_SMALL, claimed ? UiKit.TEXT_DIM : UiKit.GOLD);
            UiKit.text(batch, game.assets.font, state,
                    box.x + 958, box.y + 58, 180,
                    Align.right, UiKit.FS_SMALL, nameColor);

            // 次行：任务描述（折到名称下方，与主行留足行距，避免上下穿叠）
            UiKit.text(batch, game.assets.font, def.desc, box.x + 24, box.y + 18, 760,
                    Align.left, UiKit.FS_SMALL, UiKit.TEXT_LIGHT);
        }

        // ---- 本地战绩榜 ----
        UiKit.text(batch, game.assets.font, "本地战绩榜（按伤害降序）", 60, 214, 400,
                Align.left, UiKit.FS_SMALL, UiKit.PURPLE);
        com.badlogic.gdx.utils.Array<String> rows = RankSystem.leaderboard(d);
        int shown = Math.min(8, rows.size);
        for (int i = 0; i < shown; i++) {
            UiKit.text(batch, game.assets.font, rows.get(i), 60, 180f - i * 28f, 900,
                    Align.left, UiKit.FS_SMALL, UiKit.TEXT_LIGHT);
        }
        if (rows.isEmpty()) {
            UiKit.text(batch, game.assets.font, "暂无战绩，先去打一局吧", 60, 180, 600,
                    Align.left, UiKit.FS_SMALL, UiKit.TEXT_DIM);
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

    private static String rewardText(DailyDef def) {
        StringBuilder sb = new StringBuilder();
        if (def.rewardGold > 0) sb.append("金币+").append(def.rewardGold);
        if (def.rewardEcho > 0) {
            if (sb.length() > 0) sb.append(" ");
            sb.append("印记+").append(def.rewardEcho);
        }
        if (def.rewardTalentPoint > 0) {
            if (sb.length() > 0) sb.append(" ");
            sb.append("天赋点+").append(def.rewardTalentPoint);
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
            game.assets.playSfx("sfx_ui_click");
            game.saveManager.save();
            game.setScreen(new MenuScreen(game));
            return true;
        }

        SaveData d = game.saveManager.data();
        for (int i = 0; i < table.size(); i++) {
            if (taskBoxes.get(i).contains(x, y)) {
                DailyDef def = table.get(i);
                if (DailySystem.isClaimed(d, def)) {
                    infoText = "今日已领取：" + def.name;
                } else if (DailySystem.claim(d, def)) {
                    game.assets.playSfx("sfx_ui_confirm");
                    game.saveManager.save();
                    infoText = "领取成功：" + def.name;
                } else {
                    game.assets.playSfx("sfx_ui_error");
                    infoText = "尚未达成：" + def.name;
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
