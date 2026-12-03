package com.yunluhezi.maxcrit.save;

import com.yunluhezi.maxcrit.config.RoleDef;
import com.yunluhezi.maxcrit.save.SaveManager.SaveData;

import java.util.List;

/**
 * 角色解锁与选择：纯数据层。
 * 解锁条件按存档指标达到阈值判定；选择仅允许已解锁角色。
 */
public final class RoleSystem {

    private RoleSystem() {}

    /** 是否已解锁（已在列表中，或满足解锁指标）。 */
    public static boolean isUnlocked(SaveData d, RoleDef r) {
        if (d == null || r == null) return false;
        if (d.unlockedRoles != null && d.unlockedRoles.contains(r.id, false)) return true;
        if (r.unlockMetric == null || r.unlockMetric.isEmpty()) return true;
        return metric(d, r.unlockMetric) >= r.unlockTarget;
    }

    /** 回流补发：把已满足条件的角色加入解锁列表。 */
    public static void evaluate(SaveData d, List<RoleDef> table) {
        if (d == null || table == null) return;
        for (RoleDef r : table) {
            if (r == null || r.id == null) continue;
            if (isUnlocked(d, r) && !d.unlockedRoles.contains(r.id, false)) {
                d.unlockedRoles.add(r.id);
            }
        }
    }

    /** 选择角色；未解锁返回 false，存档不变。 */
    public static boolean select(SaveData d, RoleDef r) {
        if (!isUnlocked(d, r)) return false;
        d.selectedRole = r.id;
        return true;
    }

    /** 解锁条件的可读描述；初始角色返回空串。 */
    public static String describeUnlock(RoleDef r) {
        if (r == null || r.unlockMetric == null || r.unlockMetric.isEmpty()) return "初始角色";
        String label;
        switch (r.unlockMetric) {
            case "totalRuns":     label = "完成 " + (int) r.unlockTarget + " 局"; break;
            case "maxTowerFloor": label = "爬塔到达 " + (int) r.unlockTarget + " 层"; break;
            case "echoMarks":     label = "持有 " + (int) r.unlockTarget + " 回溯印记"; break;
            case "biggestCrit":   label = "单次暴击达到 " + (int) r.unlockTarget; break;
            case "biggestDamage": label = "单局伤害达到 " + (int) r.unlockTarget; break;
            default:              label = "达成指定条件";
        }
        return label;
    }

    private static double metric(SaveData d, String m) {
        if (m == null) return 0;
        switch (m) {
            case "totalRuns":       return d.totalRuns;
            case "maxTowerFloor":   return d.maxTowerFloor;
            case "echoMarks":       return d.echoMarks;
            case "biggestCrit":     return d.biggestCrit;
            case "biggestDamage":   return d.biggestDamage;
            default:                return 0;
        }
    }
}
