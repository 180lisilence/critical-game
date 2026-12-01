package com.yunluhezi.maxcrit.save;

import com.badlogic.gdx.utils.Array;
import com.yunluhezi.maxcrit.config.AchievementDef;
import com.yunluhezi.maxcrit.config.UnlockRule;
import com.yunluhezi.maxcrit.save.SaveManager.SaveData;

import java.util.ArrayList;
import java.util.List;

/**
 * 成就与神装解锁的配置化判定。
 *
 * 接线位置（见 WIRING.md）：
 *  - 在一局结束（GameScreen.onGameOver / TowerScreen 结算）之后、save() 之前调用 evaluate(data, achievements, unlocks)；
 *  - 在主菜单进入时也调用一次，保证旧存档回流后补发成就与解锁。
 * 本类只改 SaveData 内存态，落盘由调用方 saveManager.save() 完成。
 */
public final class AchievementSystem {

    private AchievementSystem() {}

    /** 一次性结算所有成就与解锁规则，返回本次新达成的成就 id（用于弹提示）。 */
    public static List<String> evaluate(SaveData d,
                                         List<AchievementDef> achievements,
                                         List<UnlockRule> unlocks) {
        List<String> newly = new ArrayList<>();
        if (d == null) return newly;
        if (d.achievements == null) d.achievements = new Array<>();
        if (d.unlockedEquips == null) d.unlockedEquips = new Array<>();

        if (achievements != null) {
            for (AchievementDef a : achievements) {
                if (a == null || a.id == null) continue;
                if (d.achievements.contains(a.id, false)) continue;
                if (compare(metric(d, a.metric), a.op, a.target)) {
                    d.achievements.add(a.id);
                    d.echoMarks += a.rewardEcho;
                    d.talentPoints += a.rewardTalentPoint;
                    newly.add(a.id);
                }
            }
        }

        if (unlocks != null) {
            for (UnlockRule u : unlocks) {
                if (u == null || u.equip == null) continue;
                if (d.unlockedEquips.contains(u.equip, false)) continue;
                if (compare(metric(d, u.metric), u.op, u.target)) {
                    d.unlockedEquips.add(u.equip);
                }
            }
        }
        return newly;
    }

    /** 读取存档中某指标的数值；未知指标返回 0。 */
    private static double metric(SaveData d, String m) {
        if (m == null) return 0;
        switch (m) {
            case "totalRuns":        return d.totalRuns;
            case "maxTowerFloor":   return d.maxTowerFloor;
            case "biggestCrit":     return d.biggestCrit;
            case "biggestDamage":   return d.biggestDamage;
            case "echoMarks":       return d.echoMarks;
            case "unlockedEquips":  return d.unlockedEquips.size;
            case "talents":         return d.talents == null ? 0 : d.talents.size;
            case "clearedStages":   return d.clearedStages == null ? 0 : d.clearedStages.size;
            default:                return 0;
        }
    }

    private static boolean compare(double actual, String op, double target) {
        if (op == null) op = ">=";
        switch (op) {
            case ">":  return actual > target;
            case "==": return Math.abs(actual - target) < 1e-6;
            case ">=":
            default:   return actual >= target;
        }
    }
}
