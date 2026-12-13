package me.asuwiride;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;

import java.util.Collections;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.logging.Logger;

/**
 * config.yml 的只读快照。
 *
 * <p>每次重载都整体重建一个实例，运行期不会再读文件，
 * 因此不会出现“同一 tick 里拿到两套配置”的问题。</p>
 */
public final class Settings {

    /** 潜行时自动下车 */
    public final boolean sneakToDismount;
    /** 坐骑受伤时让乘客下车 */
    public final boolean dismountOnVehicleDamage;
    /** 坐骑死亡时让乘客下车 */
    public final boolean dismountOnVehicleDeath;
    /** 骑乘期间骑手免疫伤害 */
    public final boolean protectRiders;
    /** 下车时清零摔落距离 */
    public final boolean resetFallOnDismount;
    /** 通知被骑的人 */
    public final boolean notifyVehicle;
    /** 播放音效 */
    public final boolean playSounds;
    /** 最多叠几层玩家 */
    public final int maxStack;
    /** 最大骑乘距离，0 表示不限制 */
    public final double maxDistance;
    /** 骑乘冷却（秒） */
    public final int cooldownSeconds;
    /** 禁止骑乘的世界（小写） */
    public final Set<String> disabledWorlds;
    /** 是否用隐形座椅抬高骑手 */
    public final boolean seatEnabled;
    /** 骑乘座椅实体类型，null 表示不可用（退回直接骑乘） */
    public final EntityType seatType;
    /** 是否开启背人 */
    public final boolean carryEnabled;
    /** 背人是否使用隐形座椅（false = 直接挂到背上，高度 1.0，零实体） */
    public final boolean carrySeatEnabled;
    /** 背人座椅实体类型，null 表示背人不可用 */
    public final EntityType carrySeatType;
    /** 被背在背上时是否允许攻击 */
    public final boolean carryAllowAttack;
    /** “右键选择”模式的有效期（秒） */
    public final int selectTimeoutSeconds;
    /** 骑乘/背人双方是否互相免疫伤害 */
    public final boolean protectPair;
    /** 调试日志开关 */
    public final boolean debug;
    /** 刚骑上就被下车时，自动重挂的次数（0 = 关闭） */
    public final int autoRemountTries;

    private Settings(boolean sneakToDismount,
                     boolean dismountOnVehicleDamage,
                     boolean dismountOnVehicleDeath,
                     boolean protectRiders,
                     boolean resetFallOnDismount,
                     boolean notifyVehicle,
                     boolean playSounds,
                     int maxStack,
                     double maxDistance,
                     int cooldownSeconds,
                     Set<String> disabledWorlds,
                     boolean seatEnabled,
                     EntityType seatType,
                     boolean carryEnabled,
                     boolean carrySeatEnabled,
                     EntityType carrySeatType,
                     boolean carryAllowAttack,
                     int selectTimeoutSeconds,
                     boolean protectPair,
                     boolean debug,
                     int autoRemountTries) {
        this.sneakToDismount = sneakToDismount;
        this.dismountOnVehicleDamage = dismountOnVehicleDamage;
        this.dismountOnVehicleDeath = dismountOnVehicleDeath;
        this.protectRiders = protectRiders;
        this.resetFallOnDismount = resetFallOnDismount;
        this.notifyVehicle = notifyVehicle;
        this.playSounds = playSounds;
        this.maxStack = maxStack;
        this.maxDistance = maxDistance;
        this.cooldownSeconds = cooldownSeconds;
        this.disabledWorlds = disabledWorlds;
        this.seatEnabled = seatEnabled;
        this.seatType = seatType;
        this.carryEnabled = carryEnabled;
        this.carrySeatEnabled = carrySeatEnabled;
        this.carrySeatType = carrySeatType;
        this.carryAllowAttack = carryAllowAttack;
        this.selectTimeoutSeconds = selectTimeoutSeconds;
        this.protectPair = protectPair;
        this.debug = debug;
        this.autoRemountTries = Math.max(0, Math.min(5, autoRemountTries));
    }

