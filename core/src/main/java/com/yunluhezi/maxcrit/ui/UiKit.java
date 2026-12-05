package com.yunluhezi.maxcrit.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Align;
import com.yunluhezi.maxcrit.util.Ui;

/**
 * 公共 UI 组件：魔幻紫金风格的描边面板、按钮、徽章、稀有度配色与带投影文字。
 *
 * 设计分辨率固定 1280x720（与各 Screen 的 uiVp 一致）。
 * 不依赖 NinePatch 切图：1x1 白纹拼出底板 + 四边描边 + 顶部高光，保持单次合批。
 * 实时高斯模糊不可用，「毛玻璃」以半透明深紫底板近似。
 */
public final class UiKit {

    private UiKit() {}

    // ---------- 字号层级 ----------
    public static final float FS_TITLE = 2.4f;
    public static final float FS_HEADER = 1.8f;
    public static final float FS_BIG = 1.6f;
    public static final float FS_BODY = 1.1f;
    public static final float FS_SMALL = 0.85f;

    // ---------- 基础配色 ----------
    public static final Color GOLD = new Color(0.94f, 0.76f, 0.42f, 1f);
    public static final Color GOLD_SOFT = new Color(0.94f, 0.76f, 0.42f, 0.7f);
    public static final Color PURPLE = new Color(0.62f, 0.45f, 0.92f, 1f);
    public static final Color PURPLE_SOFT = new Color(0.62f, 0.45f, 0.92f, 0.55f);
    public static final Color TEXT_LIGHT = new Color(0.95f, 0.93f, 1f, 1f);
    public static final Color TEXT_DIM = new Color(0.72f, 0.72f, 0.82f, 1f);
    public static final Color PANEL_FILL = new Color(0.10f, 0.06f, 0.20f, 0.72f);
    public static final Color PANEL_FILL_SOLID = new Color(0.12f, 0.07f, 0.24f, 0.92f);

    /** 7 档稀有度颜色：0凡品 1精良 2稀有 3史诗 4传世 5神域 6神话。 */
    public static Color qualityColor(int q) {
        switch (Math.max(0, Math.min(6, q))) {
            case 1: return new Color(0.60f, 0.95f, 0.65f, 1f);
            case 2: return new Color(0.55f, 0.80f, 1.00f, 1f);
            case 3: return new Color(0.80f, 0.60f, 1.00f, 1f);
            case 4: return new Color(1.00f, 0.85f, 0.50f, 1f);
            case 5: return new Color(0.60f, 1.00f, 0.95f, 1f);
            case 6: return new Color(1.00f, 0.55f, 0.40f, 1f);
            default: return new Color(0.75f, 0.75f, 0.80f, 1f);
        }
    }

    // ---------- 面板 ----------

    /** 半透明底板 + 四边描边 + 顶部高光条。border 为描边颜色。 */
    public static void panel(Batch b, float x, float y, float w, float h, Color border) {
        b.setColor(PANEL_FILL);
        Ui.rect(b, x, y, w, h);
        if (border != null) {
            b.setColor(border);
            float t = 3f;
            Ui.rect(b, x, y, w, t);
            Ui.rect(b, x, y + h - t, w, t);
            Ui.rect(b, x, y, t, h);
            Ui.rect(b, x + w - t, y, t, h);
            // 顶部高光
            b.setColor(0.85f, 0.7f, 1f, 0.25f);
            Ui.rect(b, x + t, y + h - t - 2f, w - t * 2f, 2f);
        }
    }

    /** 实心面板（弹窗/详情用）。 */
    public static void panelSolid(Batch b, float x, float y, float w, float h, Color border) {
        b.setColor(PANEL_FILL_SOLID);
        Ui.rect(b, x, y, w, h);
        if (border != null) {
            b.setColor(border);
            float t = 3f;
            Ui.rect(b, x, y, w, t);
            Ui.rect(b, x, y + h - t, w, t);
            Ui.rect(b, x, y, t, h);
            Ui.rect(b, x + w - t, y, t, h);
        }
    }

