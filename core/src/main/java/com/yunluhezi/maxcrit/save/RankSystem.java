package com.yunluhezi.maxcrit.save;

import com.badlogic.gdx.utils.Array;
import com.yunluhezi.maxcrit.save.SaveManager.SaveData;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * 本地历史战绩榜（单机，不联机）。每局结算追加一条记录，按伤害降序取前 {@link #RECORD_LIMIT} 展示。
 *
 * <p>存档内以字符串列表持久化：{@code floor;damage;crit;result}。</p>
 */
public final class RankSystem {

    public static final int RECORD_LIMIT = 20;

    private RankSystem() {}

    /** 战绩条目解析后的数据。 */
    public static final class Entry {
        public int floor;
        public float damage;
        public float crit;
        public String result;

        Entry(int floor, float damage, float crit, String result) {
            this.floor = floor; this.damage = damage; this.crit = crit; this.result = result;
        }
    }

    private static String encode(int floor, float damage, float crit, String result) {
        return floor + ";" + damage + ";" + crit + ";" + (result == null ? "" : result);
    }

    private static Entry decode(String row) {
        if (row == null) return null;
        String[] p = row.split(";", 4);
        if (p.length < 4) return null;
        try {
            return new Entry(Integer.parseInt(p[0]), Float.parseFloat(p[1]),
                    Float.parseFloat(p[2]), p[3]);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** 追加一局战绩，超出上限裁剪；返回是否写入。 */
    public static boolean addRun(SaveData d, int floor, float damage, float crit, String result) {
        if (d == null) return false;
        if (d.runHistory == null) d.runHistory = new Array<>();
        d.runHistory.add(encode(floor, damage, crit, result));
        if (d.runHistory.size > RECORD_LIMIT) {
            // 保留伤害最高的 RECORD_LIMIT 条
            List<Entry> all = entries(d);
            all.sort(Comparator.comparingDouble((Entry e) -> e.damage).reversed());
            d.runHistory.clear();
            for (int i = 0; i < Math.min(RECORD_LIMIT, all.size()); i++) {
                Entry e = all.get(i);
                d.runHistory.add(encode(e.floor, e.damage, e.crit, e.result));
            }
        }
        return true;
    }

    /** 解析并按伤害降序排序的战绩列表。 */
    public static List<Entry> entries(SaveData d) {
        List<Entry> out = new ArrayList<>();
        if (d == null || d.runHistory == null) return out;
        for (String row : d.runHistory) {
            Entry e = decode(row);
            if (e != null) out.add(e);
        }
        out.sort(Comparator.comparingDouble((Entry e) -> e.damage).reversed());
        return out;
    }

    /** 排行展示行（名次 + 摘要）。 */
    public static Array<String> leaderboard(SaveData d) {
        Array<String> rows = new Array<>();
        List<Entry> all = entries(d);
        for (int i = 0; i < all.size(); i++) {
            Entry e = all.get(i);
            rows.add((i + 1) + ". 层数" + e.floor + " 伤害" + (int) e.damage
                    + " 暴击" + (int) e.crit + " " + e.result);
        }
        return rows;
    }
}
