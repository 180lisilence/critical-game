package com.yunluhezi.maxcrit.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.ImageButton;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Align;
import com.yunluhezi.maxcrit.core.MaxCritGame;
import com.yunluhezi.maxcrit.util.Ui;
import com.yunluhezi.maxcrit.save.SaveManager;
import com.yunluhezi.maxcrit.save.SaveManager.SaveData;
import com.yunluhezi.maxcrit.update.UpdateDialog;
import com.yunluhezi.maxcrit.update.UpdateInfo;

/**
 * 主菜单：以成品 UI 稿为底板，叠加动态数据层（回溯印记、最高层数等）。
 */
public class MenuScreen extends BaseScreen {

    private final SpriteBatch batch;
    private final SaveManager save;
    private final UpdateDialog updateDialog = new UpdateDialog();

    private Rectangle btnStart, btnTalent, btnBag, btnTower, btnCheckUpdate, btnAch;
    private int hovered = -1;
    /** 手动检查时才把「已是最新/失败」弹成提示框；进入时静默后台检查。 */
    private boolean manualCheck = false;
    /** 返回键二次确认退出：第一次按置位并计时，窗口内再按才真正退出。 */
    private boolean backConfirm = false;
    private float backConfirmTimer = 0f;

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
        if (newly != null && !newly.isEmpty()) game.saveManager.save();
        checkUpdate(false);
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
        btnStart = new Rectangle(520, 250, 240, 78);
        btnTalent = new Rectangle(520, 160, 240, 68);
        btnBag = new Rectangle(300, 160, 200, 68);
        btnTower = new Rectangle(780, 160, 200, 68);
        // 右上角手动检查更新
        btnCheckUpdate = new Rectangle(1080, 30f, 170, 56f);
        btnAch = new Rectangle(1000, 160, 200, 68);
    }

    @Override
    public void show() {
        Gdx.input.setInputProcessor(this);
    }

    @Override
    public void render(float delta) {
        batch.setProjectionMatrix(uiVp.getCamera().combined);
        batch.begin();

        // 背景：优先用成品 UI 稿做底板
        com.badlogic.gdx.graphics.g2d.TextureRegion bg = game.assets.region("ui_screen_021");
        if (bg != null) {
            batch.setColor(1f, 1f, 1f, 1f);
            batch.draw(bg, 0, 0, 1280, 720);
        } else {
            batch.setColor(0.05f, 0.02f, 0.10f, 1f);
            Ui.rect(batch, 0, 0, 1280, 720);
        }

        // 标题
        com.badlogic.gdx.graphics.g2d.TextureRegion logo = game.assets.region("logo_banner");
        if (logo != null) {
            batch.setColor(1f, 1f, 1f, 1f);
            batch.draw(logo, 340, 470, 600, 220);
        } else {
            game.assets.font.getData().setScale(4f);
            game.assets.font.setColor(0.95f, 0.8f, 1f, 1f);
            game.assets.font.draw(batch, "重生之满级暴击", 0, 570, 1280, Align.center, false);
            game.assets.font.getData().setScale(1f);
        }

        // 按钮（半透明底板 + 文字，真实可点）
        drawButton(batch, btnStart, "开 始 游 戏", 0);
        drawButton(batch, btnTalent, "觉醒天赋", 1);
        drawButton(batch, btnBag, "神装背包", 2);
        drawButton(batch, btnTower, "无尽爬塔", 3);
        drawButton(batch, btnAch, "成就录", 5);
        drawButton(batch, btnCheckUpdate, "检查更新", 4);

        // 动态数据层
        SaveData d = save.data();
        game.assets.font.setColor(1f, 0.85f, 0.45f, 1f);
        game.assets.font.draw(batch, "回溯印记: " + d.echoMarks, 30f, 690f);
        game.assets.font.setColor(0.75f, 0.85f, 1f, 1f);
        game.assets.font.draw(batch, "最高层数: " + d.maxTowerFloor, 30f, 655f);
        game.assets.font.draw(batch, "历史最大暴击: " + (int) d.biggestCrit, 30f, 620f);

        game.assets.font.setColor(0.6f, 0.6f, 0.75f, 1f);
        game.assets.font.getData().setScale(0.85f);
        game.assets.font.draw(batch, "云麓盒子 · LibGDX", 0, 20f, 1280, Align.center, false);
        game.assets.font.getData().setScale(1f);

        // 更新弹窗盖在最上层
        updateDialog.render(batch, game.assets.font);

        // 二次确认退出提示
        if (backConfirm) {
            backConfirmTimer -= delta;
            if (backConfirmTimer <= 0f) backConfirm = false;
            game.assets.font.getData().setScale(1.4f);
            game.assets.font.setColor(1f, 0.9f, 0.6f, 1f);
            game.assets.font.draw(batch, "再按一次返回键退出游戏", 0, 90f, 1280, Align.center, false);
            game.assets.font.getData().setScale(1f);
        }

        batch.end();
    }

    private void drawButton(SpriteBatch batch, Rectangle r, String text, int id) {
        boolean hov = (id == hovered);
        batch.setColor(0.16f, 0.09f, 0.30f, hov ? 0.95f : 0.75f);
        Ui.rect(batch, r.x, r.y, r.width, r.height);
        batch.setColor(0.75f, 0.5f, 1f, hov ? 1f : 0.7f);
        Ui.rect(batch, r.x, r.y, r.width, 3f);
        Ui.rect(batch, r.x, r.y + r.height - 3f, r.width, 3f);
        game.assets.font.setColor(1f, 0.92f, 0.75f, 1f);
        game.assets.font.getData().setScale(1.6f);
        game.assets.font.draw(batch, text, r.x, r.y + r.height / 2f - 8f, r.width, Align.center, false);
        game.assets.font.getData().setScale(1f);
    }

    @Override
    public boolean onBackPressed() {
        // 更新弹窗可见时优先处理弹窗
        if (updateDialog.isVisible()) {
            UpdateDialog.State st = updateDialog.getState();
            boolean closable = st == UpdateDialog.State.INFO || st == UpdateDialog.State.FAILED
                    || (st == UpdateDialog.State.NOTICE && !updateDialog.isForce());
            // 下载中 / 安装完成 / 强制更新：返回键不允许关闭
            if (closable) updateDialog.hide();
            return true;
        }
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
        float x = Ui.toWorldX(uiVp, screenX);
        float y = Ui.toWorldY(uiVp, screenY);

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

        if (btnCheckUpdate.contains(x, y)) { checkUpdate(true); return true; }
        if (btnAch.contains(x, y)) { game.setScreen(new AchievementScreen(game)); return true; }
        if (btnStart.contains(x, y)) { startGame(); return true; }
        if (btnTalent.contains(x, y)) { game.setScreen(new TalentScreen(game)); return true; }
        if (btnBag.contains(x, y)) { game.setScreen(new BagScreen(game)); return true; }
        if (btnTower.contains(x, y)) { game.setScreen(new TowerScreen(game)); return true; }
        return false;
    }

    public boolean touchMoved(int screenX, int screenY) {
        float x = Ui.toWorldX(uiVp, screenX);
        float y = Ui.toWorldY(uiVp, screenY);
        return true;
    }

    private void startGame() {
        game.setScreen(new GameScreen(game, "mode_rift"));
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
