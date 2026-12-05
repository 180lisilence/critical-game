package com.yunluhezi.maxcrit;

import com.yunluhezi.maxcrit.battle.damage.DamageCalculator;
import com.yunluhezi.maxcrit.battle.wave.WaveManager;
import com.yunluhezi.maxcrit.config.ConfigHub;
import com.yunluhezi.maxcrit.config.MonsterDef;
import com.yunluhezi.maxcrit.config.SkillDef;
import com.yunluhezi.maxcrit.save.MetaProgress;
import com.yunluhezi.maxcrit.save.SaveManager;

import java.util.List;

/**
 * 无头逻辑自测：不需要图形环境，直接验证数值系统。
 * 运行： java -cp <core classes>:<gdx jar> com.yunluhezi.maxcrit.LogicSelfTest
 */
public class LogicSelfTest {

    private static int pass = 0;
    private static int fail = 0;

    public static void main(String[] args) {
        testDamageBasic();
        testOverCrit();
        testCritResist();
        testWaveSequence();
        testMetaProgress();
        testSkillRolling();
        testCrcSave();
        testWaveSpawnsAll();
        testSaveRoundTrip();
        testSkillNoExponential();
        testEvolutionChain();
        testRelicPool();
        testEquipAffix();
        testSaveNewFields();
        testUpgradeMul();
        testForgeSystem();
        testShopSystem();
        testTalentSetRole();
        testRoleSystem();
        testShopRune();
        testEmberSet();
        testEncounters();
        testQualityCaps();
        testRuneSocket();
        testDailyTask();
        testRankSystem();
        testLootSystem();
        testSeasonSystem();
        testContentPool();

        System.out.println();
        System.out.println("========================================");
        System.out.println("  通过: " + pass + "   失败: " + fail);
        System.out.println("========================================");
        if (fail > 0) System.exit(1);
    }

    private static void check(String name, boolean cond, String detail) {
        if (cond) {
            pass++;
            System.out.println("  [PASS] " + name + "  " + detail);
        } else {
            fail++;
            System.out.println("  [FAIL] " + name + "  " + detail);
        }
    }

    // ---------- 伤害乘区 ----------
    private static void testDamageBasic() {
        System.out.println("[伤害乘区]");
        // 固定暴击率 0% → 必定不暴击
        float sum = 0;
        int n = 200;
        for (int i = 0; i < n; i++) {
            DamageCalculator.Result r = DamageCalculator.compute(
                    100f, 0f, 50f, 1f, 1f, 1f, 1f, 1f, 0f, true);
            sum += r.damage;
            if (r.crit) { check("0% 暴击率不触发暴击", false, "出现了暴击"); return; }
        }
        float avg = sum / n;
        check("0% 暴击率", true, "平均伤害 " + avg + "（应为 100）");
        check("基础伤害无暴击时等于 100", Math.abs(avg - 100f) < 0.01f, "avg=" + avg);

        // 100% 暴击率 → 必定暴击，伤害 = 100 * (1+0.5) = 150
        float avg2 = 0;
        for (int i = 0; i < n; i++) {
            DamageCalculator.Result r = DamageCalculator.compute(
                    100f, 100f, 50f, 1f, 1f, 1f, 1f, 1f, 0f, true);
            avg2 += r.damage;
            if (!r.crit) { check("100% 暴击率必定暴击", false, "出现了非暴击"); return; }
        }
        avg2 /= n;
        check("100% 暴击率", true, "平均伤害 " + avg2 + "（应为 150）");
        check("暴击伤害 = 基础 × (1+爆伤)", Math.abs(avg2 - 150f) < 0.01f, "avg=" + avg2);

        // 暴击回溯
        DamageCalculator.Result rr = DamageCalculator.compute(
                100f, 100f, 50f, 1f, 1f, 1f, 1f, 1f, 0f, true);
        check("暴击回溯回血", rr.healBack > 0f, "healBack=" + rr.healBack);
        check("暴击回溯减CD", rr.cdRefund > 0f, "cdRefund=" + rr.cdRefund);
    }

    private static void testOverCrit() {
        System.out.println("[满级暴击]");
        // 暴击率 90% + 爆伤 200% → 达到满级阈值
        int over = 0;
        for (int i = 0; i < 300; i++) {
            DamageCalculator.Result r = DamageCalculator.compute(
                    100f, 90f, 200f, 1f, 1f, 1f, 1f, 1f, 0f, true);
            if (r.overCrit) over++;
        }
        check("满级暴击能触发", over > 200, "300 次中触发 " + over + " 次");

        // 未达阈值（暴击率 90% 但爆伤只有 50%）
        int over2 = 0;
        for (int i = 0; i < 300; i++) {
            DamageCalculator.Result r = DamageCalculator.compute(
                    100f, 90f, 50f, 1f, 1f, 1f, 1f, 1f, 0f, true);
            if (r.overCrit) over2++;
        }
        check("爆伤不足时不触发满级暴击", over2 == 0, "触发 " + over2 + " 次（应为 0）");

        // 满级暴击伤害倍率校验
        DamageCalculator.Result r3 = DamageCalculator.compute(
                100f, 100f, 200f, 1f, 1f, 1f, 1f, 1f, 0f, true);
        // 100 * (1+2.0) * 2.5 = 750
        check("满级暴击伤害 = 基础×爆伤×2.5", Math.abs(r3.damage - 750f) < 0.01f, "damage=" + r3.damage);

        // 冲击波伤害
        float sw = DamageCalculator.overCritShockwave(100f, 200f);
        check("冲击波伤害 = 基础×爆伤×0.6", Math.abs(sw - 180f) < 0.01f, "sw=" + sw);
    }

    private static void testCritResist() {
        System.out.println("[暴击抗性]");
        // 目标抗性 50%，玩家暴击率 60% → 有效 10%
        int crit = 0;
        for (int i = 0; i < 2000; i++) {
            DamageCalculator.Result r = DamageCalculator.compute(
                    10f, 60f, 50f, 1f, 1f, 1f, 1f, 1f, 50f, true);
            if (r.crit) crit++;
        }
        float rate = crit / 2000f;
        check("抗性 50% 削掉一半暴击率", rate > 0.05f && rate < 0.16f,
                String.format("实测暴击率 %.1f%%（期望 ~10%%）", rate * 100));

        // 抗性超过暴击率 → 有效 0，永不暴击
        int crit2 = 0;
        for (int i = 0; i < 500; i++) {
            DamageCalculator.Result r = DamageCalculator.compute(
                    10f, 30f, 50f, 1f, 1f, 1f, 1f, 1f, 80f, true);
            if (r.crit) crit2++;
        }
        check("抗性压过暴击率则不暴击", crit2 == 0, "暴击 " + crit2 + " 次（应为 0）");
    }

