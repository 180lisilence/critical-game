package com.yunluhezi.maxcrit.save;

import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.Json;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.yunluhezi.maxcrit.core.PlatformBridge;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.zip.CRC32;

/**
 * 玩家存档：回溯印记 / 神装 / 符文 / 天赋点 / 最高爬塔层数 / 历史最大暴击。
 * 格式： {"crc":"xxxx","data":{...}}，CRC32 校验，防手动篡改。
 *
 * 【重要】payload 的序列化必须是**字节稳定**的：
 * 早期实现直接用 Json.toJson(data) 写入、又用 JsonValue.toString() 读回计算 CRC，
 * 但 gdx 的 Json 会给 Map/Array 附加 {class:java.util.LinkedHashMap} 之类的调试元信息，
 * 读回后的字符串与写入时不同 → CRC 永远不匹配 → 玩家每次读档都被判为篡改而清空进度。
 * 现在改为：写入与校验都用同一个自定义 writer 产生完全一致的字符串。
 */
public class SaveManager {

    public static class SaveData {
        /** 回溯印记数量（核心货币）。 */
        public int echoMarks = 0;
        /** 金币（局内通货：局内拾取与结算发放，用于局外商店/锻造）。 */
        public int gold = 0;
        /** 已解锁神装 id 列表。 */
        public Array<String> unlockedEquips = new Array<>();
        /** 当前穿戴的装备：槽位 -> 装备 id。 */
        public Map<String, String> equipped = new LinkedHashMap<>();
        /** 符文：装备 id -> 符文 id 列表。 */
        public Map<String, Array<String>> runes = new LinkedHashMap<>();
        /** 装备强化等级：装备 id -> 强化等级（锻造线基础，线性倍率）。 */
        public Map<String, Integer> equipLevels = new LinkedHashMap<>();
        /** 已解锁天赋 id 列表。 */
        public Array<String> talents = new Array<>();
        /** 剩余天赋点。 */
        public int talentPoints = 3;
        /** 已通关的关卡 id 列表。 */
        public Array<String> clearedStages = new Array<>();
        /** 无尽模式最高层数。 */
        public int maxTowerFloor = 0;
        /** 历史单次最大暴击数值。 */
        public float biggestCrit = 0f;
        /** 历史最高对局伤害。 */
        public float biggestDamage = 0f;
        /** 已解锁的模式。 */
        public Array<String> unlockedModes = new Array<>();
        /** 设置：音效音量。 */
        public float sfxVolume = 1f;
        /** 设置：音乐音量。 */
        public float bgmVolume = 0.6f;
        /** 上次选中的关卡。 */
        public String lastStage = "st_void";
        /** 累计完成对局数（成就统计）。 */
        public int totalRuns = 0;
        /** 已达成成就 id 列表。 */
        public Array<String> achievements = new Array<>();
        /** 新手引导是否已完成。 */
        public boolean tutorialSeen = false;
        /** 画质档位：0 低 / 1 中 / 2 高。 */
        public int qualityPreset = 1;
        /** 摇杆灵敏度系数：0.7 / 1.0 / 1.3。 */
        public float stickSensitivity = 1f;
        /** 当前选中角色 id。 */
        public String selectedRole = "role_necro";
        /** 已解锁角色 id 列表。 */
        public Array<String> unlockedRoles = new Array<>();
        /** 已拥有符文 id 列表（商店兑换入库存；镶嵌仍走 runes 装备槽）。 */
        public Array<String> ownedRunes = new Array<>();
        /** 锻造连续失败次数：装备 id -> 连败计数（保底用）。 */
        public Map<String, Integer> forgeFailStreak = new LinkedHashMap<>();
        /** 本局及历史遭遇过的怪物 id 列表（图鉴收集）。 */
        public Array<String> encounteredMonsters = new Array<>();
        /** 本局及历史遭遇过的技能 id 列表（图鉴收集）。 */
        public Array<String> encounteredSkills = new Array<>();
        /** 每日任务所属日期（yyyy-MM-dd）；日期变更即刷新基线与领取记录。 */
        public String dailyDate = "";
        /** 今日已领取奖励的每日任务 id。 */
        public Array<String> dailyClaimed = new Array<>();
        /** 每日任务基线：指标名 -> 当日起始累计值。 */
        public Map<String, Float> dailyBaseline = new LinkedHashMap<>();
        /** 本地历史战绩榜（编码行，按伤害降序截断）。 */
        public Array<String> runHistory = new Array<>();
        /** 设置：是否在进入主菜单时展示更新公告（默认开）。 */
        public boolean showNotice = true;
        /** 设置：进入主菜单时是否后台自动检查更新（默认开；手动检查始终可用）。 */
        public boolean autoUpdate = true;
        /** 设置：是否跳过开屏健康/癫痫提示页（默认否，仍先阅读提示）。 */
        public boolean skipWarning = false;
    }

