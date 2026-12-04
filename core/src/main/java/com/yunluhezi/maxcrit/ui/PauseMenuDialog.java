package com.yunluhezi.maxcrit.ui;

import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Align;
import com.yunluhezi.maxcrit.save.SaveManager.SaveData;
import com.yunluhezi.maxcrit.util.Colors;
import com.yunluhezi.maxcrit.util.Ui;

/**
 * 对局暂停 / 设置面板：对局中按系统返回键弹出。
 * 提供音乐/音效音量调节、继续游戏、退出本局回主菜单。
 * 平台无关，SpriteBatch + 位图字体，与现有弹窗同风格。
 */
public class PauseMenuDialog {

    /** 命中动作：继续游戏。 */
    public static final int ACT_RESUME = 0;
    /** 命中动作：退出本局。 */
    public static final int ACT_QUIT = 1;

    private static final float W = 640f;
    private static final float H = 470f;
    private static final float X = (1280f - W) / 2f;
    private static final float Y = (720f - H) / 2f;

    private final SaveData data;
    private final Runnable onResume;
    private final Runnable onQuit;
    private final Runnable onVolumeChanged;

    public boolean visible = false;

    // 控件命中区
    private final Rectangle bgmMinus = new Rectangle();
    private final Rectangle bgmPlus = new Rectangle();
    private final Rectangle sfxMinus = new Rectangle();
    private final Rectangle sfxPlus = new Rectangle();
    private final Rectangle btnResume = new Rectangle();
    private final Rectangle btnQuit = new Rectangle();

    public PauseMenuDialog(SaveData data, Runnable onResume, Runnable onQuit,
                           Runnable onVolumeChanged) {
        this.data = data;
        this.onResume = onResume;
        this.onQuit = onQuit;
        this.onVolumeChanged = onVolumeChanged;
        layout();
    }

    private void layout() {
        float btnW = 72f, btnH = 52f;
        // 音量行：标签在左，[－] 数值 [＋] 在右
        float row1 = Y + H - 180f;
        float row2 = Y + H - 250f;
        float minusX = X + W - 250f;
        float plusX = X + W - 110f;
        bgmMinus.set(minusX, row1, btnW, btnH);
        bgmPlus.set(plusX, row1, btnW, btnH);
        sfxMinus.set(minusX, row2, btnW, btnH);
        sfxPlus.set(plusX, row2, btnW, btnH);

        float bigW = 260f, bigH = 64f, gap = 30f;
        float bx = (1280f - bigW * 2 - gap) / 2f;
        btnResume.set(bx, Y + 70f, bigW, bigH);
        btnQuit.set(bx + bigW + gap, Y + 70f, bigW, bigH);
    }

    public void show() {
        visible = true;
    }

    public void hide() {
        visible = false;
    }

    /**
     * 命中判定并执行对应动作。返回 ACT_RESUME / ACT_QUIT，未命中返回 -1。
     * 音量调节在内部直接改存档并回调落盘。
     */
    public int touchDown(float x, float y) {
        if (!visible) return -1;
        if (bgmMinus.contains(x, y)) { stepVolume(true, -1); return -1; }
        if (bgmPlus.contains(x, y)) { stepVolume(true, 1); return -1; }
        if (sfxMinus.contains(x, y)) { stepVolume(false, -1); return -1; }
        if (sfxPlus.contains(x, y)) { stepVolume(false, 1); return -1; }
        if (btnResume.contains(x, y)) return ACT_RESUME;
        if (btnQuit.contains(x, y)) return ACT_QUIT;
        return -1;
    }

    private void stepVolume(boolean bgm, int dir) {
        float v = bgm ? data.bgmVolume : data.sfxVolume;
        v = Math.round((v + dir * 0.1f) * 10f) / 10f;
        v = Math.max(0f, Math.min(1f, v));
        if (bgm) data.bgmVolume = v; else data.sfxVolume = v;
        if (onVolumeChanged != null) onVolumeChanged.run();
    }

