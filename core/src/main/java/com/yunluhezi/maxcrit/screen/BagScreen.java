package com.yunluhezi.maxcrit.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Align;
import com.yunluhezi.maxcrit.config.EquipDef;
import com.yunluhezi.maxcrit.config.RuneDef;
import com.yunluhezi.maxcrit.core.MaxCritGame;
import com.yunluhezi.maxcrit.save.MetaProgress;
import com.yunluhezi.maxcrit.ui.UiKit;
import com.yunluhezi.maxcrit.util.Ui;

import java.util.ArrayList;
import java.util.List;

/**
 * 神装背包：左列已解锁装备列表，中列核心展示与穿戴，右列装备槽 + 套装效果。
 */
public class BagScreen extends BaseScreen {

    private final SpriteBatch batch;
    private final List<EquipDef> table = new ArrayList<>();
    private final List<Rectangle> slotBoxes = new ArrayList<>();
    private final Rectangle btnBack = new Rectangle(36, 30, 120, 52);
    private final Rectangle btnRune = new Rectangle(1040, 30, 180, 52);
    private final Rectangle btnWear = new Rectangle(472, 128, 260, 52);
    private final Rectangle btnForge = new Rectangle(472, 64, 260, 52);

    /** 当前在中列查看的装备在 table 中的下标，-1 表示未选。 */
    private int selected = -1;
    private String infoText = "";

    /** 左列装备列表纵向滚动偏移（仅左列面板内裁剪可见）。 */
    private float scrollY = 0f;
    private float lastDragY = 0f;
    private static final float LIST_TOP = 500f;
    private static final float LIST_BOTTOM = 172f;
    private static final float ROW_H = 35f;
    private static final float BOX_H = 32f;

    private static final String[] SLOT_NAMES = {"武器", "头冠", "披风", "护符", "战靴", "戒印"};

    public BagScreen(MaxCritGame game) {
        super(game);
        this.batch = new SpriteBatch();
        table.addAll(game.assets.config.equips);
        layout();
        Gdx.input.setInputProcessor(this);
    }

    private void layout() {
        slotBoxes.clear();

        // 右列 6 槽：两列三行
        float[][] slotPos = {
                {812, 420}, {956, 420},
                {812, 292}, {956, 292},
                {812, 164}, {956, 164}
        };
        for (int i = 0; i < 6; i++) {
            slotBoxes.add(new Rectangle(slotPos[i][0], slotPos[i][1], 130, 116));
        }
    }

    /** 列表项在当前滚动偏移下的矩形；超出裁剪区的项不参与绘制/命中。 */
    private Rectangle itemRect(int i) {
        float y = LIST_TOP - ROW_H - i * ROW_H + scrollY;
        return new Rectangle(48, y, 356, BOX_H);
    }

    private float maxScroll() {
        float total = table.size() * ROW_H;
        float view = LIST_TOP - LIST_BOTTOM;
        return Math.max(0f, total - view);
    }

    private void clampScroll() {
        scrollY = Math.max(0f, Math.min(maxScroll(), scrollY));
    }

    @Override
    public void render(float delta) {
        batch.setProjectionMatrix(uiVp.getCamera().combined);
        batch.begin();

        // 背景：纯深紫底，避免与素材图自带的奖励面板烘字冲突
        batch.setColor(0.05f, 0.02f, 0.10f, 1f);
        Ui.rect(batch, 0, 0, 1280, 720);

        UiKit.drawLabel(batch, game.assets.font, "神 装 背 包", 0, 664, 1280,
                Align.center, UiKit.FS_BIG, UiKit.TEXT_LIGHT, true);

        renderLeftList();
        renderCenterPanel();
        renderRightSlots();
        renderSetPanel();

        // 底部按钮
        UiKit.chip(batch, btnBack, "返 回", game.assets.font, false);
        UiKit.chip(batch, btnRune, "符 文", game.assets.font, false);

        // 轻提示
        if (!infoText.isEmpty()) {
            UiKit.text(batch, game.assets.font, infoText, 180, 44, 760,
                    Align.center, UiKit.FS_SMALL, UiKit.GOLD);
        }

        batch.end();
    }

