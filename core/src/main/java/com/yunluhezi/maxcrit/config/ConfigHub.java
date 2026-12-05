package com.yunluhezi.maxcrit.config;

import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.Gdx;

import java.util.ArrayList;
import java.util.List;

/**
 * 配置表中心：技能 / 怪物 / 装备 / 天赋 / 关卡。
 * 全部 JSON 驱动，禁止硬编码数值；缺失时回落到程序内置默认值，保证游戏始终可启动。
 */
public class ConfigHub {

    public final List<SkillDef> skills = new ArrayList<>();
    public final List<MonsterDef> monsters = new ArrayList<>();
    public final List<EquipDef> equips = new ArrayList<>();
    public final List<TalentDef> talents = new ArrayList<>();
    public final List<StageDef> stages = new ArrayList<>();
    public final List<AchievementDef> achievements = new ArrayList<>();
    public final List<UnlockRule> unlocks = new ArrayList<>();
    public final List<RuneDef> runes = new ArrayList<>();

    public void loadAll() {
        skills.clear();
        monsters.clear();
        equips.clear();
        talents.clear();
        stages.clear();
        achievements.clear();
        unlocks.clear();
        runes.clear();

        loadArray("config/skill.json", "skills", SkillDef.class, skills);
        loadArray("config/monster.json", "monsters", MonsterDef.class, monsters);
        loadArray("config/equip.json", "equips", EquipDef.class, equips);
        loadArray("config/talent.json", "talents", TalentDef.class, talents);
        loadArray("config/achievement.json", "achievements", AchievementDef.class, achievements);
        loadArray("config/unlock.json", "unlocks", UnlockRule.class, unlocks);
        loadArray("config/rune.json", "runes", RuneDef.class, runes);

        if (skills.isEmpty()) skills.addAll(ConfigHub.defaultSkills());
        if (monsters.isEmpty()) monsters.addAll(ConfigHub.defaultMonsters());
        if (equips.isEmpty()) equips.addAll(EquipDef.builtin());
        if (talents.isEmpty()) talents.addAll(TalentDef.builtin());
        if (runes.isEmpty()) runes.addAll(RuneDef.builtin());
        stages.addAll(ConfigHub.defaultStages());
    }

    private <T> void loadArray(String path, String key, Class<T> clazz, List<T> out) {
        try {
            if (Gdx.files == null || !Gdx.files.internal(path).exists()) return;
            JsonValue root = new JsonReader().parse(Gdx.files.internal(path));
            JsonValue arr = root.get(key);
            if (arr == null || arr.isArray() == false) return;
            for (JsonValue v : arr) {
                T item = new com.badlogic.gdx.utils.Json().fromJson(clazz, v.toString());
                if (item != null) out.add(item);
            }
        } catch (Exception e) {
            if (Gdx.app != null) Gdx.app.error("ConfigHub", "load " + path + " failed: " + e.getMessage());
            else System.err.println("ConfigHub: load " + path + " failed: " + e.getMessage());
        }
    }

    // ===================== 内置默认配置 =====================

