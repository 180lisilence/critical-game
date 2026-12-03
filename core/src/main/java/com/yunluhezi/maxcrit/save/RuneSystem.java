package com.yunluhezi.maxcrit.save;

import com.badlogic.gdx.utils.Array;
import com.yunluhezi.maxcrit.save.SaveManager.SaveData;

/**
 * 符文镶嵌逻辑：纯数据层，不依赖渲染。
 *
 * <p>符文先入库存 {@code ownedRunes}，再镶嵌到具体装备的 {@code runes} 槽位；
 * 卸下时回到库存。每件装备槽位上限 {@link #SLOTS_PER_EQUIP}，同一符文不可重复镶嵌。</p>
 */
public final class RuneSystem {

    /** 每件装备可镶嵌的符文数。 */
    public static final int SLOTS_PER_EQUIP = 1;

    private RuneSystem() {}

    /** 某装备已镶嵌的符文列表（空表兜底）。 */
    public static Array<String> socketed(SaveData d, String equipId) {
        if (d == null || d.runes == null || equipId == null) return new Array<>();
        Array<String> list = d.runes.get(equipId);
        return list == null ? new Array<>() : list;
    }

    /** 槽位是否已满。 */
    public static boolean slotsFull(SaveData d, String equipId) {
        return socketed(d, equipId).size >= SLOTS_PER_EQUIP;
    }

    /** 能否把指定符文镶到该装备：符文在库存、槽位未满、未重复镶嵌。 */
    public static boolean canSlot(SaveData d, String equipId, String runeId) {
        if (d == null || equipId == null || runeId == null) return false;
        if (slotsFull(d, equipId)) return false;
        if (d.ownedRunes == null || !d.ownedRunes.contains(runeId, false)) return false;
        return !socketed(d, equipId).contains(runeId, false);
    }

    /** 镶嵌：校验通过则从库存移入装备槽；失败存档不变。 */
    public static boolean slot(SaveData d, String equipId, String runeId) {
        if (!canSlot(d, equipId, runeId)) return false;
        d.ownedRunes.removeValue(runeId, false);
        Array<String> list = d.runes.get(equipId);
        if (list == null) {
            list = new Array<>();
            d.runes.put(equipId, list);
        }
        list.add(runeId);
        return true;
    }

    /** 卸下：从装备槽回到库存；未镶嵌返回 false。 */
    public static boolean unsocket(SaveData d, String equipId, String runeId) {
        if (d == null || equipId == null || runeId == null) return false;
        Array<String> list = d.runes.get(equipId);
        if (list == null || !list.removeValue(runeId, false)) return false;
        if (list.isEmpty()) d.runes.remove(equipId);
        if (d.ownedRunes == null) d.ownedRunes = new Array<>();
        if (!d.ownedRunes.contains(runeId, false)) d.ownedRunes.add(runeId);
        return true;
    }

    /** 库存中尚未镶嵌的符文 id 列表。 */
    public static Array<String> ownedInventory(SaveData d) {
        Array<String> out = new Array<>();
        if (d == null || d.ownedRunes == null) return out;
        for (String id : d.ownedRunes) out.add(id);
        return out;
    }
}
