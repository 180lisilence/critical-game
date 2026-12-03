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

    /** 已遭遇怪物数。 */
    public static int encounteredMonsters(SaveManager.SaveData d) {
        return d.encounteredMonsters == null ? 0 : d.encounteredMonsters.size;
    }

    /** 怪物总条目数。 */
    public static int totalMonsters(List<MonsterDef> all) {
        return all == null ? 0 : all.size();
    }

    /** 已遭遇技能数。 */
    public static int encounteredSkills(SaveManager.SaveData d) {
        return d.encounteredSkills == null ? 0 : d.encounteredSkills.size;
    }

    /** 技能总条目数。 */
    public static int totalSkills(List<SkillDef> all) {
        return all == null ? 0 : all.size();
    }

    /** 把一局遭遇的怪物 / 技能并入存档图鉴（保序去重）。 */
    public static void mergeEncounters(SaveManager.SaveData d,
                                      com.badlogic.gdx.utils.Array<String> monsters,
                                      com.badlogic.gdx.utils.Array<String> skills) {
        if (d == null) return;
        if (d.encounteredMonsters == null) d.encounteredMonsters = new com.badlogic.gdx.utils.Array<>();
        if (d.encounteredSkills == null) d.encounteredSkills = new com.badlogic.gdx.utils.Array<>();
        if (monsters != null) {
            for (String id : monsters) {
                if (id != null && !d.encounteredMonsters.contains(id, false)) d.encounteredMonsters.add(id);
            }
        }
        if (skills != null) {
            for (String id : skills) {
                if (id != null && !d.encounteredSkills.contains(id, false)) d.encounteredSkills.add(id);
            }
        }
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
