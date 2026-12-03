package com.yunluhezi.maxcrit.config;

import java.util.ArrayList;
import java.util.List;

/**
 * 符文定义（预留接口）。
 *
 * <p>镶嵌数据结构与具体玩法规则尚未定型，当前内置表为空；
 * 存档中的 {@code runes}（装备 id -> 符文 id 列表）与属性换算已就位，
 * 后续玩法定型后在此补充条目，并把 {@code MetaProgress} 切到按本表累加即可。</p>
 */
public class RuneDef {
    public String id;
    public String name;
    /** 元素系：crit 暴击 / attack 攻击 / guard 生存（预留分类）。 */
    public String element;
    /** 品质：0凡品 1精良 2稀有 3史诗 4传世 5神域 6神话。 */
    public int quality = 0;
    public String desc;
    /** 符文图标名。 */
    public String icon;

    /** 加暴击率(%)。 */
    public float critRate;
    /** 加爆伤(%)。 */
    public float critDamage;
    /** 加攻击。 */
    public float attack;
    /** 加最大生命。 */
    public float hp;
    /** 加移速。 */
    public float moveSpeed;

    public static String[] QUALITY_NAME = {
            "凡品", "精良", "稀有", "史诗", "传世", "神域", "神话"
    };

    public String qualityName() {
        int q = Math.max(0, Math.min(QUALITY_NAME.length - 1, quality));
        return QUALITY_NAME[q];
    }

    /** 描述由属性字段自动生成，便于后续补条目时复用。 */
    public String describe() {
        StringBuilder sb = new StringBuilder();
        if (critRate > 0) sb.append("暴击率+").append((int) critRate).append("% ");
        if (critDamage > 0) sb.append("爆伤+").append((int) critDamage).append("% ");
        if (attack > 0) sb.append("攻击+").append((int) attack).append(" ");
        if (hp > 0) sb.append("生命+").append((int) hp).append(" ");
        if (moveSpeed > 0) sb.append("移速+").append((int) moveSpeed).append(" ");
        return sb.toString().trim();
    }

    /** 内置符文表：暴击 / 攻击 / 生存三系；外部表缺失时回落到此。 */
    public static List<RuneDef> builtin() {
        List<RuneDef> l = new ArrayList<>();
        add(l, "rune_atk", "锐锋符文", "attack", 2, "攻击+6", 0, 0, 6f, 0f, 0f);
        add(l, "rune_crit", "暴击符文", "crit", 2, "暴击率+3% 爆伤+8%", 3f, 8f, 0, 0f, 0f);
        add(l, "rune_guard", "守护符文", "guard", 2, "生命+20", 0, 0, 0, 20f, 0f);
        add(l, "rune_wind", "疾风符文", "attack", 1, "移速+8", 0, 0, 0, 0f, 8f);
        add(l, "rune_rage", "狂怒符文", "crit", 3, "爆伤+12%", 0, 12f, 0, 0f, 0f);
        add(l, "rune_vital", "生命符文", "guard", 1, "生命+12", 0, 0, 0, 12f, 0f);
        return l;
    }

    private static void add(List<RuneDef> l, String id, String name, String element, int quality,
                            String desc, float cr, float cd, float atk, float hp, float ms) {
        RuneDef r = new RuneDef();
        r.id = id; r.name = name; r.element = element; r.quality = quality; r.desc = desc;
        r.critRate = cr; r.critDamage = cd; r.attack = atk; r.hp = hp; r.moveSpeed = ms;
        r.icon = "icon_rune_grid";
        l.add(r);
    }

    /** 按 id 查找符文定义，未配置返回 null（调用方走兜底逻辑）。 */
    public static RuneDef byId(List<RuneDef> table, String id) {
        if (table == null || id == null) return null;
        for (RuneDef r : table) if (r.id.equals(id)) return r;
        return null;
    }
}
