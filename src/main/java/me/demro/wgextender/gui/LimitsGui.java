package me.demro.wgextender.gui;

import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.protection.flags.Flag;
import me.demro.wgextender.config.ConfigManager;
import me.demro.wgextender.config.MessageService;
import me.demro.wgextender.limit.FlagPolicy;
import me.demro.wgextender.limit.GroupLimit;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Consumer;
import java.util.logging.Level;

/**
 * Complete in-game editor for limits.yml.
 *
 * <p>The GUI edits base groups, per-world overrides, numeric limits and
 * WorldGuard flag policies. Every change is saved to limits.yml immediately.</p>
 */
public final class LimitsGui implements Listener {

    private static final int SIZE = 54;
    private static final int PAGE_SIZE = 45;
    private static final String PERMISSION = "wgextender.admin.limits";

    private final JavaPlugin plugin;
    private final ConfigManager config;
    private final MessageService messages;
    private final ChatInputService chatInput;

    public LimitsGui(@NotNull JavaPlugin plugin,
                     @NotNull ConfigManager config,
                     @NotNull MessageService messages,
                     @NotNull ChatInputService chatInput) {
        this.plugin = plugin;
        this.config = config;
        this.messages = messages;
        this.chatInput = chatInput;
    }

    public boolean hasPermission(@NotNull Player player) {
        return player.hasPermission(PERMISSION);
    }

    public void openMain(@NotNull Player player) {
        openMain(player, 0);
    }

    private void openMain(@NotNull Player player, int requestedPage) {
        List<String> groups = new ArrayList<>(config.getGroups().keySet());
        groups.sort(String::compareTo);
        int pages = pageCount(groups.size());
        int page = clampPage(requestedPage, pages);

        GuiMenuHolder holder = new GuiMenuHolder();
        Inventory inventory = createInventory(holder, messages.component(player,
                "gui.title.groups", "page", page + 1, "pages", pages));
        fill(inventory, Material.GRAY_STAINED_GLASS_PANE);

        int from = page * PAGE_SIZE;
        int to = Math.min(groups.size(), from + PAGE_SIZE);
        for (int index = from; index < to; index++) {
            String group = groups.get(index);
            GroupLimit limit = config.group(group);
            if (limit == null) {
                continue;
            }
            int slot = index - from;
            long worldOverrides = config.getWorldLimits().values().stream()
                    .filter(byGroup -> byGroup.containsKey(group))
                    .count();
            List<Component> lore = messages.lore(player, "gui.lore.group",
                    "regions", formatValue(player, limit.getMaxRegions()),
                    "region_volume", formatValue(player, limit.getMaxRegionVolume()),
                    "total_volume", formatValue(player, limit.getMaxTotalVolume()),
                    "worlds", worldOverrides);
            inventory.setItem(slot, GuiItems.item(Material.PLAYER_HEAD,
                    messages.component(player, "gui.item.group", "group", group), lore));
            holder.action(slot, event -> {
                if (event.getClick() == ClickType.RIGHT || event.getClick() == ClickType.SHIFT_RIGHT) {
                    openWorlds(player, group, 0);
                } else {
                    openGroup(player, group, null);
                }
            });
        }

        if (page > 0) {
            inventory.setItem(45, GuiItems.item(Material.ARROW,
                    messages.component(player, "gui.button.previous")));
            holder.action(45, event -> openMain(player, page - 1));
        }
        if (page + 1 < pages) {
            inventory.setItem(53, GuiItems.item(Material.ARROW,
                    messages.component(player, "gui.button.next")));
            holder.action(53, event -> openMain(player, page + 1));
        }

        inventory.setItem(49, GuiItems.item(Material.EMERALD,
                messages.component(player, "gui.button.create-group"),
                messages.lore(player, "gui.lore.create-group")));
        holder.action(49, event -> requestNewGroup(player));

        inventory.setItem(50, GuiItems.item(Material.BARRIER,
                messages.component(player, "gui.button.close")));
        holder.action(50, event -> player.closeInventory());

        player.openInventory(inventory);
    }

