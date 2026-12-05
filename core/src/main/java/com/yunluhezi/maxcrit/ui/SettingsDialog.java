package com.yunluhezi.maxcrit.ui;

import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Align;
import com.yunluhezi.maxcrit.save.SaveManager.SaveData;
import com.yunluhezi.maxcrit.util.Colors;
import com.yunluhezi.maxcrit.util.Ui;

/**
 * 主菜单设置面板：检查更新入口 + 音乐/音效音量调节。
 * 平台无关，SpriteBatch + 位图字体，与暂停面板同风格。
 */
public class SettingsDialog {

    private static final float W = 560f;
    private static final float H = 660f;
    private static final float X = (1280f - W) / 2f;
    private static final float Y = (720f - H) / 2f;

    private static final String[] QUALITY_NAMES = {"低", "中", "高"};
    private static final String[] STICK_NAMES = {"0.7×", "1.0×", "1.3×"};
    private static final float[] STICK_VALUES = {0.7f, 1.0f, 1.3f};

    private final SaveData data;
    private final Runnable onCheckUpdate;
    private final Runnable onVolumeChanged;
    private final Runnable onClose;

    public boolean visible = false;

    // 控件命中区
    private final Rectangle btnCheck = new Rectangle();
    private final Rectangle bgmMinus = new Rectangle();
    private final Rectangle bgmPlus = new Rectangle();
    private final Rectangle sfxMinus = new Rectangle();
    private final Rectangle sfxPlus = new Rectangle();
    private final Rectangle btnQuality = new Rectangle();
    private final Rectangle btnStick = new Rectangle();
    private final Rectangle swNotice = new Rectangle();
    private final Rectangle swAutoUpdate = new Rectangle();
    private final Rectangle swSkipWarning = new Rectangle();
    private final Rectangle btnClose = new Rectangle();

    public SettingsDialog(SaveData data, Runnable onCheckUpdate,
                          Runnable onVolumeChanged, Runnable onClose) {
        this.data = data;
        this.onCheckUpdate = onCheckUpdate;
        this.onVolumeChanged = onVolumeChanged;
        this.onClose = onClose;
        layout();
    }

    private void layout() {
        // 检查更新整行按钮
        btnCheck.set(X + 50f, Y + H - 140f, W - 100f, 54f);

        // 音量行：标签在左，[－] 数值 [＋] 在右
        float btnW = 72f, btnH = 48f;
        float row1 = Y + H - 206f;
        float row2 = Y + H - 262f;
        float minusX = X + W - 206f;
        float plusX = X + W - 122f;
        bgmMinus.set(minusX, row1, btnW, btnH);
        bgmPlus.set(plusX, row1, btnW, btnH);
        sfxMinus.set(minusX, row2, btnW, btnH);
        sfxPlus.set(plusX, row2, btnW, btnH);

        // 画质 / 灵敏度整行循环按钮
        btnQuality.set(X + 50f, Y + H - 320f, W - 100f, 48f);
        btnStick.set(X + 50f, Y + H - 376f, W - 100f, 48f);

        // 开关行：公告 / 自动更新 / 跳过开屏提示
        swNotice.set(X + 50f, Y + H - 432f, W - 100f, 48f);
        swAutoUpdate.set(X + 50f, Y + H - 488f, W - 100f, 48f);
        swSkipWarning.set(X + 50f, Y + H - 544f, W - 100f, 48f);

        // 底部关闭
        btnClose.set((1280f - 260f) / 2f, Y + 26f, 260f, 56f);
    }

    public void show() {
        visible = true;
    }

    public void hide() {
        visible = false;
    }

    /** 命中判定：音量在内部直接改存档并回调；检查更新/关闭走外部回调。 */
    public void touchDown(float x, float y) {
        if (!visible) return;
        if (btnCheck.contains(x, y)) { if (onCheckUpdate != null) onCheckUpdate.run(); return; }
        if (bgmMinus.contains(x, y)) { stepVolume(true, -1); return; }
        if (bgmPlus.contains(x, y)) { stepVolume(true, 1); return; }
        if (sfxMinus.contains(x, y)) { stepVolume(false, -1); return; }
        if (sfxPlus.contains(x, y)) { stepVolume(false, 1); return; }
        if (btnQuality.contains(x, y)) { cycleQuality(); return; }
        if (btnStick.contains(x, y)) { cycleStick(); return; }
        if (swNotice.contains(x, y)) { data.showNotice = !data.showNotice; onChanged(); return; }
        if (swAutoUpdate.contains(x, y)) { data.autoUpdate = !data.autoUpdate; onChanged(); return; }
        if (swSkipWarning.contains(x, y)) { data.skipWarning = !data.skipWarning; onChanged(); return; }
        if (btnClose.contains(x, y)) { if (onClose != null) onClose.run(); }
    }

    private void stepVolume(boolean bgm, int dir) {
        float v = bgm ? data.bgmVolume : data.sfxVolume;
        v = Math.round((v + dir * 0.1f) * 10f) / 10f;
        v = Math.max(0f, Math.min(1f, v));
        if (bgm) data.bgmVolume = v; else data.sfxVolume = v;
        onChanged();
    }

    /** 画质档位在 低/中/高 之间循环。 */
    private void cycleQuality() {
        data.qualityPreset = (data.qualityPreset + 1) % QUALITY_NAMES.length;
        onChanged();
    }