    // ---------- 波次 ----------
    private static void testWaveSequence() {
        System.out.println("[波次系统]");
        ConfigHub cfg = new ConfigHub();
        cfg.loadAll();
        check("配置表加载", cfg.skills.size() > 0 && cfg.monsters.size() > 0,
                "技能 " + cfg.skills.size() + " 个，怪物 " + cfg.monsters.size() + " 种");

        WaveManager wm = new WaveManager(cfg, 8, 1f);
        check("总波数", wm.totalWaves() == 8, "totalWaves=" + wm.totalWaves());

        // 推进到第一波
        wm.update(0.1f, 0);
        check("首波自动开始", wm.currentWave == 0, "currentWave=" + wm.currentWave);

        // 依次清场推进，最终应 finished
        int guard = 0;
        while (!wm.finished && guard++ < 5000) {
            wm.update(0.05f, 0);
            // 必须走完整刷怪流程：shouldSpawn 判定 + markSpawned 记账
            if (wm.shouldSpawn()) wm.markSpawned();
        }
        check("波次能推进到结束", wm.finished, "guard=" + guard);

        // 最后一波应为 BOSS
        WaveManager wm2 = new WaveManager(cfg, 8, 1f);
        wm2.currentWave = 7;
        check("最后一波是 BOSS", wm2.current().boss, "monster=" + wm2.current().monsterId);

        // 难度膨胀
        WaveManager wm3 = new WaveManager(cfg, 8, 1f);
        wm3.currentWave = 0;
        float hp0 = wm3.current().hpScale;
        wm3.currentWave = 5;
        float hp5 = wm3.current().hpScale;
        check("波次血量随进度膨胀", hp5 > hp0, "波0 hpScale=" + hp0 + " → 波5 hpScale=" + hp5);
    }

    // ---------- 养成换算 ----------
    private static void testMetaProgress() {
        System.out.println("[养成换算]");
        SaveManager.SaveData d = new SaveManager.SaveData();
        List<com.yunluhezi.maxcrit.config.EquipDef> eqs =
                com.yunluhezi.maxcrit.config.EquipDef.builtin();
        List<com.yunluhezi.maxcrit.config.TalentDef> tals =
                com.yunluhezi.maxcrit.config.TalentDef.builtin();

        MetaProgress.Stats base = MetaProgress.compute(d, eqs, tals, null);
        // 空存档基础值 + 当前本地赛季词缀修正（赛季按周轮换，断言需计入）
        var season = com.yunluhezi.maxcrit.save.SeasonSystem.current(
                com.yunluhezi.maxcrit.config.SeasonDef.builtin(),
                com.yunluhezi.maxcrit.save.SeasonSystem.currentPeriodIndex());
        float expRate = 5f + (season == null ? 0f : season.critRate);
        float expDmg = 50f + (season == null ? 0f : season.critDamage);
        check("初始面板", Math.abs(base.critRate - expRate) < 0.01f
                        && Math.abs(base.critDamage - expDmg) < 0.01f,
                "暴击率=" + base.critRate + " 爆伤=" + base.critDamage);

        // 加印记
        d.echoMarks = 100;
        MetaProgress.Stats s2 = MetaProgress.compute(d, eqs, tals, null);
        check("回溯印记加暴击率", s2.critRate > base.critRate,
                "100 印记后暴击率=" + s2.critRate + "（应 > 5）");
        check("回溯印记加爆伤", s2.critDamage > base.critDamage,
                "100 印记后爆伤=" + s2.critDamage + "（应 > 50）");

        // 穿装备（用干净存档，避免前面的印记把暴击率顶到 100 上限）
        SaveManager.SaveData dEq = new SaveManager.SaveData();
        dEq.equipped.put("weapon", "eq_wpn_02");
        dEq.equipped.put("ring", "eq_rng_01");
        MetaProgress.Stats s3 = MetaProgress.compute(dEq, eqs, tals, null);
        check("装备加属性", s3.critRate > 5f && s3.critDamage > 50f,
                "暴击率=" + s3.critRate + " 爆伤=" + s3.critDamage);

        // 套装 2 件生效
        int crack = 0;
        for (String slot : MetaProgress.SLOTS) {
            String id = dEq.equipped.get(slot);
            if (id == null) continue;
            for (com.yunluhezi.maxcrit.config.EquipDef e : eqs) {
                if (e.id.equals(id) && "set_crack".equals(e.setId)) crack++;
            }
        }
        check("裂隙套 2 件已激活", crack >= 2, "裂隙套件数=" + crack);

        // 天赋（同样用干净存档）
        SaveManager.SaveData dTal = new SaveManager.SaveData();
        dTal.talents.add("tl_k1");
        dTal.talents.add("tl_k2");
        MetaProgress.Stats s4 = MetaProgress.compute(dTal, eqs, tals, null);
        check("天赋加暴击/爆伤", s4.critRate > 5f && s4.critDamage > 50f,
                "暴击率=" + s4.critRate + " 爆伤=" + s4.critDamage);

        // 上限校验：暴击率不超过 100、爆伤不超过 500
        SaveManager.SaveData dCap = new SaveManager.SaveData();
        dCap.echoMarks = 999999;
        MetaProgress.Stats s5 = MetaProgress.compute(dCap, eqs, tals, null);
        check("暴击率上限 100", s5.critRate <= 100f, "critRate=" + s5.critRate);
        check("爆伤上限 500", s5.critDamage <= 500f, "critDamage=" + s5.critDamage);
    }

    // ---------- 技能抽取 ----------
    private static void testSkillRolling() {
        System.out.println("[技能三选一]");
        ConfigHub cfg = new ConfigHub();
        cfg.loadAll();
        com.yunluhezi.maxcrit.battle.skill.SkillSystem ss =
                new com.yunluhezi.maxcrit.battle.skill.SkillSystem(cfg);

        List<SkillDef> three = ss.rollThree(1);
        check("能抽到 3 个技能", three.size() == 3, "抽到 " + three.size() + " 个");
        boolean distinct = true;
        for (int i = 0; i < three.size(); i++)
            for (int j = i + 1; j < three.size(); j++)
                if (three.get(i).id.equals(three.get(j).id)) distinct = false;
        check("候选不重复", distinct, three.toString());

        // 满级后不再出现
        for (SkillDef d : cfg.skills) {
            for (int i = 0; i < d.maxStack; i++) ss.acquire(d);
        }
        List<SkillDef> none = ss.rollThree(10);
        check("全部满级后不再抽到", none.isEmpty(), "剩余候选 " + none.size());

        // 稀有度：配置中存在多档稀有度（实际最高 4 档）
        SkillDef rare = null, common = null;
        int maxRarity = 0;
        for (SkillDef d : cfg.skills) {
            if (d.rarity == 4 && rare == null) rare = d;
            if (d.rarity == 1 && common == null) common = d;
            if (d.rarity > maxRarity) maxRarity = d.rarity;
        }
        check("配置中存在多档稀有度", rare != null && common != null && maxRarity >= 4,
                "稀有度范围 1~" + maxRarity);
    }

