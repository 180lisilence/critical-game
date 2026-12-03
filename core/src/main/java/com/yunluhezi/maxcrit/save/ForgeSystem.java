package com.yunluhezi.maxcrit.save;

import com.yunluhezi.maxcrit.save.SaveManager.SaveData;

import java.util.Random;

/**
 * 装备锻造（强化）逻辑：纯数据层，不依赖渲染。
 *
 * <p>强化为线性成长：每级提供 6% 属性倍率（见 {@link MetaProgress}），封顶 {@link #MAX_LEVEL}。
 * 高等级存在失败率；失败不掉级、不降级，扣除本次材料金币，并累计连败计数；
 * 连败达到 {@link #PITY_STREAK} 后下一次必成（保底）。</p>
 */
public final class ForgeSystem {

    /** 强化等级封顶。 */
    public static final int MAX_LEVEL = 15;
    /** 每级基础金币消耗，实际消耗 = baseCost * (当前等级 + 1)。 */
    public static final int BASE_COST = 20;
    /** 连败保底次数：累计失败达到该值后，下一次强化必成。 */
    public static final int PITY_STREAK = 3;

    public enum Result { SUCCESS, FAILED, INSUFFICIENT, MAXED }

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

    /** 当前连败计数（未记录按 0 计）。 */
    public static int streakOf(SaveData d, String equipId) {
        if (d == null || d.forgeFailStreak == null || equipId == null) return 0;
        Integer v = d.forgeFailStreak.get(equipId);
        return v == null ? 0 : Math.max(0, v);
    }

    /**
     * 当前等级的基础成功率（不含保底）：等级越高略降，下限 {@code FLOOR_CHANCE}。
     * 仅供面板展示与自测，实际成败还受保底计数影响。
     */
    public static float successChance(int currentLevel) {
        int lv = Math.max(0, Math.min(MAX_LEVEL, currentLevel));
        float floor = 0.55f;
        return Math.max(floor, 0.90f - lv * 0.02f);
    }

    /** 是否已触发保底（连败达阈值，下一次必成）。 */
    public static boolean isPity(SaveData d, String equipId) {
        return streakOf(d, equipId) >= PITY_STREAK - 1;
    }

    /** 是否可强化：未封顶且金币足够。 */
    public static boolean canUpgrade(SaveData d, String equipId) {
        if (d == null || equipId == null) return false;
        int lv = levelOf(d, equipId);
        if (lv >= MAX_LEVEL) return false;
        return d.gold >= costFor(lv);
    }

    /** 执行一次强化（内部随机源）。 */
    public static Result upgrade(SaveData d, String equipId) {
        return upgrade(d, equipId, new Random());
    }

    /**
     * 执行一次强化，可注入随机源便于无头自测。
     * 成功：扣费、等级 +1、连败清零；失败：扣费、不掉级、连败 +1；保底命中必成。
     * 金币不足 / 已满级时存档不变。
     */
    public static Result upgrade(SaveData d, String equipId, Random rng) {
        if (d == null || equipId == null) return Result.MAXED;
        int lv = levelOf(d, equipId);
        if (lv >= MAX_LEVEL) return Result.MAXED;
        int cost = costFor(lv);
        if (d.gold < cost) return Result.INSUFFICIENT;

        boolean success = isPity(d, equipId) || rng.nextFloat() < successChance(lv);
        d.gold -= cost;

        if (success) {
            d.equipLevels.put(equipId, lv + 1);
            if (d.forgeFailStreak != null) d.forgeFailStreak.remove(equipId);
            return Result.SUCCESS;
        }

        int streak = streakOf(d, equipId) + 1;
        if (d.forgeFailStreak == null) d.forgeFailStreak = new java.util.LinkedHashMap<>();
        d.forgeFailStreak.put(equipId, streak);
        return Result.FAILED;
    }
}
