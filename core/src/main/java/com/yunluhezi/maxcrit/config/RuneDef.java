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

    /** 内置占位表：玩法定型前保持为空，缺失配置时回落到存档默认兜底换算。 */
    public static List<RuneDef> builtin() {
        return new ArrayList<>();
    }

    /** 按 id 查找符文定义，未配置返回 null（调用方走兜底逻辑）。 */
    public static RuneDef byId(List<RuneDef> table, String id) {
        if (table == null || id == null) return null;
        for (RuneDef r : table) if (r.id.equals(id)) return r;
        return null;
    }
}
