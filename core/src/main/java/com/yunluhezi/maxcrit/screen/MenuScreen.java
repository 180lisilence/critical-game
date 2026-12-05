package com.yunluhezi.maxcrit.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Align;
import com.yunluhezi.maxcrit.core.MaxCritGame;
import com.yunluhezi.maxcrit.save.SaveManager;
import com.yunluhezi.maxcrit.save.SaveManager.SaveData;
import com.yunluhezi.maxcrit.ui.NoticeDialog;
import com.yunluhezi.maxcrit.ui.SettingsDialog;
import com.yunluhezi.maxcrit.ui.UiKit;
import com.yunluhezi.maxcrit.update.UpdateDialog;
import com.yunluhezi.maxcrit.update.UpdateInfo;
import com.yunluhezi.maxcrit.util.Ui;

/**
 * 主菜单：以成品 UI 稿为底板，叠加分组数据徽章、图标子菜单与主行动按钮。
 */
public class MenuScreen extends BaseScreen {

    private final SpriteBatch batch;
    private final SaveManager save;
    private final UpdateDialog updateDialog = new UpdateDialog();
    private final NoticeDialog noticeDialog = new NoticeDialog();
    private SettingsDialog settingsDialog;

    private Rectangle btnStart, btnSettings, btnShop, btnCodex, btnRole, btnTask;
    /** 四个图标子菜单：天赋 / 背包 / 爬塔 / 成就。 */
    private final Rectangle[] iconBtns = new Rectangle[4];
    private static final String[] ICON_NAMES = {"icon_tree", "equip_amulet", "icon_tower", "icon_realm"};
    private static final String[] ICON_LABELS = {"天赋", "背包", "爬塔", "成就"};

    private int hovered = -1;
    /** 手动检查时才把「已是最新/失败」弹成提示框；进入时静默后台检查。 */
    private boolean manualCheck = false;
    /** 返回键二次确认退出：第一次按置位并计时，窗口内再按才真正退出。 */
    private boolean backConfirm = false;
    private float backConfirmTimer = 0f;

    /** 本次应用会话内是否已弹过公告 / 已做过后台更新检查；子屏返回菜单不再重复触发。 */
    private static boolean sessionNoticeShown = false;
    private static boolean sessionAutoChecked = false;

    public MenuScreen(MaxCritGame game) {
        super(game);
        this.batch = new SpriteBatch();
        this.save = game.saveManager;
        layout();
        // 旧存档回流补发成就与装备解锁；有新达成才落盘，避免无谓写档
        java.util.List<String> newly = com.yunluhezi.maxcrit.save.AchievementSystem.evaluate(
                game.saveManager.data(),
                game.assets.config.achievements,
                game.assets.config.unlocks);
        com.yunluhezi.maxcrit.save.RoleSystem.evaluate(
                game.saveManager.data(),
                com.yunluhezi.maxcrit.config.RoleDef.builtin());
        if (newly != null && !newly.isEmpty()) game.saveManager.save();
        settingsDialog = new SettingsDialog(save.data(), this::onSettingsCheck,
                this::onVolumeChanged, this::closeSettings);
        game.assets.setSfxVolume(save.data().sfxVolume);
        // 自动更新开关关闭时不做进入后台检查（手动「检查更新」始终可用）；每会话仅首次进菜单检查一次
        if (save.data().autoUpdate && !sessionAutoChecked) {
            checkUpdate(false);
            sessionAutoChecked = true;
        }
        // 公告开关关闭时不弹；每会话仅首次进菜单弹一次，子屏返回不再重复弹出
        if (save.data().showNotice && !sessionNoticeShown) {
            noticeDialog.show();
            sessionNoticeShown = true;
        }
    }

