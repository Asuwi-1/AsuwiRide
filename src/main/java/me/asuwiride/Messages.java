package me.asuwiride;

import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;

import java.util.HashMap;
import java.util.Map;

/**
 * 消息模板。
 *
 * <p>内置中英两套文案（见 {@link Lang}），由 config.yml 的 {@code messages.language} 选择；
 * {@code messages} 段里单独写的键会覆盖内置文案，方便服务器自定义。</p>
 */
@SuppressWarnings("deprecation") // sendMessage(String) / ChatColor 在 Paper 上已过时，但兼容性最好
public final class Messages {

    private static final String LANGUAGE_KEY = "language";
    private static final String DEFAULT_LANGUAGE = "zh_cn";

    private final Map<String, String> texts = new HashMap<>();
    private final Map<String, String> fallback;
    private final String prefix;
    private final String language;

    public Messages(AsuwiRidePlugin plugin) {
        this.language = normalize(plugin.getConfig().getString("messages." + LANGUAGE_KEY, DEFAULT_LANGUAGE));
        this.fallback = Lang.defaults(DEFAULT_LANGUAGE);
        this.texts.putAll(Lang.defaults(language));

        final ConfigurationSection section = plugin.getConfig().getConfigurationSection("messages");
        if (section != null) {
            for (String key : section.getKeys(false)) {
                if (LANGUAGE_KEY.equalsIgnoreCase(key)) {
                    continue;
                }
                final String value = section.getString(key);
                if (value != null) {
                    texts.put(key, value);
                }
            }
        }
        this.prefix = color(get("prefix"));
    }

    /** 当前使用的语言代码（zh_cn / en_us）。 */
    public String language() {
        return language;
    }

    private static String normalize(String raw) {
        final String code = raw == null ? "" : raw.trim().toLowerCase(java.util.Locale.ROOT).replace('-', '_');
        return code.startsWith("en") ? "en_us" : DEFAULT_LANGUAGE;
    }

    public String prefix() {
        return prefix;
    }

    /** 取一条消息并替换 {占位符}，参数按 (名字, 值) 成对传入。 */
    public String get(String key, Object... placeholders) {
        String text = texts.get(key);
        if (text == null) {
            text = fallback.get(key);
        }
        if (text == null) {
            text = "&c[missing message: " + key + "]";
        }
        text = color(text);
        for (int i = 0; i + 1 < placeholders.length; i += 2) {
            text = text.replace("{" + placeholders[i] + "}", String.valueOf(placeholders[i + 1]));
        }
        return text;
    }

    /** 发送一条带前缀的消息。 */
    public void send(CommandSender target, String key, Object... placeholders) {
        target.sendMessage(prefix + get(key, placeholders));
    }

    private static String color(String input) {
        return ChatColor.translateAlternateColorCodes('&', input == null ? "" : input);
    }
}
