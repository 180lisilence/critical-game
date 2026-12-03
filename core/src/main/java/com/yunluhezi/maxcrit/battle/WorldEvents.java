package com.yunluhezi.maxcrit.battle;

/**
 * 战斗世界事件回调集合。
 *
 * <p>BattleWorld 是纯世界模拟，不直接依赖 GameAssets / 音频层；
 * 战斗发生的声音、特效反馈由 Screen 层注入这些 Runnable 实现，
 * 保持世界层与表现层解耦。所有回调允许为 null（未接入时静默跳过）。</p>
 */
public class WorldEvents {

    /** 玩家主武器开火（已做节流，避免每发重叠爆音）。 */
    public Runnable onShoot;
    /** 普通子弹命中。 */
    public Runnable onHitNormal;
    /** 暴击命中。 */
    public Runnable onHitCrit;
    /** 触发满级超额暴击冲击波。 */
    public Runnable onOverCrit;
    /** 普通怪物死亡。 */
    public Runnable onKillNormal;
    /** 精英怪物死亡。 */
    public Runnable onKillElite;
    /** BOSS 死亡。 */
    public Runnable onKillBoss;
    /** 拾取经验球（已节流）。 */
    public Runnable onPickupExp;
    /** 拾取暴击突破晶。 */
    public Runnable onPickupCrystal;
    /** 玩家升级、弹出三选一。 */
    public Runnable onLevelUp;
    /** 玩家受到实际伤害。 */
    public Runnable onPlayerHurt;
    /** 玩家复活。 */
    public Runnable onRevive;
    /** BOSS 出场。 */
    public Runnable onBossSpawn;
    /** 对局胜利结算。 */
    public Runnable onGameOverWin;
    /** 对局失败结算。 */
    public Runnable onGameOverLose;

    /** 安全触发：回调为空时跳过。 */
    public static void fire(Runnable r) {
        if (r != null) r.run();
    }
}