    private final PlatformBridge platform;
    private final Json json = new Json();
    private SaveData data = new SaveData();

    public SaveManager(PlatformBridge platform) {
        this.platform = platform;
    }

    public SaveData data() {
        return data;
    }

    public void load() {
        String raw = platform.readRaw();
        if (raw == null || raw.isEmpty()) {
            data = new SaveData();
            applyDefaults();
            save();
            return;
        }
        try {
            JsonValue root = new JsonReader().parse(raw);
            String crc = root.getString("crc", "");
            JsonValue dv = root.get("data");
            if (dv == null) {
                platform.log("save: data 段缺失，重置");
                data = new SaveData();
                applyDefaults();
                save();
                return;
            }
            // 关键：payload 必须用与写入时完全相同的规则重建，才能保证 CRC 一致
            String payload = encodeData(dv);
            boolean crcOk = crc.isEmpty() || crc.equals(crc32(payload));
            if (!crcOk) {
                // 兼容升级前旧档：旧格式 payload 不含 totalRuns/achievements/tutorialSeen，
                // 用旧格式串再比对一次；匹配则视为合法旧档，解码后按新格式重算 CRC 落盘。
                String legacy = encodeDataLegacy(dv);
                crcOk = crc.equals(crc32(legacy));
            }
            if (!crcOk) {
                platform.log("save crc mismatch, resetting（存档被判定为篡改）");
                data = new SaveData();
                applyDefaults();
                return;
            }
            SaveData loaded = decodeData(payload);
            if (loaded != null) {
                data = loaded;
                applyDefaults();
            } else {
                data = new SaveData();
                applyDefaults();
            }
        } catch (Exception e) {
            platform.log("save load failed: " + e.getMessage());
            data = new SaveData();
            applyDefaults();
        }
    }

    public void save() {
        try {
            String payload = encodeData(data);
            String crc = crc32(payload);
            String out = "{\"crc\":\"" + crc + "\",\"data\":" + payload + "}";
            platform.writeRaw(out);
        } catch (Exception e) {
            platform.log("save write failed: " + e.getMessage());
        }
    }

    /** 首次进入时解锁基础模式。 */
    private void applyDefaults() {
        if (data.unlockedModes.size == 0) {
            data.unlockedModes.addAll("mode_rift", "mode_tower");
        }
        if (data.talentPoints == 0 && data.talents.size == 0) {
            // 保留 0 点（玩家可能已花光），仅在从未初始化时给 3 点
            data.talentPoints = 3;
        }
        if (data.unlockedRoles.size == 0) {
            data.unlockedRoles.add("role_necro");
        }
    }

    // ================= 编解码（字节稳定） =================

