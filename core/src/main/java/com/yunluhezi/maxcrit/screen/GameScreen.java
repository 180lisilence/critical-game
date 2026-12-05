package com.yunluhezi.maxcrit.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.yunluhezi.maxcrit.battle.BattleWorld;
import com.yunluhezi.maxcrit.battle.FloatingText;
import com.yunluhezi.maxcrit.battle.entity.BattleMonster;
import com.yunluhezi.maxcrit.battle.entity.Bullet;
import com.yunluhezi.maxcrit.battle.entity.ExpOrb;
import com.yunluhezi.maxcrit.battle.entity.Summon;
import com.yunluhezi.maxcrit.config.SkillDef;
import com.yunluhezi.maxcrit.core.MaxCritGame;
import com.yunluhezi.maxcrit.util.Ui;
import com.yunluhezi.maxcrit.save.MetaProgress;
import com.yunluhezi.maxcrit.ui.Hud;
import com.yunluhezi.maxcrit.ui.PauseMenuDialog;
import com.yunluhezi.maxcrit.ui.ResultDialog;
import com.yunluhezi.maxcrit.ui.SkillChoiceDialog;
import com.yunluhezi.maxcrit.ui.VirtualJoystick;
import com.yunluhezi.maxcrit.util.Colors;

import java.util.List;

/**
 * 战斗屏幕：摇杆走位 + 自动锁敌攻击 + 经验升级三选一 + 结算。
 */
public class GameScreen extends BaseScreen {

    private final SpriteBatch batch;
    private final FitViewport vp;
    private final BattleWorld world;
    private final VirtualJoystick joystick;
    private final SkillChoiceDialog skillDialog = new SkillChoiceDialog();
    private final Hud hud = new Hud();
    private final com.yunluhezi.maxcrit.ui.TutorialGuide tutorial;
    private PauseMenuDialog pauseMenu;
    private final ResultDialog resultDialog = new ResultDialog();

    private final String mode;
    private boolean showingResult = false;
    private boolean resultWin = false;
    /** 打开暂停面板前世界是否在运行；关闭面板时据此决定是否恢复。 */
    private boolean resumeWorldOnClose = false;

    /** 摄像机跟随玩家。 */
    private float camX, camY;

    public GameScreen(MaxCritGame game, String mode) {
        super(game);
        this.mode = mode;
        this.batch = new SpriteBatch();
        this.vp = new FitViewport(MaxCritGame.DESIGN_W, MaxCritGame.DESIGN_H);

        // 计算入局属性
        MetaProgress.Stats stats = MetaProgress.compute(
                game.saveManager.data(),
                game.assets.config.equips,
                game.assets.config.talents,
                game.assets.config.runes);

        world = new BattleWorld(game.assets.config, stats);
        world.qualityPreset = game.saveManager.data().qualityPreset;
        world.start(new BattleWorld.StageConfig());
        world.onLevelUpHook = this::openSkillChoice;
        world.onGameOver = this::onGameOver;
        bindBattleAudio();

        joystick = new VirtualJoystick(150f, 180f);
        joystick.sensitivity = game.saveManager.data().stickSensitivity;
        this.tutorial = new com.yunluhezi.maxcrit.ui.TutorialGuide(
                !game.saveManager.data().tutorialSeen);
        pauseMenu = new PauseMenuDialog(game.saveManager.data(),
                this::togglePause, this::quitToMenu, this::onVolumeChanged);
        Gdx.input.setInputProcessor(this);
    }

    /** 打开 / 关闭暂停面板；记录进入前的世界暂停态，避免覆盖技能弹窗的暂停。 */
    private void togglePause() {
        if (pauseMenu.visible) {
            pauseMenu.hide();
            if (resumeWorldOnClose) world.paused = false;
        } else {
            resumeWorldOnClose = !world.paused;
            world.paused = true;
            pauseMenu.show();
        }
    }

    /** 退出本局：落盘后回主菜单。 */
    private void quitToMenu() {
        game.saveManager.save();
        game.setScreen(new MenuScreen(game));
    }

    /** 面板内音量调节回调：实时应用 BGM 音量并落盘。 */
    private void onVolumeChanged() {
        game.assets.applyBgmVolume(game.saveManager.data().bgmVolume);
        game.assets.setSfxVolume(game.saveManager.data().sfxVolume);
        game.saveManager.save();
    }

