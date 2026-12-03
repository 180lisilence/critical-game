package com.yunluhezi.maxcrit.save;

import com.yunluhezi.maxcrit.save.SaveManager.SaveData;

/**
 * 装备锻造（强化）逻辑：纯数据层，不依赖渲染。
 *
 * <p>强化为线性成长：每级提供 6% 属性倍率（见 {@link MetaProgress}），封顶 {@link #MAX_LEVEL}；
 * 金币消耗随等级递增，强化必成、不降级（保底规则）。失败率字段预留，本轮不接入随机失败。</p>
 */
public final class ForgeSystem {

    /** 强化等级封顶。 */
    public static final int MAX_LEVEL = 15;
    /** 每级基础金币消耗，实际消耗 = baseCost * (当前等级 + 1)。 */
    public static final int BASE_COST = 20;

    private ForgeSystem() {}

    /** 当前强化等级（未强化按 0 计）。 */
    public static int levelOf(SaveData d, String equipId) {
        if (d == null || d.equipLevels == null || equipId == null) return 0;
        Integer v = d.equipLevels.get(equipId);
        if (v == null) return 0;
        return Math.max(0, Math.min(MAX_LEVEL, v));
    }

    /** 从当前等级强化到下一级所需金币；已满级返回 0。 */
    public static int costFor(int currentLevel) {
        int lv = Math.max(0, Math.min(MAX_LEVEL, currentLevel));
        if (lv >= MAX_LEVEL) return 0;
        return BASE_COST * (lv + 1);
    }

    /** 是否可强化：未封顶且金币足够。 */
    public static boolean canUpgrade(SaveData d, String equipId) {
        if (d == null || equipId == null) return false;
        int lv = levelOf(d, equipId);
        if (lv >= MAX_LEVEL) return false;
        return d.gold >= costFor(lv);
    }

    /**
     * 执行一次强化：校验通过则扣费并等级 +1。
     * @return true 强化成功；false 表示已满级或金币不足，存档不变。
     */
    public static boolean upgrade(SaveData d, String equipId) {
        if (!canUpgrade(d, equipId)) return false;
        int lv = levelOf(d, equipId);
        d.gold -= costFor(lv);
        d.equipLevels.put(equipId, lv + 1);
        return true;
    }
}
