package com.yunluhezi.maxcrit.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Align;
import com.yunluhezi.maxcrit.battle.BattleWorld;
import com.yunluhezi.maxcrit.battle.FloatingText;
import com.yunluhezi.maxcrit.battle.entity.BattleMonster;
import com.yunluhezi.maxcrit.battle.entity.Bullet;
import com.yunluhezi.maxcrit.battle.entity.ExpOrb;
import com.yunluhezi.maxcrit.battle.entity.Summon;
import com.yunluhezi.maxcrit.core.MaxCritGame;
import com.yunluhezi.maxcrit.save.MetaProgress;
import com.yunluhezi.maxcrit.ui.Hud;
import com.yunluhezi.maxcrit.ui.PauseMenuDialog;
import com.yunluhezi.maxcrit.ui.ResultDialog;
import com.yunluhezi.maxcrit.ui.SkillChoiceDialog;
import com.yunluhezi.maxcrit.ui.VirtualJoystick;
import com.yunluhezi.maxcrit.util.Ui;

import java.util.List;

/**
 * 无尽暴击爬塔：无上限层数，记录最高层数与历史单次最大暴击。
 * 与 GameScreen 共享战斗逻辑，差别在于：每波结束即进入下一层（层数+1），
 * 难度按层数线性膨胀，无通关概念，只有死亡结束。
 */
public class TowerScreen extends BaseScreen {

    private final SpriteBatch batch;
    private final BattleWorld world;
    private final VirtualJoystick joystick;
    private final SkillChoiceDialog skillDialog = new SkillChoiceDialog();
    private final Hud hud = new Hud();

