package com.yunluhezi.maxcrit.ui;

import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.Align;
import com.yunluhezi.maxcrit.util.Ui;

/**
 * 新手引导悬浮层：首局按步骤提示操作，点击屏幕或停留数秒进入下一步，全部结束后关闭。
 * 由 GameScreen 持有并驱动（见 WIRING.md 的 GameScreen 接线）。
 */
public class TutorialGuide {

    private final String[] steps = {
            "拖动左下角摇杆移动角色",
            "角色会自动锁定并攻击附近敌人",
            "拾取青色经验球，升级后从三选一强化中选择",
            "暴击率与爆伤达标后可触发满级暴击冲击波"
    };

    private int idx = 0;
    private float timer = 0f;
    public boolean active;

    public TutorialGuide(boolean active) {
        this.active = active;
    }

    public void update(float dt) {
        if (!active) return;
        timer += dt;
        if (timer >= 4f) next();
    }

    /** 点击屏幕推进下一步。 */
    public void onTap() {
        if (active) next();
    }

    private void next() {
        idx++;
        timer = 0f;
        if (idx >= steps.length) active = false;
    }

    public boolean isFinished() {
        return !active;
    }

    public void render(SpriteBatch batch, BitmapFont font) {
        if (!active) return;
        batch.setColor(0.02f, 0.01f, 0.05f, 0.72f);
        Ui.rect(batch, 140f, 600f, 1000f, 72f);
        batch.setColor(1f, 0.92f, 0.75f, 1f);
        font.getData().setScale(0.55f);
        font.draw(batch, steps[idx], 140f, 644f, 1000f, Align.center, false);
        font.getData().setScale(0.6f);
    }
}