    public static List<SkillDef> defaultSkills() {
        List<SkillDef> l = new ArrayList<>();
        // 暴击瞬杀流
        s(l, "sk_crit_1", "裂隙贯穿", "crit", "主武器伤害 +20%", 1, 5, 12f, "skill_crit", 20f, "sk_crit_1_ex");
        s(l, "sk_crit_2", "超额暴击", "crit", "暴击率 +8%，爆伤 +15%", 2, 5, 9f, "skill_crit", 8f, "sk_crit_2_ex");
        s(l, "sk_crit_3", "满级冲击", "crit", "满级暴击时冲击波伤害 +40%", 3, 3, 5f, "skill_crit", 40f, null);
        // 极速连打流
        s(l, "sk_swift_1", "疾风连射", "swift", "攻速 +15%", 1, 5, 12f, "skill_swift", 15f, "sk_swift_1_ex");
        s(l, "sk_swift_2", "多重弹道", "swift", "子弹数量 +1", 2, 4, 8f, "skill_swift", 1f, null);
        s(l, "sk_swift_3", "极速", "swift", "暴击判定 +10%（对高攻速加成）", 3, 3, 5f, "skill_swift", 10f, null);
        // 虚空召唤流
        s(l, "sk_void_1", "虚空召唤", "void", "召唤 1 个自动攻击的虚空之影", 3, 3, 6f, "skill_void", 1f, "sk_void_1_ex");
        s(l, "sk_void_2", "深渊凝视", "void", "召唤物伤害 +50%", 2, 4, 7f, "skill_void", 50f, null);
        s(l, "sk_void_3", "虚空裂隙", "void", "召唤物数量上限 +1", 4, 2, 4f, "skill_void", 1f, null);
        // 壁垒生存流
        s(l, "sk_bul_1", "能量护盾", "bulwark", "最大生命 +25%", 1, 5, 12f, "skill_bulwark", 25f, "sk_bul_1_ex");
        s(l, "sk_bul_2", "荆棘外壳", "bulwark", "受到伤害 -15%", 2, 4, 8f, "skill_bulwark", 15f, null);
        s(l, "sk_bul_3", "不朽", "bulwark", "每 30 秒免疫一次致命伤", 4, 2, 4f, "skill_bulwark", 1f, null);
        // 重生回溯流
        s(l, "sk_reb_1", "回溯印记", "rebirth", "每 60 秒获得 1 个印记（提升暴击率上限）", 3, 3, 6f, "skill_rebirth", 1f, null);
        s(l, "sk_reb_2", "死亡凝视", "rebirth", "死亡时原地复活并回复 50% 生命", 4, 1, 3f, "skill_rebirth", 50f, null);
        s(l, "sk_reb_3", "时之沙漏", "rebirth", "技能冷却缩减 20%", 2, 4, 7f, "skill_rebirth", 20f, "sk_reb_3_ex");
        // 通用
        s(l, "sk_gen_magnet", "磁力核心", "gen", "拾取半径 +80%", 1, 5, 10f, "icon_rune_grid", 80f, null);
        s(l, "sk_gen_greed", "贪婪", "gen", "经验获取 +25%", 1, 5, 10f, "icon_rune_grid", 25f, null);
        s(l, "sk_gen_god", "神之左手", "gen", "全部伤害 +10%", 3, 4, 8f, "icon_rune_grid", 10f, null);

        // 超武（进化形态）
        s(l, "sk_crit_1_ex", "破天裂隙", "crit", "【超武】主武器伤害 +45%", 5, 1, 3f, "skill_crit", 45f, null);
        s(l, "sk_crit_2_ex", "屠戮临界", "crit", "【超武】暴击率 +12%，爆伤 +25%", 5, 1, 3f, "skill_crit", 12f, null);
        s(l, "sk_swift_1_ex", "暴风倾泻", "swift", "【超武】攻速 +30%", 5, 1, 3f, "skill_swift", 30f, null);
        s(l, "sk_void_1_ex", "虚空主宰", "void", "【超武】召唤上限 +2，并立即召唤两个之影", 5, 1, 3f, "skill_void", 2f, null);
        s(l, "sk_bul_1_ex", "不朽壁垒", "bulwark", "【超武】最大生命 +40%", 5, 1, 3f, "skill_bulwark", 40f, null);
        s(l, "sk_reb_3_ex", "时空凝滞", "rebirth", "【超武】冷却缩减 +35%", 5, 1, 3f, "skill_rebirth", 35f, null);

        // 被动遗物池（style=relic，按 effect 分发）
        relic(l, "rel_crit_rate", "锐利直觉", "crit_rate", "暴击率 +4%", 1, 3, 9f, "skill_crit", 4f, 1);
        relic(l, "rel_crit_dmg", "血战獠牙", "crit_dmg", "爆伤 +12%", 1, 3, 9f, "skill_crit", 12f, 1);
        relic(l, "rel_shock", "碾压重击", "shockwave", "满级暴击冲击波 +25%", 3, 2, 5f, "skill_crit", 25f, 2);
        relic(l, "rel_lifesteal", "嗜血利刃", "life_steal", "造成伤害的 3% 转化为生命", 3, 2, 5f, "skill_crit", 3f, 2);
        relic(l, "rel_hp", "坚韧骨髓", "max_hp", "最大生命 +15%", 1, 3, 9f, "skill_bulwark", 15f, 1);
        relic(l, "rel_regen", "生命契约", "regen", "每秒回复 2 点生命", 2, 3, 7f, "skill_bulwark", 2f, 1);
        relic(l, "rel_shield", "圣光护符", "shield", "获得 20 点护盾", 2, 2, 7f, "skill_bulwark", 20f, 1);
        relic(l, "rel_reduce", "石肤", "damage_reduce", "受到伤害 -8%", 2, 3, 7f, "skill_bulwark", 8f, 1);
        relic(l, "rel_revive", "不灭魂焰", "revive", "复活机会 +1", 4, 1, 3f, "skill_bulwark", 1f, 3);
        relic(l, "rel_move", "风之踏", "move_speed", "移动速度 +10%", 1, 3, 9f, "skill_swift", 10f, 1);
        relic(l, "rel_cast", "迅法", "cd_reduce", "冷却缩减 +10%", 2, 2, 7f, "skill_rebirth", 10f, 2);
        relic(l, "rel_bullet", "扩散弹巢", "bullet_count", "弹道数量 +1", 3, 2, 5f, "skill_swift", 1f, 2);
        relic(l, "rel_summon", "暗影仆从", "summon_cap", "召唤上限 +1", 3, 2, 5f, "skill_void", 1f, 2);
        relic(l, "rel_summon_dmg", "魂器强化", "summon_dmg", "召唤物伤害 +30%", 2, 3, 7f, "skill_void", 30f, 1);
        relic(l, "rel_magnet", "拾荒者", "pickup", "拾取半径 +50%", 1, 3, 9f, "icon_rune_grid", 50f, 1);
        relic(l, "rel_greed", "寻宝贪欲", "exp", "经验获取 +15%", 1, 3, 9f, "icon_rune_grid", 15f, 1);
        relic(l, "rel_echo", "回溯残响", "echo", "每分钟印记 +1", 3, 2, 5f, "skill_rebirth", 1f, 2);
        relic(l, "rel_dmg", "狂战之心", "dmg_up", "全部伤害 +8%", 2, 3, 7f, "skill_crit", 8f, 1);
        relic(l, "rel_buff", "神佑祝福", "buff", "增益效果 +12%", 2, 3, 7f, "icon_rune_grid", 12f, 1);
        relic(l, "rel_aspeed", "疾速扳机", "attack_speed", "攻速 +10%", 1, 3, 9f, "skill_swift", 10f, 1);
        return l;
    }

