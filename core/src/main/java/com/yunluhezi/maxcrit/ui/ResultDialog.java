package com.yunluhezi.maxcrit.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Align;
import com.yunluhezi.maxcrit.asset.GameAssets;
import com.yunluhezi.maxcrit.util.Colors;
import com.yunluhezi.maxcrit.util.Ui;

/**
 * 对局结束结算弹窗：胜利 / 失败 / 爬塔结束共用。
 * 居中卡片面板，展示本局数据，提供「再来一局」「返回主菜单」两个操作。
 * 平台无关，SpriteBatch + 位图字体，与暂停面板同风格。
 */
public class ResultDialog {

    /** 命中动作：再来一局。 */
    public static final int ACT_RETRY = 0;
    /** 命中动作：返回主菜单。 */
    public static final int ACT_MENU = 1;

    private static final float W = 680f;
    private static final float H = 600f;
    private static final float X = (1280f - W) / 2f;
    private static final float Y = (720f - H) / 2f;

    private String title = "";
    private boolean win = false;
    private String iconName = null;
    private String[] rows = new String[0];

    public boolean visible = false;

    private final Rectangle btnRetry = new Rectangle();
    private final Rectangle btnMenu = new Rectangle();

    public ResultDialog() {
        layout();
    }

    private void layout() {
        float bigW = 300f, bigH = 60f, gap = 24f;
        float bx = (1280f - bigW * 2 - gap) / 2f;
        btnRetry.set(bx, Y + 36f, bigW, bigH);
        btnMenu.set(bx + bigW + gap, Y + 36f, bigW, bigH);
    }

    /** 填充本局结算内容。iconName 可为 null（不画图标）。 */
    public void configure(String title, boolean win, String iconName, String[] rows) {
        this.title = title == null ? "" : title;
        this.win = win;
        this.iconName = iconName;
        this.rows = rows == null ? new String[0] : rows;
    }

    public void show() {
        visible = true;
    }

    public void hide() {
        visible = false;
    }

    /** 命中判定：返回 ACT_RETRY / ACT_MENU，未命中返回 -1。 */
    public int touchDown(float x, float y) {
        if (!visible) return -1;
        if (btnRetry.contains(x, y)) return ACT_RETRY;
        if (btnMenu.contains(x, y)) return ACT_MENU;
        return -1;
    }

    public void render(SpriteBatch batch, BitmapFont font, GameAssets assets) {
        if (!visible) return;

        // 遮罩
        batch.setColor(0.02f, 0.01f, 0.05f, 0.85f);
        Ui.rect(batch, 0, 0, 1280, 720);

        // 面板
        batch.setColor(0.10f, 0.06f, 0.20f, 0.97f);
        Ui.rect(batch, X, Y, W, H);
        batch.setColor(Colors.pick(win,
                Colors.of(0.85f, 0.65f, 1f, 0.9f),
                Colors.of(0.6f, 0.45f, 0.7f, 0.8f)));
        Ui.rect(batch, X, Y + H - 4f, W, 4f);
        Ui.rect(batch, X, Y, W, 4f);
        Ui.rect(batch, X, Y, 4f, H);
        Ui.rect(batch, X + W - 4f, Y, 4f, H);

        // 胜负图标（标题上方居中）
        if (iconName != null && assets != null) {
            TextureRegion icon = assets.region(iconName);
            if (icon != null) {
                float is = 52f;
                batch.setColor(1f, 1f, 1f, 1f);
                batch.draw(icon, (1280f - is) / 2f, Y + H - 64f - is / 2f, is, is);
            }
        }

        // 标题（垂直中心口径，与公告弹窗一致）
        Color titleColor = Colors.pick(win,
                Colors.of(1f, 0.9f, 0.5f, 1f),
                Colors.of(0.9f, 0.45f, 0.45f, 1f));
        UiKit.drawLabel(batch, font, title, X, Y + H - 128f, W, Align.center,
                UiKit.FS_HEADER, titleColor, true);

        // 数据行
        float rowY = Y + H - 196f;
        for (String r : rows) {
            UiKit.drawLabel(batch, font, r, X, rowY, W, Align.center,
                    UiKit.FS_BODY, UiKit.TEXT_LIGHT, false);
            rowY -= 42f;
        }

        // 按钮（长文案用较小字号，避免溢出按钮相撞）
        UiKit.button(batch, btnRetry, "再来一局", font, true, false, UiKit.FS_BODY);
        UiKit.button(batch, btnMenu, "返回主菜单", font, false, false, UiKit.FS_BODY);

        batch.setColor(com.badlogic.gdx.graphics.Color.WHITE);
    }
}