    public static Settings load(FileConfiguration config, Logger logger) {
        final Set<String> worlds = new HashSet<>();
        for (String world : config.getStringList("settings.disabled-worlds")) {
            if (world != null && !world.isBlank()) {
                worlds.add(world.trim().toLowerCase(Locale.ROOT));
            }
        }

        // 少于两层就没有“骑乘”可言，夹到 2 防止有人手滑写出废配置
        int maxStack = Math.max(2, config.getInt("settings.max-stack", 3));
        double maxDistance = Math.max(0.0D, config.getDouble("settings.max-distance", 0.0D));
        int cooldown = Math.max(0, config.getInt("settings.cooldown-seconds", 3));

        boolean seatEnabled = config.getBoolean("settings.seat.enabled", true);
        EntityType seatType = null;
        if (seatEnabled) {
            seatType = parseSeatType(config.getString("settings.seat.entity", "tadpole"), logger, "settings.seat.entity");
            if (seatType == null) {
                seatEnabled = false;
            }
        }

        boolean carryEnabled = config.getBoolean("settings.carry.enabled", true);
        boolean carrySeatEnabled = config.getBoolean("settings.carry.seat-enabled", true);
        EntityType carrySeatType = null;
        if (carryEnabled && carrySeatEnabled) {
            carrySeatType = parseSeatType(config.getString("settings.carry.seat-entity", "tadpole"), logger, "settings.carry.seat-entity");
            if (carrySeatType == null) {
                carrySeatEnabled = false;
            }
        }

        return new Settings(
                config.getBoolean("settings.sneak-to-dismount", true),
                config.getBoolean("settings.dismount-on-vehicle-damage", true),
                config.getBoolean("settings.dismount-on-vehicle-death", true),
                config.getBoolean("settings.protect-riders", false),
                config.getBoolean("settings.reset-fall-on-dismount", true),
                config.getBoolean("settings.notify-vehicle", true),
                config.getBoolean("settings.play-sounds", true),
                maxStack,
                maxDistance,
                cooldown,
                Collections.unmodifiableSet(worlds),
                seatEnabled,
                seatType,
                carryEnabled,
                carrySeatEnabled,
                carrySeatType,
                config.getBoolean("settings.carry.allow-attack", false),
                Math.min(300, Math.max(1, config.getInt("settings.select-timeout-seconds", 15))),
                config.getBoolean("settings.protect-pair", true),
                config.getBoolean("settings.debug", false),
                config.getInt("settings.auto-remount-tries", 2)
        );
    }

    /** 只接受“可生成、且是生物或展示实体”的类型，写错就退回直接骑乘。 */
    private static EntityType parseSeatType(String raw, Logger logger, String path) {
        final String name = raw == null ? "" : raw.trim().toUpperCase(Locale.ROOT);
        try {
            final EntityType type = EntityType.valueOf(name);
            final Class<? extends Entity> typeClass = type.getEntityClass();
            final boolean supported = typeClass != null
                    && (LivingEntity.class.isAssignableFrom(typeClass)
                    || org.bukkit.entity.Display.class.isAssignableFrom(typeClass));
            if (type.isSpawnable() && supported) {
                return type;
            }
            logger.warning(path + " = " + raw + " 不能当座椅（必须是可生成的生物或展示实体），该功能已关闭。");
        } catch (IllegalArgumentException ex) {
            logger.warning(path + " = " + raw + " 不是合法的实体类型，该功能已关闭。");
        }
        return null;
    }

    /** 世界名是否在禁用列表里（不区分大小写）。 */
    public boolean isWorldDisabled(String worldName) {
        return worldName != null && disabledWorlds.contains(worldName.toLowerCase(Locale.ROOT));
    }
}
