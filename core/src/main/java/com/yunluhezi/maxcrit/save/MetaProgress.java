package com.yunluhezi.maxcrit.save;

import com.yunluhezi.maxcrit.config.EquipDef;
import com.yunluhezi.maxcrit.config.RoleDef;
import com.yunluhezi.maxcrit.config.RuneDef;
import com.yunluhezi.maxcrit.config.TalentDef;

import java.util.ArrayList;
import java.util.List;

/**
 * 局外养成 → 局内面板的换算。
 * 这是「每一局都更强」的核心：把回溯印记 / 神装 / 符文 / 天赋折算成战斗属性。
 */
public class MetaProgress {

    // ===== 回溯印记永久加成常量（每枚印记提供的面板增量） =====
    /** 每枚印记提供的暴击率（%）。 */
    private static final float ECHO_CRIT_RATE_PER = 1.5f;
    /** 每枚印记提供的爆伤（%）。 */
    private static final float ECHO_CRIT_DMG_PER = 4f;
    /** 印记全局乘区系数（预留）。 */
    private static final float ECHO_MUL_PER = 0.015f;
    /** 无定义旧符文兜底：暴击率（%）。 */
    private static final float FALLBACK_RUNE_CRIT_RATE = 1.5f;
    /** 无定义旧符文兜底：爆伤（%）。 */
    private static final float FALLBACK_RUNE_CRIT_DMG = 5f;
    /** 锻造每级属性线性倍率（6%/级）。 */
    private static final float FORGE_PER_LEVEL_MUL = 0.06f;

    /** 局内战斗属性（进入对局时的基础面板）。 */
    public static class Stats {
        public float maxHp = 100f;
        public float attack = 10f;
        public float moveSpeed = 220f;
        public float attackSpeed = 1f;      // 次/秒
        public float critRate = 5f;         // %
        public float critDamage = 50f;      // % 爆伤加成
        public float damageReduction = 0f;  // %
        public float pickupRadius = 90f;
        public float expGain = 1f;
        public int bulletCount = 1;
        public int reviveCount = 0;
        public float cdReduction = 0f;      // %
        public float allDamageMul = 1f;
        public int echoGainPerMin = 0;
    }

    public static final String[] SLOTS = {"weapon", "helmet", "cape", "amulet", "boots", "ring"};