    /** 后台检查统一更新器；有新版弹出更新框。manual=true 时把最新/失败弹成轻提示。 */
    private void checkUpdate(boolean manual) {
        if (game.updateChecker == null) return;
        this.manualCheck = manual;
        game.updateChecker.check(new com.yunluhezi.maxcrit.update.UpdateChecker.Callback() {
            @Override public void onUpdateAvailable(UpdateInfo info) {
                updateDialog.showUpdate(info);
            }
            @Override public void onUpToDateOrUnavailable(String reason) {
                if (manualCheck) updateDialog.showInfo(reason);
            }
            @Override public void onDownloadProgress(float ratio, String state) {
                updateDialog.onDownloadProgress(ratio, state);
            }
            @Override public void onInstallLaunched(boolean ok, String message) {
                updateDialog.onInstallLaunched(ok, message);
            }
        });
    }

    private void layout() {
        // 主行动按钮：居中偏下，最华丽
        btnStart = new Rectangle(440, 168, 400, 92);
        // 右上角设置入口（替代原检查更新）
        btnSettings = new Rectangle(1080, 664, 170, 44);
        btnShop = new Rectangle(930, 664, 120, 44);
        btnCodex = new Rectangle(790, 664, 120, 44);
        btnRole = new Rectangle(650, 664, 120, 44);
        btnTask = new Rectangle(510, 664, 120, 44);

        // 子菜单图标行：四个等宽图标 + 间距，水平居中
        float size = 96f, gap = 24f;
        float total = 4 * size + 3 * gap;
        float startX = (1280f - total) / 2f;
        for (int i = 0; i < 4; i++) {
            iconBtns[i] = new Rectangle(startX + i * (size + gap), 296f, size, 132f);
        }
    }

    @Override
    public void show() {
        Gdx.input.setInputProcessor(this);
        game.assets.playMusic("bgm_menu", save.data().bgmVolume);
    }

    @Override
    public void render(float delta) {
        batch.setProjectionMatrix(uiVp.getCamera().combined);
        batch.begin();

        // 背景：优先用成品 UI 稿做底板
        TextureRegion bg = game.assets.region("ui_screen_021");
        if (bg != null) {
            batch.setColor(1f, 1f, 1f, 1f);
            batch.draw(bg, 0, 0, 1280, 720);
        } else {
            batch.setColor(0.05f, 0.02f, 0.10f, 1f);
            Ui.rect(batch, 0, 0, 1280, 720);
        }

        // 标题横幅
        TextureRegion logo = game.assets.region("logo_banner");
        if (logo != null) {
            batch.setColor(1f, 1f, 1f, 1f);
            batch.draw(logo, 381, 440, 518, 190);
        } else {
            UiKit.drawLabel(batch, game.assets.font, "重生之满级暴击", 0, 570, 1280,
                    Align.center, UiKit.FS_TITLE, UiKit.GOLD, true);
        }

        renderDataBadge();
        renderIconRow();

        // 主行动按钮
        UiKit.button(batch, btnStart, "开始游戏", game.assets.font, true, hovered == 0);
        // 角色 / 图鉴 / 商店 / 设置入口
        UiKit.chip(batch, btnTask, "任务", game.assets.font, hovered == 8);
        UiKit.chip(batch, btnRole, "角色", game.assets.font, hovered == 7);
        UiKit.chip(batch, btnCodex, "图鉴", game.assets.font, hovered == 6);
        UiKit.chip(batch, btnShop, "商店", game.assets.font, hovered == 5);
        UiKit.chip(batch, btnSettings, "设置", game.assets.font, hovered == 4);

        // 设置面板
        settingsDialog.render(batch, game.assets.font);

        // 更新弹窗盖在最上层
        updateDialog.render(batch, game.assets.font);

        // 更新公告盖在最前
        noticeDialog.render(batch, game.assets.font);

        // 二次确认退出提示
        if (backConfirm) {
            backConfirmTimer -= delta;
            if (backConfirmTimer <= 0f) backConfirm = false;
            UiKit.drawLabel(batch, game.assets.font, "再按一次返回键退出游戏", 0, 96, 1280,
                    Align.center, UiKit.FS_BIG, UiKit.GOLD, true);
        }

        batch.end();
    }