    /**
     * 把 SaveData 编码为**稳定的** JSON 字符串。
     * 全部使用手写 writer，避免 gdx Json 注入 class 元信息导致 CRC 不稳定。
     */
    private static String encodeData(SaveData d) {
        StringBuilder sb = new StringBuilder(256);
        sb.append('{');
        sb.append("\"echoMarks\":").append(d.echoMarks);
        sb.append(",\"gold\":").append(d.gold);
        sb.append(",\"unlockedEquips\":").append(strArray(d.unlockedEquips));
        sb.append(",\"equipped\":").append(strMap(d.equipped));
        sb.append(",\"runes\":").append(runeMap(d.runes));
        sb.append(",\"equipLevels\":").append(intMap(d.equipLevels));
        sb.append(",\"talents\":").append(strArray(d.talents));
        sb.append(",\"talentPoints\":").append(d.talentPoints);
        sb.append(",\"clearedStages\":").append(strArray(d.clearedStages));
        sb.append(",\"maxTowerFloor\":").append(d.maxTowerFloor);
        sb.append(",\"biggestCrit\":").append(d.biggestCrit);
        sb.append(",\"biggestDamage\":").append(d.biggestDamage);
        sb.append(",\"unlockedModes\":").append(strArray(d.unlockedModes));
        sb.append(",\"sfxVolume\":").append(d.sfxVolume);
        sb.append(",\"bgmVolume\":").append(d.bgmVolume);
        sb.append(",\"lastStage\":\"").append(escape(d.lastStage)).append('"');
        sb.append(",\"totalRuns\":").append(d.totalRuns);
        sb.append(",\"achievements\":").append(strArray(d.achievements));
        sb.append(",\"tutorialSeen\":").append(d.tutorialSeen);
        sb.append(",\"qualityPreset\":").append(d.qualityPreset);
        sb.append(",\"stickSensitivity\":").append(d.stickSensitivity);
        sb.append(",\"selectedRole\":\"").append(escape(d.selectedRole)).append('"');
        sb.append(",\"unlockedRoles\":").append(strArray(d.unlockedRoles));
        sb.append(",\"ownedRunes\":").append(strArray(d.ownedRunes));
        sb.append(",\"forgeFailStreak\":").append(intMap(d.forgeFailStreak));
        sb.append(",\"encounteredMonsters\":").append(strArray(d.encounteredMonsters));
        sb.append(",\"encounteredSkills\":").append(strArray(d.encounteredSkills));
        sb.append(",\"dailyDate\":\"").append(escape(d.dailyDate)).append('"');
        sb.append(",\"dailyClaimed\":").append(strArray(d.dailyClaimed));
        sb.append(",\"dailyBaseline\":").append(floatMap(d.dailyBaseline));
        sb.append(",\"runHistory\":").append(strArray(d.runHistory));
        sb.append(",\"showNotice\":").append(d.showNotice);
        sb.append(",\"autoUpdate\":").append(d.autoUpdate);
        sb.append(",\"skipWarning\":").append(d.skipWarning);
        sb.append('}');
        return sb.toString();
    }

    /** 从已解析的 JsonValue 重建稳定的 payload 字符串（与 encodeData 字段顺序完全一致）。 */
    private static String encodeData(JsonValue v) {
        StringBuilder sb = new StringBuilder(256);
        sb.append('{');
        sb.append("\"echoMarks\":").append(v.getInt("echoMarks", 0));
        sb.append(",\"gold\":").append(v.getInt("gold", 0));
        sb.append(",\"unlockedEquips\":").append(strArray(v.get("unlockedEquips")));
        sb.append(",\"equipped\":").append(strMap(v.get("equipped")));
        sb.append(",\"runes\":").append(runeMap(v.get("runes")));
        sb.append(",\"equipLevels\":").append(intMap(v.get("equipLevels")));
        sb.append(",\"talents\":").append(strArray(v.get("talents")));
        sb.append(",\"talentPoints\":").append(v.getInt("talentPoints", 3));
        sb.append(",\"clearedStages\":").append(strArray(v.get("clearedStages")));
        sb.append(",\"maxTowerFloor\":").append(v.getInt("maxTowerFloor", 0));
        sb.append(",\"biggestCrit\":").append(v.getFloat("biggestCrit", 0f));
        sb.append(",\"biggestDamage\":").append(v.getFloat("biggestDamage", 0f));
        sb.append(",\"unlockedModes\":").append(strArray(v.get("unlockedModes")));
        sb.append(",\"sfxVolume\":").append(v.getFloat("sfxVolume", 1f));
        sb.append(",\"bgmVolume\":").append(v.getFloat("bgmVolume", 0.6f));
        sb.append(",\"lastStage\":\"").append(escape(v.getString("lastStage", "st_void"))).append('"');
        sb.append(",\"totalRuns\":").append(v.getInt("totalRuns", 0));
        sb.append(",\"achievements\":").append(strArray(v.get("achievements")));
        sb.append(",\"tutorialSeen\":").append(v.getBoolean("tutorialSeen", false));
        sb.append(",\"qualityPreset\":").append(v.getInt("qualityPreset", 1));
        sb.append(",\"stickSensitivity\":").append(v.getFloat("stickSensitivity", 1f));
        sb.append(",\"selectedRole\":\"").append(escape(v.getString("selectedRole", "role_necro"))).append('"');
        sb.append(",\"unlockedRoles\":").append(strArray(v.get("unlockedRoles")));
        sb.append(",\"ownedRunes\":").append(strArray(v.get("ownedRunes")));
        sb.append(",\"forgeFailStreak\":").append(intMap(v.get("forgeFailStreak")));
        sb.append(",\"encounteredMonsters\":").append(strArray(v.get("encounteredMonsters")));
        sb.append(",\"encounteredSkills\":").append(strArray(v.get("encounteredSkills")));
        sb.append(",\"dailyDate\":\"").append(escape(v.getString("dailyDate", ""))).append('"');
        sb.append(",\"dailyClaimed\":").append(strArray(v.get("dailyClaimed")));
        sb.append(",\"dailyBaseline\":").append(floatMap(v.get("dailyBaseline")));
        sb.append(",\"runHistory\":").append(strArray(v.get("runHistory")));
        sb.append(",\"showNotice\":").append(v.getBoolean("showNotice", true));
        sb.append(",\"autoUpdate\":").append(v.getBoolean("autoUpdate", true));
        sb.append(",\"skipWarning\":").append(v.getBoolean("skipWarning", false));
        sb.append('}');
        return sb.toString();
    }