    private void openGroup(@NotNull Player player,
                           @NotNull String group,
                           @Nullable String world) {
        GroupLimit limit = world == null
                ? config.group(group)
                : config.worldGroupLimit(world, group);
        if (limit == null) {
            openMain(player);
            return;
        }

        GuiMenuHolder holder = new GuiMenuHolder();
        Component title = world == null
                ? messages.component(player, "gui.title.group", "group", group)
                : messages.component(player, "gui.title.world", "group", group, "world", world);
        Inventory inventory = createInventory(holder, title);
        fill(inventory, world == null ? Material.BLACK_STAINED_GLASS_PANE : Material.BLUE_STAINED_GLASS_PANE);

        addNumberItem(player, inventory, holder, limit, world, Field.REGIONS, 10);
        addNumberItem(player, inventory, holder, limit, world, Field.REGION_VOLUME, 12);
        addNumberItem(player, inventory, holder, limit, world, Field.TOTAL_VOLUME, 14);

        FlagPolicy flags = limit.getFlags();
        List<Component> flagLore = messages.lore(player, "gui.lore.flags",
                "allowed", formatFlagSet(player, flags.getAllowed(), true),
                "denied", formatFlagSet(player, flags.getDenied(), false));
        inventory.setItem(20, GuiItems.item(Material.NAME_TAG,
                messages.component(player, "gui.button.flags"), flagLore));
        holder.action(20, event -> openFlags(player, group, world, 0));

        if (world == null) {
            long overrides = config.getWorldLimits().values().stream()
                    .filter(byGroup -> byGroup.containsKey(group))
                    .count();
            inventory.setItem(22, GuiItems.item(Material.GRASS_BLOCK,
                    messages.component(player, "gui.button.world-overrides"),
                    messages.lore(player, "gui.lore.world-overrides", "worlds", overrides)));
            holder.action(22, event -> openWorlds(player, group, 0));

            inventory.setItem(30, GuiItems.item(Material.TNT,
                    messages.component(player, "gui.button.delete-group"),
                    messages.lore(player, "gui.lore.delete-group")));
            holder.action(30, event -> openConfirmDeleteGroup(player, group));

            inventory.setItem(49, GuiItems.item(Material.ARROW,
                    messages.component(player, "gui.button.back")));
            holder.action(49, event -> openMain(player));
        } else {
            inventory.setItem(30, GuiItems.item(Material.TNT,
                    messages.component(player, "gui.button.delete-override"),
                    messages.lore(player, "gui.lore.delete-override")));
            holder.action(30, event -> openConfirmDeleteOverride(player, group, world));

            inventory.setItem(49, GuiItems.item(Material.ARROW,
                    messages.component(player, "gui.button.back")));
            holder.action(49, event -> openWorlds(player, group, 0));
        }

        inventory.setItem(50, GuiItems.item(Material.BARRIER,
                messages.component(player, "gui.button.close")));
        holder.action(50, event -> player.closeInventory());

        player.openInventory(inventory);
    }

    private void addNumberItem(@NotNull Player player,
                               @NotNull Inventory inventory,
                               @NotNull GuiMenuHolder holder,
                               @NotNull GroupLimit limit,
                               @Nullable String world,
                               @NotNull Field field,
                               int slot) {
        String scope = world == null
                ? messages.text(player, "gui.scope.global")
                : world;
        List<Component> lore = messages.lore(player, "gui.lore.number",
                "value", formatValue(player, field.value(limit)),
                "step", field.step,
                "scope", scope);
        inventory.setItem(slot, GuiItems.item(field.material,
                messages.component(player, field.itemKey), lore));
        holder.action(slot, event -> handleNumberClick(player, limit, world, field, event));
    }

    private void handleNumberClick(@NotNull Player player,
                                   @NotNull GroupLimit limit,
                                   @Nullable String world,
                                   @NotNull Field field,
                                   @NotNull InventoryClickEvent event) {
        ClickType click = event.getClick();
        if (click == ClickType.DROP || click == ClickType.CONTROL_DROP) {
            requestNumber(player, limit, world, field);
            return;
        }

        long delta;
        if (click == ClickType.LEFT || click == ClickType.DOUBLE_CLICK) {
            delta = field.step;
        } else if (click == ClickType.RIGHT) {
            delta = -field.step;
        } else if (click == ClickType.SHIFT_LEFT) {
            delta = field.step * 10L;
        } else if (click == ClickType.SHIFT_RIGHT) {
            delta = -field.step * 10L;
        } else {
            return;
        }

        long current = field.value(limit);
        long updated = Math.max(-1L, current + delta);
        if (field == Field.REGIONS) {
            updated = Math.min(Integer.MAX_VALUE, updated);
        }
        GroupLimit changed = field.apply(limit, updated);
        saveAndReopen(player, changed, world);
    }