    /** 把战斗世界事件接到音频层：世界发事件，Screen 负责播放，保持解耦。 */
    private void bindBattleAudio() {
        game.assets.setSfxVolume(game.saveManager.data().sfxVolume);
        game.assets.playMusic("bgm_void_gap", game.saveManager.data().bgmVolume);
        com.yunluhezi.maxcrit.battle.WorldEvents e = world.events;
        e.onShoot = () -> game.assets.playSfx("sfx_projectile");
        e.onHitNormal = () -> game.assets.playSfx("sfx_hit_normal");
        e.onHitCrit = () -> game.assets.playSfx("sfx_critical_hit");
        e.onOverCrit = () -> game.assets.playSfx("sfx_critical_hit");
        e.onKillNormal = () -> game.assets.playSfx("sfx_enemy_death");
        e.onKillElite = () -> game.assets.playSfx("sfx_enemy_death");
        e.onKillBoss = () -> {
            game.assets.playSfx("sfx_boss_death");
            game.assets.playMusic("bgm_void_gap", game.saveManager.data().bgmVolume);
        };
        e.onPickupExp = () -> game.assets.playSfx("sfx_pickup_exp");
        e.onPickupCrystal = () -> game.assets.playSfx("sfx_pickup_crystal");
        e.onLevelUp = () -> game.assets.playSfx("sfx_levelup");
        e.onPlayerHurt = () -> game.assets.playSfx("sfx_player_hurt");
        e.onRevive = () -> game.assets.playSfx("sfx_respawn");
        e.onBossSpawn = () -> game.assets.playMusic("bgm_boss_theme", game.saveManager.data().bgmVolume);
        e.onGameOverWin = () -> game.assets.playSfx("sfx_relic_get");
        e.onGameOverLose = () -> game.assets.playSfx("sfx_ui_cancel");
    }

    private void openSkillChoice() {
        List<SkillDef> three = world.skills.rollThree(world.player.level);
        if (three.isEmpty()) return;
        world.paused = true;
        skillDialog.show(three);
    }

    @Override
    public boolean onBackPressed() {
        // 技能三选一必须先选择：返回键不关闭、不退出，避免世界卡在暂停态
        if (skillDialog.visible) return true;
        // 结算页：返回主菜单（等价屏幕内返回按钮）
        if (showingResult) {
            game.setScreen(new MenuScreen(game));
            return true;
        }
        // 新手引导进行中：吞掉返回键，避免误触退出
        if (tutorial.active) return true;
        // 对局中：弹出暂停 / 设置面板
        togglePause();
        return true;
    }

    private void onGameOver() {
        showingResult = true;
        resultWin = world.victory;
        // 结算：发放回溯印记
        int gain = world.victory ? 20 + world.player.level * 3 : 8 + world.player.level;
        gain += world.echoEarned;
        game.saveManager.data().echoMarks += gain;
        int goldGain = world.victory ? 20 + world.player.level * 3 : 8 + world.player.level * 2;
        goldGain += world.goldEarned;
        game.saveManager.data().gold += goldGain;
        if (world.totalDamage > game.saveManager.data().biggestDamage) {
            game.saveManager.data().biggestDamage = world.totalDamage;
        }
        game.saveManager.data().biggestCrit = Math.max(game.saveManager.data().biggestCrit,
                (float) world.player.stats.attack);
        game.saveManager.data().totalRuns++;
        com.yunluhezi.maxcrit.save.RankSystem.addRun(game.saveManager.data(), world.player.level,
                world.totalDamage, game.saveManager.data().biggestCrit, world.victory ? "胜利" : "阵亡");
        com.yunluhezi.maxcrit.save.CollectionStats.mergeEncounters(
                game.saveManager.data(), world.seenMonsters, world.seenSkills);
        com.yunluhezi.maxcrit.save.AchievementSystem.evaluate(
                game.saveManager.data(),
                game.assets.config.achievements,
                game.assets.config.unlocks);
        game.saveManager.save();

        String[] rows = {
                "存活时间: " + (int) world.elapsed + " 秒",
                "等级: " + world.player.level,
                "累计伤害: " + world.totalDamage,
                "暴击次数: " + world.totalCrits,
                "满级暴击: " + world.overCritCount,
                "获得回溯印记: " + gain,
        };
        resultDialog.configure(resultWin ? "通关胜利" : "重生归零", resultWin,
                resultWin ? "ui_victory" : "ui_death", rows);
        resultDialog.show();
    }

    public void onPauseGame() {
        // 退到后台时自动保存
        game.saveManager.save();
    }

