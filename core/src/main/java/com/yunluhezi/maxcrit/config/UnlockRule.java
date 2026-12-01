package com.yunluhezi.maxcrit.config;

/**
 * 神装解锁规则（配置化，来源 assets/config/unlock.json）。
 * 当 SaveData 中对应 metric 达到 target 后，自动把 equip 加入 unlockedEquips。
 */
public class UnlockRule {
    public String equip;
    public String metric;
    public String op;
    public float target;
    public String hint;
}
