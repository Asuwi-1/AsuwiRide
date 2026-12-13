package me.asuwiride;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * 内置文案：中文（zh_cn）与英文（en_us）。
 *
 * <p>config.yml 的 {@code messages.language} 决定用哪一套；
 * {@code messages} 段里单独写的键会覆盖内置文案。</p>
 */
public final class Lang {

    private Lang() {
    }

    private static final Map<String, String> ZH = new LinkedHashMap<>();
    private static final Map<String, String> EN = new LinkedHashMap<>();

    static {
        ZH.put("prefix", "&8[&b骑乘&8] &7");
        ZH.put("player-only", "&c该命令只能由游戏内玩家执行。");
        ZH.put("no-permission", "&c你没有权限这样做。");
        ZH.put("usage", "&e用法：&f/ride <玩家> &7或 &f/ride help");

        ZH.put("help-1", "&8&m----------&r &b骑乘 &8&m----------");
        ZH.put("help-2", "&f/ride &7- 进入选择模式，右键玩家骑上去");
        ZH.put("help-3", "&f/ride &7- 骑着时下车；有人骑在你身上时把他放下来");
        ZH.put("help-4", "&f/ride toggle &7- 开关“允许被别人骑”；&f/carry toggle &7- 开关“允许被别人背”");
        ZH.put("help-5", "&f/ride list &7- 查看谁骑在谁身上");
        ZH.put("help-6", "&f/ride reload &7- 重载配置；&f/ride cleanup &7- 清理残留座椅（管理员）");
        ZH.put("help-7", "&f/carry &7- 进入选择模式，右键玩家背起来（/carry 放下）");
        ZH.put("help-8", "&8&m---------------------------------");
        ZH.put("help-9", "&8管理员：&f/ride <骑手> <被骑者> &7或 &f/carry <背人者> <被背者>，强制指定");

        ZH.put("direct-denied", "&c不能直接指定玩家。&7请空手输入 &f{command} &7后右键目标。");
        ZH.put("admin-ride-success", "&a已让 &f{a} &a骑到 &f{b} &a身上。");
        ZH.put("admin-carry-success", "&a已让 &f{a} &a背起 &f{b} &a。");

        ZH.put("select-ride", "&e已进入选择模式：&f右键一个玩家 &e就骑上去。&7（{seconds} 秒内有效，再输一次 &f/ride &7取消）");
        ZH.put("select-carry", "&e已进入选择模式：&f右键一个玩家 &e就背起来。&7（{seconds} 秒内有效，再输一次 &f/carry &7取消）");
        ZH.put("select-cancelled", "&7已取消选择模式。");
        ZH.put("select-not-player", "&c请右键一个玩家。");

        ZH.put("player-not-found", "&c找不到在线玩家 &f{player}&c。");
        ZH.put("self-ride", "&c你不能骑到自己身上。");
        ZH.put("already-riding", "&e你已经骑在 &f{player} &e身上了。");
        ZH.put("cycle", "&c不能这样骑：&f{player} &c已经在你上面了，会变成死循环。");
        ZH.put("occupied", "&f{player} &c身上已经有人了，人梯要一层一层叠。");
        ZH.put("stack-limit", "&c叠得太高了！服务器最多允许 &f{limit} &c层。");
        ZH.put("different-world", "&c你和对方不在同一个世界，没法骑。");
        ZH.put("world-disabled", "&c这个世界禁止骑乘。");
        ZH.put("target-disabled", "&f{player} &c关闭了「允许被骑」，你骑不上去。");
        ZH.put("cooldown", "&e先别急，&f{seconds} &e秒后才能再次骑乘。");
        ZH.put("too-far", "&c对方太远了，请走到 &f{limit} &c格以内。");
        ZH.put("mount-failed", "&c骑乘失败，可能是对方正在传送或正处于其他坐骑上。");

        ZH.put("ride-success", "&a你骑到了 &f{player} &a身上。&7（按 Shift 下来）");
        ZH.put("vehicle-notify", "&d{player} &7骑到了你身上。");
        ZH.put("dismount-success", "&a你从坐骑上下来了。");
        ZH.put("rider-eject", "&a你把 &f{player} &a从身上放了下来。");
        ZH.put("rider-eject-target", "&e{player} &7把你放了下来。");
        ZH.put("not-riding", "&e你当前没有骑在任何人身上。用法：&f/ride <玩家>");

        ZH.put("carry-success", "&a你把 &f{player} &a背了起来。&7（Shift 或 /carry 放下）");
        ZH.put("carry-target", "&d{player} &7把你背了起来。");
        ZH.put("carry-drop", "&a你把 &f{player} &a放下了。");
        ZH.put("carry-drop-target", "&e{player} &7把你放下了。");
        ZH.put("carry-none", "&e你身上没有背人。用法：&f/carry <玩家>");
        ZH.put("carry-disabled", "&c服务器没有开启背人功能。");
        ZH.put("carry-self", "&c你不能把自己背起来。");
        ZH.put("carry-already", "&e{player} 已经在你背上了。");
        ZH.put("carry-cycle", "&c不能这样背：&f{player} &c已经在你上面了，会变成死循环。");
        ZH.put("carry-occupied", "&c你背上已经有人了，先放下再背别人。");
        ZH.put("carry-target-disabled", "&f{player} &c关闭了「允许被背」，你背不起来。");

        ZH.put("toggle-on", "&a已开启：现在别人可以骑到你身上。");
        ZH.put("toggle-off", "&c已关闭：现在别人不能骑到你身上。");
        ZH.put("toggle-on-other", "&a已允许 &f{player} &a被别人骑。");
        ZH.put("toggle-off-other", "&c已禁止 &f{player} &c被别人骑。");
        ZH.put("carry-toggle-on", "&a已开启：现在别人可以把你背起来。");
        ZH.put("carry-toggle-off", "&c已关闭：现在别人不能把你背起来。");
        ZH.put("carry-toggle-on-other", "&a已允许 &f{player} &a被别人背。");
        ZH.put("carry-toggle-off-other", "&c已禁止 &f{player} &c被别人背。");

        ZH.put("list-header", "&7当前骑乘关系（&f{count}&7）：");
        ZH.put("list-entry", "&f  {rider} &7骑在 &f{vehicle} &7身上");
        ZH.put("list-entry-carry", "&f  {carrier} &7背着 &f{passenger}");
        ZH.put("list-empty", "&7现在没有人骑在别人身上。");

        ZH.put("reload-success", "&a配置已重载：最多 &f{limit} &a层叠乘，冷却 &f{cooldown} &a秒。");
        ZH.put("cleanup-done", "&a已清理 &f{count} &a个残留座椅实体。");

        EN.put("prefix", "&8[&bRide&8] &7");
        EN.put("player-only", "&cThis command can only be used by a player.");
        EN.put("no-permission", "&cYou don't have permission to do that.");
        EN.put("usage", "&eUsage: &f/ride <player> &7or &f/ride help");

        EN.put("help-1", "&8&m----------&r &bRide &8&m----------");
        EN.put("help-2", "&f/ride &7- enter select mode, then right-click a player to ride");
        EN.put("help-3", "&f/ride &7- dismount; if someone is riding you, let them down");
        EN.put("help-4", "&f/ride toggle &7- allow/deny being ridden; &f/carry toggle &7- allow/deny being carried");
        EN.put("help-5", "&f/ride list &7- show who is riding whom");
        EN.put("help-6", "&f/ride reload &7- reload the config; &f/ride cleanup &7- remove leftover seats (admin)");
        EN.put("help-7", "&f/carry &7- enter select mode, right-click a player to carry them (/carry to drop)");
        EN.put("help-8", "&8&m---------------------------------");
        EN.put("help-9", "&8Admin: &f/ride <rider> <vehicle> &7or &f/carry <carrier> <passenger>");

        EN.put("direct-denied", "&cYou can't name a player directly. &7Type &f{command} &7and right-click your target.");
        EN.put("admin-ride-success", "&aMade &f{a} &aride &f{b}&a.");
        EN.put("admin-carry-success", "&aMade &f{a} &acarry &f{b}&a.");

        EN.put("select-ride", "&eSelect mode: &fright-click a player &eto ride them. &7(expires in {seconds}s, type &f/ride &7again to cancel)");
        EN.put("select-carry", "&eSelect mode: &fright-click a player &eto carry them. &7(expires in {seconds}s, type &f/carry &7again to cancel)");
        EN.put("select-cancelled", "&7Selection cancelled.");
        EN.put("select-not-player", "&cRight-click a player.");

        EN.put("player-not-found", "&cPlayer &f{player} &cis not online.");
        EN.put("self-ride", "&cYou can't ride yourself.");
        EN.put("already-riding", "&eYou are already riding &f{player}&e.");
        EN.put("cycle", "&cCan't do that: &f{player} &cis already above you (loop).");
        EN.put("occupied", "&f{player} &calready has a passenger. Stack one layer at a time.");
        EN.put("stack-limit", "&cToo high! The server allows at most &f{limit} &clayers.");
        EN.put("different-world", "&cYou are not in the same world.");
        EN.put("world-disabled", "&cRiding is disabled in this world.");
        EN.put("target-disabled", "&f{player} &chas disabled being ridden.");
        EN.put("cooldown", "&eWait &f{seconds}s &ebefore riding again.");
        EN.put("too-far", "&cToo far away. Get within &f{limit} &cblocks.");
        EN.put("mount-failed", "&cRide failed - the target may be teleporting or already on a vehicle.");

        EN.put("ride-success", "&aYou are now riding &f{player}&a. &7(Shift to get down)");
        EN.put("vehicle-notify", "&d{player} &7is now riding you.");
        EN.put("dismount-success", "&aYou got down.");
        EN.put("rider-eject", "&aYou let &f{player} &adown.");
        EN.put("rider-eject-target", "&e{player} &7let you down.");
        EN.put("not-riding", "&eYou are not riding anyone. Usage: &f/ride <player>");

        EN.put("carry-success", "&aYou are now carrying &f{player}&a. &7(Shift or /carry to drop)");
        EN.put("carry-target", "&d{player} &7is now carrying you.");
        EN.put("carry-drop", "&aYou put &f{player} &adown.");
        EN.put("carry-drop-target", "&e{player} &7put you down.");
        EN.put("carry-none", "&eYou are not carrying anyone. Usage: &f/carry <player>");
        EN.put("carry-disabled", "&cCarrying is disabled on this server.");
        EN.put("carry-self", "&cYou can't carry yourself.");
        EN.put("carry-already", "&e{player} is already on your back.");
        EN.put("carry-cycle", "&cCan't do that: &f{player} &cis already above you (loop).");
        EN.put("carry-occupied", "&cYou are already carrying someone. Drop them first.");
        EN.put("carry-target-disabled", "&f{player} &chas disabled being carried.");

        EN.put("toggle-on", "&aEnabled: others can ride you.");
        EN.put("toggle-off", "&cDisabled: others can no longer ride you.");
        EN.put("toggle-on-other", "&aAllowed &f{player} &ato be ridden.");
        EN.put("toggle-off-other", "&cDenied &f{player} &cfrom being ridden.");
        EN.put("carry-toggle-on", "&aEnabled: others can carry you.");
        EN.put("carry-toggle-off", "&cDisabled: others can no longer carry you.");
        EN.put("carry-toggle-on-other", "&aAllowed &f{player} &ato be carried.");
        EN.put("carry-toggle-off-other", "&cDenied &f{player} &cfrom being carried.");

        EN.put("list-header", "&7Current rides (&f{count}&7):");
        EN.put("list-entry", "&f  {rider} &7riding &f{vehicle}");
        EN.put("list-entry-carry", "&f  {carrier} &7carrying &f{passenger}");
        EN.put("list-empty", "&7Nobody is riding anybody.");

        EN.put("reload-success", "&aConfig reloaded: max &f{limit} &alayers, cooldown &f{cooldown}&as.");
        EN.put("cleanup-done", "&aRemoved &f{count} &aleftover seat entities.");
    }

    /** 按语言代码取内置文案；认不出就回落中文。 */
    public static Map<String, String> defaults(String language) {
        final String code = language == null ? "" : language.trim().toLowerCase(Locale.ROOT).replace('-', '_');
        if (code.startsWith("en")) {
            return EN;
        }
        return ZH;
    }
}