    private void requestNumber(@NotNull Player player,
                               @NotNull GroupLimit limit,
                               @Nullable String world,
                               @NotNull Field field) {
        chatInput.request(player, field.promptKey, input -> {
            if (input == null) {
                openGroup(player, limit.getGroup(), world);
                return;
            }
            Long value = parseNumber(input);
            if (value == null) {
                messages.send(player, "gui.input.invalid-number");
                openGroup(player, limit.getGroup(), world);
                return;
            }
            if (field == Field.REGIONS && value > Integer.MAX_VALUE) {
                messages.send(player, "gui.input.invalid-number");
                openGroup(player, limit.getGroup(), world);
                return;
            }
            GroupLimit current = currentLimit(limit.getGroup(), world);
            if (current == null) {
                openMain(player);
                return;
            }
            saveAndReopen(player, field.apply(current, value), world);
        });
    }

    private void requestNewGroup(@NotNull Player player) {
        chatInput.request(player, "gui.prompt.group-name", input -> {
            if (input == null) {
                openMain(player);
                return;
            }
            String group = input.trim().toLowerCase(Locale.ROOT);
            if (!group.matches("[a-z0-9_-]{1,32}")) {
                messages.send(player, "gui.input.invalid-group");
                openMain(player);
                return;
            }
            if (config.group(group) != null) {
                messages.send(player, "gui.input.group-exists", "group", group);
                openMain(player);
                return;
            }

            GroupLimit fallback = config.getFallbackLimit();
            GroupLimit created = GroupLimit.builder()
                    .group(group)
                    .maxRegions(fallback.getMaxRegions())
                    .maxRegionVolume(fallback.getMaxRegionVolume())
                    .maxTotalVolume(fallback.getMaxTotalVolume())
                    .flags(fallback.getFlags())
                    .build();
            try {
                config.saveGroup(created);
            } catch (RuntimeException exception) {
                saveFailed(player, exception);
                openMain(player);
                return;
            }
            openGroup(player, group, null);
        });
    }

    private void openWorlds(@NotNull Player player, @NotNull String group, int requestedPage) {
        List<World> worlds = new ArrayList<>(Bukkit.getWorlds());
        worlds.sort(Comparator.comparing(World::getName));
        int pages = pageCount(worlds.size());
        int page = clampPage(requestedPage, pages);

        GuiMenuHolder holder = new GuiMenuHolder();
        Inventory inventory = createInventory(holder, messages.component(player,
                "gui.title.worlds", "group", group));
        fill(inventory, Material.GRAY_STAINED_GLASS_PANE);

        GroupLimit base = config.group(group);
        if (base == null) {
            openMain(player);
            return;
        }

        int from = page * PAGE_SIZE;
        int to = Math.min(worlds.size(), from + PAGE_SIZE);
        for (int index = from; index < to; index++) {
            World world = worlds.get(index);
            boolean configured = config.hasWorldOverride(world.getName(), group);
            String state = configured
                    ? messages.text(player, "gui.item.world-state-configured")
                    : messages.text(player, "gui.item.world-state-base");
            List<Component> lore = messages.lore(player, "gui.lore.world", "state", state);
            int slot = index - from;
            inventory.setItem(slot, GuiItems.item(
                    configured ? Material.LIME_CONCRETE : Material.GRAY_CONCRETE,
                    messages.component(player, "gui.item.world", "world", world.getName()),
                    lore));
            holder.action(slot, event -> {
                if (event.getClick() == ClickType.RIGHT || event.getClick() == ClickType.SHIFT_RIGHT) {
                    if (config.hasWorldOverride(world.getName(), group)) {
                        openConfirmDeleteOverride(player, group, world.getName());
                    }
                } else {
                    if (!config.hasWorldOverride(world.getName(), group)) {
                        GroupLimit copy = copyForWorld(base, group);
                        try {
                            config.saveWorldGroup(world.getName(), copy);
                        } catch (RuntimeException exception) {
                            saveFailed(player, exception);
                            openWorlds(player, group, page);
                            return;
                        }
                    }
                    openGroup(player, group, world.getName());
                }
            });
        }

        if (page > 0) {
            inventory.setItem(45, GuiItems.item(Material.ARROW,
                    messages.component(player, "gui.button.previous")));
            holder.action(45, event -> openWorlds(player, group, page - 1));
        }
        if (page + 1 < pages) {
            inventory.setItem(53, GuiItems.item(Material.ARROW,
                    messages.component(player, "gui.button.next")));
            holder.action(53, event -> openWorlds(player, group, page + 1));
        }

        inventory.setItem(49, GuiItems.item(Material.ARROW,
                messages.component(player, "gui.button.back")));
        holder.action(49, event -> openGroup(player, group, null));
        inventory.setItem(50, GuiItems.item(Material.BARRIER,
                messages.component(player, "gui.button.close")));
        holder.action(50, event -> player.closeInventory());

        player.openInventory(inventory);
    }