    // ---------- 存档 CRC ----------
    private static void testCrcSave() {
        System.out.println("[存档校验]");
        SaveManager.SaveData d = new SaveManager.SaveData();
        d.echoMarks = 777;
        d.maxTowerFloor = 42;
        com.badlogic.gdx.utils.Json json = new com.badlogic.gdx.utils.Json();
        String payload = json.toJson(d);
        java.util.zip.CRC32 c = new java.util.zip.CRC32();
        c.update(payload.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        String crc = Long.toHexString(c.getValue());
        check("CRC 生成", crc != null && crc.length() > 0, "crc=" + crc);

        // 篡改后 CRC 必须不同
        String tampered = payload.replace("777", "999");
        java.util.zip.CRC32 c2 = new java.util.zip.CRC32();
        c2.update(tampered.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        check("篡改被检出", !crc.equals(Long.toHexString(c2.getValue())),
                "原=" + crc + " 篡改后=" + Long.toHexString(c2.getValue()));
    }

    // ---------- 回归 1：波次必须刷满全部怪物数 ----------
    private static void testWaveSpawnsAll() {
        System.out.println("[回归] 波次刷怪数");
        ConfigHub cfg = new ConfigHub();
        cfg.loadAll();

        // 1) 整局：累计刷出的怪数必须等于各波 monsterCount 之和
        WaveManager wm = new WaveManager(cfg, 8, 1f);
        int guard = 0;
        int totalSpawned = 0;
        int expected = 0;
        int lastWave = -1;
        while (!wm.finished && guard++ < 5000) {
            WaveManager.Wave cur = wm.current();
            if (cur != null && cur.index != lastWave) {
                lastWave = cur.index;
                expected += cur.monsterCount;
            }
            wm.update(0.05f, 0);
            if (wm.shouldSpawn()) {
                wm.markSpawned();
                totalSpawned++;
            }
        }
        check("整局刷出怪物数 = 各波总数", totalSpawned == expected && totalSpawned > 0,
                "实际刷出 " + totalSpawned + " 只，期望 " + expected + " 只");

        // 2) 单波：第一波必须刷满 monsterCount 只
        WaveManager wm2 = new WaveManager(cfg, 8, 1f);
        wm2.update(0.1f, 0);
        WaveManager.Wave w1 = wm2.current();
        int want = w1.monsterCount;
        int cnt = 0;
        for (int i = 0; i < 5000 && cnt < want; i++) {
            wm2.update(0.05f, 0);
            if (wm2.shouldSpawn()) { wm2.markSpawned(); cnt++; }
        }
        check("单波刷满 monsterCount", cnt == want,
                "第 1 波刷出 " + cnt + " / " + want + " 只");

        // 3) 连续两波都能刷满（验证计时器重置正确，不是只在第一波生效）
        WaveManager wm3 = new WaveManager(cfg, 8, 1f);
        wm3.update(0.1f, 0);
        int c1 = 0;
        for (int i = 0; i < 5000 && c1 < wm3.current().monsterCount; i++) {
            wm3.update(0.05f, 0);
            if (wm3.shouldSpawn()) { wm3.markSpawned(); c1++; }
        }
        // 第一波刷满后，需要场上清空才会切波；切波后继续刷第二波
        int c2 = 0;
        for (int i = 0; i < 5000; i++) {
            wm3.update(0.05f, 0);   // aliveMonsters=0 → 本波刷满即切波
            if (wm3.currentWave > 0) break;
        }
        int want2 = wm3.current() != null ? wm3.current().monsterCount : 0;
        for (int i = 0; i < 5000 && c2 < want2; i++) {
            wm3.update(0.05f, 0);
            if (wm3.shouldSpawn()) { wm3.markSpawned(); c2++; }
        }
        check("第二波也能继续刷怪", c2 == want2 && want2 > 0,
                "第 2 波刷出 " + c2 + " / " + want2 + " 只");
    }

    // ---------- 回归 2：存档 CRC 往返一致（不能读档即清档） ----------
    private static void testSaveRoundTrip() {
        System.out.println("[回归] 存档读写往返");
        com.yunluhezi.maxcrit.core.PlatformBridge bridge =
                new com.yunluhezi.maxcrit.core.PlatformBridge(null);
        bridge.setSavePath("selftest_save.json");
        // 清掉上次运行残留，保证断言从空档开始
        try {
            com.badlogic.gdx.Gdx.files.local("selftest_save.json").delete();
        } catch (Throwable ignored) {
            // 无头环境下若不可写则忽略，下面断言仍会校验往返一致性
        }

        SaveManager sm = new SaveManager(bridge);
        sm.load();
        sm.data().echoMarks = 1234;
        sm.data().maxTowerFloor = 17;
        sm.data().biggestCrit = 9999.5f;
        sm.data().unlockedEquips.add("eq_wpn_01");
        sm.data().unlockedEquips.add("eq_rng_01");
        sm.data().equipped.put("weapon", "eq_wpn_02");
        sm.data().runes.put("eq_wpn_02", new com.badlogic.gdx.utils.Array<>(
                new String[]{"rune_atk"}));
        sm.data().talents.add("tl_k1");
        sm.data().clearedStages.add("st_void");
        sm.save();

        // 重新构造一个 SaveManager 模拟「重启游戏后读档」
        SaveManager sm2 = new SaveManager(bridge);
        sm2.load();
        SaveManager.SaveData d2 = sm2.data();
        check("读档后印记保留", d2.echoMarks == 1234, "echoMarks=" + d2.echoMarks);
        check("读档后爬塔层数保留", d2.maxTowerFloor == 17, "floor=" + d2.maxTowerFloor);
        check("读档后最大暴击保留", Math.abs(d2.biggestCrit - 9999.5f) < 0.01f,
                "crit=" + d2.biggestCrit);
        check("读档后装备列表保留", d2.unlockedEquips.size == 2,
                "unlocked=" + d2.unlockedEquips);
        check("读档后穿戴保留",
                "eq_wpn_02".equals(d2.equipped.get("weapon")),
                "equipped=" + d2.equipped);
        check("读档后符文保留", d2.runes.containsKey("eq_wpn_02"),
                "runes=" + d2.runes.keySet());
        check("读档后天赋保留", d2.talents.contains("tl_k1", false),
                "talents=" + d2.talents);
        check("读档后关卡保留", d2.clearedStages.contains("st_void", false),
                "stages=" + d2.clearedStages);
        check("读档后模式未丢失", d2.unlockedModes.size >= 2,
                "modes=" + d2.unlockedModes);

        // 二次往返，确认不是「一次性巧合」
        sm2.save();
        SaveManager sm3 = new SaveManager(bridge);
        sm3.load();
        check("二次往返仍一致", sm3.data().echoMarks == 1234,
                "echoMarks=" + sm3.data().echoMarks);
    }

    // ---------- 回归 3：技能多次叠加不得平方/指数爆炸 ----------
    private static void testSkillNoExponential() {
        System.out.println("[回归] 技能叠加线性性");
        ConfigHub cfg = new ConfigHub();
        cfg.loadAll();
        SaveManager.SaveData sd = new SaveManager.SaveData();
        MetaProgress.Stats base = MetaProgress.compute(sd,
                com.yunluhezi.maxcrit.config.EquipDef.builtin(),
                com.yunluhezi.maxcrit.config.TalentDef.builtin(),
                com.yunluhezi.maxcrit.config.RuneDef.builtin());

        com.yunluhezi.maxcrit.battle.BattleWorld w =
                new com.yunluhezi.maxcrit.battle.BattleWorld(cfg, base);
        w.start(new com.yunluhezi.maxcrit.battle.BattleWorld.StageConfig());

        SkillDef bul = null, swift = null, greed = null;
        for (SkillDef d : cfg.skills) {
            if (d.id.equals("sk_bul_1")) bul = d;
            if (d.id.equals("sk_swift_1")) swift = d;
            if (d.id.equals("sk_gen_greed")) greed = d;
        }
        if (bul == null || swift == null || greed == null) {
            check("技能定义齐全", false, "缺少 sk_bul_1/sk_swift_1/sk_gen_greed");
            return;
        }

        // 最大生命：3 层 sk_bul_1 应为 base * 1.25 * 3（线性），而非 base * 1.25^3
        float hp0 = w.player.maxHp;
        float perLayer = hp0 * bul.value / 100f;
        for (int i = 0; i < 3; i++) w.applySkill(bul);
        float expectedHp = hp0 + perLayer * 3;
        check("最大生命线性叠加（非平方）",
                Math.abs(w.player.maxHp - expectedHp) < 0.01f,
                "实际 " + w.player.maxHp + "，期望 " + expectedHp
                        + "（平方会得到 " + (hp0 * 1.25f * 1.25f * 1.25f) + "）");

        // 攻速：从 base 重算，3 层 = base * 1.15^3
        float as0 = w.player.stats.attackSpeed;
        for (int i = 0; i < 3; i++) w.applySkill(swift);
        float expectedAs = as0 * (1f + swift.value / 100f) * (1f + swift.value / 100f)
                * (1f + swift.value / 100f);
        check("攻速按倍率重算（幂等可预期）",
                Math.abs(w.player.stats.attackSpeed - expectedAs) < 0.001f,
                "实际 " + w.player.stats.attackSpeed + "，期望 " + expectedAs);

        // 经验倍率：3 层贪婪 = 1.25^3，且 addExp 不再二次相乘
        for (int i = 0; i < 3; i++) w.applySkill(greed);
        float expectedMul = 1.25f * 1.25f * 1.25f;
        check("经验倍率只累乘一次",
                Math.abs(w.player.stats.expGain - expectedMul) < 0.001f,
                "expGain=" + w.player.stats.expGain + " 期望 " + expectedMul);

        // 经验倍率只在掉落处生效一次：addExp 收到什么就加什么（用极大升级门槛避免升级扣经验干扰）
        float expBefore = w.player.exp;
        w.player.expToNext = 1_000_000f;
        w.player.addExp(100f);
        check("addExp 不再平方经验",
                Math.abs((w.player.exp - expBefore) - 100f) < 0.01f,
                "实际获得 " + (w.player.exp - expBefore) + "，期望 100（平方会得到 "
                        + (100f * expectedMul) + "）");
    }

    // ---------- 进化链：基础技能进阶目标必须存在且为链终点 ----------
    private static void testEvolutionChain() {
        System.out.println("[进化链]");
        ConfigHub cfg = new ConfigHub();
        cfg.loadAll();

        int chains = 0;
        boolean targetExists = true;
        boolean terminal = true;
        for (SkillDef d : cfg.skills) {
            if (d.upgradeTo == null || d.upgradeTo.isEmpty()) continue;
            chains++;
            SkillDef up = null;
            for (SkillDef e : cfg.skills) if (e.id.equals(d.upgradeTo)) { up = e; break; }
            if (up == null) { targetExists = false; continue; }
            if (up.upgradeTo != null && !up.upgradeTo.isEmpty()) terminal = false;
        }
        check("存在基础→超武进化链", chains >= 6, "进化链条数=" + chains);
        check("进阶目标技能均存在", targetExists, "");
        check("进阶形态为链终点", terminal, "");
    }

    // ---------- 被动遗物池：数量充足且 effect 键合法 ----------
    private static void testRelicPool() {
        System.out.println("[被动遗物池]");
        ConfigHub cfg = new ConfigHub();
        cfg.loadAll();

        java.util.List<String> known = java.util.Arrays.asList(
                "crit_rate", "crit_dmg", "dmg_up", "attack_speed", "move_speed", "pickup",
                "exp", "regen", "max_hp", "shield", "damage_reduce", "cd_reduce",
                "life_steal", "echo", "summon_dmg", "summon_cap", "shockwave",
                "bullet_count", "revive", "buff");

        int relics = 0;
        boolean effectOk = true;
        for (SkillDef d : cfg.skills) {
            if (!"relic".equals(d.style)) continue;
            relics++;
            if (d.effect == null || d.effect.isEmpty() || !known.contains(d.effect)) effectOk = false;
        }
        check("遗物池数量充足", relics >= 10, "遗物数=" + relics);
        check("遗物 effect 键均可分发", effectOk, "");
    }

    // ---------- 装备确定性副词条 ----------
    private static void testEquipAffix() {
        System.out.println("[装备词条]");
        com.yunluhezi.maxcrit.config.EquipDef.Affix a1 =
                com.yunluhezi.maxcrit.config.EquipDef.rollAffixes("eq_wpn_01", 3);
        com.yunluhezi.maxcrit.config.EquipDef.Affix a2 =
                com.yunluhezi.maxcrit.config.EquipDef.rollAffixes("eq_wpn_01", 3);
        boolean same = a1.critRate == a2.critRate && a1.critDamage == a2.critDamage
                && a1.attack == a2.attack && a1.hp == a2.hp && a1.moveSpeed == a2.moveSpeed;
        check("同装备词条确定性一致", same,
                "cr=" + a1.critRate + " cd=" + a1.critDamage + " atk=" + a1.attack);

        com.yunluhezi.maxcrit.config.EquipDef.Affix a0 =
                com.yunluhezi.maxcrit.config.EquipDef.rollAffixes("eq_wpn_01", 0);
        check("凡品无副词条", a0.isEmpty(), "affix=" + a0.critRate + "/" + a0.critDamage);

        float sum3 = a1.critRate + a1.critDamage + a1.attack + a1.hp + a1.moveSpeed;
        float sum0 = a0.critRate + a0.critDamage + a0.attack + a0.hp + a0.moveSpeed;
        check("高品质词条总量高于凡品", sum3 > sum0, "q3=" + sum3 + " q0=" + sum0);
    }

    // ---------- 新增存档字段往返 + 旧档默认值 ----------
    private static void testSaveNewFields() {
        System.out.println("[存档新字段兼容]");
        com.yunluhezi.maxcrit.core.PlatformBridge bridge =
                new com.yunluhezi.maxcrit.core.PlatformBridge(null);
        bridge.setSavePath("selftest_save_new.json");
        try { com.badlogic.gdx.Gdx.files.local("selftest_save_new.json").delete(); }
        catch (Throwable ignored) { }

        SaveManager sm = new SaveManager(bridge);
        sm.load();
        sm.data().gold = 500;
        sm.data().equipLevels.put("eq_wpn_01", 7);
        sm.data().qualityPreset = 2;
        sm.data().stickSensitivity = 1.3f;
        sm.data().selectedRole = "role_blade";
        sm.data().unlockedRoles.clear();
        sm.data().unlockedRoles.add("role_necro");
        sm.data().unlockedRoles.add("role_blade");
        sm.data().ownedRunes.add("rune_crit");
        sm.data().forgeFailStreak.put("eq_wpn_01", 2);
        sm.data().encounteredMonsters.add("mon_stone");
        sm.data().encounteredSkills.add("sk_crit_1");
        sm.data().dailyClaimed.add("d_runs");
        sm.data().dailyBaseline.put("totalRuns", 5f);
        sm.data().runHistory.add("3;1200;800;胜利");
        sm.save();

        SaveManager sm2 = new SaveManager(bridge);
        sm2.load();
        SaveManager.SaveData d2 = sm2.data();
        check("金币往返保留", d2.gold == 500, "gold=" + d2.gold);
        check("强化等级往返保留", Integer.valueOf(7).equals(d2.equipLevels.get("eq_wpn_01")),
                "levels=" + d2.equipLevels);
        check("画质档位往返保留", d2.qualityPreset == 2, "quality=" + d2.qualityPreset);
        check("灵敏度往返保留", Math.abs(d2.stickSensitivity - 1.3f) < 0.01f,
                "stick=" + d2.stickSensitivity);
        check("选中角色往返保留", "role_blade".equals(d2.selectedRole), "role=" + d2.selectedRole);
        check("已解锁角色往返保留", d2.unlockedRoles.contains("role_blade", false)
                && d2.unlockedRoles.contains("role_necro", false), "roles=" + d2.unlockedRoles);
        check("符文库存往返保留", d2.ownedRunes.contains("rune_crit", false), "runes=" + d2.ownedRunes);
        check("锻造连败往返保留", Integer.valueOf(2).equals(d2.forgeFailStreak.get("eq_wpn_01")),
                "streak=" + d2.forgeFailStreak);
        check("遭遇怪物往返保留", d2.encounteredMonsters.contains("mon_stone", false),
                "m=" + d2.encounteredMonsters);
        check("遭遇技能往返保留", d2.encounteredSkills.contains("sk_crit_1", false),
                "sk=" + d2.encounteredSkills);
        check("每日领取记录往返保留", d2.dailyClaimed.contains("d_runs", false),
                "claimed=" + d2.dailyClaimed);
        check("每日基线往返保留", Math.abs(d2.dailyBaseline.get("totalRuns") - 5f) < 0.01f,
                "baseline=" + d2.dailyBaseline);
        check("历史战绩往返保留", d2.runHistory.contains("3;1200;800;胜利", false),
                "history=" + d2.runHistory);

        SaveManager.SaveData nd = new SaveManager.SaveData();
        check("旧档新字段默认值", nd.gold == 0 && nd.qualityPreset == 1
                && Math.abs(nd.stickSensitivity - 1f) < 0.01f && nd.equipLevels.isEmpty(),
                "gold=" + nd.gold + " q=" + nd.qualityPreset + " stick=" + nd.stickSensitivity);
    }

    // ---------- 装备强化线性倍率 ----------
    private static void testUpgradeMul() {
        System.out.println("[装备强化倍率]");
        List<com.yunluhezi.maxcrit.config.EquipDef> eqs =
                com.yunluhezi.maxcrit.config.EquipDef.builtin();
        List<com.yunluhezi.maxcrit.config.TalentDef> tals =
                com.yunluhezi.maxcrit.config.TalentDef.builtin();

        SaveManager.SaveData base = new SaveManager.SaveData();
        base.equipped.put("helmet", "eq_hlm_01");
        MetaProgress.Stats s0 = MetaProgress.compute(base, eqs, tals,
                com.yunluhezi.maxcrit.config.RuneDef.builtin());

        SaveManager.SaveData boosted = new SaveManager.SaveData();
        boosted.equipped.put("helmet", "eq_hlm_01");
        boosted.equipLevels.put("eq_hlm_01", 10);
        MetaProgress.Stats s1 = MetaProgress.compute(boosted, eqs, tals,
                com.yunluhezi.maxcrit.config.RuneDef.builtin());

        check("强化后生命提升", s1.maxHp > s0.maxHp, "hp " + s0.maxHp + " → " + s1.maxHp);
        // 10 级线性倍率 1.6 只作用于装备部分，基础 100 生命不乘；整体不应接近翻倍
        check("强化未发生平方膨胀", s1.maxHp < s0.maxHp * 1.5f,
                "hp " + s0.maxHp + " → " + s1.maxHp);
    }

    // ---------- 锻造配方与扣费 ----------
    private static void testForgeSystem() {
        System.out.println("[锻造逻辑]");
        check("0 级消耗 20", com.yunluhezi.maxcrit.save.ForgeSystem.costFor(0) == 20,
                "cost=" + com.yunluhezi.maxcrit.save.ForgeSystem.costFor(0));
        check("1 级消耗 40", com.yunluhezi.maxcrit.save.ForgeSystem.costFor(1) == 40,
                "cost=" + com.yunluhezi.maxcrit.save.ForgeSystem.costFor(1));
        check("满级消耗 0", com.yunluhezi.maxcrit.save.ForgeSystem.costFor(
                com.yunluhezi.maxcrit.save.ForgeSystem.MAX_LEVEL) == 0, "cost=0");

        // 保底必成：连败达阈值后下一次必成，扣费并升级、连败清零
        SaveManager.SaveData pity = new SaveManager.SaveData();
        pity.gold = 30;
        pity.forgeFailStreak.put("eq_wpn_01", com.yunluhezi.maxcrit.save.ForgeSystem.PITY_STREAK - 1);
        com.yunluhezi.maxcrit.save.ForgeSystem.Result rPity =
                com.yunluhezi.maxcrit.save.ForgeSystem.upgrade(pity, "eq_wpn_01", new java.util.Random());
        check("保底必成并升级", rPity == com.yunluhezi.maxcrit.save.ForgeSystem.Result.SUCCESS
                && pity.gold == 10
                && com.yunluhezi.maxcrit.save.ForgeSystem.levelOf(pity, "eq_wpn_01") == 1
                && com.yunluhezi.maxcrit.save.ForgeSystem.streakOf(pity, "eq_wpn_01") == 0,
                "gold=" + pity.gold + " streak=" + com.yunluhezi.maxcrit.save.ForgeSystem.streakOf(pity, "eq_wpn_01"));

        // 注入永远失败的随机源：失败不掉级、扣费、连败 +1
        java.util.Random failRng = new java.util.Random() { @Override public float nextFloat() { return 1f; } };
        SaveManager.SaveData d = new SaveManager.SaveData();
        d.gold = 30;
        check("金币足够可强化", com.yunluhezi.maxcrit.save.ForgeSystem.canUpgrade(d, "eq_wpn_01"), "gold=30");
        com.yunluhezi.maxcrit.save.ForgeSystem.Result rFail =
                com.yunluhezi.maxcrit.save.ForgeSystem.upgrade(d, "eq_wpn_01", failRng);
        check("失败不掉级且累计连败", rFail == com.yunluhezi.maxcrit.save.ForgeSystem.Result.FAILED
                && d.gold == 10
                && com.yunluhezi.maxcrit.save.ForgeSystem.levelOf(d, "eq_wpn_01") == 0
                && com.yunluhezi.maxcrit.save.ForgeSystem.streakOf(d, "eq_wpn_01") == 1,
                "gold=" + d.gold + " streak=" + com.yunluhezi.maxcrit.save.ForgeSystem.streakOf(d, "eq_wpn_01"));

        SaveManager.SaveData poor = new SaveManager.SaveData();
        poor.gold = 5;
        check("金币不足不可强化", !com.yunluhezi.maxcrit.save.ForgeSystem.canUpgrade(poor, "eq_wpn_01"), "gold=5");
        com.yunluhezi.maxcrit.save.ForgeSystem.Result rPoor =
                com.yunluhezi.maxcrit.save.ForgeSystem.upgrade(poor, "eq_wpn_01", failRng);
        check("不足时不改档", rPoor == com.yunluhezi.maxcrit.save.ForgeSystem.Result.INSUFFICIENT
                && poor.gold == 5, "gold=" + poor.gold);

        SaveManager.SaveData maxed = new SaveManager.SaveData();
        maxed.gold = 99999;
        maxed.equipLevels.put("eq_wpn_01", com.yunluhezi.maxcrit.save.ForgeSystem.MAX_LEVEL);
        check("满级不可再强化", !com.yunluhezi.maxcrit.save.ForgeSystem.canUpgrade(maxed, "eq_wpn_01"), "lv=15");
        com.yunluhezi.maxcrit.save.ForgeSystem.Result rMax =
                com.yunluhezi.maxcrit.save.ForgeSystem.upgrade(maxed, "eq_wpn_01", failRng);
        check("满级返回 MAXED", rMax == com.yunluhezi.maxcrit.save.ForgeSystem.Result.MAXED, "");
    }

    // ---------- 商店购买扣费 ----------
    private static void testShopSystem() {
        System.out.println("[商店购买]");
        List<com.yunluhezi.maxcrit.config.ShopDef> shop =
                com.yunluhezi.maxcrit.config.ShopDef.builtin();
        com.yunluhezi.maxcrit.config.ShopDef sword = shop.stream()
                .filter(s -> "shop_eq_wpn_03".equals(s.id)).findFirst().orElse(null);
        com.yunluhezi.maxcrit.config.ShopDef tp = shop.stream()
                .filter(s -> "shop_tp_1".equals(s.id)).findFirst().orElse(null);
        check("商品目录齐全", sword != null && tp != null, "商品数=" + shop.size());

        SaveManager.SaveData d = new SaveManager.SaveData();
        d.gold = 300;
        com.yunluhezi.maxcrit.save.ShopSystem.Result r1 =
                com.yunluhezi.maxcrit.save.ShopSystem.purchase(d, sword);
        check("装备购买成功并解锁", r1 == com.yunluhezi.maxcrit.save.ShopSystem.Result.OK
                && d.unlockedEquips.contains("eq_wpn_03", false) && d.gold == 0,
                "gold=" + d.gold + " unlocked=" + d.unlockedEquips);

        com.yunluhezi.maxcrit.save.ShopSystem.Result r2 =
                com.yunluhezi.maxcrit.save.ShopSystem.purchase(d, sword);
        check("重复购买判为已拥有", r2 == com.yunluhezi.maxcrit.save.ShopSystem.Result.ALREADY_OWNED, "");

        SaveManager.SaveData poor = new SaveManager.SaveData();
        com.yunluhezi.maxcrit.save.ShopSystem.Result r3 =
                com.yunluhezi.maxcrit.save.ShopSystem.purchase(poor, sword);
        check("金币不足拒绝", r3 == com.yunluhezi.maxcrit.save.ShopSystem.Result.INSUFFICIENT, "");

        SaveManager.SaveData e = new SaveManager.SaveData();
        int baseTp = e.talentPoints;
        e.echoMarks = 50;
        com.yunluhezi.maxcrit.save.ShopSystem.Result r4 =
                com.yunluhezi.maxcrit.save.ShopSystem.purchase(e, tp);
        check("天赋点兑换成功", r4 == com.yunluhezi.maxcrit.save.ShopSystem.Result.OK
                && e.talentPoints == baseTp + 1 && e.echoMarks == 0,
                "tp=" + e.talentPoints + " echo=" + e.echoMarks);
    }

    // ---------- 高阶天赋 / 第4套 / 角色换算 ----------
    private static void testTalentSetRole() {
        System.out.println("[天赋套装角色换算]");
        List<com.yunluhezi.maxcrit.config.EquipDef> eqs =
                com.yunluhezi.maxcrit.config.EquipDef.builtin();
        List<com.yunluhezi.maxcrit.config.TalentDef> tals =
                com.yunluhezi.maxcrit.config.TalentDef.builtin();

        SaveManager.SaveData dTal = new SaveManager.SaveData();
        dTal.talents.add("tl_k4");
        dTal.talents.add("tl_e4");
        dTal.talents.add("tl_b4");
        MetaProgress.Stats s = MetaProgress.compute(dTal, eqs, tals,
                com.yunluhezi.maxcrit.config.RuneDef.builtin());
        check("k4 暴击率提升", s.critRate > 5f, "crit=" + s.critRate);
        check("e4 攻速提升", s.attackSpeed > 1f, "as=" + s.attackSpeed);
        check("b4 减伤提升", s.damageReduction > 0f, "dr=" + s.damageReduction);

        MetaProgress.Stats base = MetaProgress.compute(new SaveManager.SaveData(), eqs, tals,
                com.yunluhezi.maxcrit.config.RuneDef.builtin());

        SaveManager.SaveData dSet = new SaveManager.SaveData();
        dSet.equipped.put("weapon", "eq_wpn_03");
        dSet.equipped.put("boots", "eq_bts_02");
        MetaProgress.Stats sSet = MetaProgress.compute(dSet, eqs, tals,
                com.yunluhezi.maxcrit.config.RuneDef.builtin());
        check("追猎套两件激活移速", sSet.moveSpeed > base.moveSpeed,
                "ms " + base.moveSpeed + " → " + sSet.moveSpeed);

        SaveManager.SaveData dBlade = new SaveManager.SaveData();
        dBlade.selectedRole = "role_blade";
        MetaProgress.Stats sBlade = MetaProgress.compute(dBlade, eqs, tals,
                com.yunluhezi.maxcrit.config.RuneDef.builtin());
        check("剑客攻击加成", sBlade.attack > base.attack,
                "atk " + base.attack + " → " + sBlade.attack);
    }

    // ---------- 角色解锁与选择 ----------
    private static void testRoleSystem() {
        System.out.println("[角色解锁]");
        List<com.yunluhezi.maxcrit.config.RoleDef> roles =
                com.yunluhezi.maxcrit.config.RoleDef.builtin();
        SaveManager.SaveData d = new SaveManager.SaveData();
        com.yunluhezi.maxcrit.save.RoleSystem.evaluate(d, roles);
        check("默认解锁死灵法师", d.unlockedRoles.contains("role_necro", false), "roles=" + d.unlockedRoles);
        check("开局未解锁剑客", !d.unlockedRoles.contains("role_blade", false), "");

        d.totalRuns = 10;
        com.yunluhezi.maxcrit.save.RoleSystem.evaluate(d, roles);
        check("10 局后解锁剑客", d.unlockedRoles.contains("role_blade", false), "runs=10");

        com.yunluhezi.maxcrit.config.RoleDef guard = roles.stream()
                .filter(r -> "role_guard".equals(r.id)).findFirst().orElse(null);
        check("层数不足不可选守卫", !com.yunluhezi.maxcrit.save.RoleSystem.select(d, guard), "");

        d.maxTowerFloor = 15;
        com.yunluhezi.maxcrit.save.RoleSystem.evaluate(d, roles);
        check("15 层后解锁守卫", d.unlockedRoles.contains("role_guard", false), "floor=15");
        check("已解锁可选择", com.yunluhezi.maxcrit.save.RoleSystem.select(d, guard)
                && "role_guard".equals(d.selectedRole), "role=" + d.selectedRole);
    }

    // ---------- 商店符文商品 ----------
    private static void testShopRune() {
        System.out.println("[商店符文]");
        List<com.yunluhezi.maxcrit.config.ShopDef> shop =
                com.yunluhezi.maxcrit.config.ShopDef.builtin();
        com.yunluhezi.maxcrit.config.ShopDef rune = shop.stream()
                .filter(s -> "shop_rune_crit".equals(s.id)).findFirst().orElse(null);
        check("符文商品在册", rune != null && "rune".equals(rune.kind), "");

        SaveManager.SaveData d = new SaveManager.SaveData();
        d.gold = 220;
        com.yunluhezi.maxcrit.save.ShopSystem.Result r1 =
                com.yunluhezi.maxcrit.save.ShopSystem.purchase(d, rune);
        check("符文购买入库存", r1 == com.yunluhezi.maxcrit.save.ShopSystem.Result.OK
                && d.ownedRunes.contains("rune_crit", false) && d.gold == 0,
                "runes=" + d.ownedRunes + " gold=" + d.gold);

        com.yunluhezi.maxcrit.save.ShopSystem.Result r2 =
                com.yunluhezi.maxcrit.save.ShopSystem.purchase(d, rune);
        check("重复购符文判已拥有", r2 == com.yunluhezi.maxcrit.save.ShopSystem.Result.ALREADY_OWNED, "");

        SaveManager.SaveData poor = new SaveManager.SaveData();
        com.yunluhezi.maxcrit.save.ShopSystem.Result r3 =
                com.yunluhezi.maxcrit.save.ShopSystem.purchase(poor, rune);
        check("金币不足拒绝符文", r3 == com.yunluhezi.maxcrit.save.ShopSystem.Result.INSUFFICIENT, "");
    }

    // ---------- 第 5 套炎烬 ----------
    private static void testEmberSet() {
        System.out.println("[炎烬套装]");
        List<com.yunluhezi.maxcrit.config.EquipDef> eqs =
                com.yunluhezi.maxcrit.config.EquipDef.builtin();
        List<com.yunluhezi.maxcrit.config.TalentDef> tals =
                com.yunluhezi.maxcrit.config.TalentDef.builtin();
        MetaProgress.Stats base = MetaProgress.compute(new SaveManager.SaveData(), eqs, tals,
                com.yunluhezi.maxcrit.config.RuneDef.builtin());

        SaveManager.SaveData dSet = new SaveManager.SaveData();
        dSet.equipped.put("weapon", "eq_wpn_04");
        dSet.equipped.put("amulet", "eq_amn_02");
        MetaProgress.Stats sSet = MetaProgress.compute(dSet, eqs, tals,
                com.yunluhezi.maxcrit.config.RuneDef.builtin());
        check("炎烬两件激活爆伤", sSet.critDamage > base.critDamage,
                "cd " + base.critDamage + " → " + sSet.critDamage);
    }

    // ---------- 遭遇图鉴 ----------
    private static void testEncounters() {
        System.out.println("[遭遇图鉴]");
        SaveManager.SaveData d = new SaveManager.SaveData();
        com.badlogic.gdx.utils.Array<String> m = new com.badlogic.gdx.utils.Array<>();
        m.add("mon_stone"); m.add("mon_demon");
        com.badlogic.gdx.utils.Array<String> sk = new com.badlogic.gdx.utils.Array<>();
        sk.add("sk_crit_1");
        com.yunluhezi.maxcrit.save.CollectionStats.mergeEncounters(d, m, sk);
        check("遭遇怪物记账", com.yunluhezi.maxcrit.save.CollectionStats.encounteredMonsters(d) == 2,
                "m=" + d.encounteredMonsters);
        check("遭遇技能记账", com.yunluhezi.maxcrit.save.CollectionStats.encounteredSkills(d) == 1,
                "sk=" + d.encounteredSkills);
        // 重复合并不重复累计
        com.yunluhezi.maxcrit.save.CollectionStats.mergeEncounters(d, m, sk);
        check("遭遇记录去重", com.yunluhezi.maxcrit.save.CollectionStats.encounteredMonsters(d) == 2
                && com.yunluhezi.maxcrit.save.CollectionStats.encounteredSkills(d) == 1, "");
    }

    // ---------- 画质档位同屏上限 ----------
    private static void testQualityCaps() {
        System.out.println("[画质降级上限]");
        com.yunluhezi.maxcrit.battle.BattleWorld w = new com.yunluhezi.maxcrit.battle.BattleWorld(
                new com.yunluhezi.maxcrit.config.ConfigHub(), new MetaProgress.Stats());
        w.qualityPreset = 0;
        check("低画质收紧怪物上限", w.maxMonsters() == 24 && w.maxBullets() == 40
                && w.maxExpOrbs() == 60 && w.maxSummons() == 3,
                "mon=" + w.maxMonsters() + " bullet=" + w.maxBullets());
        w.qualityPreset = 2;
        check("高画质放宽上限", w.maxMonsters() == 48 && w.maxBullets() == 100
                && w.maxExpOrbs() == 160 && w.maxSummons() == 8,
                "mon=" + w.maxMonsters() + " bullet=" + w.maxBullets());
    }

    // ---------- 符文镶嵌 ----------
    private static void testRuneSocket() {
        System.out.println("[符文镶嵌]");
        SaveManager.SaveData d = new SaveManager.SaveData();
        d.ownedRunes.add("rune_atk");
        check("库存有符文", d.ownedRunes.size == 1, "owned=" + d.ownedRunes);
        check("可镶嵌", com.yunluhezi.maxcrit.save.RuneSystem.canSlot(d, "eq_wpn_01", "rune_atk"), "");
        boolean ok = com.yunluhezi.maxcrit.save.RuneSystem.slot(d, "eq_wpn_01", "rune_atk");
        check("镶嵌成功", ok && d.ownedRunes.isEmpty()
                && com.yunluhezi.maxcrit.save.RuneSystem.socketed(d, "eq_wpn_01").contains("rune_atk", false),
                "owned=" + d.ownedRunes);
        check("镶嵌后不可重复嵌", !com.yunluhezi.maxcrit.save.RuneSystem.canSlot(d, "eq_wpn_01", "rune_atk"), "");
        boolean back = com.yunluhezi.maxcrit.save.RuneSystem.unsocket(d, "eq_wpn_01", "rune_atk");
        check("卸下回库存", back && d.ownedRunes.contains("rune_atk", false)
                && com.yunluhezi.maxcrit.save.RuneSystem.socketed(d, "eq_wpn_01").isEmpty(), "");
    }

    // ---------- 本地每日任务 ----------
    private static void testDailyTask() {
        System.out.println("[每日任务]");
        List<com.yunluhezi.maxcrit.config.DailyDef> t =
                com.yunluhezi.maxcrit.config.DailyDef.builtin();
        SaveManager.SaveData d = new SaveManager.SaveData();
        d.totalRuns = 0;
        com.yunluhezi.maxcrit.save.DailySystem.refresh(d, t);
        d.totalRuns = 2;
        com.yunluhezi.maxcrit.config.DailyDef runs =
                com.yunluhezi.maxcrit.config.DailyDef.byId(t, "d_runs");
        check("任务进度累计", Math.abs(com.yunluhezi.maxcrit.save.DailySystem.progress(d, runs) - 2f) < 0.01f,
                "progress=" + com.yunluhezi.maxcrit.save.DailySystem.progress(d, runs));
        check("达成可领取", com.yunluhezi.maxcrit.save.DailySystem.isDone(d, runs), "");
        int goldBefore = d.gold;
        boolean claim = com.yunluhezi.maxcrit.save.DailySystem.claim(d, runs);
        check("领取发放奖励", claim && d.gold > goldBefore
                && d.dailyClaimed.contains("d_runs", false), "gold=" + d.gold);
        check("不可重复领取", !com.yunluhezi.maxcrit.save.DailySystem.claim(d, runs), "");
    }

    // ---------- 本地排行榜 ----------
    private static void testRankSystem() {
        System.out.println("[本地排行]");
        SaveManager.SaveData d = new SaveManager.SaveData();
        com.yunluhezi.maxcrit.save.RankSystem.addRun(d, 3, 1000, 500, "A");
        com.yunluhezi.maxcrit.save.RankSystem.addRun(d, 5, 3000, 900, "B");
        com.yunluhezi.maxcrit.save.RankSystem.addRun(d, 2, 500, 200, "C");
        java.util.List<com.yunluhezi.maxcrit.save.RankSystem.Entry> e =
                com.yunluhezi.maxcrit.save.RankSystem.entries(d);
        check("战绩条数", e.size() == 3, "n=" + e.size());
        check("按伤害降序", e.get(0).damage == 3000f && e.get(2).damage == 500f,
                "top=" + (int) e.get(0).damage);
        check("排行行生成", com.yunluhezi.maxcrit.save.RankSystem.leaderboard(d).size == 3, "");
    }

    // ---------- 宝箱掉落框架 ----------
    private static void testLootSystem() {
        System.out.println("[掉落奖励框架]");
        java.util.Random r = new java.util.Random(7);
        var normal = com.yunluhezi.maxcrit.battle.loot.LootSystem.roll(
                com.yunluhezi.maxcrit.battle.loot.LootSystem.Quality.NORMAL, r);
        var boss = com.yunluhezi.maxcrit.battle.loot.LootSystem.roll(
                com.yunluhezi.maxcrit.battle.loot.LootSystem.Quality.BOSS, r);
        check("普通怪少量金币", normal.gold >= 2 && normal.gold <= 5, "gold=" + normal.gold);
        check("BOSS 丰厚且有提示", boss.gold >= 40 && !boss.note.isEmpty(),
                "gold=" + boss.gold + " note=" + boss.note);
    }

    // ---------- 本地赛季词缀 ----------
    private static void testSeasonSystem() {
        System.out.println("[赛季词缀]");
        List<com.yunluhezi.maxcrit.config.SeasonDef> st =
                com.yunluhezi.maxcrit.config.SeasonDef.builtin();
        check("赛季条目", st.size() == 3, "n=" + st.size());
        var s0 = com.yunluhezi.maxcrit.save.SeasonSystem.current(st, 0);
        var s3 = com.yunluhezi.maxcrit.save.SeasonSystem.current(st, 3);
        check("周期轮换回环", s0.id.equals(s3.id), "s0=" + s0.id);
        MetaProgress.Stats s = new MetaProgress.Stats();
        com.yunluhezi.maxcrit.save.SeasonSystem.apply(s, s0);
        check("嗜血赛季攻击乘算", Math.abs(s.attack - 11f) < 0.01f, "atk=" + s.attack);
    }

    // ---------- 内容池扩充：新怪物 / 新装备在册且数值不越界 ----------
    private static void testContentPool() {
        System.out.println("[内容池扩充]");
        ConfigHub cfg = new ConfigHub();
        cfg.loadAll();

        check("怪物条目扩充到 16", cfg.monsters.size() == 16, "n=" + cfg.monsters.size());
        check("装备条目扩充到 18", cfg.equips.size() == 18, "n=" + cfg.equips.size());

        java.util.Set<String> monIds = new java.util.HashSet<>();
        for (MonsterDef m : cfg.monsters) monIds.add(m.id);
        check("新增普通怪在册", monIds.contains("mon_bat") && monIds.contains("mon_cult")
                && monIds.contains("mon_beetle"), "");
        MonsterDef swift = null;
        for (MonsterDef m : cfg.monsters) if ("mon_elite_swift".equals(m.id)) swift = m;
        check("新增精英在册且非 Boss", swift != null && swift.elite && !swift.boss, "");

        java.util.Set<String> eqIds = new java.util.HashSet<>();
        for (com.yunluhezi.maxcrit.config.EquipDef e : cfg.equips) eqIds.add(e.id);
        check("新增装备在册", eqIds.contains("eq_hlm_02") && eqIds.contains("eq_cape_02")
                && eqIds.contains("eq_bts_03"), "");

        java.util.Set<String> slots = java.util.Set.of(
                "weapon", "helmet", "cape", "amulet", "boots", "ring");
        java.util.Set<String> sets = java.util.Set.of(
                "set_crack", "set_void", "set_dawn", "set_stalker", "set_ember");
        boolean bounds = true;
        StringBuilder detail = new StringBuilder();
        for (com.yunluhezi.maxcrit.config.EquipDef e : cfg.equips) {
            boolean slotOk = slots.contains(e.slot);
            boolean setOk = e.setId == null || sets.contains(e.setId);
            boolean numOk = e.critRate <= 35f && e.critDamage <= 120f && e.attack <= 12f
                    && e.hp <= 50f && e.moveSpeed <= 25f && e.quality >= 2 && e.quality <= 5;
            if (!slotOk || !setOk || !numOk) { bounds = false; detail.append(e.id).append(' '); }
        }
        check("装备部位/套装/数值不越界", bounds, detail.toString());
    }
}
