package com.yunluhezi.maxcrit.save;

import com.yunluhezi.maxcrit.config.ShopDef;
import com.yunluhezi.maxcrit.save.SaveManager.SaveData;

/**
 * 商店购买逻辑：纯数据层，扣费与解锁校验在此完成，不依赖渲染。
 */
public final class ShopSystem {

    public enum Result { OK, ALREADY_OWNED, INSUFFICIENT, UNKNOWN }

    private ShopSystem() {}

    /** 商品当前持有余额（按货币类型）。 */
    public static int balance(SaveData d, ShopDef s) {
        if (d == null || s == null) return 0;
        return "echo".equals(s.currency) ? d.echoMarks : d.gold;
    }

    /** 是否已拥有该商品（装备/符文按库存判断；天赋点可重复购买）。 */
    public static boolean owned(SaveData d, ShopDef s) {
        if (d == null || s == null) return false;
        if ("equip".equals(s.kind)) {
            return d.unlockedEquips != null && d.unlockedEquips.contains(s.targetId, false);
        }
        if ("rune".equals(s.kind)) {
            return d.ownedRunes != null && d.ownedRunes.contains(s.targetId, false);
        }
        return false;
    }

    /**
     * 购买商品：校验拥有状态与余额，通过则扣费并生效。
     * 失败时存档保持不变。
     */
    public static Result purchase(SaveData d, ShopDef s) {
        if (d == null || s == null) return Result.UNKNOWN;
        if (owned(d, s)) return Result.ALREADY_OWNED;
        if (balance(d, s) < s.price) return Result.INSUFFICIENT;

        if ("echo".equals(s.currency)) d.echoMarks -= s.price;
        else d.gold -= s.price;

        if ("equip".equals(s.kind)) {
            d.unlockedEquips.add(s.targetId);
        } else if ("rune".equals(s.kind)) {
            if (d.ownedRunes == null) d.ownedRunes = new com.badlogic.gdx.utils.Array<>();
            if (!d.ownedRunes.contains(s.targetId, false)) d.ownedRunes.add(s.targetId);
        } else if ("talentPoint".equals(s.kind)) {
            d.talentPoints += 1;
        }
        return Result.OK;
    }
}