    private void openFlags(@NotNull Player player,
                           @NotNull String group,
                           @Nullable String world,
                           int requestedPage) {
        GroupLimit limit = currentLimit(group, world);
        if (limit == null) {
            openMain(player);
            return;
        }

        List<Flag<?>> flags = new ArrayList<>(WorldGuard.getInstance().getFlagRegistry().getAll());
        flags.sort(Comparator.comparing(flag -> flag.getName().toLowerCase(Locale.ROOT)));
        int pages = pageCount(flags.size());
        int page = clampPage(requestedPage, pages);

        GuiMenuHolder holder = new GuiMenuHolder();
        Component title = world == null
                ? messages.component(player, "gui.title.flags", "group", group)
                : messages.component(player, "gui.title.flags-world", "group", group, "world", world);
        Inventory inventory = createInventory(holder, title);
        fill(inventory, Material.BLACK_STAINED_GLASS_PANE);

        FlagPolicy policy = limit.getFlags();
        int from = page * PAGE_SIZE;
        int to = Math.min(flags.size(), from + PAGE_SIZE);
        for (int index = from; index < to; index++) {
            Flag<?> flag = flags.get(index);
            String name = flag.getName().toLowerCase(Locale.ROOT);
            boolean allowed = policy.allows(name);
            String status = messages.text(player, allowed
                    ? "gui.flag.status-allowed"
                    : "gui.flag.status-denied");
            List<Component> lore = messages.lore(player, "gui.lore.flag", "status", status);
            int slot = index - from;
            inventory.setItem(slot, GuiItems.item(
                    allowed ? Material.LIME_STAINED_GLASS_PANE : Material.RED_STAINED_GLASS_PANE,
                    Component.text(name, allowed ? NamedTextColor.GREEN : NamedTextColor.RED),
                    lore));
            holder.action(slot, event -> {
                FlagPolicy changed = toggleFlag(policy, name);
                saveFlags(player, limit, world, changed, page);
            });
        }

        if (page > 0) {
            inventory.setItem(45, GuiItems.item(Material.ARROW,
                    messages.component(player, "gui.button.previous")));
            holder.action(45, event -> openFlags(player, group, world, page - 1));
        }
        if (page + 1 < pages) {
            inventory.setItem(53, GuiItems.item(Material.ARROW,
                    messages.component(player, "gui.button.next")));
            holder.action(53, event -> openFlags(player, group, world, page + 1));
        }

        inventory.setItem(46, GuiItems.item(Material.LIME_CONCRETE,
                messages.component(player, "gui.button.allow-all")));
        holder.action(46, event -> saveFlags(player, limit, world,
                new FlagPolicy(Set.of(), Set.of()), page));

        inventory.setItem(47, GuiItems.item(Material.RED_CONCRETE,
                messages.component(player, "gui.button.deny-all")));
        holder.action(47, event -> saveFlags(player, limit, world,
                new FlagPolicy(Set.of(), Set.of("*")), page));

        inventory.setItem(49, GuiItems.item(Material.ARROW,
                messages.component(player, "gui.button.back")));
        holder.action(49, event -> openGroup(player, group, world));

        inventory.setItem(50, GuiItems.item(Material.BARRIER,
                messages.component(player, "gui.button.close")));
        holder.action(50, event -> player.closeInventory());

        player.openInventory(inventory);
    }

    private @NotNull FlagPolicy toggleFlag(@NotNull FlagPolicy policy, @NotNull String flag) {
        Set<String> allow = new LinkedHashSet<>(policy.getAllowed());
        Set<String> deny = new LinkedHashSet<>(policy.getDenied());

        if (policy.allows(flag)) {
            allow.remove(flag);
            deny.add(flag);
        } else if (deny.contains("*")) {
            // Switching from "deny everything" to a whitelist containing
            // exactly the clicked flag is the least surprising behavior.
            allow.clear();
            deny.clear();
            allow.add(flag);
        } else {
            deny.remove(flag);
            deny.removeIf(pattern -> pattern.indexOf('*') >= 0 && globMatches(pattern, flag));
            if (!allow.isEmpty() && !allow.contains("*")) {
                allow.add(flag);
            }
        }

        return new FlagPolicy(allow, deny);
    }

