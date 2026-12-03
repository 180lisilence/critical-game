package com.yunluhezi.maxcrit.save;

import com.yunluhezi.maxcrit.config.AchievementDef;
import com.yunluhezi.maxcrit.config.EquipDef;
import com.yunluhezi.maxcrit.config.MonsterDef;
import com.yunluhezi.maxcrit.config.SkillDef;

import java.util.List;

/**
 * 局外收集度 / 本地最佳纪录的纯数据汇总。
 * 不依赖 Gdx 渲染层，便于无头自测直接调用。
 */
public final class CollectionStats {

    private CollectionStats() {
    }

    /** 已解锁装备数。 */
    public static int unlockedEquips(SaveManager.SaveData d) {
        return d.unlockedEquips == null ? 0 : d.unlockedEquips.size;
    }

    /** 装备总条目数（配置表）。 */
    public static int totalEquips(List<EquipDef> all) {
        return all == null ? 0 : all.size();
    }

    /** 已达成成就数。 */
    public static int unlockedAchievements(SaveManager.SaveData d) {
        return d.achievements == null ? 0 : d.achievements.size;
    }

    /** 成就总条目数（配置表）。 */
    public static int totalAchievements(List<AchievementDef> all) {
        return all == null ? 0 : all.size();
    }

    /** 已通关关卡数。 */
    public static int clearedStages(SaveManager.SaveData d) {
        return d.clearedStages == null ? 0 : d.clearedStages.size;
    }

    /** 已解锁角色数。 */
    public static int unlockedRoles(SaveManager.SaveData d) {
        return d.unlockedRoles == null ? 0 : d.unlockedRoles.size;
    }

    /** 角色总条目数。 */
    public static int totalRoles(List<com.yunluhezi.maxcrit.config.RoleDef> all) {
        return all == null ? 0 : all.size();
    }

    /** 怪物总条目数（遭遇记录未持久化，图鉴先展示条目总量）。 */
    public static int totalMonsters(List<MonsterDef> all) {
        return all == null ? 0 : all.size();
    }

    /** 技能总条目数（局内技能不入存档，图鉴先展示条目总量）。 */
    public static int totalSkills(List<SkillDef> all) {
        return all == null ? 0 : all.size();
    }

    /** 收集度百分比（0–100），分母为 0 时返回 0。 */
    public static int percent(int unlocked, int total) {
        if (total <= 0) return 0;
        return Math.round(100f * unlocked / total);
    }

    /** 本地最佳纪录快照（供排行面板展示）。 */
    public static String[] bestRecords(SaveManager.SaveData d) {
        return new String[]{
                "最大暴击: " + (int) d.biggestCrit,
                "最高伤害: " + (int) d.biggestDamage,
                "最高层数: " + d.maxTowerFloor,
                "对局数: " + d.totalRuns
        };
    }
}
