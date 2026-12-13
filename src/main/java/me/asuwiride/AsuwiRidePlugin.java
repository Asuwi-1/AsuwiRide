package me.asuwiride;

import me.asuwiride.command.CarryCommand;
import me.asuwiride.command.RideCommand;
import me.asuwiride.listener.RideListener;
import org.bukkit.command.PluginCommand;
import org.bukkit.Difficulty;
import org.bukkit.World;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Monster;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * PlayerRide 主类：只负责装配，具体逻辑分别在
 * {@link RideService}（业务）、{@link SeatService}（隐形座椅）、
 * {@link RideCommand}（命令）、{@link RideListener}（事件）里。
 */
public final class AsuwiRidePlugin extends JavaPlugin {

    private Settings settings;
    private Messages messages;
    private SeatService seatService;
    private RideService rideService;
    private ClickSelectService selection;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        this.seatService = new SeatService(this);
        this.rideService = new RideService(this);
        this.selection = new ClickSelectService(this);
        reloadPlugin();

        final PluginCommand command = getCommand("ride");
        if (command != null) {
            final RideCommand executor = new RideCommand(this);
            command.setExecutor(executor);
            command.setTabCompleter(executor);
        } else {
            getLogger().severe("plugin.yml 里没有注册 ride 命令，插件无法工作！");
        }

        final PluginCommand carryCommand = getCommand("carry");
        if (carryCommand != null) {
            final CarryCommand carryExecutor = new CarryCommand(this);
            carryCommand.setExecutor(carryExecutor);
            carryCommand.setTabCompleter(carryExecutor);
        } else {
            getLogger().severe("plugin.yml 里没有注册 carry 命令，背人功能不可用！");
        }

        getServer().getPluginManager().registerEvents(new RideListener(this), this);

        // 清掉上次崩溃留下的座椅，之后每 5 秒检查一次有没有孤儿座椅
        seatService.cleanupOrphans();
        getServer().getScheduler().runTaskTimer(this, seatService::cleanup, 100L, 100L);

        getLogger().info("已启用，最多允许 " + settings.maxStack + " 层玩家叠加"
                + (settings.seatEnabled ? "，骑乘座椅：" + settings.seatType : "，骑乘未启用座椅")
                + (settings.carryEnabled ? "，背人座椅：" + settings.carrySeatType : "，背人已关闭"));
    }

    @Override
    public void onDisable() {
        // 插件被卸载（例如 /reload）时把乘客放下来，否则他们会卡在已经消失的座位上
        if (rideService != null) {
            rideService.dismountAll();
        }
        if (seatService != null) {
            seatService.removeAll();
        }
        if (selection != null) {
            selection.clear();
        }
    }

    /** 重新读取 config.yml，并重建配置快照与消息模板。 */
    public void reloadPlugin() {
        reloadConfig();
        this.settings = Settings.load(getConfig(), getLogger());
        this.messages = new Messages(this);

        // 敌对生物座椅在和平难度会被原版立刻移除，玩家会“刚骑上就掉下来”
        checkPeacefulSeat(this.settings.seatType);
        checkPeacefulSeat(this.settings.carrySeatType);
    }

    /** 座椅是敌对生物且服务器有和平难度世界时给出警告。 */
    private void checkPeacefulSeat(EntityType type) {
        if (type == null || type.getEntityClass() == null
                || !Monster.class.isAssignableFrom(type.getEntityClass())) {
            return;
        }
        for (World world : getServer().getWorlds()) {
            if (world.getDifficulty() == Difficulty.PEACEFUL) {
                getLogger().warning("座椅实体 " + type + " 是敌对生物，在和平难度世界（" + world.getName()
                        + "）会被原版立刻移除，玩家会“刚骑上就掉下来”。请换成被动生物，例如 tadpole / chicken。");
                return;
            }
        }
    }

    public Settings settings() {
        return settings;
    }

    public Messages messages() {
        return messages;
    }

    public RideService rideService() {
        return rideService;
    }

    public SeatService seatService() {
        return seatService;
    }

    public ClickSelectService selection() {
        return selection;
    }
}