    /** 左列：已解锁神装卡片列表（图标 + 稀有度名 + 属性小字）。 */
    private void renderLeftList() {
        UiKit.panel(batch, 36, 110, 380, 466, UiKit.PURPLE_SOFT);
        UiKit.text(batch, game.assets.font, "已解锁神装", 52, 556, 200,
                Align.left, UiKit.FS_BODY, UiKit.TEXT_DIM);

        for (int i = 0; i < table.size(); i++) {
            Rectangle r = itemRect(i);
            // 裁剪：底边落到列表下沿以下的项不绘制
            if (r.y < LIST_BOTTOM || r.y > LIST_TOP) continue;
            EquipDef d = table.get(i);
            boolean unlocked = game.saveManager.data().unlockedEquips.contains(d.id, false);
            boolean worn = game.saveManager.data().equipped.containsValue(d.id);
            boolean sel = (i == selected);

            Color fill = sel ? new Color(0.24f, 0.15f, 0.40f, 0.92f)
                    : unlocked ? (worn ? new Color(0.18f, 0.30f, 0.16f, 0.86f)
                            : new Color(0.14f, 0.09f, 0.26f, 0.86f))
                    : new Color(0.08f, 0.07f, 0.11f, 0.78f);
            batch.setColor(fill);
            Ui.rect(batch, r.x, r.y, r.width, r.height);
            batch.setColor(sel ? UiKit.GOLD_SOFT : UiKit.PURPLE_SOFT);
            Ui.rect(batch, r.x, r.y, r.width, 2f);

            // 图标
            TextureRegion icon = unlocked ? game.assets.region(d.icon) : null;
            if (icon != null) {
                batch.setColor(1f, 1f, 1f, 1f);
                batch.draw(icon, r.x + 8, r.y + 5, 22, 22);
            } else {
                batch.setColor(0.18f, 0.16f, 0.24f, 1f);
                Ui.circle(batch, r.x + 19, r.y + 16, 11);
            }

            Color nameColor = unlocked ? UiKit.qualityColor(d.quality) : UiKit.TEXT_DIM;
            UiKit.drawLabel(batch, game.assets.font, d.name, r.x + 40, r.y + r.height / 2f + 2f,
                    r.width - 48, Align.left, 0.72f, nameColor, true);
        }

        // 滚动提示（列表区下方，不与条目重叠）
        if (maxScroll() > 0.1f) {
            UiKit.text(batch, game.assets.font, "滑动查看更多", 56, 128, 240,
                    Align.left, 0.7f, UiKit.TEXT_LIGHT);
        }
    }

    /** 中列：选中装备大图展示 + 穿戴按钮。 */
    private void renderCenterPanel() {
        UiKit.panel(batch, 452, 176, 300, 300, UiKit.PURPLE_SOFT);

        EquipDef d = selected >= 0 && selected < table.size() ? table.get(selected) : null;
        if (d == null) {
            UiKit.text(batch, game.assets.font, "选择左侧神装查看", 452, 320, 300,
                    Align.center, UiKit.FS_BODY, UiKit.TEXT_DIM);
        } else {
            TextureRegion icon = game.assets.region(d.icon);
            if (icon != null) {
                batch.setColor(1f, 1f, 1f, 1f);
                batch.draw(icon, 517, 270, 170, 170);
            }
            UiKit.drawLabel(batch, game.assets.font, d.name, 462, 244, 280,
                    Align.center, UiKit.FS_BIG, UiKit.qualityColor(d.quality), true);
            UiKit.text(batch, game.assets.font, d.qualityName(), 462, 214, 280,
                    Align.center, UiKit.FS_SMALL, UiKit.TEXT_DIM);
            UiKit.text(batch, game.assets.font, d.desc, 462, 188, 280,
                    Align.center, UiKit.FS_SMALL, UiKit.TEXT_LIGHT);
        }

        boolean wearable = d != null
                && game.saveManager.data().unlockedEquips.contains(d.id, false);
        if (d != null) {
            UiKit.button(batch, btnWear, wearable ? "穿 戴" : "未解锁", game.assets.font, wearable, false);

            int lv = com.yunluhezi.maxcrit.save.ForgeSystem.levelOf(game.saveManager.data(), d.id);
            boolean maxed = lv >= com.yunluhezi.maxcrit.save.ForgeSystem.MAX_LEVEL;
            boolean canForge = wearable && !maxed
                    && com.yunluhezi.maxcrit.save.ForgeSystem.canUpgrade(game.saveManager.data(), d.id);
            String forgeText;
            if (!wearable) forgeText = "未解锁";
            else if (maxed) forgeText = "强化已满级 +" + lv;
            else forgeText = "强化 +" + (lv + 1) + "（" + com.yunluhezi.maxcrit.save.ForgeSystem.costFor(lv) + " 金币）";
            UiKit.button(batch, btnForge, forgeText, game.assets.font, canForge, false);
            UiKit.text(batch, game.assets.font, "当前强化 +" + lv + "　金币 " + game.saveManager.data().gold,
                    462, 44, 280, Align.center, UiKit.FS_SMALL, UiKit.TEXT_DIM);
        }
    }

