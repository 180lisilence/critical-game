package com.yunluhezi.maxcrit.save;

import com.yunluhezi.maxcrit.config.SeasonDef;

import java.util.List;

/**
 * 本地赛季词缀：按周周期轮换，纯数据层，不依赖联网同步。
 */
public final class SeasonSystem {

    /** 赛季轮换周期（天）。 */
    public static final int PERIOD_DAYS = 7;

    private SeasonSystem() {}

    /** 由周期序号（可注入便于自测）取当前赛季；表空返回 null。 */
    public static SeasonDef current(List<SeasonDef> table, long periodIndex) {
        if (table == null || table.isEmpty()) return null;
        int idx = (int) Math.floorMod(periodIndex, table.size());
        return table.get(idx);
    }

    /** 当前自然周对应的周期序号。 */
    public static long currentPeriodIndex() {
        return System.currentTimeMillis() / 1000L / 86400L / PERIOD_DAYS;
    }

    /** 把赛季词缀修正应用到入局属性；null 安全。 */
    public static void apply(MetaProgress.Stats s, SeasonDef season) {
        if (s == null || season == null) return;
        s.attack *= season.attackMul;
        s.maxHp *= season.hpMul;
        s.moveSpeed *= season.speedMul;
        s.allDamageMul *= season.allDamageMul;
        s.critRate += season.critRate;
        s.critDamage += season.critDamage;
        s.damageReduction += season.damageReduction;
    }
}
