package com.yunluhezi.maxcrit.config;

/**
 * 成就定义（配置化，来源 assets/config/achievement.json）。
 *
 * metric 取值（对应 SaveData 字段）：
 *  totalRuns / maxTowerFloor / biggestCrit / biggestDamage /
 *  echoMarks / unlockedEquips / talents / clearedStages
 * op：">=" / ">" / "=="
 */
public class AchievementDef {
    public String id;
    public String name;
    public String desc;
    public String metric;
    public String op;
    public float target;
    public int rewardEcho;
    public int rewardTalentPoint;
}