    private int floor = 1;
    private float camX, camY;
    private boolean showingResult = false;
    private PauseMenuDialog pauseMenu;
    private final ResultDialog resultDialog = new ResultDialog();
    /** 打开暂停面板前世界是否在运行；关闭面板时据此决定是否恢复。 */
    private boolean resumeWorldOnClose = false;
    /** 本局最大单次暴击伤害。 */
    private float biggestHit = 0f;
    public TowerScreen(MaxCritGame game) {
        super(game);
        this.batch = new SpriteBatch();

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

    /** 爬塔战斗事件接音频层（BGM 用星渊基调，BOSS 战切主题）。 */
    private void bindBattleAudio() {
        game.assets.setSfxVolume(game.saveManager.data().sfxVolume);
        game.assets.playMusic("bgm_star_abyss", game.saveManager.data().bgmVolume);
        com.yunluhezi.maxcrit.battle.WorldEvents e = world.events;
        e.onShoot = () -> game.assets.playSfx("sfx_projectile");
        e.onHitNormal = () -> game.assets.playSfx("sfx_hit_normal");
        e.onHitCrit = () -> game.assets.playSfx("sfx_critical_hit");
        e.onOverCrit = () -> game.assets.playSfx("sfx_critical_hit");
        e.onKillNormal = () -> game.assets.playSfx("sfx_enemy_death");
        e.onKillElite = () -> game.assets.playSfx("sfx_enemy_death");
        e.onKillBoss = () -> {
            game.assets.playSfx("sfx_boss_death");
            game.assets.playMusic("bgm_star_abyss", game.saveManager.data().bgmVolume);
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

    @Override
    public boolean onBackPressed() {
        // 技能三选一必须先选择：返回键不关闭、不退出
        if (skillDialog.visible) return true;
        // 结算页：返回主菜单
        if (showingResult) {
            game.setScreen(new MenuScreen(game));
            return true;
        }
        // 对局中：弹出暂停 / 设置面板
        togglePause();
        return true;
    }

    private void openSkillChoice() {
        List<com.yunluhezi.maxcrit.config.SkillDef> three = world.skills.rollThree(world.player.level);
        if (three.isEmpty()) return;
        world.paused = true;
        skillDialog.show(three);
    }

    private void onGameOver() {
        showingResult = true;
        // 记录最高层数与历史最大暴击
        com.yunluhezi.maxcrit.save.SaveManager.SaveData d = game.saveManager.data();
        if (floor > d.maxTowerFloor) d.maxTowerFloor = floor;
        if (biggestHit > d.biggestCrit) d.biggestCrit = biggestHit;
        d.echoMarks += 5 + floor / 2;
        d.gold += 5 + floor * 2 + world.goldEarned;
        d.totalRuns++;
        com.yunluhezi.maxcrit.save.RankSystem.addRun(d, floor, world.totalDamage, d.biggestCrit, "爬塔");
        com.yunluhezi.maxcrit.save.CollectionStats.mergeEncounters(
                d, world.seenMonsters, world.seenSkills);
        com.yunluhezi.maxcrit.save.AchievementSystem.evaluate(
                d, game.assets.config.achievements, game.assets.config.unlocks);
        game.saveManager.save();

        String[] rows = {
                "到达层数: " + floor,
                "历史最高: " + d.maxTowerFloor,
                "存活时间: " + (int) world.elapsed + " 秒",
                "累计伤害: " + world.totalDamage,
                "暴击次数: " + world.totalCrits,
                "满级暴击: " + world.overCritCount,
        };
        resultDialog.configure("爬塔结束", false, "ui_death", rows);
        resultDialog.show();
    }

    @Override
    public void render(float delta) {
        float dt = Math.min(delta, 1f / 20f);
        if (!showingResult) {
            world.update(dt);
            // 每波结束 → 下一层，难度线性膨胀
            if (world.wave != null && world.wave.finished && world.monsters.size == 0) {
                floor++;
                world.wave = new com.yunluhezi.maxcrit.battle.wave.WaveManager(
                        world.config, 6, 1f + floor * 0.22f);
                world.wave.currentWave = -1;
            }
        }
        skillDialog.update(dt);

        camX += (world.player.pos.x - camX) * Math.min(1f, dt * 8f);
        camY += (world.player.pos.y - camY) * Math.min(1f, dt * 8f);
        vp.getCamera().position.set(camX, camY, 0);
        vp.getCamera().update();

        batch.setProjectionMatrix(vp.getCamera().combined);
        batch.begin();
        drawWorld();
        // 世界层结束后必须先 end，再切固定屏幕投影开 UI 层；
        // 否则未 end 直接 begin 会抛 "end must be called before begin"，整屏空黑。
        batch.end();
        // 【修复】HUD/摇杆/弹窗必须用固定屏幕投影，
        // 原来与 drawWorld 共用跟随相机的世界投影，导致 UI 随玩家飘出屏幕。
        batch.setProjectionMatrix(uiVp.getCamera().combined);
        batch.begin();
        if (!showingResult) {
            hud.render(batch, game.assets.font, world);
            joystick.render(batch, game.assets.font);
        }
        skillDialog.render(batch, game.assets.font, game.assets);
        if (showingResult) resultDialog.render(batch, game.assets.font, game.assets);
        pauseMenu.render(batch, game.assets.font);
        batch.end();
    }


    private void drawWorld() {
        Ui.rect(batch, camX - 700, camY - 400, 1400, 800);
        TextureRegion scene = game.assets.region("scene_obelisk");
        if (scene != null) {
            batch.setColor(0.6f, 0.45f, 0.85f, 0.2f);
            batch.draw(scene, camX - 700, camY - 400, 1400, 800);
        }
        // 网格
        batch.setColor(0.4f, 0.25f, 0.7f, 0.1f);
        float step = 100f;
        float gx = (float) (Math.floor((camX - 700) / step) * step);
        for (float x = gx; x < camX + 700; x += step) {
            Ui.rect(batch, x, camY - 400, 1.5f, 800);
        }
        float gy = (float) (Math.floor((camY - 400) / step) * step);
        for (float y = gy; y < camY + 400; y += step) {
            Ui.rect(batch, camX - 700, y, 1400, 1.5f);
        }

        for (ExpOrb o : world.expOrbs) {
            batch.setColor(0.45f, 0.9f, 1f, 0.95f);
            Ui.circle(batch, o.pos.x, o.pos.y, o.radius);
        }
        for (Summon s : world.summons) {
            batch.setColor(0.55f, 0.35f, 0.95f, 0.85f);
            Ui.circle(batch, s.pos.x, s.pos.y, s.radius);
        }
        for (BattleMonster m : world.monsters) {
            TextureRegion r = game.assets.region(m.def.texture);
            if (r != null) {
                float size = m.radius * 2.6f;
                batch.setColor(1f, 1f, 1f, 1f);
                batch.draw(r, m.pos.x - size / 2f, m.pos.y - size / 2f, size, size);
            }
            float bw = m.radius * 2f;
            Ui.rect(batch, m.pos.x - bw / 2f, m.pos.y + m.radius + 6f, bw, 5f);
            float hr = m.maxHp > 0 ? Math.max(0, m.hp / m.maxHp) : 0;
            batch.setColor(0.85f, 0.25f, 0.3f, 0.95f);
            Ui.rect(batch, m.pos.x - bw / 2f, m.pos.y + m.radius + 6f, bw * hr, 5f);
        }
        for (Bullet b : world.bullets) {
            if (b.overCrit) batch.setColor(0.85f, 0.5f, 1f, 1f);
            else if (b.wasCrit) batch.setColor(1f, 0.85f, 0.3f, 1f);
            else batch.setColor(0.85f, 0.9f, 1f, 0.9f);
            Ui.circle(batch, b.pos.x, b.pos.y, b.radius);
        }
        TextureRegion hero = game.assets.region("hero_necro");
        if (hero != null) {
            float size = world.player.radius * 2.8f;
            batch.setColor(1f, 1f, 1f, 1f);
            batch.draw(hero, world.player.pos.x - size / 2f, world.player.pos.y - size / 2f, size, size);
        }
        for (FloatingText t : world.texts) {
            float a = Math.min(1f, t.life / t.maxLife * 1.6f);
            game.assets.font.getData().setScale(t.scale);
            game.assets.font.setColor(t.color.r, t.color.g, t.color.b, a);
            game.assets.font.draw(batch, t.text, t.x - 60f, t.y, 120f, Align.center, false);
        }
        game.assets.font.getData().setScale(1f);

        // 层数
        game.assets.font.getData().setScale(2.4f);
        game.assets.font.setColor(1f, 0.85f, 0.4f, 1f);
        game.assets.font.draw(batch, "第 " + floor + " 层", 0, 690f, 1280, Align.center, false);
        game.assets.font.getData().setScale(1f);
        game.assets.font.setColor(0.9f, 0.5f, 0.55f, 1f);
        game.assets.font.draw(batch, "最高记录: " + game.saveManager.data().maxTowerFloor, 20f, 660f);
    }

    /** 每帧由 Game.update 调用。 */
    public void syncInput() {
        world.player.moveInput.set(joystick.dir);
    }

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
        if (skillDialog.visible) {
            skillDialog.touchDown(x, y);
            return true;
        }
        if (showingResult) {
            int act = resultDialog.touchDown(x, y);
            if (act == ResultDialog.ACT_RETRY) {
                game.assets.playSfx("sfx_ui_confirm");
                game.setScreen(new TowerScreen(game));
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
        if (pauseMenu.visible) return true;
        if (skillDialog.visible) return true;
        Vector2 w = Ui.touch(uiVp, screenX, screenY);
        joystick.touchDrag(pointer, w.x, w.y);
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
                com.yunluhezi.maxcrit.config.SkillDef d = skillDialog.selected();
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