    private static void s(List<SkillDef> l, String id, String name, String style, String desc,
                          int rarity, int maxStack, float weight, String icon, float value,
                          String upgradeTo) {
        SkillDef d = new SkillDef();
        d.id = id; d.name = name; d.style = style; d.desc = desc;
        d.rarity = rarity; d.maxStack = maxStack; d.weight = weight;
        d.icon = icon; d.value = value; d.upgradeTo = upgradeTo;
        l.add(d);
    }

    private static void relic(List<SkillDef> l, String id, String name, String effect, String desc,
                              int rarity, int maxStack, float weight, String icon, float value,
                              int minLevel) {
        SkillDef d = new SkillDef();
        d.id = id; d.name = name; d.style = "relic"; d.effect = effect; d.desc = desc;
        d.rarity = rarity; d.maxStack = maxStack; d.weight = weight;
        d.icon = icon; d.value = value; d.minLevel = minLevel;
        l.add(d);
    }

    public static List<MonsterDef> defaultMonsters() {
        List<MonsterDef> l = new ArrayList<>();
        m(l, "mon_stone", "石魔", 30, 55, 8, 0, 3, 22, "enemy_stone", "chase", false, false, null, 0);
        m(l, "mon_demon", "暗影恶魔", 45, 80, 11, 5, 4, 24, "enemy_demon", "chase", false, false, null, 0);
        m(l, "mon_golem", "熔核巨像", 120, 40, 16, 10, 8, 32, "enemy_golem", "chase", false, false, null, 0);
        m(l, "mon_wisp", "幽光浮灵", 24, 95, 7, 0, 4, 18, "enemy_demon", "chase", false, false, "swift", 0);
        m(l, "mon_spitter", "酸蚀爬虫", 36, 70, 9, 0, 5, 20, "enemy_stone", "chase", false, false, "explode", 14);
        m(l, "mon_brute", "裂地蛮兵", 90, 48, 14, 5, 7, 28, "enemy_golem", "charger", false, false, null, 0);
        m(l, "mon_bat", "疾翼蝠", 26, 108, 8, 0, 3, 18, "enemy_demon", "chase", false, false, "swift", 0);
        m(l, "mon_cult", "蚀影术士", 44, 72, 10, 8, 5, 22, "enemy_demon", "chase", false, false, "resist", 8);
        m(l, "mon_beetle", "岩甲甲虫", 105, 42, 13, 0, 7, 28, "enemy_stone", "chase", false, false, "shield", 80);
        m(l, "mon_elite", "深渊精英", 260, 60, 22, 15, 15, 38, "enemy_demon", "chase", true, false, null, 0);
        m(l, "mon_elite_shield", "圣域卫士", 300, 55, 20, 10, 16, 36, "enemy_golem", "chase", true, false, "shield", 120);
        m(l, "mon_elite_split", "分裂母体", 240, 52, 18, 5, 15, 34, "enemy_stone", "chase", true, false, "split", 0);
        m(l, "mon_elite_resist", "磐石守卫", 280, 45, 17, 30, 16, 34, "enemy_golem", "chase", true, false, "resist", 15);
        m(l, "mon_elite_swift", "疾风猎手", 250, 100, 19, 5, 16, 36, "enemy_demon", "chase", true, false, "swift", 0);
        m(l, "mon_boss", "裂隙主宰", 1200, 45, 30, 25, 60, 60, "enemy_golem", "chase", true, true, null, 0);
        m(l, "mon_boss_2", "深渊吞噬者", 1400, 50, 34, 20, 70, 58, "enemy_demon", "charger", true, true, "explode", 60);
        return l;
    }