    @Override
    public void render(float delta) {
        float dt = Math.min(delta, 1f / 20f); // 防止切后台后大跳
        if (!showingResult) {
            world.update(dt);
        }
        skillDialog.update(dt);

        // 摄像机跟随
        camX += (world.player.pos.x - camX) * Math.min(1f, dt * 8f);
        camY += (world.player.pos.y - camY) * Math.min(1f, dt * 8f);
        vp.getCamera().position.set(camX, camY, 0);
        vp.getCamera().update();

        batch.setProjectionMatrix(vp.getCamera().combined);
        batch.begin();
        drawWorld();
        batch.end();

        // HUD 用独立投影（固定屏幕坐标）
        // 【修复】原来这里仍用 vp.getCamera().combined（跟随相机的世界投影），
        // 导致血条/经验条/摇杆随玩家一起移动并飘出屏幕。必须切回 UI 视口投影。
        batch.setProjectionMatrix(uiVp.getCamera().combined);
        batch.begin();
        if (!showingResult) {
            hud.render(batch, game.assets.font, world);
            joystick.render(batch, game.assets.font);
            tutorial.update(dt);
            tutorial.render(batch, game.assets.font);
        }
        skillDialog.render(batch, game.assets.font, game.assets);
        if (showingResult) resultDialog.render(batch, game.assets.font, game.assets);
        pauseMenu.render(batch, game.assets.font);
        batch.end();
    }

    private void drawWorld() {
        // 背景（星空）
        batch.setColor(0.04f, 0.02f, 0.09f, 1f);
        Ui.rect(batch, camX - 700, camY - 400, 1400, 800);

        // 场景装饰（用成品场景图平铺）
        TextureRegion scene = game.assets.region("scene_nebula");
        if (scene != null) {
            batch.setColor(0.55f, 0.45f, 0.8f, 0.22f);
            batch.draw(scene, camX - 700, camY - 400, 1400, 800);
        }

        // 地面网格（帮助感知移动）
        batch.setColor(0.35f, 0.2f, 0.6f, 0.12f);
        float gridStep = 100f;
        float gx = (float) (Math.floor((camX - 700) / gridStep) * gridStep);
        for (float x = gx; x < camX + 700; x += gridStep) {
            Ui.rect(batch, x, camY - 400, 1.5f, 800);
        }
        float gy = (float) (Math.floor((camY - 400) / gridStep) * gridStep);
        for (float y = gy; y < camY + 400; y += gridStep) {
            Ui.rect(batch, camX - 700, y, 1400, 1.5f);
        }

        // 经验球
        for (ExpOrb o : world.expOrbs) {
            batch.setColor(0.45f, 0.9f, 1f, 0.95f);
            Ui.circle(batch, o.pos.x, o.pos.y, o.radius);
            batch.setColor(1f, 1f, 1f, 0.9f);
            Ui.circle(batch, o.pos.x, o.pos.y, o.radius * 0.4f);
        }

        // 召唤物
        for (Summon s : world.summons) {
            batch.setColor(0.55f, 0.35f, 0.95f, 0.85f);
            Ui.circle(batch, s.pos.x, s.pos.y, s.radius);
            batch.setColor(0.85f, 0.7f, 1f, 0.9f);
            Ui.circle(batch, s.pos.x, s.pos.y, s.radius * 0.45f);
        }

        // 怪物
        for (BattleMonster m : world.monsters) {
            TextureRegion r = game.assets.region(m.def.texture);
            if (r != null) {
                float size = m.radius * 2.6f;
                if (m.flashTime > 0f) batch.setColor(1f, 0.75f, 0.75f, 1f);
                else batch.setColor(1f, 1f, 1f, 1f);
                batch.draw(r, m.pos.x - size / 2f, m.pos.y - size / 2f, size, size);
            } else {
                batch.setColor(0.7f, 0.3f, 0.4f, 1f);
                Ui.circle(batch, m.pos.x, m.pos.y, m.radius);
            }
            // 血条
            float bw = m.radius * 2f;
            batch.setColor(0.1f, 0f, 0.05f, 0.85f);
            Ui.rect(batch, m.pos.x - bw / 2f, m.pos.y + m.radius + 6f, bw, 5f);
            float hr = m.maxHp > 0 ? Math.max(0, m.hp / m.maxHp) : 0;
            batch.setColor(Colors.pick(m.boss, Colors.of(1f, 0.5f, 0.2f, 0.95f), Colors.of(0.85f, 0.25f, 0.3f, 0.95f)));
            Ui.rect(batch, m.pos.x - bw / 2f, m.pos.y + m.radius + 6f, bw * hr, 5f);
        }

        // 子弹
        for (Bullet b : world.bullets) {
            if (b.overCrit) batch.setColor(0.85f, 0.5f, 1f, 1f);
            else if (b.wasCrit) batch.setColor(1f, 0.85f, 0.3f, 1f);
            else batch.setColor(0.85f, 0.9f, 1f, 0.9f);
            Ui.circle(batch, b.pos.x, b.pos.y, b.radius);
        }

        // 玩家
        TextureRegion hero = game.assets.region("hero_necro");
        if (hero != null) {
            float size = world.player.radius * 2.8f;
            batch.setColor(1f, 1f, 1f, 1f);
            batch.draw(hero, world.player.pos.x - size / 2f, world.player.pos.y - size / 2f, size, size);
        } else {
            batch.setColor(0.9f, 0.8f, 1f, 1f);
            Ui.circle(batch, world.player.pos.x, world.player.pos.y, world.player.radius);
        }
        // 无敌闪烁
        if (world.player.invincibleTime > 0f) {
            batch.setColor(1f, 1f, 1f, 0.35f);
            Ui.circle(batch, world.player.pos.x, world.player.pos.y, world.player.radius * 1.6f);
        }

        // 伤害跳字
        for (FloatingText t : world.texts) {
            float a = Math.min(1f, t.life / t.maxLife * 1.6f);
            game.assets.font.getData().setScale(t.scale);
            game.assets.font.setColor(t.color.r, t.color.g, t.color.b, a);
            game.assets.font.draw(batch, t.text, t.x - 60f, t.y, 120f, Align.center, false);
        }
        game.assets.font.getData().setScale(1f);
        batch.setColor(Color.WHITE);
    }

