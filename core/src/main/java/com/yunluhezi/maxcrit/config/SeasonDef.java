package com.yunluhezi.maxcrit.config;

import java.util.ArrayList;
import java.util.List;

/**
 * 本地周期赛季词缀定义（不联网，按周轮换）。
 *
 * <p>倍率字段乘算（攻击 / 生命 / 移速 / 总伤），百分比字段加算（暴击率 / 爆伤 / 减伤）。</p>
 */
public class SeasonDef {
    public String id;
    public String name;
    public String desc;
    public float attackMul = 1f;
    public float hpMul = 1f;
    public float speedMul = 1f;
    public float allDamageMul = 1f;
    public float critRate = 0f;
    public float critDamage = 0f;
    public float damageReduction = 0f;

    public static List<SeasonDef> builtin() {
        List<SeasonDef> l = new ArrayList<>();

        SeasonDef blood = new SeasonDef();
        blood.id = "season_blood"; blood.name = "嗜血赛季";
        blood.desc = "攻击 +10%，爆伤 +10%";
        blood.attackMul = 1.10f; blood.critDamage = 10f;
        l.add(blood);

        SeasonDef guard = new SeasonDef();
        guard.id = "season_guard"; guard.name = "坚壁赛季";
        guard.desc = "生命 +12%，减伤 +5%";
        guard.hpMul = 1.12f; guard.damageReduction = 5f;
        l.add(guard);

        SeasonDef hunt = new SeasonDef();
        hunt.id = "season_hunt"; hunt.name = "疾风赛季";
        hunt.desc = "移速 +8%，暴击率 +3%";
        hunt.speedMul = 1.08f; hunt.critRate = 3f;
        l.add(hunt);

        return l;
    }

    public static SeasonDef byId(List<SeasonDef> table, String id) {
        if (table == null || id == null) return null;
        for (SeasonDef d : table) if (d.id.equals(id)) return d;
        return null;
    }
}
