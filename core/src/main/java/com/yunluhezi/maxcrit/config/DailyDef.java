package com.yunluhezi.maxcrit.config;

import java.util.ArrayList;
import java.util.List;

/**
 * 每日任务定义（本地周期，不依赖联网同步）。
 *
 * <p>进度按存档累计指标与当日基线的差值计算；达成后可一次性领取奖励。
 * metric 取值：totalRuns / maxTowerFloor / biggestCrit / biggestDamage / echoMarks。</p>
 */
public class DailyDef {
    public String id;
    public String name;
    public String desc;
    public String metric;
    public float target;
    public int rewardGold;
    public int rewardEcho;
    public int rewardTalentPoint;

    public static List<DailyDef> builtin() {
        List<DailyDef> l = new ArrayList<>();
        add(l, "d_runs", "每日出击", "完成 2 局对局", "totalRuns", 2, 40, 10, 0);
        add(l, "d_tower", "登高望远", "爬塔累计推进 5 层", "maxTowerFloor", 5, 30, 8, 0);
        add(l, "d_damage", "伤害堆砌", "单局最大伤害累计达到 20000", "biggestDamage", 20000, 30, 8, 0);
        add(l, "d_crit", "暴击修行", "单次最大暴击累计达到 1000", "biggestCrit", 1000, 20, 6, 1);
        return l;
    }

    private static void add(List<DailyDef> l, String id, String name, String desc, String metric,
                            float target, int gold, int echo, int tp) {
        DailyDef d = new DailyDef();
        d.id = id; d.name = name; d.desc = desc; d.metric = metric; d.target = target;
        d.rewardGold = gold; d.rewardEcho = echo; d.rewardTalentPoint = tp;
        l.add(d);
    }

    public static DailyDef byId(List<DailyDef> table, String id) {
        if (table == null || id == null) return null;
        for (DailyDef d : table) if (d.id.equals(id)) return d;
        return null;
    }
}
