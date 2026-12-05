package com.yunluhezi.maxcrit.config;

import java.util.ArrayList;
import java.util.List;

/** 装备配置（对应 assets/config/equip.json）。 */
public class EquipDef {
    public String id;
    public String name;
    /** 部位：weapon/helmet/cape/amulet/boots/ring */
    public String slot;
    /** 品质：0凡品 1精良 2稀有 3史诗 4传世 5神域 6神话 */
    public int quality = 0;
    public String desc;
    /** 装备图标名。 */
    public String icon;
    /** 固有属性：加暴击率(%)。 */
    public float critRate;
    /** 加爆伤(%)。 */
    public float critDamage;
    /** 加攻击。 */
    public float attack;
    /** 加最大生命。 */
    public float hp;
    /** 加移速。 */
    public float moveSpeed;
    /** 套装 id，为空表示无套装。 */
    public String setId;

    /** 随机副词条（按装备 id 做确定性种子生成，重登不跳变；旧档无需存词条）。 */
    public static class Affix {
        public float critRate;
        public float critDamage;
        public float attack;
        public float hp;
        public float moveSpeed;

        public boolean isEmpty() {
            return critRate <= 0f && critDamage <= 0f && attack <= 0f && hp <= 0f && moveSpeed <= 0f;
        }
    }

    /**
     * 按装备 id 哈希 + 品质生成确定性副词条。
     * 品质越高词条越多、档位越高；同一装备每次生成结果一致，避免重登词条漂移。
     */
    public static Affix rollAffixes(String equipId, int quality) {
        Affix a = new Affix();
        if (equipId == null) return a;
        java.util.Random r = new java.util.Random(equipId.hashCode());
        int q = Math.max(0, Math.min(6, quality));
        int rolls = q <= 0 ? 0 : q == 1 ? 1 : q <= 2 ? 2 : 3;
        float tier = 1f + q * 0.15f;
        for (int i = 0; i < rolls; i++) {
            switch (r.nextInt(5)) {
                case 0: a.critRate += (2 + r.nextInt(3)) * tier; break;
                case 1: a.critDamage += (6 + r.nextInt(6)) * tier; break;
                case 2: a.attack += (3 + r.nextInt(4)) * tier; break;
                case 3: a.hp += (8 + r.nextInt(8)) * tier; break;
                default: a.moveSpeed += (5 + r.nextInt(5)) * tier; break;
            }
        }
        return a;
    }

    public static String[] QUALITY_NAME = {
            "凡品", "精良", "稀有", "史诗", "传世", "神域", "神话"
    };

    public String qualityName() {
        int q = Math.max(0, Math.min(QUALITY_NAME.length - 1, quality));
        return QUALITY_NAME[q];
    }

    /** 全部神装条目（程序内置，无需外部表也能跑）。 */
    public static List<EquipDef> builtin() {
        List<EquipDef> list = new ArrayList<>();
        add(list, "eq_wpn_01", "裂隙之刃", "weapon", 2, 12f, 40f, 8f, 0f, 0f, "set_crack", "equip_weapon");
        add(list, "eq_wpn_02", "星陨之枪", "weapon", 3, 18f, 65f, 12f, 0f, 0f, "set_crack", "equip_weapon");
        add(list, "eq_hlm_01", "虚空头冠", "helmet", 2, 8f, 25f, 0f, 20f, 0f, "set_void", "equip_helmet");
        add(list, "eq_cape_01", "暗夜披风", "cape", 3, 10f, 30f, 0f, 30f, 10f, "set_void", "equip_cape");
        add(list, "eq_amn_01", "破晓护符", "amulet", 4, 25f, 80f, 0f, 50f, 0f, "set_dawn", "equip_amulet");
        add(list, "eq_bts_01", "疾行战靴", "boots", 2, 6f, 15f, 0f, 0f, 25f, "set_dawn", "equip_boots");
        add(list, "eq_rng_01", "暴击戒印", "ring", 5, 35f, 120f, 0f, 0f, 0f, "set_crack", "equip_ring");
        // 追猎套（第 4 套）：移速与攻击向
        add(list, "eq_wpn_03", "追猎短刃", "weapon", 3, 6f, 20f, 10f, 0f, 12f, "set_stalker", "equip_weapon");
        add(list, "eq_bts_02", "游侠腿甲", "boots", 2, 4f, 10f, 0f, 10f, 18f, "set_stalker", "equip_boots");
        add(list, "eq_rng_02", "猎风戒印", "ring", 3, 8f, 15f, 0f, 0f, 10f, "set_stalker", "equip_ring");
        // 炎烬套（第 5 套）：暴击 / 爆伤向
        add(list, "eq_wpn_04", "炎烬双刀", "weapon", 4, 10f, 30f, 6f, 0f, 0f, "set_ember", "equip_weapon");
        add(list, "eq_amn_02", "余烬护符", "amulet", 4, 12f, 25f, 0f, 20f, 0f, "set_ember", "equip_amulet");
        add(list, "eq_rng_03", "炽焰戒印", "ring", 4, 8f, 35f, 0f, 0f, 6f, "set_ember", "equip_ring");
        // 虚空 / 破晓补件（每套均衡到 3 件）
        add(list, "eq_amn_03", "虚空垂饰", "amulet", 3, 9f, 28f, 0f, 25f, 0f, "set_void", "equip_amulet");
        add(list, "eq_rng_04", "破晓戒印", "ring", 3, 14f, 30f, 0f, 0f, 8f, "set_dawn", "equip_ring");
        // 追猎 / 破晓 / 炎烬 补件（兜盔 / 披风 / 战靴，补齐空缺部位）
        add(list, "eq_hlm_02", "游侠兜盔", "helmet", 2, 4f, 10f, 4f, 10f, 8f, "set_stalker", "equip_helmet");
        add(list, "eq_cape_02", "破晓披风", "cape", 3, 10f, 28f, 0f, 30f, 6f, "set_dawn", "equip_cape");
        add(list, "eq_bts_03", "炎烬战靴", "boots", 3, 6f, 18f, 0f, 0f, 16f, "set_ember", "equip_boots");
        return list;
    }

    private static void add(List<EquipDef> l, String id, String name, String slot, int q,
                            float cr, float cd, float atk, float hp, float ms, String set, String icon) {
        EquipDef d = new EquipDef();
        d.id = id; d.name = name; d.slot = slot; d.quality = q;
        d.critRate = cr; d.critDamage = cd; d.attack = atk; d.hp = hp; d.moveSpeed = ms;
        d.setId = set; d.icon = icon;
        d.desc = "暴击率+" + (int) cr + "%  爆伤+" + (int) cd + "%"
                + (atk > 0 ? "  攻击+" + (int) atk : "")
                + (hp > 0 ? "  生命+" + (int) hp : "")
                + (ms > 0 ? "  移速+" + (int) ms : "");
        l.add(d);
    }
}
