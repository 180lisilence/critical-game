package com.yunluhezi.maxcrit.config;

import java.util.ArrayList;
import java.util.List;

/**
 * 商店商品定义。
 *
 * <p>货币：{@code gold} 金币 / {@code echo} 回溯印记。
 * 兑换类型：{@code equip} 解锁装备 / {@code rune} 解锁符文 / {@code talentPoint} 天赋点。</p>
 */
public class ShopDef {
    public String id;
    public String name;
    /** 货币：gold / echo。 */
    public String currency;
    /** 价格。 */
    public int price;
    /** 兑换类型：equip / rune / talentPoint。 */
    public String kind;
    /** 目标 id（equip 为装备 id；talentPoint 留空）。 */
    public String targetId;
    public String desc;

    public static List<ShopDef> builtin() {
        List<ShopDef> l = new ArrayList<>();
        add(l, "shop_eq_wpn_03", "追猎短刃", "gold", 300, "equip", "eq_wpn_03", "追猎套武器：攻击与移速向");
        add(l, "shop_eq_bts_02", "游侠腿甲", "gold", 200, "equip", "eq_bts_02", "追猎套战靴：移速与生命");
        add(l, "shop_eq_rng_02", "猎风戒印", "gold", 260, "equip", "eq_rng_02", "追猎套戒印：暴击与移速");
        add(l, "shop_tp_1", "天赋点 +1", "echo", 50, "talentPoint", null, "立即获得 1 点天赋点");
        add(l, "shop_rune_atk", "锐锋符文", "echo", 40, "rune", "rune_atk", "攻击+6 的符文");
        add(l, "shop_rune_crit", "暴击符文", "gold", 220, "rune", "rune_crit", "暴击率+3% 爆伤+8%");
        add(l, "shop_rune_guard", "守护符文", "gold", 180, "rune", "rune_guard", "生命+20 的符文");
        return l;
    }

    private static void add(List<ShopDef> l, String id, String name, String currency, int price,
                            String kind, String targetId, String desc) {
        ShopDef d = new ShopDef();
        d.id = id; d.name = name; d.currency = currency; d.price = price;
        d.kind = kind; d.targetId = targetId; d.desc = desc;
        l.add(d);
    }

    public static ShopDef byId(List<ShopDef> table, String id) {
        if (table == null || id == null) return null;
        for (ShopDef s : table) if (s.id.equals(id)) return s;
        return null;
    }
}