    // ================= 输入 =================

    @Override
    public boolean touchDown(int screenX, int screenY, int pointer, int button) {
        Vector2 w = Ui.touch(uiVp, screenX, screenY);
        float x = w.x, y = w.y;
        if (pauseMenu.visible) {
            int act = pauseMenu.touchDown(x, y);
            if (act == PauseMenuDialog.ACT_RESUME) { game.assets.playSfx("sfx_ui_click"); togglePause(); }
            else if (act == PauseMenuDialog.ACT_QUIT) { game.assets.playSfx("sfx_ui_cancel"); quitToMenu(); }
            return true;
        }
        if (tutorial.active) {
            tutorial.onTap();
            if (tutorial.isFinished()) {
                game.saveManager.data().tutorialSeen = true;
                game.saveManager.save();
            }
            return true;
        }
        if (skillDialog.visible) {
            skillDialog.touchDown(x, y);
            return true;
        }
        if (showingResult) {
            int act = resultDialog.touchDown(x, y);
            if (act == ResultDialog.ACT_RETRY) {
                game.assets.playSfx("sfx_ui_confirm");
                game.setScreen(new GameScreen(game, mode));
            } else if (act == ResultDialog.ACT_MENU) {
                game.assets.playSfx("sfx_ui_click");
                game.setScreen(new MenuScreen(game));
            }
            return true;
        }
        joystick.touchDown(pointer, x, y);
        return true;
    }

    @Override
    public boolean touchDragged(int screenX, int screenY, int pointer) {
        Vector2 w = Ui.touch(uiVp, screenX, screenY);
        float x = w.x, y = w.y;
        if (pauseMenu.visible) return true;
        if (skillDialog.visible) return true;
        joystick.touchDrag(pointer, x, y);
        return true;
    }

    @Override
    public boolean touchUp(int screenX, int screenY, int pointer, int button) {
        Vector2 w = Ui.touch(uiVp, screenX, screenY);
        float x = w.x, y = w.y;
        if (pauseMenu.visible) return true;
        if (skillDialog.visible) {
            int idx = skillDialog.touchUp(x, y);
            if (idx >= 0) {
                SkillDef d = skillDialog.selected();
                if (d != null) {
                    game.assets.playSfx("relic".equals(d.style) ? "sfx_relic_get" : "sfx_skill_cast");
                    world.applySkill(d);
                }
                world.paused = false;
            }
            return true;
        }
        if (showingResult) return true;
        joystick.touchUp(pointer);
        return true;
    }

    /** 每帧由 Game.update 调用，把摇杆输入同步到玩家。 */
    public void syncInput() {
        // 摇杆 → 玩家输入
        world.player.moveInput.set(joystick.dir);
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