    /** 左上角分组数据徽章：回溯印记 / 最高层数 / 历史最大暴击。 */
    private void renderDataBadge() {
        SaveData d = save.data();
        UiKit.panel(batch, 30, 560, 280, 116, UiKit.PURPLE_SOFT);
        float x = 50f;
        UiKit.text(batch, game.assets.font, "回溯印记", x, 656, 100, Align.left,
                UiKit.FS_SMALL, UiKit.TEXT_DIM);
        UiKit.text(batch, game.assets.font, String.valueOf(d.echoMarks), 150, 656, 140,
                Align.right, UiKit.FS_SMALL, UiKit.GOLD);

        UiKit.text(batch, game.assets.font, "最高层数", x, 620, 100, Align.left,
                UiKit.FS_SMALL, UiKit.TEXT_DIM);
        UiKit.text(batch, game.assets.font, String.valueOf(d.maxTowerFloor), 150, 620, 140,
                Align.right, UiKit.FS_SMALL, new com.badlogic.gdx.graphics.Color(0.75f, 0.85f, 1f, 1f));

        UiKit.text(batch, game.assets.font, "最大暴击", x, 584, 100, Align.left,
                UiKit.FS_SMALL, UiKit.TEXT_DIM);
        UiKit.text(batch, game.assets.font, String.valueOf((int) d.biggestCrit), 150, 584, 140,
                Align.right, UiKit.FS_SMALL, UiKit.TEXT_LIGHT);
    }

    /** 子菜单图标行：图标底 + 图标 + 下方小字。 */
    private void renderIconRow() {
        for (int i = 0; i < 4; i++) {
            Rectangle r = iconBtns[i];
            boolean hov = (hovered == i + 1);
            float box = 96f;
            float bx = r.x, by = r.y + 28f;
            UiKit.panel(batch, bx, by, box, box, hov ? UiKit.GOLD_SOFT : UiKit.PURPLE_SOFT);

            TextureRegion icon = game.assets.region(ICON_NAMES[i]);
            if (icon != null) {
                float is = 68f;
                batch.setColor(1f, 1f, 1f, 1f);
                batch.draw(icon, bx + (box - is) / 2f, by + (box - is) / 2f, is, is);
            }
            UiKit.drawLabel(batch, game.assets.font, ICON_LABELS[i], r.x, r.y + 6f, r.width,
                    Align.center, UiKit.FS_SMALL, UiKit.TEXT_LIGHT, true);
        }
    }

    @Override
    public boolean onBackPressed() {
        // 更新公告可见时优先关闭
        if (noticeDialog.visible) { noticeDialog.hide(); return true; }
        // 更新弹窗可见时优先处理弹窗
        if (updateDialog.isVisible()) {
            UpdateDialog.State st = updateDialog.getState();
            boolean closable = st == UpdateDialog.State.INFO || st == UpdateDialog.State.FAILED
                    || (st == UpdateDialog.State.NOTICE && !updateDialog.isForce());
            // 下载中 / 安装完成 / 强制更新：返回键不允许关闭
            if (closable) updateDialog.hide();
            return true;
        }
        // 设置面板可见时优先关闭
        if (settingsDialog.visible) { settingsDialog.hide(); return true; }
        // 主菜单二次确认退出
        if (backConfirm) {
            Gdx.app.exit();
            return true;
        }
        backConfirm = true;
        backConfirmTimer = 2f;
        return true;
    }

