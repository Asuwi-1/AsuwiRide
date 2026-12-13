package me.asuwiride.command;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.Locale;

/** 命令里共用的小工具。 */
public final class Players {

    private Players() {
    }

    /** 先按完整名字找，再按前缀唯一匹配找；有歧义或找不到都返回 null。 */
    public static Player find(String name) {
        final Player exact = Bukkit.getPlayerExact(name);
        if (exact != null) {
            return exact;
        }
        final String lower = name.toLowerCase(Locale.ROOT);
        Player match = null;
        for (Player online : Bukkit.getOnlinePlayers()) {
            if (!online.getName().toLowerCase(Locale.ROOT).startsWith(lower)) {
                continue;
            }
            if (match != null) {
                return null; // 前缀有歧义，当作找不到处理
            }
            match = online;
        }
        return match;
    }

    /** 0.5 -> "0.5"，2.0 -> "2"，用于把配置里的数字放进提示。 */
    public static String trimNumber(double value) {
        return value == Math.floor(value)
                ? String.valueOf((long) value)
                : String.format(Locale.ROOT, "%.1f", value);
    }
}