    /** 右列：6 个装备槽（空槽虚线感暗框，不写「空」字）。 */
    private void renderRightSlots() {
        UiKit.text(batch, game.assets.font, "装备部位", 812, 556, 200,
                Align.left, UiKit.FS_BODY, UiKit.TEXT_DIM);

        for (int s = 0; s < 6; s++) {
            Rectangle r = slotBoxes.get(s);
            String eqId = game.saveManager.data().equipped.get(MetaProgress.SLOTS[s]);
            EquipDef eq = find(eqId);

            batch.setColor(eq != null ? new Color(0.18f, 0.11f, 0.32f, 0.86f)
                    : new Color(0.08f, 0.07f, 0.11f, 0.82f));
            Ui.rect(batch, r.x, r.y, r.width, r.height);
            batch.setColor(eq != null ? UiKit.GOLD_SOFT : new Color(0.4f, 0.35f, 0.5f, 0.6f));
            float th = 2f;
            Ui.rect(batch, r.x, r.y, r.width, th);
            Ui.rect(batch, r.x, r.y + r.height - th, r.width, th);
            Ui.rect(batch, r.x, r.y, th, r.height);
            Ui.rect(batch, r.x + r.width - th, r.y, th, r.height);

            if (eq != null) {
                TextureRegion icon = game.assets.region(eq.icon);
                if (icon != null) {
                    batch.setColor(1f, 1f, 1f, 1f);
                    batch.draw(icon, r.x + (r.width - 64) / 2f, r.y + 34, 64, 64);
                }
                UiKit.text(batch, game.assets.font, eq.name, r.x, r.y + 16, r.width,
                        Align.center, UiKit.FS_SMALL, UiKit.qualityColor(eq.quality));
            } else {
                // 空槽：暗圆槽位图标，不写「空」
                batch.setColor(0.16f, 0.14f, 0.22f, 1f);
                Ui.circle(batch, r.x + r.width / 2f, r.y + 62, 26);
                UiKit.text(batch, game.assets.font, SLOT_NAMES[s], r.x, r.y + 16, r.width,
                        Align.center, UiKit.FS_SMALL, UiKit.TEXT_DIM);
            }
        }
    }

    /** 套装效果小框：与底部按钮分家，置于右列下方，右侧留出符文按钮位。 */
    private void renderSetPanel() {
        UiKit.panel(batch, 796, 30, 220, 96, UiKit.PURPLE_SOFT);
        UiKit.text(batch, game.assets.font, "套装效果 (2/4/6)", 810, 108, 196,
                Align.left, UiKit.FS_SMALL, UiKit.PURPLE);
        int[] c = setCounts();
        UiKit.text(batch, game.assets.font,
                "裂隙 " + c[0] + " 虚空 " + c[1] + " 破晓 " + c[2],
                810, 80, 196, Align.left, 0.65f, UiKit.TEXT_LIGHT);
        UiKit.text(batch, game.assets.font,
                "追猎 " + c[3] + " 炎烬 " + c[4],
                810, 52, 196, Align.left, 0.65f, UiKit.TEXT_LIGHT);
    }

    private int[] setCounts() {
        int[] c = new int[5];
        for (String slot : MetaProgress.SLOTS) {
            EquipDef d = find(game.saveManager.data().equipped.get(slot));
            if (d == null || d.setId == null) continue;
            if (d.setId.equals("set_crack")) c[0]++;
            else if (d.setId.equals("set_void")) c[1]++;
            else if (d.setId.equals("set_dawn")) c[2]++;
            else if (d.setId.equals("set_stalker")) c[3]++;
            else if (d.setId.equals("set_ember")) c[4]++;
        }
        return c;
    }

    private EquipDef find(String id) {
        if (id == null) return null;
        for (EquipDef d : table) if (d.id.equals(id)) return d;
        return null;
    }