    private static void m(List<MonsterDef> l, String id, String name, float hp, float speed,
                          float dmg, float resist, float exp, float r, String tex, String ai,
                          boolean elite, boolean boss, String affix, float affixValue) {
        MonsterDef d = new MonsterDef();
        d.id = id; d.name = name; d.hp = hp; d.speed = speed; d.damage = dmg;
        d.critResist = resist; d.exp = exp; d.radius = r; d.texture = tex; d.ai = ai;
        d.elite = elite; d.boss = boss; d.affix = affix; d.affixValue = affixValue;
        l.add(d);
    }

    public static List<StageDef> defaultStages() {
        List<StageDef> l = new ArrayList<>();
        st(l, "st_void", "虚空初隙", 1, 8, 60f);
        st(l, "st_star", "星陨深渊", 2, 10, 80f);
        st(l, "st_chaos", "混沌边界", 3, 12, 100f);
        st(l, "st_dawn", "破晓终境", 4, 14, 120f);
        return l;
    }

    private static void st(List<StageDef> l, String id, String name, int order, int waveCount, float monsterHpScale) {
        StageDef d = new StageDef();
        d.id = id; d.name = name; d.order = order; d.waveCount = waveCount;
        d.monsterHpScale = monsterHpScale;
        l.add(d);
    }

    public SkillDef skill(String id) {
        for (SkillDef s : skills) if (s.id.equals(id)) return s;
        return null;
    }

    public MonsterDef monster(String id) {
        for (MonsterDef m : monsters) if (m.id.equals(id)) return m;
        return null;
    }

    /** 按 id 查符文定义，未配置返回 null。 */
    public RuneDef rune(String id) {
        return RuneDef.byId(runes, id);
    }
}
