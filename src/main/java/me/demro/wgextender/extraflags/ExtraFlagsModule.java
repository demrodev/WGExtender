/*
 * Derived from WorldGuardExtraFlags by isokissa3 and contributors.
 * Copyright (c) 2016 isokissa3. Licensed under the MIT License.
 * See THIRD_PARTY_NOTICES.md in the project root.
 */
package me.demro.wgextender.extraflags;

import com.sk89q.worldedit.WorldEdit;
import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.bukkit.WorldGuardPlugin;
import com.sk89q.worldguard.protection.flags.StateFlag;
import com.sk89q.worldguard.protection.managers.RegionManager;
import com.sk89q.worldguard.protection.regions.ProtectedCuboidRegion;
import com.sk89q.worldguard.protection.regions.ProtectedRegion;
import com.sk89q.worldguard.protection.regions.RegionContainer;
import com.sk89q.worldguard.session.SessionManager;
import com.sk89q.worldguard.session.handler.Handler;
import me.demro.wgextender.WGExtender;
import me.demro.wgextender.extraflags.flags.Flags;
import me.demro.wgextender.extraflags.listeners.BlockListener;
import me.demro.wgextender.extraflags.listeners.EntityListener;
import me.demro.wgextender.extraflags.listeners.EntityPotionEffectEventListener;
import me.demro.wgextender.extraflags.listeners.PlayerListener;
import me.demro.wgextender.extraflags.listeners.WorldEditListener;
import me.demro.wgextender.extraflags.listeners.WorldListener;
import me.demro.wgextender.extraflags.wg.handlers.BlockedEffectsFlagHandler;
import me.demro.wgextender.extraflags.wg.handlers.CommandOnEntryFlagHandler;
import me.demro.wgextender.extraflags.wg.handlers.CommandOnExitFlagHandler;
import me.demro.wgextender.extraflags.wg.handlers.ConsoleCommandOnEntryFlagHandler;
import me.demro.wgextender.extraflags.wg.handlers.ConsoleCommandOnExitFlagHandler;
import me.demro.wgextender.extraflags.wg.handlers.FlyFlagHandler;
import me.demro.wgextender.extraflags.wg.handlers.FlySpeedFlagHandler;
import me.demro.wgextender.extraflags.wg.handlers.GiveEffectsFlagHandler;
import me.demro.wgextender.extraflags.wg.handlers.GlideFlagHandler;
import me.demro.wgextender.extraflags.wg.handlers.GodmodeFlagHandler;
import me.demro.wgextender.extraflags.wg.handlers.PlaySoundsFlagHandler;
import me.demro.wgextender.extraflags.wg.handlers.TeleportOnEntryFlagHandler;
import me.demro.wgextender.extraflags.wg.handlers.TeleportOnExitFlagHandler;
import me.demro.wgextender.extraflags.wg.handlers.WalkSpeedFlagHandler;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;

import java.util.ArrayList;
import java.util.List;

/**
 * Registers the WorldGuardExtraFlags-compatible session handlers and listeners.
 */
public final class ExtraFlagsModule {

    private final WGExtender plugin;
    private final List<Handler.Factory<?>> handlerFactories = new ArrayList<>();

    private RegionContainer regionContainer;
    private SessionManager sessionManager;
    private WorldEditListener worldEditListener;
    private boolean started;

    public ExtraFlagsModule(WGExtender plugin) {
        this.plugin = plugin;
    }