    /** 旧格式（升级前）payload 重建：不含 totalRuns/achievements/tutorialSeen，仅供旧档 CRC 兼容校验。 */
    private static String encodeDataLegacy(JsonValue v) {
        StringBuilder sb = new StringBuilder(256);
        sb.append('{');
        sb.append("\"echoMarks\":").append(v.getInt("echoMarks", 0));
        sb.append(",\"unlockedEquips\":").append(strArray(v.get("unlockedEquips")));
        sb.append(",\"equipped\":").append(strMap(v.get("equipped")));
        sb.append(",\"runes\":").append(runeMap(v.get("runes")));
        sb.append(",\"talents\":").append(strArray(v.get("talents")));
        sb.append(",\"talentPoints\":").append(v.getInt("talentPoints", 3));
        sb.append(",\"clearedStages\":").append(strArray(v.get("clearedStages")));
        sb.append(",\"maxTowerFloor\":").append(v.getInt("maxTowerFloor", 0));
        sb.append(",\"biggestCrit\":").append(v.getFloat("biggestCrit", 0f));
        sb.append(",\"biggestDamage\":").append(v.getFloat("biggestDamage", 0f));
        sb.append(",\"unlockedModes\":").append(strArray(v.get("unlockedModes")));
        sb.append(",\"sfxVolume\":").append(v.getFloat("sfxVolume", 1f));
        sb.append(",\"bgmVolume\":").append(v.getFloat("bgmVolume", 0.6f));
        sb.append(",\"lastStage\":\"").append(escape(v.getString("lastStage", "st_void"))).append('"');
        sb.append('}');
        return sb.toString();
    }

