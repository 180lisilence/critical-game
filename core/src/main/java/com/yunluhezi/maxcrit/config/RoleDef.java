package com.yunluhezi.maxcrit.config;

import java.util.ArrayList;
import java.util.List;

/**
 * 角色（职业）定义模板。
 *
 * <p>每个角色提供基础面板修正：生命倍率 / 攻击倍率 / 暴击率加成；
 * 解锁条件按存档指标（metric）达到 target 后由 {@code RoleSystem} 判定。</p>
 */
public class RoleDef {
    public String id;
    public String name;
    public String desc;
    /** 生命倍率（线性，默认 1）。 */
    public float hpMul = 1f;
    /** 攻击倍率（线性，默认 1）。 */
    public float attackMul = 1f;
    /** 暴击率加成（%）。 */
    public float critRateBonus = 0f;
    /** 解锁指标：totalRuns / maxTowerFloor / echoMarks / biggestCrit / biggestDamage。 */
    public String unlockMetric;
    public float unlockTarget;
    public String icon;

    public static List<RoleDef> builtin() {
        List<RoleDef> l = new ArrayList<>();
        add(l, "role_necro", "死灵法师", "初始角色，属性均衡", 1f, 1f, 0f, null, 0f, "hero_necro");
        add(l, "role_blade", "逐剑客", "攻击 +10%，通关 10 局解锁", 1f, 1.10f, 0f, "totalRuns", 10f, "hero_necro");
        add(l, "role_guard", "坚壁守卫", "生命 +15%，爬塔 15 层解锁", 1.15f, 1f, 0f, "maxTowerFloor", 15f, "hero_necro");
        return l;
    }

    private static void add(List<RoleDef> l, String id, String name, String desc,
                            float hpMul, float attackMul, float crit,
                            String metric, float target, String icon) {
        RoleDef d = new RoleDef();
        d.id = id; d.name = name; d.desc = desc;
        d.hpMul = hpMul; d.attackMul = attackMul; d.critRateBonus = crit;
        d.unlockMetric = metric; d.unlockTarget = target; d.icon = icon;
        l.add(d);
    }

    public static RoleDef byId(List<RoleDef> table, String id) {
        if (table == null || id == null) return null;
        for (RoleDef r : table) if (r.id.equals(id)) return r;
        return null;
    }
}
