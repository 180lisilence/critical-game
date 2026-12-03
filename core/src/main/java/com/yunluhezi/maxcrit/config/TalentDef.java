package com.yunluhezi.maxcrit.config;

import java.util.ArrayList;
import java.util.List;

/** 天赋树配置：瞬杀 / 永续 / 神佑 三系。 */
public class TalentDef {
    public String id;
    public String name;
    /** 系：kill / endless / bless */
    public String branch;
    public String desc;
    public int tier = 1;
    public int cost = 1;
    /** 需要的父节点。 */
    public String parent;
    /** 效果参数。 */
    public float value;

    public static List<TalentDef> builtin() {
        List<TalentDef> l = new ArrayList<>();
        add(l, "tl_k1", "锋锐", "kill", "暴击率 +5%", 1, 1, null, 5f);
        add(l, "tl_k2", "碎星", "kill", "爆伤 +20%", 2, 1, "tl_k1", 20f);
        add(l, "tl_k3", "瞬杀", "kill", "残血额外 +25% 伤害", 3, 2, "tl_k2", 25f);
        add(l, "tl_e1", "迅捷", "endless", "移速 +8%", 1, 1, null, 8f);
        add(l, "tl_e2", "永续", "endless", "生命 +15%", 2, 1, "tl_e1", 15f);
        add(l, "tl_e3", "不息", "endless", "攻速 +10%", 3, 2, "tl_e2", 10f);
        add(l, "tl_b1", "护盾", "bless", "开局 1 次护盾", 1, 1, null, 1f);
        add(l, "tl_b2", "神佑", "bless", "受伤 -12%", 2, 1, "tl_b1", 12f);
        add(l, "tl_b3", "回溯", "bless", "开局回 30% 生命", 3, 2, "tl_b2", 30f);
        // 第四阶高阶节点（前置链沿用 parent；面板三层布局外的扩展位）
        add(l, "tl_k4", "屠戮", "kill", "暴击率 +10%", 4, 3, "tl_k3", 10f);
        add(l, "tl_e4", "迅影", "endless", "攻速 +12%", 4, 3, "tl_e3", 12f);
        add(l, "tl_b4", "坚壁", "bless", "受伤 -10%", 4, 3, "tl_b3", 10f);
        return l;
    }

    private static void add(List<TalentDef> l, String id, String name, String branch, String desc,
                            int tier, int cost, String parent, float value) {
        TalentDef d = new TalentDef();
        d.id = id; d.name = name; d.branch = branch; d.desc = desc;
        d.tier = tier; d.cost = cost; d.parent = parent; d.value = value;
        l.add(d);
    }
}