    public void render(SpriteBatch batch, BitmapFont font) {
        if (!visible) return;

        // 遮罩
        batch.setColor(0.02f, 0.01f, 0.06f, 0.82f);
        Ui.rect(batch, 0, 0, 1280, 720);

        // 面板
        batch.setColor(0.10f, 0.06f, 0.20f, 0.97f);
        Ui.rect(batch, X, Y, W, H);
        batch.setColor(0.75f, 0.5f, 1f, 0.9f);
        Ui.rect(batch, X, Y + H - 4f, W, 4f);
        Ui.rect(batch, X, Y, W, 4f);
        Ui.rect(batch, X, Y, 4f, H);
        Ui.rect(batch, X + W - 4f, Y, 4f, H);

        // 标题
        font.getData().setScale(2.0f);
        font.setColor(0.95f, 0.85f, 1f, 1f);
        font.draw(batch, "暂 停", X, Y + H - 70f, W, Align.center, false);
        font.getData().setScale(1f);

        // 音量行
        drawVolumeRow(batch, font, "音乐音量", data.bgmVolume, bgmMinus, bgmPlus, Y + H - 180f);
        drawVolumeRow(batch, font, "音效音量", data.sfxVolume, sfxMinus, sfxPlus, Y + H - 250f);

        // 按钮
        drawButton(batch, font, btnResume, "继续游戏", true);
        drawButton(batch, font, btnQuit, "退出本局", false);

        batch.setColor(com.badlogic.gdx.graphics.Color.WHITE);
    }

    private void drawVolumeRow(SpriteBatch batch, BitmapFont font, String label, float value,
                               Rectangle minus, Rectangle plus, float rowY) {
        font.setColor(0.9f, 0.9f, 0.95f, 1f);
        font.getData().setScale(1.0f);
        font.draw(batch, label, X + 50f, rowY + 18f, 150f, Align.left, false);

        // 数值
        font.setColor(1f, 0.9f, 0.6f, 1f);
        font.draw(batch, (int) (value * 100) + "%", minus.x - 100f, rowY + 18f, 90f, Align.center, false);

        drawMiniButton(batch, font, minus, "－");
        drawMiniButton(batch, font, plus, "＋");
        font.getData().setScale(1f);
    }

    private void drawMiniButton(SpriteBatch batch, BitmapFont font, Rectangle r, String text) {
        batch.setColor(0.18f, 0.12f, 0.32f, 0.95f);
        Ui.rect(batch, r.x, r.y, r.width, r.height);
        batch.setColor(0.7f, 0.5f, 1f, 0.85f);
        Ui.rect(batch, r.x, r.y, r.width, 2f);
        font.setColor(1f, 0.92f, 0.75f, 1f);
        font.getData().setScale(1.4f);
        font.draw(batch, text, r.x, r.y + 16f, r.width, Align.center, false);
        font.getData().setScale(1f);
    }

    private void drawButton(SpriteBatch batch, BitmapFont font, Rectangle r, String text, boolean primary) {
        batch.setColor(Colors.pick(primary,
                Colors.of(0.22f, 0.12f, 0.38f, 0.95f),
                Colors.of(0.14f, 0.10f, 0.24f, 0.85f)));
        Ui.rect(batch, r.x, r.y, r.width, r.height);
        batch.setColor(Colors.pick(primary,
                Colors.of(0.8f, 0.6f, 1f, 1f),
                Colors.of(0.5f, 0.45f, 0.65f, 0.8f)));
        Ui.rect(batch, r.x, r.y, r.width, 3f);
        font.setColor(1f, 0.92f, 0.75f, 1f);
        font.getData().setScale(1.4f);
        font.draw(batch, text, r.x, r.y + r.height / 2f - 8f, r.width, Align.center, false);
        font.getData().setScale(1f);
    }
}