    private boolean globMatches(@NotNull String pattern, @NotNull String value) {
        StringBuilder regex = new StringBuilder(pattern.length() + 8);
        regex.append('^');
        for (int index = 0; index < pattern.length(); index++) {
            char character = pattern.charAt(index);
            if (character == '*') {
                regex.append(".*");
            } else {
                regex.append(java.util.regex.Pattern.quote(String.valueOf(character)));
            }
        }
        regex.append('$');
        return value.matches(regex.toString());
    }

    private void saveFlags(@NotNull Player player,
                           @NotNull GroupLimit base,
                           @Nullable String world,
                           @NotNull FlagPolicy policy,
                           int page) {
        GroupLimit updated = GroupLimit.builder()
                .group(base.getGroup())
                .maxRegions(base.getMaxRegions())
                .maxRegionVolume(base.getMaxRegionVolume())
                .maxTotalVolume(base.getMaxTotalVolume())
                .flags(policy)
                .build();
        try {
            if (world == null) {
                config.saveGroup(updated);
            } else {
                config.saveWorldGroup(world, updated);
            }
        } catch (RuntimeException exception) {
            saveFailed(player, exception);
        }
        openFlags(player, base.getGroup(), world, page);
    }

    private void openConfirmDeleteGroup(@NotNull Player player, @NotNull String group) {
        GuiMenuHolder holder = new GuiMenuHolder();
        Inventory inventory = createInventory(holder,
                messages.component(player, "gui.title.confirm"));
        fill(inventory, Material.RED_STAINED_GLASS_PANE);

        inventory.setItem(20, GuiItems.item(Material.BARRIER,
                messages.component(player, "gui.confirm.delete-group", "group", group),
                messages.lore(player, "gui.lore.delete-group")));
        holder.action(20, event -> {
            try {
                config.deleteGroup(group);
                openMain(player);
            } catch (IllegalArgumentException exception) {
                messages.send(player, "gui.error.last-group");
                openGroup(player, group, null);
            } catch (RuntimeException exception) {
                saveFailed(player, exception);
                openGroup(player, group, null);
            }
        });

        inventory.setItem(24, GuiItems.item(Material.LIME_CONCRETE,
                messages.component(player, "gui.button.cancel")));
        holder.action(24, event -> openGroup(player, group, null));

        player.openInventory(inventory);
    }

    private void openConfirmDeleteOverride(@NotNull Player player,
                                           @NotNull String group,
                                           @NotNull String world) {
        GuiMenuHolder holder = new GuiMenuHolder();
        Inventory inventory = createInventory(holder,
                messages.component(player, "gui.title.confirm"));
        fill(inventory, Material.RED_STAINED_GLASS_PANE);

        inventory.setItem(20, GuiItems.item(Material.BARRIER,
                messages.component(player, "gui.confirm.delete-override", "world", world),
                messages.lore(player, "gui.lore.delete-override")));
        holder.action(20, event -> {
            try {
                config.deleteWorldGroup(world, group);
                openWorlds(player, group, 0);
            } catch (RuntimeException exception) {
                saveFailed(player, exception);
                openGroup(player, group, world);
            }
        });

        inventory.setItem(24, GuiItems.item(Material.LIME_CONCRETE,
                messages.component(player, "gui.button.cancel")));
        holder.action(24, event -> openGroup(player, group, world));

        player.openInventory(inventory);
    }

    private void saveAndReopen(@NotNull Player player,
                               @NotNull GroupLimit limit,
                               @Nullable String world) {
        try {
            if (world == null) {
                config.saveGroup(limit);
            } else {
                config.saveWorldGroup(world, limit);
            }
        } catch (RuntimeException exception) {
            saveFailed(player, exception);
        }
        openGroup(player, limit.getGroup(), world);
    }

    private void saveFailed(@NotNull Player player, @NotNull RuntimeException exception) {
        plugin.getLogger().log(Level.SEVERE, "WGExtender: failed to save limits.yml", exception);
        messages.send(player, "gui.error.save");
    }

    private @Nullable GroupLimit currentLimit(@NotNull String group, @Nullable String world) {
        return world == null ? config.group(group) : config.worldGroupLimit(world, group);
    }

    private @NotNull GroupLimit copyForWorld(@NotNull GroupLimit base, @NotNull String group) {
        return GroupLimit.builder()
                .group(group)
                .maxRegions(base.getMaxRegions())
                .maxRegionVolume(base.getMaxRegionVolume())
                .maxTotalVolume(base.getMaxTotalVolume())
                .flags(base.getFlags())
                .build();
    }

