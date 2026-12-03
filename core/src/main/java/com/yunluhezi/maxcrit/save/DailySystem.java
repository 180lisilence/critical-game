package com.yunluhezi.maxcrit.save;

import com.badlogic.gdx.utils.Array;
import com.yunluhezi.maxcrit.config.DailyDef;
import com.yunluhezi.maxcrit.save.SaveManager.SaveData;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * 本地每日任务：按自然日刷新基线与领取记录，不联网。
 *
 * <p>进度 = 当前累计指标 - 当日基线；达成后一次性领取 gold / 印记 / 天赋点奖励。</p>
 */
public final class DailySystem {

    private DailySystem() {}

    /** 当前自然日戳（yyyy-MM-dd），无头环境用本地时区时间。 */
    public static String todayStamp() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(new Date());
    }

    /** 读取存档累计指标。 */
    public static float metricValue(SaveData d, String metric) {
        if (d == null || metric == null) return 0f;
        switch (metric) {
            case "totalRuns": return d.totalRuns;
            case "maxTowerFloor": return d.maxTowerFloor;
            case "biggestCrit": return d.biggestCrit;
            case "biggestDamage": return d.biggestDamage;
            case "echoMarks": return d.echoMarks;
            default: return 0f;
        }
    }

    /** 跨日则刷新：清空领取记录，记录各任务指标基线。 */
    public static void refresh(SaveData d, List<DailyDef> table) {
        if (d == null) return;
        String today = todayStamp();
        if (today.equals(d.dailyDate)) return;
        d.dailyDate = today;
        if (d.dailyClaimed == null) d.dailyClaimed = new Array<>();
        d.dailyClaimed.clear();
        if (d.dailyBaseline == null) d.dailyBaseline = new java.util.LinkedHashMap<>();
        d.dailyBaseline.clear();
        if (table != null) {
            for (DailyDef def : table) {
                d.dailyBaseline.put(def.metric, metricValue(d, def.metric));
            }
        }
    }

    /** 当日进度（无基线按 0 计）。 */
    public static float progress(SaveData d, DailyDef def) {
        if (d == null || def == null) return 0f;
        float base = d.dailyBaseline == null ? 0f : d.dailyBaseline.getOrDefault(def.metric, 0f);
        return Math.max(0f, metricValue(d, def.metric) - base);
    }

    public static boolean isDone(SaveData d, DailyDef def) {
        return def != null && progress(d, def) >= def.target;
    }

    public static boolean isClaimed(SaveData d, DailyDef def) {
        return d != null && def != null && d.dailyClaimed != null && d.dailyClaimed.contains(def.id, false);
    }

    /** 领取：达成且未领才发奖励；成功 true。 */
    public static boolean claim(SaveData d, DailyDef def) {
        if (d == null || def == null || !isDone(d, def) || isClaimed(d, def)) return false;
        d.gold += def.rewardGold;
        d.echoMarks += def.rewardEcho;
        d.talentPoints += def.rewardTalentPoint;
        if (d.dailyClaimed == null) d.dailyClaimed = new Array<>();
        d.dailyClaimed.add(def.id);
        return true;
    }
}