    @Override
    public boolean touchDown(int screenX, int screenY, int pointer, int button) {
        Vector2 w = Ui.touch(uiVp, screenX, screenY);
        float x = w.x, y = w.y;

        // 更新公告最优先拦截
        if (noticeDialog.visible) {
            noticeDialog.touchDown(x, y);
            return true;
        }

        // 更新弹窗优先拦截
        if (updateDialog.isVisible()) {
            int act = updateDialog.touchDown(x, y);
            if (act == 0) {
                if (updateDialog.getState() == UpdateDialog.State.NOTICE) {
                    startDownload();
                } else if (updateDialog.getState() == UpdateDialog.State.FAILED) {
                    startDownload();
                }
            }
            // 稍后 / INFO 关闭按钮关闭弹窗
            if (act == 1) updateDialog.hide();
            return true;
        }

        if (settingsDialog.visible) { settingsDialog.touchDown(x, y); return true; }

        if (btnTask.contains(x, y)) { game.assets.playSfx("sfx_ui_click"); game.setScreen(new DailyRankScreen(game)); return true; }
        if (btnRole.contains(x, y)) { game.assets.playSfx("sfx_ui_click"); game.setScreen(new RoleScreen(game)); return true; }
        if (btnCodex.contains(x, y)) { game.assets.playSfx("sfx_ui_click"); game.setScreen(new CollectionScreen(game)); return true; }
        if (btnShop.contains(x, y)) { game.assets.playSfx("sfx_ui_click"); game.setScreen(new ShopScreen(game)); return true; }
        if (btnSettings.contains(x, y)) { game.assets.playSfx("sfx_ui_click"); settingsDialog.show(); return true; }
        if (btnStart.contains(x, y)) { game.assets.playSfx("sfx_ui_confirm"); startGame(); return true; }
        for (int i = 0; i < 4; i++) {
            if (iconBtns[i].contains(x, y)) {
                game.assets.playSfx("sfx_ui_click");
                switch (i) {
                    case 0: game.setScreen(new TalentScreen(game)); break;
                    case 1: game.setScreen(new BagScreen(game)); break;
                    case 2: game.setScreen(new TowerScreen(game)); break;
                    default: game.setScreen(new AchievementScreen(game)); break;
                }
                return true;
            }
        }
        return false;
    }

    public boolean touchMoved(int screenX, int screenY) {
        Vector2 w = Ui.touch(uiVp, screenX, screenY);
        float x = w.x, y = w.y;
        hovered = -1;
        if (btnStart.contains(x, y)) hovered = 0;
        else if (btnTask.contains(x, y)) hovered = 8;
        else if (btnRole.contains(x, y)) hovered = 7;
        else if (btnCodex.contains(x, y)) hovered = 6;
        else if (btnShop.contains(x, y)) hovered = 5;
        else if (btnSettings.contains(x, y)) hovered = 4;
        else {
            for (int i = 0; i < 4; i++) if (iconBtns[i].contains(x, y)) hovered = i + 1;
        }
        return true;
    }

    private void startGame() {
        game.setScreen(new GameScreen(game, "mode_rift"));
    }

    /** 设置面板「检查更新」：先关面板，再手动触发检查。 */
    private void onSettingsCheck() {
        settingsDialog.hide();
        checkUpdate(true);
    }

    /** 设置面板音量回调：实时应用 BGM 并落盘。 */
    private void onVolumeChanged() {
        game.assets.applyBgmVolume(game.saveManager.data().bgmVolume);
        game.assets.setSfxVolume(game.saveManager.data().sfxVolume);
        game.saveManager.save();
    }

    private void closeSettings() {
        settingsDialog.hide();
    }

    /** 开始下载当前更新条目。 */
    private void startDownload() {
        UpdateInfo info = updateDialog.getInfo();
        if (game.updateChecker == null || info == null) return;
        game.updateChecker.downloadAndInstall(info, new com.yunluhezi.maxcrit.update.UpdateChecker.Callback() {
            @Override public void onUpdateAvailable(UpdateInfo i) { }
            @Override public void onUpToDateOrUnavailable(String reason) { }
            @Override public void onDownloadProgress(float ratio, String state) {
                updateDialog.onDownloadProgress(ratio, state);
            }
            @Override public void onInstallLaunched(boolean ok, String message) {
                updateDialog.onInstallLaunched(ok, message);
            }
        });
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