    private @NotNull String formatValue(@NotNull Player player, long value) {
        return value < 0
                ? messages.constant(player, "unlimited", "unlimited")
                : String.valueOf(value);
    }

    private @NotNull String formatFlagSet(@NotNull Player player,
                                          @NotNull Set<String> values,
                                          boolean allowed) {
        if (values.isEmpty()) {
            return messages.constant(player, allowed ? "all" : "none",
                    allowed ? "all" : "none");
        }
        if (values.contains("*")) {
            return messages.constant(player, "all", "all");
        }
        List<String> sorted = new ArrayList<>(values);
        sorted.sort(String::compareTo);
        return String.join(", ", sorted);
    }

    private @Nullable Long parseNumber(@NotNull String input) {
        String value = input.trim().toLowerCase(Locale.ROOT);
        if (value.equals("-1") || value.equals("unlimited") || value.equals("∞")) {
            return -1L;
        }
        try {
            long parsed = Long.parseLong(value);
            return parsed < -1 ? null : parsed;
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private @NotNull Inventory createInventory(@NotNull GuiMenuHolder holder,
                                               @NotNull Component title) {
        Inventory inventory = Bukkit.createInventory(holder, SIZE, title);
        holder.setInventory(inventory);
        return inventory;
    }

    private void fill(@NotNull Inventory inventory, @NotNull Material material) {
        ItemStack filler = GuiItems.filler(material);
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            inventory.setItem(slot, filler);
        }
    }

    private int pageCount(int size) {
        return Math.max(1, (size + PAGE_SIZE - 1) / PAGE_SIZE);
    }

    private int clampPage(int page, int pages) {
        return Math.max(0, Math.min(pages - 1, page));
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onClick(@NotNull InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof GuiMenuHolder holder)) {
            return;
        }
        event.setCancelled(true);
        if (event.getClickedInventory() != event.getInventory()) {
            return;
        }
        Consumer<InventoryClickEvent> action = holder.action(event.getRawSlot());
        if (action != null) {
            action.accept(event);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDrag(@NotNull InventoryDragEvent event) {
        if (event.getInventory().getHolder() instanceof GuiMenuHolder) {
            event.setCancelled(true);
        }
    }

    @SuppressWarnings("unused")
    private enum Field {
        REGIONS("gui.item.max-regions", "gui.prompt.max-regions", Material.REPEATER, 1L) {
            @Override
            long value(@NotNull GroupLimit limit) {
                return limit.getMaxRegions();
            }

            @Override
            @NotNull GroupLimit apply(@NotNull GroupLimit limit, long value) {
                return copy(limit).maxRegions((int) value).build();
            }
        },
        REGION_VOLUME("gui.item.max-region-volume", "gui.prompt.max-region-volume",
                Material.GRASS_BLOCK, 1_000L) {
            @Override
            long value(@NotNull GroupLimit limit) {
                return limit.getMaxRegionVolume();
            }

            @Override
            @NotNull GroupLimit apply(@NotNull GroupLimit limit, long value) {
                return copy(limit).maxRegionVolume(value).build();
            }
        },
        TOTAL_VOLUME("gui.item.max-total-volume", "gui.prompt.max-total-volume",
                Material.CHEST, 1_000L) {
            @Override
            long value(@NotNull GroupLimit limit) {
                return limit.getMaxTotalVolume();
            }

            @Override
            @NotNull GroupLimit apply(@NotNull GroupLimit limit, long value) {
                return copy(limit).maxTotalVolume(value).build();
            }
        };

        private final String itemKey;
        private final String promptKey;
        private final Material material;
        private final long step;

        Field(String itemKey, String promptKey, Material material, long step) {
            this.itemKey = itemKey;
            this.promptKey = promptKey;
            this.material = material;
            this.step = step;
        }

        abstract long value(@NotNull GroupLimit limit);

        abstract @NotNull GroupLimit apply(@NotNull GroupLimit limit, long value);

        private static @NotNull GroupLimit.GroupLimitBuilder copy(@NotNull GroupLimit limit) {
            return GroupLimit.builder()
                    .group(limit.getGroup())
                    .maxRegions(limit.getMaxRegions())
                    .maxRegionVolume(limit.getMaxRegionVolume())
                    .maxTotalVolume(limit.getMaxTotalVolume())
                    .flags(limit.getFlags());
        }
    }
}