    // ---------- 按钮 ----------

    /**
     * 主按钮：金描边深紫底 + 顶部高光 + 文字投影。
     * @param primary true=金框主按钮；false=紫框次按钮
     * @param hover   悬停/按下提亮
     */
    public static void button(Batch b, Rectangle r, String text, BitmapFont font,
                              boolean primary, boolean hover) {
        button(b, r, text, font, primary, hover, FS_BIG);
    }

    /** 主按钮（可指定文案字号，长文案弹窗用较小字号避免溢出相撞）。 */
    public static void button(Batch b, Rectangle r, String text, BitmapFont font,
                              boolean primary, boolean hover, float scale) {
        Color border = primary ? GOLD : PURPLE;
        Color fill = primary
                ? new Color(0.24f, 0.13f, 0.38f, hover ? 0.98f : 0.9f)
                : new Color(0.16f, 0.10f, 0.30f, hover ? 0.95f : 0.82f);
        b.setColor(fill);
        Ui.rect(b, r.x, r.y, r.width, r.height);
        b.setColor(border);
        float t = 3f;
        Ui.rect(b, r.x, r.y, r.width, t);
        Ui.rect(b, r.x, r.y + r.height - t, r.width, t);
        Ui.rect(b, r.x, r.y, t, r.height);
        Ui.rect(b, r.x + r.width - t, r.y, t, r.height);
        // 顶部高光
        b.setColor(0.9f, 0.8f, 1f, hover ? 0.35f : 0.18f);
        Ui.rect(b, r.x + t, r.y + r.height - t - 2f, r.width - t * 2f, 2f);

        drawLabel(b, font, text, r.x, r.y + r.height / 2f, r.width,
                Align.center, scale, primary ? GOLD : TEXT_LIGHT, true);
    }

    /** 小徽章按钮（检查更新/返回等）。 */
    public static void chip(Batch b, Rectangle r, String text, BitmapFont font, boolean hover) {
        b.setColor(new Color(0.14f, 0.08f, 0.26f, hover ? 0.95f : 0.8f));
        Ui.rect(b, r.x, r.y, r.width, r.height);
        b.setColor(PURPLE_SOFT);
        Ui.rect(b, r.x, r.y, r.width, 2f);
        Ui.rect(b, r.x, r.y + r.height - 2f, r.width, 2f);
        drawLabel(b, font, text, r.x, r.y + r.height / 2f, r.width,
                Align.center, FS_BODY, TEXT_LIGHT, true);
    }

    // ---------- 文字 ----------

    /**
     * 带深色投影的文字。baselineY 为文字垂直中心附近的 y（沿用现有 draw 口径）。
     * @param shadow 是否画投影
     */
    public static void drawLabel(Batch b, BitmapFont font, String text, float x, float y,
                                  float w, int align, float scale, Color color, boolean shadow) {
        if (shadow) {
            font.getData().setScale(scale);
            font.setColor(0f, 0f, 0f, 0.55f);
            font.draw(b, text, x + 2f, y - 2f, w, align, false);
        }
        font.getData().setScale(scale);
        font.setColor(color);
        font.draw(b, text, x, y, w, align, false);
        font.getData().setScale(1f);
    }

    /** 无投影单行文字（内部已恢复 scale）。 */
    public static void text(Batch b, BitmapFont font, String text, float x, float y,
                            float w, int align, float scale, Color color) {
        drawLabel(b, font, text, x, y, w, align, scale, color, false);
    }

    /** 自动折行文字（宽超自动换行，常用于卡片内长文案）。 */
    public static void textWrap(Batch b, BitmapFont font, String text, float x, float y,
                                float w, int align, float scale, Color color) {
        font.getData().setScale(scale);
        font.setColor(color);
        font.draw(b, text, x, y, w, align, true);
        font.getData().setScale(1f);
    }
}
