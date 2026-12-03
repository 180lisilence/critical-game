package com.yunluhezi.maxcrit.battle.loot;

import java.util.Random;

/**
 * 局内宝箱 / 击杀掉落奖励框架（纯数据层，不依赖渲染）。
 *
 * <p>按怪物品质 roll 出奖励包：普通小怪给少量金币与印记，精英给中档并概率掉落符文提示，
 * BOSS 给大量奖励并保底突破晶。具体拾取表现仍由战斗世界与结算屏接入。</p>
 */
public final class LootSystem {

    private LootSystem() {}

    public enum Quality { NORMAL, ELITE, BOSS }

    /** 一次掉落结算包。 */
    public static final class Bundle {
        public final int gold;
        public final int echo;
        public final int crystal;
        /** 稀有掉落提示文案（无则空串）。 */
        public final String note;

        Bundle(int gold, int echo, int crystal, String note) {
            this.gold = gold; this.echo = echo; this.crystal = crystal; this.note = note;
        }

        @Override
        public String toString() {
            return "gold=" + gold + ",echo=" + echo + ",crystal=" + crystal
                    + (note.isEmpty() ? "" : "," + note);
        }
    }

    /** 按品质掷一次掉落；random 可注入便于无头自测。 */
    public static Bundle roll(Quality q, Random random) {
        Random r = random == null ? new Random() : random;
        switch (q) {
            case ELITE: {
                int gold = 12 + r.nextInt(15);
                int echo = 4 + r.nextInt(6);
                boolean runeHint = r.nextInt(100) < 25;
                return new Bundle(gold, echo, 0, runeHint ? "疑似符文微光" : "");
            }
            case BOSS: {
                int gold = 40 + r.nextInt(30);
                int echo = 12 + r.nextInt(10);
                return new Bundle(gold, echo, 0, "宝箱开启！突破晶");
            }
            case NORMAL:
            default: {
                int gold = 2 + r.nextInt(4);
                int echo = r.nextInt(2);
                return new Bundle(gold, echo, 0, "");
            }
        }
    }
}