    /** 把稳定的 payload 字符串解析回 SaveData。 */
    private SaveData decodeData(String payload) {
        try {
            JsonValue v = new JsonReader().parse(payload);
            SaveData d = new SaveData();
            d.echoMarks = v.getInt("echoMarks", 0);
            d.gold = v.getInt("gold", 0);
            d.unlockedEquips = toArray(v.get("unlockedEquips"));
            d.equipped = toMap(v.get("equipped"));
            d.runes = toRuneMap(v.get("runes"));
            d.equipLevels = toIntMap(v.get("equipLevels"));
            d.talents = toArray(v.get("talents"));
            d.talentPoints = v.getInt("talentPoints", 3);
            d.clearedStages = toArray(v.get("clearedStages"));
            d.maxTowerFloor = v.getInt("maxTowerFloor", 0);
            d.biggestCrit = v.getFloat("biggestCrit", 0f);
            d.biggestDamage = v.getFloat("biggestDamage", 0f);
            d.unlockedModes = toArray(v.get("unlockedModes"));
            d.sfxVolume = v.getFloat("sfxVolume", 1f);
            d.bgmVolume = v.getFloat("bgmVolume", 0.6f);
            d.lastStage = v.getString("lastStage", "st_void");
            d.totalRuns = v.getInt("totalRuns", 0);
            d.achievements = toArray(v.get("achievements"));
            d.tutorialSeen = v.getBoolean("tutorialSeen", false);
            d.qualityPreset = v.getInt("qualityPreset", 1);
            d.stickSensitivity = v.getFloat("stickSensitivity", 1f);
            d.selectedRole = v.getString("selectedRole", "role_necro");
            d.unlockedRoles = toArray(v.get("unlockedRoles"));
            d.ownedRunes = toArray(v.get("ownedRunes"));
            d.forgeFailStreak = toIntMap(v.get("forgeFailStreak"));
            d.encounteredMonsters = toArray(v.get("encounteredMonsters"));
            d.encounteredSkills = toArray(v.get("encounteredSkills"));
            d.dailyDate = v.getString("dailyDate", "");
            d.dailyClaimed = toArray(v.get("dailyClaimed"));
            d.dailyBaseline = toFloatMap(v.get("dailyBaseline"));
            d.runHistory = toArray(v.get("runHistory"));
            d.showNotice = v.getBoolean("showNotice", true);
            d.autoUpdate = v.getBoolean("autoUpdate", true);
            d.skipWarning = v.getBoolean("skipWarning", false);
            // 解锁/成就/天赋等列表语义上不允许重复，往返后统一去重
            d.unlockedEquips = dedupe(d.unlockedEquips);
            d.talents = dedupe(d.talents);
            d.clearedStages = dedupe(d.clearedStages);
            d.unlockedModes = dedupe(d.unlockedModes);
            d.achievements = dedupe(d.achievements);
            d.unlockedRoles = dedupe(d.unlockedRoles);
            d.ownedRunes = dedupe(d.ownedRunes);
            d.encounteredMonsters = dedupe(d.encounteredMonsters);
            d.encounteredSkills = dedupe(d.encounteredSkills);
            d.dailyClaimed = dedupe(d.dailyClaimed);
            d.runHistory = dedupe(d.runHistory);
            return d;
        } catch (Exception e) {
            platform.log("save decode failed: " + e.getMessage());
            return null;
        }
    }

    // ---- 稳定序列化小工具 ----

