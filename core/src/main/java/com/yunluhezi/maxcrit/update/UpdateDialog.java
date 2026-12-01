package com.yunluhezi.maxcrit.update;

import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Align;
import com.yunluhezi.maxcrit.util.Ui;

/**
 * 更新提示弹窗（平台无关，走 SpriteBatch + 位图字体，与现有 UI 同风格）。
 *
 * 状态机：
 *  NOTICE   有新版，展示版本号/更新说明，按钮「立即更新 / 稍后」（强制更新无稍后）
 *  DOWNLOAD 下载中，展示进度条与状态文字
 *  DONE     已拉起安装器；失败时可重试
 *
 * 坐标固定 1280×720 UI 视口，由外层 Screen 在 uiVp 投影下绘制与命中。
 */
public class UpdateDialog {

    public enum State { HIDDEN, NOTICE, DOWNLOAD, DONE, FAILED, INFO }

    private State state = State.HIDDEN;
    private UpdateInfo info;

    private float progress;
    private String statusText = "";
    private String failMessage = "";
    private String infoMessage = "";

    // 布局
    private static final float W = 720f;
    private static final float H = 460f;
    private final float x = (1280f - W) / 2f;
    private final float y = (720f - H) / 2f;

    private final Rectangle btnOk = new Rectangle();
    private final Rectangle btnLater = new Rectangle();

    /** 由检查器回调填入。 */
    public void showUpdate(UpdateInfo info) {
        this.info = info;
        this.state = State.NOTICE;
        this.progress = 0f;
        this.failMessage = "";
        layoutButtons();
    }

    public void onDownloadProgress(float ratio, String state) {
        this.state = State.DOWNLOAD;
        this.progress = Math.max(0f, Math.min(1f, ratio));
        this.statusText = state;
    }

    public void onInstallLaunched(boolean ok, String message) {
        if (ok) {
            this.state = State.DONE;
            this.statusText = message;
        } else {
            this.state = State.FAILED;
            this.failMessage = message;
        }
    }

    /** 轻提示（已是最新 / 检查失败），仅一个关闭按钮。 */
    public void showInfo(String message) {
        this.state = State.INFO;
        this.infoMessage = message;
        layoutButtons();
    }

    public boolean isVisible() {
        return state != State.HIDDEN;
    }

    public boolean isForce() {
        return info != null && info.force;
    }

    private void layoutButtons() {
        float bw = 200f, bh = 64f, gap = 30f;
        float total = bw * 2 + gap;
        float bx = (1280f - total) / 2f;
        float by = y + 56f;
        btnOk.set(bx, by, bw, bh);
        btnLater.set(bx + bw + gap, by, bw, bh);
    }

    /** 点击命中：返回 0=确认更新/重试，1=稍后，-1=未命中。强制更新时稍后不可点。 */
    public int touchDown(float px, float py) {
        if (state == State.HIDDEN) return -1;
        if (state == State.NOTICE) {
            if (btnOk.contains(px, py)) return 0;
            if (!isForce() && btnLater.contains(px, py)) return 1;
            return -1;
        }
        if (state == State.FAILED) {
            if (btnOk.contains(px, py)) return 0;
            return -1;
        }
        if (state == State.INFO) {
            if (btnOk.contains(px, py)) return 1;
            return -1;
        }
        return -1;
    }

    public State getState() {
        return state;
    }

    public UpdateInfo getInfo() {
        return info;
    }

    public void hide() {
        state = State.HIDDEN;
    }

    // ===================== 绘制 =====================

