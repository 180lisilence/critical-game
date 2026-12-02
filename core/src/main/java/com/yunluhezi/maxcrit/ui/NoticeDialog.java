package com.yunluhezi.maxcrit.ui;

import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Align;
import com.yunluhezi.maxcrit.util.Ui;

/**
 * 进入应用时展示的项目收尾公告弹窗。
 * 居中面板 + 公告正文 + 单按钮「知道了」；弹窗可见期间拦截触摸，不穿透到主菜单。
 * 平台无关，SpriteBatch + 位图字体，与暂停 / 结算弹窗同风格。
 */
public class NoticeDialog {

    private static final float W = 660f;
    private static final float H = 360f;
    private static final float X = (1280f - W) / 2f;
    private static final float Y = (720f - H) / 2f;

    private static final String TITLE = "项目已收尾";
    private static final String BODY =
            "本版本为《重生之满级暴击》最终版本，后续不再进行内容更新与维护。"
            + "已有的存档、成就与玩法保持现状，感谢一路游玩，祝冒险愉快。";

    public boolean visible = false;

    private final Rectangle btnOk = new Rectangle();

    public NoticeDialog() {
        layout();
    }

    private void layout() {
        float bw = 260f, bh = 64f;
        btnOk.set((1280f - bw) / 2f, Y + 56f, bw, bh);
    }

    public void show() {
        visible = true;
    }

    public void hide() {
        visible = false;
    }

    /** 命中「知道了」关闭弹窗；弹窗内其它位置也吞掉触摸，避免穿透。返回是否已关闭。 */
    public boolean touchDown(float x, float y) {
        if (!visible) return false;
        if (btnOk.contains(x, y)) {
            hide();
            return true;
        }
        return true;
    }

    public void render(SpriteBatch batch, BitmapFont font) {
        if (!visible) return;

        // 遮罩
        batch.setColor(0.02f, 0.01f, 0.05f, 0.82f);
        Ui.rect(batch, 0, 0, 1280, 720);

        // 面板
        UiKit.panelSolid(batch, X, Y, W, H, UiKit.GOLD_SOFT);

        // 标题
        UiKit.drawLabel(batch, font, TITLE, X, Y + H - 86f, W, Align.center,
                UiKit.FS_HEADER, UiKit.GOLD, true);

        // 公告正文（自动折行）
        UiKit.textWrap(batch, font, BODY, X + 50f, Y + H - 160f, W - 100f,
                Align.center, UiKit.FS_BODY, UiKit.TEXT_LIGHT);

        // 按钮
        UiKit.button(batch, btnOk, "知道了", font, true, false);

        batch.setColor(com.badlogic.gdx.graphics.Color.WHITE);
    }
}
