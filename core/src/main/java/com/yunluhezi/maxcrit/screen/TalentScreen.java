package com.yunluhezi.maxcrit.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Align;
import com.yunluhezi.maxcrit.config.TalentDef;
import com.yunluhezi.maxcrit.core.MaxCritGame;
import com.yunluhezi.maxcrit.ui.UiKit;
import com.yunluhezi.maxcrit.util.Colors;
import com.yunluhezi.maxcrit.util.Ui;

import java.util.ArrayList;
import java.util.List;

/** 觉醒天赋树：瞬杀 / 永续 / 神佑 三系，消耗天赋点解锁被动。 */
public class TalentScreen extends BaseScreen {

    private final SpriteBatch batch;
    private final List<TalentDef> defs = new ArrayList<>();

    private static final String[] BRANCHES = {"kill", "endless", "bless"};
    private static final String[] BRANCH_NAMES = {"瞬 杀", "永 续", "神 佑"};
    private static final float[] COL_CX = {240f, 640f, 1040f};
    private static final float[] TIER_Y = {480f, 366f, 252f, 138f};
    private static final float CARD_W = 300f, CARD_H = 112f;
    private static final int TIERS = 4;

    private final TalentDef[][] cards = new TalentDef[3][TIERS];
    private final Rectangle[][] boxes = new Rectangle[3][TIERS];

    private final Rectangle btnBack = new Rectangle(30, 30, 120, 52);
    private final Rectangle btnContinue = new Rectangle(900, 30, 300, 84);
    private final Rectangle btnActivate = new Rectangle(700, 40, 150, 52);

    /** 当前选中查看详情的天赋；null 表示未选。 */
    private TalentDef selected = null;

    public TalentScreen(MaxCritGame game) {
        super(game);
        this.batch = new SpriteBatch();
        defs.addAll(game.assets.config.talents);
        layout();
        Gdx.input.setInputProcessor(this);
    }

    private void layout() {
        for (int b = 0; b < 3; b++) {
            for (int t = 0; t < TIERS; t++) {
                cards[b][t] = null;
                boxes[b][t] = new Rectangle(COL_CX[b] - CARD_W / 2f, TIER_Y[t], CARD_W, CARD_H);
            }
        }
        for (TalentDef t : defs) {
            int b = branchIndex(t.branch);
            int tier = t.tier - 1;
            if (b < 0 || tier < 0 || tier >= TIERS) continue;
            cards[b][tier] = t;
        }
    }

    private int branchIndex(String branch) {
        for (int i = 0; i < BRANCHES.length; i++) if (BRANCHES[i].equals(branch)) return i;
        return -1;
    }

    private boolean owned(TalentDef t) {
        return game.saveManager.data().talents.contains(t.id, false);
    }

    private boolean parentOk(TalentDef t) {
        if (t.parent == null) return true;
        return game.saveManager.data().talents.contains(t.parent, false);
    }

    private boolean canBuy(TalentDef t) {
        return !owned(t) && game.saveManager.data().talentPoints >= t.cost && parentOk(t);
    }

    @Override
    public void render(float delta) {
        batch.setProjectionMatrix(uiVp.getCamera().combined);
        batch.begin();

        // 纯色深底：原 ui_screen_038 是自带路线横幅/节点标签/按钮的成品爬塔图，
        // 与天赋卡片、标题、按钮直接叠字，解耦后不再作为天赋屏背景。
        batch.setColor(0.04f, 0.02f, 0.08f, 1f);
        Ui.rect(batch, 0, 0, 1280, 720);

        // 大标题
        UiKit.drawLabel(batch, game.assets.font, "觉 醒 天 赋", 0, 672, 1280,
                Align.center, UiKit.FS_BIG, UiKit.TEXT_LIGHT, true);

        // 点数发光徽章（左上，与大标题同排，不压分支标题）
        UiKit.panel(batch, 30, 656, 240, 44, UiKit.GOLD_SOFT);
        UiKit.text(batch, game.assets.font, "天赋点  " + game.saveManager.data().talentPoints,
                46, 670, 200, Align.left, UiKit.FS_BODY, UiKit.GOLD);

        // 分支标题
        for (int b = 0; b < 3; b++) {
            UiKit.text(batch, game.assets.font, BRANCH_NAMES[b], COL_CX[b] - 130, 616, 260,
                    Align.center, UiKit.FS_BODY, UiKit.PURPLE);
        }

        // 天赋卡片
        for (int b = 0; b < 3; b++) {
            for (int t = 0; t < TIERS; t++) {
                TalentDef def = cards[b][t];
                if (def == null) continue;
                renderCard(boxes[b][t], def, def == selected);
            }
        }

        renderDetailPanel();

        // 返回 / 继续冒险
        UiKit.chip(batch, btnBack, "返 回", game.assets.font, false);
        UiKit.button(batch, btnContinue, "继续冒险", game.assets.font, true, false);

        batch.end();
    }