    private static String escape(String s) {
        if (s == null) return "";
        StringBuilder sb = new StringBuilder(s.length() + 8);
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"': sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default:
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
            }
        }
        return sb.toString();
    }

    private static String strArray(Array<String> arr) {
        StringBuilder sb = new StringBuilder("[");
        if (arr != null) {
            for (int i = 0; i < arr.size; i++) {
                if (i > 0) sb.append(',');
                sb.append('"').append(escape(arr.get(i))).append('"');
            }
        }
        return sb.append(']').toString();
    }

    private static String strArray(JsonValue v) {
        StringBuilder sb = new StringBuilder("[");
        if (v != null) {
            for (JsonValue e : v) {
                if (sb.length() > 1) sb.append(',');
                sb.append('"').append(escape(e.isString() ? e.asString() : e.toString())).append('"');
            }
        }
        return sb.append(']').toString();
    }

    private static String strMap(Map<String, String> map) {
        StringBuilder sb = new StringBuilder("{");
        if (map != null) {
            boolean first = true;
            for (Map.Entry<String, String> e : map.entrySet()) {
                if (!first) sb.append(',');
                first = false;
                sb.append('"').append(escape(e.getKey())).append("\":\"")
                        .append(escape(e.getValue())).append('"');
            }
        }
        return sb.append('}').toString();
    }

    private static String strMap(JsonValue v) {
        StringBuilder sb = new StringBuilder("{");
        if (v != null) {
            for (JsonValue e : v) {
                if (sb.length() > 1) sb.append(',');
                sb.append('"').append(escape(e.name)).append("\":\"")
                        .append(escape(e.isString() ? e.asString() : e.toString())).append('"');
            }
        }
        return sb.append('}').toString();
    }

    private static String runeMap(Map<String, Array<String>> map) {
        StringBuilder sb = new StringBuilder("{");
        if (map != null) {
            boolean first = true;
            for (Map.Entry<String, Array<String>> e : map.entrySet()) {
                if (!first) sb.append(',');
                first = false;
                sb.append('"').append(escape(e.getKey())).append("\":").append(strArray(e.getValue()));
            }
        }
        return sb.append('}').toString();
    }

    private static String runeMap(JsonValue v) {
        StringBuilder sb = new StringBuilder("{");
        if (v != null) {
            for (JsonValue e : v) {
                if (sb.length() > 1) sb.append(',');
                sb.append('"').append(escape(e.name)).append("\":").append(strArray(e));
            }
        }
        return sb.append('}').toString();
    }

    private static Array<String> toArray(JsonValue v) {
        Array<String> out = new Array<>();
        if (v != null) {
            for (JsonValue e : v) {
                out.add(e.isString() ? e.asString() : e.toString());
            }
        }
        return out;
    }

    /** 列表去重（保序），避免同一解锁/成就被重复记账。 */
    private static Array<String> dedupe(Array<String> in) {
        Array<String> out = new Array<>();
        if (in != null) {
            for (String s : in) {
                if (s != null && !out.contains(s, false)) out.add(s);
            }
        }
        return out;
    }

    private static Map<String, String> toMap(JsonValue v) {
        Map<String, String> out = new LinkedHashMap<>();
        if (v != null) {
            for (JsonValue e : v) {
                out.put(e.name, e.isString() ? e.asString() : e.toString());
            }
        }
        return out;
    }

    private static Map<String, Array<String>> toRuneMap(JsonValue v) {
        Map<String, Array<String>> out = new LinkedHashMap<>();
        if (v != null) {
            for (JsonValue e : v) {
                out.put(e.name, toArray(e));
            }
        }
        return out;
    }

    private static String intMap(Map<String, Integer> map) {
        StringBuilder sb = new StringBuilder("{");
        if (map != null) {
            boolean first = true;
            for (Map.Entry<String, Integer> e : map.entrySet()) {
                if (!first) sb.append(',');
                first = false;
                sb.append('"').append(escape(e.getKey())).append("\":").append(e.getValue());
            }
        }
        return sb.append('}').toString();
    }

    private static String intMap(JsonValue v) {
        StringBuilder sb = new StringBuilder("{");
        if (v != null) {
            boolean first = true;
            for (JsonValue e : v) {
                if (!first) sb.append(',');
                first = false;
                sb.append('"').append(escape(e.name)).append("\":").append(e.asInt());
            }
        }
        return sb.append('}').toString();
    }

    private static String floatMap(Map<String, Float> map) {
        StringBuilder sb = new StringBuilder("{");
        if (map != null) {
            boolean first = true;
            for (Map.Entry<String, Float> e : map.entrySet()) {
                if (!first) sb.append(',');
                first = false;
                sb.append('"').append(escape(e.getKey())).append("\":").append(e.getValue());
            }
        }
        return sb.append('}').toString();
    }

    private static String floatMap(JsonValue v) {
        StringBuilder sb = new StringBuilder("{");
        if (v != null) {
            boolean first = true;
            for (JsonValue e : v) {
                if (!first) sb.append(',');
                first = false;
                sb.append('"').append(escape(e.name)).append("\":").append(e.asFloat());
            }
        }
        return sb.append('}').toString();
    }

    private static Map<String, Float> toFloatMap(JsonValue v) {
        Map<String, Float> out = new LinkedHashMap<>();
        if (v != null) {
            for (JsonValue e : v) {
                out.put(e.name, e.asFloat());
            }
        }
        return out;
    }

    private static Map<String, Integer> toIntMap(JsonValue v) {
        Map<String, Integer> out = new LinkedHashMap<>();
        if (v != null) {
            for (JsonValue e : v) {
                out.put(e.name, e.asInt());
            }
        }
        return out;
    }

    static String crc32(String s) {
        CRC32 c = new CRC32();
        c.update(s.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        return Long.toHexString(c.getValue());
    }
}