    public void render(SpriteBatch batch, BitmapFont font) {
        if (state == State.HIDDEN) return;

        // 遮罩
        batch.setColor(0.02f, 0.01f, 0.06f, 0.82f);
        Ui.rect(batch, 0, 0, 1280, 720);

        // 面板
        batch.setColor(0.10f, 0.06f, 0.20f, 0.97f);
        Ui.rect(batch, x, y, W, H);
        batch.setColor(0.75f, 0.5f, 1f, 0.9f);
        Ui.rect(batch, x, y + H - 4f, W, 4f);
        Ui.rect(batch, x, y, W, 4f);
        Ui.rect(batch, x, y, 4f, H);
        Ui.rect(batch, x + W - 4f, y, 4f, H);

        // 标题
        font.getData().setScale(2.0f);
        font.setColor(0.95f, 0.85f, 1f, 1f);
        String title = state == State.DOWNLOAD ? "正在更新"
                : state == State.DONE ? "安装准备完成"
                : state == State.FAILED ? "更新失败"
                : state == State.INFO ? "检查更新" : "发现新版本";
        font.draw(batch, title, x, y + H - 70f, W, Align.center, false);
        font.getData().setScale(1f);

        float textY = y + H - 130f;

        if (info != null && state != State.DOWNLOAD) {
            font.setColor(1f, 0.9f, 0.6f, 1f);
            font.getData().setScale(1.3f);
            font.draw(batch, "新版本 " + info.versionName + "（code " + info.versionCode + "）",
                    x, textY, W, Align.center, false);
            font.getData().setScale(1f);
            textY -= 44f;
        }

        if (state == State.NOTICE) {
            font.setColor(0.9f, 0.9f, 0.95f, 1f);
            String notes = info != null ? info.notes : "";
            if (notes.isEmpty()) notes = "更新到最新版本，体验优化与问题修复。";
            font.draw(batch, notes, x + 40f, textY, W - 80f, Align.center, true);

            // 按钮
            drawButton(batch, font, btnOk, "立即更新", true);
            if (!isForce()) drawButton(batch, font, btnLater, "稍后", false);
            else {
                font.setColor(1f, 0.6f, 0.55f, 1f);
                font.draw(batch, "本次为强制更新，需更新后继续使用",
                        x, y + 120f, W, Align.center, false);
            }
        } else if (state == State.DOWNLOAD) {
            // 进度条
            float barW = W - 100f, barH = 26f;
            float bx = x + 50f, by = y + 170f;
            batch.setColor(0.12f, 0.09f, 0.20f, 0.95f);
            Ui.rect(batch, bx, by, barW, barH);
            batch.setColor(0.55f, 0.85f, 1f, 0.95f);
            Ui.rect(batch, bx, by, barW * progress, barH);
            font.setColor(1f, 0.95f, 0.7f, 1f);
            font.draw(batch, (int) (progress * 100) + "%", bx, by + 34f, barW, Align.center, false);
            font.setColor(0.8f, 0.85f, 1f, 1f);
            font.draw(batch, statusText, x, y + 110f, W, Align.center, false);
        } else if (state == State.DONE) {
            font.setColor(0.8f, 1f, 0.85f, 1f);
            font.draw(batch, statusText, x, y + 180f, W, Align.center, false);
            font.setColor(0.7f, 0.75f, 0.9f, 1f);
            font.draw(batch, "请在系统安装器中确认安装", x, y + 140f, W, Align.center, false);
        } else if (state == State.FAILED) {
            font.setColor(1f, 0.6f, 0.55f, 1f);
            font.draw(batch, failMessage, x + 40f, y + 180f, W - 80f, Align.center, true);
            drawButton(batch, font, btnOk, "重试", true);
        } else if (state == State.INFO) {
            font.setColor(0.85f, 0.9f, 1f, 1f);
            font.draw(batch, infoMessage, x + 40f, y + 180f, W - 80f, Align.center, true);
            drawButton(batch, font, btnOk, "关 闭", true);
        }

        batch.setColor(com.badlogic.gdx.graphics.Color.WHITE);
    }

    private void drawButton(SpriteBatch batch, BitmapFont font, Rectangle r, String text, boolean primary) {
        batch.setColor(com.yunluhezi.maxcrit.util.Colors.pick(primary,
                com.yunluhezi.maxcrit.util.Colors.of(0.22f, 0.12f, 0.38f, 0.95f),
                com.yunluhezi.maxcrit.util.Colors.of(0.14f, 0.10f, 0.24f, 0.85f)));
        Ui.rect(batch, r.x, r.y, r.width, r.height);
        batch.setColor(com.yunluhezi.maxcrit.util.Colors.pick(primary,
                com.yunluhezi.maxcrit.util.Colors.of(0.8f, 0.6f, 1f, 1f),
                com.yunluhezi.maxcrit.util.Colors.of(0.5f, 0.45f, 0.65f, 0.8f)));
        Ui.rect(batch, r.x, r.y, r.width, 3f);
        font.setColor(1f, 0.92f, 0.75f, 1f);
        font.getData().setScale(1.4f);
        font.draw(batch, text, r.x, r.y + r.height / 2f - 8f, r.width, Align.center, false);
        font.getData().setScale(1f);
    }
}