    private void renderCard(Rectangle r, TalentDef t, boolean isSelected) {
        boolean own = owned(t);
        boolean buy = canBuy(t);

        Color border;
        Color fill;
        if (own) {
            border = new Color(0.5f, 0.9f, 0.55f, 0.9f);
            fill = new Color(0.16f, 0.30f, 0.16f, 0.82f);
        } else if (buy) {
            border = isSelected ? UiKit.GOLD : UiKit.GOLD_SOFT;
            fill = new Color(0.20f, 0.12f, 0.34f, 0.85f);
        } else {
            border = new Color(0.45f, 0.40f, 0.58f, 0.6f);
            fill = new Color(0.09f, 0.07f, 0.13f, 0.78f);
        }

        batch.setColor(fill);
        Ui.rect(batch, r.x, r.y, r.width, r.height);
        batch.setColor(border);
        float th = 3f;
        Ui.rect(batch, r.x, r.y, r.width, th);
        Ui.rect(batch, r.x, r.y + r.height - th, r.width, th);
        Ui.rect(batch, r.x, r.y, th, r.height);
        Ui.rect(batch, r.x + r.width - th, r.y, th, r.height);

        // 名称
        Color nameColor = own ? new Color(0.65f, 1f, 0.65f, 1f)
                : buy ? UiKit.GOLD : UiKit.TEXT_DIM;
        UiKit.drawLabel(batch, game.assets.font, t.name, r.x, r.y + r.height - 24, r.width,
                Align.center, UiKit.FS_BODY, nameColor, true);
        // 效果（单行短文案，不溢出卡边）
        UiKit.text(batch, game.assets.font, t.desc, r.x + 12, r.y + 52, r.width - 24,
                Align.center, 0.75f, UiKit.TEXT_LIGHT);
        // 状态 / 费用
        String status;
        if (own) status = "已激活";
        else if (!parentOk(t)) status = "需先激活前置";
        else status = "天赋点 " + t.cost;
        UiKit.text(batch, game.assets.font, status, r.x, r.y + 16, r.width,
                Align.center, UiKit.FS_SMALL, buy ? UiKit.GOLD_SOFT : UiKit.TEXT_DIM);
    }

    /** 底部固定详情面板：选中天赋的完整信息 + 激活按钮。 */
    private void renderDetailPanel() {
        UiKit.panelSolid(batch, 170, 24, 700, 92, UiKit.PURPLE_SOFT);

        if (selected == null) {
            UiKit.text(batch, game.assets.font, "点击上方天赋节点查看详情", 190, 62, 640,
                    Align.left, UiKit.FS_BODY, UiKit.TEXT_DIM);
            return;
        }

        boolean own = owned(selected);
        boolean buy = canBuy(selected);

        UiKit.drawLabel(batch, game.assets.font, selected.name, 190, 88, 300,
                Align.left, UiKit.FS_BIG, own ? new Color(0.65f, 1f, 0.65f, 1f) : UiKit.GOLD, true);
        UiKit.text(batch, game.assets.font, selected.desc, 190, 58, 480,
                Align.left, UiKit.FS_BODY, UiKit.TEXT_LIGHT);

        String state;
        if (own) state = "已激活";
        else if (buy) state = "消耗 " + selected.cost + " 天赋点";
        else if (!parentOk(selected)) state = "需先激活前置天赋";
        else state = "天赋点不足";
        UiKit.text(batch, game.assets.font, state, 190, 32, 480,
                Align.left, UiKit.FS_SMALL, buy ? UiKit.GOLD : UiKit.TEXT_DIM);

        // 激活按钮：仅可购买时高亮可点
        UiKit.button(batch, btnActivate, own ? "已激活" : "激 活", game.assets.font, buy, buy);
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

        if (btnBack.contains(x, y) || btnContinue.contains(x, y)) {
            game.saveManager.save();
            game.setScreen(new MenuScreen(game));
            return true;
        }

        // 详情面板激活按钮
        if (selected != null && btnActivate.contains(x, y) && canBuy(selected)) {
            game.saveManager.data().talentPoints -= selected.cost;
            game.saveManager.data().talents.add(selected.id);
            game.saveManager.save();
            return true;
        }

        // 卡片选中 / 可购买直接激活
        for (int b = 0; b < 3; b++) {
            for (int t = 0; t < TIERS; t++) {
                TalentDef def = cards[b][t];
                if (def == null) continue;
                if (boxes[b][t].contains(x, y)) {
                    selected = def;
                    if (canBuy(def)) {
                        game.saveManager.data().talentPoints -= def.cost;
                        game.saveManager.data().talents.add(def.id);
                        game.saveManager.save();
                    }
                    return true;
                }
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