    /** 摇杆灵敏度在 0.7 / 1.0 / 1.3 之间循环。 */
    private void cycleStick() {
        int idx = 0;
        for (int i = 0; i < STICK_VALUES.length; i++) {
            if (Math.abs(STICK_VALUES[i] - data.stickSensitivity) < 0.01f) { idx = i; break; }
        }
        idx = (idx + 1) % STICK_VALUES.length;
        data.stickSensitivity = STICK_VALUES[idx];
        onChanged();
    }

    /** 任何设置改动：应用音量并落盘。 */
    private void onChanged() {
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
        font.draw(batch, "设 置", X, Y + H - 70f, W, Align.center, false);
        font.getData().setScale(1f);

        // 检查更新按钮
        drawButton(batch, font, btnCheck, "检查更新", true);

        // 音量行
        drawVolumeRow(batch, font, "音乐音量", data.bgmVolume, bgmMinus, bgmPlus, Y + H - 206f);
        drawVolumeRow(batch, font, "音效音量", data.sfxVolume, sfxMinus, sfxPlus, Y + H - 262f);

        // 画质 / 灵敏度循环行
        int q = Math.max(0, Math.min(QUALITY_NAMES.length - 1, data.qualityPreset));
        drawCycleRow(batch, font, btnQuality, "画质档位", QUALITY_NAMES[q]);
        int stickIdx = 1;
        for (int i = 0; i < STICK_VALUES.length; i++) {
            if (Math.abs(STICK_VALUES[i] - data.stickSensitivity) < 0.01f) { stickIdx = i; break; }
        }
        drawCycleRow(batch, font, btnStick, "摇杆灵敏度", STICK_NAMES[stickIdx]);

        // 开关行：公告 / 自动更新 / 跳过开屏提示
        drawSwitchRow(batch, font, swNotice, "更新公告", data.showNotice);
        drawSwitchRow(batch, font, swAutoUpdate, "自动更新", data.autoUpdate);
        drawSwitchRow(batch, font, swSkipWarning, "跳过开屏提示", data.skipWarning);

        // 关闭按钮
        drawButton(batch, font, btnClose, "返 回", false);

        batch.setColor(com.badlogic.gdx.graphics.Color.WHITE);
    }

    private void drawVolumeRow(SpriteBatch batch, BitmapFont font, String label, float value,
                                Rectangle minus, Rectangle plus, float rowY) {
        font.setColor(0.9f, 0.9f, 0.95f, 1f);
        font.getData().setScale(0.9f);
        font.draw(batch, label, X + 50f, rowY + 18f, 180f, Align.left, false);

        font.setColor(1f, 0.9f, 0.6f, 1f);
        font.getData().setScale(0.95f);
        font.draw(batch, (int) (value * 100) + "%", minus.x - 100f, rowY + 18f, 88f, Align.right, false);

        drawMiniButton(batch, font, minus, "－");
        drawMiniButton(batch, font, plus, "＋");
        font.getData().setScale(1f);
    }

    private void drawCycleRow(SpriteBatch batch, BitmapFont font, Rectangle r, String label, String value) {
        batch.setColor(0.18f, 0.12f, 0.32f, 0.95f);
        Ui.rect(batch, r.x, r.y, r.width, r.height);
        batch.setColor(0.7f, 0.5f, 1f, 0.85f);
        Ui.rect(batch, r.x, r.y, r.width, 2f);
        font.setColor(0.9f, 0.9f, 0.95f, 1f);
        font.getData().setScale(0.9f);
        font.draw(batch, label, r.x + 24f, r.y + 18f, 210f, Align.left, false);
        font.setColor(1f, 0.9f, 0.6f, 1f);
        font.getData().setScale(1.0f);
        font.draw(batch, value, r.x + r.width - 140f, r.y + 18f, 116f, Align.right, false);
        font.getData().setScale(1f);
    }

    /** 开关行：左侧标签，右侧「开/关」状态块。 */
    private void drawSwitchRow(SpriteBatch batch, BitmapFont font, Rectangle r, String label, boolean on) {
        batch.setColor(0.18f, 0.12f, 0.32f, 0.95f);
        Ui.rect(batch, r.x, r.y, r.width, r.height);
        batch.setColor(0.7f, 0.5f, 1f, 0.85f);
        Ui.rect(batch, r.x, r.y, r.width, 2f);
        font.setColor(0.9f, 0.9f, 0.95f, 1f);
        font.getData().setScale(1.0f);
        font.draw(batch, label, r.x + 24f, r.y + 18f, 260f, Align.left, false);

        // 右侧状态块
        float swW = 96f, swH = 36f;
        float swX = r.x + r.width - swW - 18f;
        float swY = r.y + (r.height - swH) / 2f;
        batch.setColor(on ? new com.badlogic.gdx.graphics.Color(0.22f, 0.42f, 0.26f, 0.95f)
                          : new com.badlogic.gdx.graphics.Color(0.30f, 0.16f, 0.20f, 0.95f));
        Ui.rect(batch, swX, swY, swW, swH);
        batch.setColor(on ? new com.badlogic.gdx.graphics.Color(0.55f, 0.95f, 0.65f, 1f)
                          : new com.badlogic.gdx.graphics.Color(0.85f, 0.55f, 0.55f, 1f));
        Ui.rect(batch, swX, swY + swH - 2f, swW, 2f);
        font.setColor(on ? new com.badlogic.gdx.graphics.Color(0.72f, 1f, 0.78f, 1f)
                          : new com.badlogic.gdx.graphics.Color(0.95f, 0.72f, 0.72f, 1f));
        font.getData().setScale(1.1f);
        font.draw(batch, on ? "开" : "关", swX, swY + swH / 2f - 6f, swW, Align.center, false);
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