    /**
     * 计算最终入局属性。
     */
    public static Stats compute(SaveManager.SaveData sd, List<EquipDef> equipTable,
                                List<TalentDef> talentTable, List<RuneDef> runeTable) {
        Stats s = new Stats();

        // --- 回溯印记：每枚永久 +暴击率 / 爆伤（系数见类常量） ---
        float echoMul = 1f + sd.echoMarks * ECHO_MUL_PER;
        s.critRate = 5f + sd.echoMarks * ECHO_CRIT_RATE_PER;
        s.critDamage = 50f + sd.echoMarks * ECHO_CRIT_DMG_PER;

        // --- 神装 ---
        int setCounts[] = new int[8];
        for (String slot : SLOTS) {
            String eqId = sd.equipped.get(slot);
            if (eqId == null) continue;
            EquipDef def = find(equipTable, eqId);
            if (def == null) continue;
            // 锻造强化等级：线性倍率（每级 +6%，封顶 ForgeSystem.MAX_LEVEL），不做平方/指数膨胀
            int lvl = 0;
            Integer lv = sd.equipLevels == null ? null : sd.equipLevels.get(eqId);
            if (lv != null) lvl = Math.max(0, Math.min(ForgeSystem.MAX_LEVEL, lv));
            float mul = 1f + lvl * FORGE_PER_LEVEL_MUL;
            s.critRate += def.critRate * mul;
            s.critDamage += def.critDamage * mul;
            s.attack += def.attack * mul;
            s.maxHp += def.hp * mul;
            s.moveSpeed += def.moveSpeed * mul;
            // 品质副词条（确定性派生，旧档无需额外字段）
            EquipDef.Affix af = EquipDef.rollAffixes(eqId, def.quality);
            s.critRate += af.critRate * mul;
            s.critDamage += af.critDamage * mul;
            s.attack += af.attack * mul;
            s.maxHp += af.hp * mul;
            s.moveSpeed += af.moveSpeed * mul;
            if (def.setId != null && !def.setId.isEmpty()) {
                int idx = setIndex(def.setId);
                if (idx >= 0 && idx < setCounts.length) setCounts[idx]++;
            }
        }

        // --- 套装效果：2/4/6 件 ---
        // 裂隙套：暴击倍率；虚空套：召唤/移速；破晓套：生存；追猎套：机动/攻速
        s.critDamage += setEffect(setCounts, 0) * 12f;   // 裂隙：每层 +12% 爆伤
        s.moveSpeed += setEffect(setCounts, 1) * 6f;     // 虚空：每层 +6 移速
        s.maxHp += setEffect(setCounts, 2) * 15f;        // 破晓：每层 +15 生命
        s.damageReduction += setEffect(setCounts, 2) * 3f;
        s.moveSpeed += setEffect(setCounts, 3) * 5f;     // 追猎：每层 +5 移速
        s.attackSpeed *= 1f + setEffect(setCounts, 3) * 0.02f;
        s.critDamage += setEffect(setCounts, 4) * 8f;    // 炎烬：每层 +8% 爆伤

        // --- 符文：按符文定义累加属性；未配置的旧符文回落到 +1.5% 暴击率、+5% 爆伤 ---
        for (java.util.Map.Entry<String, com.badlogic.gdx.utils.Array<String>> en : sd.runes.entrySet()) {
            for (String rid : en.getValue()) {
                RuneDef r = RuneDef.byId(runeTable, rid);
                if (r != null) {
                    s.critRate += r.critRate;
                    s.critDamage += r.critDamage;
                    s.attack += r.attack;
                    s.maxHp += r.hp;
                    s.moveSpeed += r.moveSpeed;
                } else {
                    s.critRate += FALLBACK_RUNE_CRIT_RATE;
                    s.critDamage += FALLBACK_RUNE_CRIT_DMG;
                }
            }
        }

        // --- 天赋 ---
        for (String tid : sd.talents) {
            TalentDef t = findTalent(talentTable, tid);
            if (t == null) continue;
            switch (t.id) {
                case "tl_k1": s.critRate += t.value; break;
                case "tl_k2": s.critDamage += t.value; break;
                case "tl_k3": s.allDamageMul *= 1f + t.value / 100f; break;
                case "tl_k4": s.critRate += t.value; break;
                case "tl_e1": s.moveSpeed += t.value; break;
                case "tl_e2": s.maxHp += t.value * 3f; break;
                case "tl_e3": s.attackSpeed *= (1f + t.value / 100f); break;
                case "tl_e4": s.attackSpeed *= (1f + t.value / 100f); break;
                case "tl_b1": s.reviveCount += (int) t.value; break;
                case "tl_b2": s.damageReduction += t.value; break;
                case "tl_b3": s.maxHp *= 1f + t.value / 100f * 0.3f; break;
                case "tl_b4": s.damageReduction += t.value; break;
                default: break;
            }
        }

        // --- 角色职业修正（线性倍率，不做平方膨胀） ---
        RoleDef role = RoleDef.byId(RoleDef.builtin(), sd.selectedRole);
        if (role != null) {
            s.maxHp *= role.hpMul;
            s.attack *= role.attackMul;
            s.critRate += role.critRateBonus;
        }

        // --- 本地赛季词缀（按周轮换，纯本地） ---
        SeasonSystem.apply(s, SeasonSystem.current(
                com.yunluhezi.maxcrit.config.SeasonDef.builtin(), SeasonSystem.currentPeriodIndex()));

        s.critRate = Math.min(100f, s.critRate);
        s.critDamage = Math.min(500f, s.critDamage);
        s.damageReduction = Math.min(70f, s.damageReduction);
        s.allDamageMul *= echoMul > 1f ? 1f : 1f; // 回溯印记只加暴击属性，不额外乘区
        return s;
    }

    private static int setIndex(String setId) {
        switch (setId) {
            case "set_crack": return 0;
            case "set_void": return 1;
            case "set_dawn": return 2;
            case "set_stalker": return 3;
            case "set_ember": return 4;
            default: return -1;
        }
    }

    /** 套装件数对应的层数效果：2件=1层，4件=2层，6件=3层。 */
    private static float setEffect(int[] counts, int idx) {
        int c = counts[idx];
        if (c >= 6) return 3;
        if (c >= 4) return 2;
        if (c >= 2) return 1;
        return 0;
    }

    private static EquipDef find(List<EquipDef> table, String id) {
        for (EquipDef d : table) if (d.id.equals(id)) return d;
        return null;
    }

    private static TalentDef findTalent(List<TalentDef> table, String id) {
        for (TalentDef d : table) if (d.id.equals(id)) return d;
        return null;
    }
}
