/*
 * Derived from WorldGuardExtraFlags by isokissa3 and contributors.
 * Copyright (c) 2016 isokissa3. Licensed under the MIT License.
 * See THIRD_PARTY_NOTICES.md in the project root.
 */
package me.demro.wgextender.extraflags;

import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.protection.flags.Flag;
import com.sk89q.worldguard.protection.flags.registry.FlagConflictException;
import com.sk89q.worldguard.protection.flags.registry.FlagRegistry;
import me.demro.wgextender.extraflags.flags.Flags;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;
import java.util.logging.Level;

/**
 * Registers the WorldGuardExtraFlags-compatible custom flags.
 *
 * <p>WorldGuard requires custom flags to be registered during plugin load,
 * before its flag registry is initialized.</p>
 */
public final class ExtraFlagsRegistrar {

    private static boolean available;

    private ExtraFlagsRegistrar() {
    }

    public static synchronized boolean registerAll(JavaPlugin plugin) {
        if (Bukkit.getPluginManager().getPlugin("WorldGuardExtraFlags") != null) {
            plugin.getLogger().info("WGExtender: WorldGuardExtraFlags is installed; "
                    + "skipping the built-in extra flags to avoid duplicate flags.");
            available = false;
            return false;
        }

        try {
            FlagRegistry registry = WorldGuard.getInstance().getFlagRegistry();
            List<Flag<?>> all = allFlags();
            int registeredNow = 0;
            int alreadyPresent = 0;

            for (Flag<?> flag : all) {
                if (registry.get(flag.getName()) != null) {
                    alreadyPresent++;
                    continue;
                }
                try {
                    registry.register(flag);
                    registeredNow++;
                } catch (FlagConflictException conflict) {
                    plugin.getLogger().warning("WGExtender: flag '" + flag.getName()
                            + "' conflicts with an existing flag; skipping.");
                } catch (IllegalStateException state) {
                    plugin.getLogger().log(Level.SEVERE,
                            "WGExtender: WorldGuard flag registry is already initialized; "
                                    + "cannot register '" + flag.getName() + "'.", state);
                }
            }

            available = registeredNow + alreadyPresent > 0;
            if (registeredNow == 0 && alreadyPresent > 0) {
                plugin.getLogger().info("WGExtender: " + alreadyPresent
                        + " extra WorldGuard flags are already registered; reusing them "
                        + "(adapted from WorldGuardExtraFlags, isokissa3, MIT).");
            } else {
                plugin.getLogger().info("WGExtender: registered " + registeredNow
                        + " extra WorldGuard flags adapted from WorldGuardExtraFlags "
                        + "(isokissa3, MIT)"
                        + (alreadyPresent > 0 ? "; " + alreadyPresent + " were already present." : "."));
            }
            return available;
        } catch (Throwable throwable) {
            available = false;
            plugin.getLogger().log(Level.SEVERE,
                    "WGExtender: failed to register extra WorldGuard flags.", throwable);
            return false;
        }
    }

    public static boolean isAvailable() {
        return available;
    }

    public static List<Flag<?>> allFlags() {
        return List.of(
                Flags.TELEPORT_ON_ENTRY,
                Flags.TELEPORT_ON_EXIT,
                Flags.COMMAND_ON_ENTRY,
                Flags.COMMAND_ON_EXIT,
                Flags.CONSOLE_COMMAND_ON_ENTRY,
                Flags.CONSOLE_COMMAND_ON_EXIT,
                Flags.WALK_SPEED,
                Flags.FLY_SPEED,
                Flags.KEEP_INVENTORY,
                Flags.KEEP_EXP,
                Flags.CHAT_PREFIX,
                Flags.CHAT_SUFFIX,
                Flags.BLOCKED_EFFECTS,
                Flags.GODMODE,
                Flags.RESPAWN_LOCATION,
                Flags.WORLDEDIT,
                Flags.GIVE_EFFECTS,
                Flags.FLY,
                Flags.PLAY_SOUNDS,
                Flags.FROSTWALKER,
                Flags.NETHER_PORTALS,
                Flags.GLIDE,
                Flags.CHUNK_UNLOAD,
                Flags.ITEM_DURABILITY,
                Flags.JOIN_LOCATION
        );
    }

}