    public boolean start() {
        if (started) {
            return true;
        }
        if (Bukkit.getPluginManager().getPlugin("WorldGuardExtraFlags") != null) {
            plugin.getLogger().info("WGExtender: WorldGuardExtraFlags is installed; "
                    + "external extra-flag handlers are disabled.");
            return false;
        }

        this.sessionManager = WorldGuard.getInstance().getPlatform().getSessionManager();
        this.regionContainer = WorldGuard.getInstance().getPlatform().getRegionContainer();
        WorldGuardPlugin worldGuardPlugin = WorldGuardPlugin.inst();

        registerHandler(TeleportOnEntryFlagHandler.FACTORY(plugin));
        registerHandler(TeleportOnExitFlagHandler.FACTORY(plugin));
        registerHandler(WalkSpeedFlagHandler.FACTORY());
        registerHandler(FlySpeedFlagHandler.FACTORY());
        registerHandler(FlyFlagHandler.FACTORY());
        registerHandler(GlideFlagHandler.FACTORY());
        registerHandler(GodmodeFlagHandler.FACTORY());
        registerHandler(PlaySoundsFlagHandler.FACTORY(plugin));
        registerHandler(BlockedEffectsFlagHandler.FACTORY());
        registerHandler(GiveEffectsFlagHandler.FACTORY());
        registerHandler(CommandOnEntryFlagHandler.FACTORY());
        registerHandler(CommandOnExitFlagHandler.FACTORY());
        registerHandler(ConsoleCommandOnEntryFlagHandler.FACTORY());
        registerHandler(ConsoleCommandOnExitFlagHandler.FACTORY());

        Bukkit.getPluginManager().registerEvents(
                new PlayerListener(plugin, worldGuardPlugin, regionContainer, sessionManager), plugin);
        Bukkit.getPluginManager().registerEvents(
                new BlockListener(worldGuardPlugin, regionContainer, sessionManager), plugin);
        Bukkit.getPluginManager().registerEvents(
                new EntityListener(worldGuardPlugin, regionContainer, sessionManager), plugin);
        Bukkit.getPluginManager().registerEvents(
                new WorldListener(this), plugin);
        Bukkit.getPluginManager().registerEvents(
                new EntityPotionEffectEventListener(worldGuardPlugin, sessionManager), plugin);

        this.worldEditListener = new WorldEditListener(worldGuardPlugin, regionContainer, sessionManager);
        WorldEdit.getInstance().getEventBus().register(worldEditListener);

        for (org.bukkit.World world : Bukkit.getWorlds()) {
            checkWorld(world);
        }

        started = true;
        plugin.getLogger().info("WGExtender: extra WorldGuard flag handlers enabled.");
        return true;
    }

    public void stop() {
        if (!started) {
            return;
        }
        for (Handler.Factory<?> factory : handlerFactories) {
            sessionManager.unregisterHandler(factory);
        }
        handlerFactories.clear();
        if (worldEditListener != null) {
            WorldEdit.getInstance().getEventBus().unregister(worldEditListener);
            worldEditListener = null;
        }
        sessionManager.resetAllStates();
        started = false;
    }

    public void checkWorld(org.bukkit.World world) {
        RegionManager manager = regionContainer.get(BukkitAdapter.adapt(world));
        if (manager == null) {
            return;
        }
        for (ProtectedRegion region : manager.getRegions().values()) {
            if (region.getFlag(Flags.CHUNK_UNLOAD) != StateFlag.State.DENY) {
                continue;
            }
            BlockVector3 min = region.getMinimumPoint();
            BlockVector3 max = region.getMaximumPoint();
            for (int x = min.x() >> 4; x <= max.x() >> 4; x++) {
                for (int z = min.z() >> 4; z <= max.z() >> 4; z++) {
                    world.getChunkAt(x, z).addPluginChunkTicket(plugin);
                }
            }
        }
    }

    public void checkChunk(org.bukkit.World world, Chunk chunk) {
        RegionManager manager = regionContainer.get(BukkitAdapter.adapt(world));
        if (manager == null) {
            return;
        }
        ProtectedCuboidRegion probe = new ProtectedCuboidRegion(
                "UnloadChunkFlagTester",
                BlockVector3.at(chunk.getX() * 16, world.getMinHeight(), chunk.getZ() * 16),
                BlockVector3.at(chunk.getX() * 16 + 15, world.getMaxHeight(), chunk.getZ() * 16 + 15)
        );
        for (ProtectedRegion region : manager.getApplicableRegions(probe)) {
            if (region.getFlag(Flags.CHUNK_UNLOAD) == StateFlag.State.DENY) {
                chunk.addPluginChunkTicket(plugin);
            }
        }
    }

    private void registerHandler(Handler.Factory<?> factory) {
        if (sessionManager.registerHandler(factory, null)) {
            handlerFactories.add(factory);
        }
    }
}