    /** 符文面板：点一次轮替——有镶嵌则卸下一枚，否则把库存第一枚镶入选中装备。 */
    private void openRunePanel() {
        var data = game.saveManager.data();
        if (selected < 0 || selected >= table.size()) {
            infoText = "先在左侧选择一件装备";
            return;
        }
        EquipDef d = table.get(selected);
        if (!data.unlockedEquips.contains(d.id, false)) {
            infoText = "尚未解锁：" + d.name;
            return;
        }

        com.badlogic.gdx.utils.Array<String> sock =
                com.yunluhezi.maxcrit.save.RuneSystem.socketed(data, d.id);

        if (!sock.isEmpty()) {
            String rid = sock.first();
            RuneDef r = game.assets.config.rune(rid);
            com.yunluhezi.maxcrit.save.RuneSystem.unsocket(data, d.id, rid);
            game.saveManager.save();
            infoText = "已卸下 " + (r != null ? r.name : rid);
            return;
        }

        com.badlogic.gdx.utils.Array<String> inv =
                com.yunluhezi.maxcrit.save.RuneSystem.ownedInventory(data);
        if (inv.isEmpty()) {
            infoText = "库存没有符文，可在商店兑换后镶嵌";
            return;
        }
        String rid = inv.first();
        if (com.yunluhezi.maxcrit.save.RuneSystem.slot(data, d.id, rid)) {
            RuneDef r = game.assets.config.rune(rid);
            game.saveManager.save();
            infoText = "已镶嵌 " + (r != null ? r.name : rid);
        } else {
            infoText = "槽位已满或符文不可用";
        }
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
        lastDragY = w.y;

        if (btnBack.contains(x, y)) {
            game.assets.playSfx("sfx_ui_click");
            game.saveManager.save();
            game.setScreen(new MenuScreen(game));
            return true;
        }
        if (btnRune.contains(x, y)) {
            game.assets.playSfx("sfx_ui_click");
            openRunePanel();
            return true;
        }

        // 中列穿戴按钮
        if (btnWear.contains(x, y) && selected >= 0 && selected < table.size()) {
            EquipDef d = table.get(selected);
            if (game.saveManager.data().unlockedEquips.contains(d.id, false)) {
                game.assets.playSfx("sfx_ui_confirm");
                game.saveManager.data().equipped.put(d.slot, d.id);
                game.saveManager.save();
                infoText = "已装备 " + d.name;
            } else {
                game.assets.playSfx("sfx_ui_error");
                infoText = "尚未解锁：" + d.name + "（通关关卡可获得）";
            }
            return true;
        }

        // 中列锻造按钮
        if (btnForge.contains(x, y) && selected >= 0 && selected < table.size()) {
            EquipDef d = table.get(selected);
            var data = game.saveManager.data();
            if (!data.unlockedEquips.contains(d.id, false)) {
                game.assets.playSfx("sfx_ui_error");
                infoText = "尚未解锁：" + d.name;
            } else {
                com.yunluhezi.maxcrit.save.ForgeSystem.Result res =
                        com.yunluhezi.maxcrit.save.ForgeSystem.upgrade(data, d.id);
                switch (res) {
                    case SUCCESS:
                        game.assets.playSfx("sfx_ui_confirm");
                        game.saveManager.save();
                        int lv = com.yunluhezi.maxcrit.save.ForgeSystem.levelOf(data, d.id);
                        infoText = d.name + " 强化成功，等级 +" + lv;
                        break;
                    case FAILED:
                        game.assets.playSfx("sfx_ui_error");
                        int streak = com.yunluhezi.maxcrit.save.ForgeSystem.streakOf(data, d.id);
                        infoText = "强化未成功（不掉级），连败 " + streak
                                + (streak >= com.yunluhezi.maxcrit.save.ForgeSystem.PITY_STREAK - 1 ? "，下次保底必成" : "");
                        break;
                    case INSUFFICIENT:
                        game.assets.playSfx("sfx_ui_error");
                        int cur = com.yunluhezi.maxcrit.save.ForgeSystem.levelOf(data, d.id);
                        infoText = "金币不足，需要 " + com.yunluhezi.maxcrit.save.ForgeSystem.costFor(cur) + " 金币";
                        break;
                    default:
                        infoText = "已达强化上限";
                }
            }
            return true;
        }

        // 槽位 → 卸下
        for (int s = 0; s < slotBoxes.size(); s++) {
            if (slotBoxes.get(s).contains(x, y)) {
                String cur = game.saveManager.data().equipped.get(MetaProgress.SLOTS[s]);
                if (cur != null) {
                    game.saveManager.data().equipped.remove(MetaProgress.SLOTS[s]);
                    game.saveManager.save();
                    infoText = "已卸下 " + SLOT_NAMES[s];
                }
                return true;
            }
        }

        // 列表 → 选中（已解锁直接穿戴）
        for (int i = 0; i < table.size(); i++) {
            Rectangle r = itemRect(i);
            boolean inView = r.y >= LIST_BOTTOM && r.y <= LIST_TOP;
            if (inView && r.contains(x, y)) {
                EquipDef d = table.get(i);
                selected = i;
                if (game.saveManager.data().unlockedEquips.contains(d.id, false)) {
                    game.saveManager.data().equipped.put(d.slot, d.id);
                    game.saveManager.save();
                    infoText = "已装备 " + d.name;
                } else {
                    infoText = "尚未解锁：" + d.name + "（通关关卡可获得）";
                }
                return true;
            }
        }
        return true;
    }

    @Override
    public boolean touchDragged(int screenX, int screenY, int pointer) {
        Vector2 w = Ui.touch(uiVp, screenX, screenY);
        float dy = w.y - lastDragY;
        lastDragY = w.y;
        // 仅在左列面板区域内拖动才滚动列表
        if (w.x >= 36 && w.x <= 416 && w.y >= LIST_BOTTOM && w.y <= LIST_TOP) {
            scrollY += dy;
            clampScroll();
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
