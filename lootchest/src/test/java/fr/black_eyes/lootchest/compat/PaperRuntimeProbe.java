package fr.black_eyes.lootchest.compat;

import java.lang.reflect.Proxy;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Level;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.Container;
import org.bukkit.block.ShulkerBox;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.server.PluginDisableEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BlockStateMeta;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

import fr.black_eyes.api.LootChestAPI;
import fr.black_eyes.lootchest.Config;
import fr.black_eyes.lootchest.LootChestUtils;
import fr.black_eyes.lootchest.Lootchest;
import fr.black_eyes.lootchest.Main;
import fr.black_eyes.lootchest.Messages;
import fr.black_eyes.lootchest.lifecycle.LifecycleAudit.ContainerState;
import fr.black_eyes.lootchest.lifecycle.LifecycleAuditor;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.CustomModelData;
import net.kyori.adventure.text.Component;

/** Packaged only by the local smoke runner, never into the release JAR. */
public final class PaperRuntimeProbe extends JavaPlugin {
    private static final String FIXTURE = "stable_smoke_metadata";
    private static final NamespacedKey FOREIGN_KEY = new NamespacedKey("unrelated_plugin", "opaque");

    @Override
    public void onEnable() {
        check(Boolean.getBoolean("lootchest.smoke") && getServer().getIp().equals("127.0.0.1"),
                "The probe requires the explicitly opted-in loopback smoke server");
        Objects.requireNonNull(getCommand("lootchestprobe")).setExecutor(this);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof ConsoleCommandSender) || args.length == 0) {
            return false;
        }
        if (args[0].equals("plugin") ? args.length != 3
                : args.length > 2 || args.length == 2 && !Set.of("holograms", "timer").contains(args[0])) {
            return false;
        }
        try {
            switch (args[0]) {
                case "prepare" -> {
                    prepare();
                    verify();
                    getLogger().info("PROBE PASS prepare");
                }
                case "verify" -> {
                    verify();
                    getLogger().info("PROBE PASS metadata, nested items and inventory isolation");
                }
                case "copper" -> {
                    verifyCopperReactivation();
                    getLogger().info("PROBE PASS all eight copper states reactivate effects; barrel rejected");
                }
                case "autosell" -> {
                    AutoSellRuntimeChecks.run(this, LootChestAPI.getLootChest(FIXTURE));
                    getLogger().info("PROBE PASS AutoSell collection safety");
                }
                case "bolt" -> {
                    verifyBolt();
                    getLogger().info("PROBE PASS Bolt private protection denied opening and breaking without changing loot");
                }
                case "plugin" -> {
                    var plugin = Bukkit.getPluginManager().getPlugin(args[1]);
                    check(plugin != null && plugin.isEnabled() && plugin.getPluginMeta().getVersion().equals(args[2]),
                            "Expected enabled plugin " + args[1] + " " + args[2]);
                    getLogger().info("PROBE PASS enabled " + args[1] + " " + args[2]);
                }
                case "fallback" -> {
                    verifyFallback(false);
                    getLogger().info("PROBE PASS fallback chest, loot, respawn timer and particles");
                }
                case "fallback-despawned" -> {
                    verifyFallback(true);
                    getLogger().info("PROBE PASS fallback effects empty after despawn");
                }
                case "fallback-timer" -> verifyFallbackTimer();
                case "holograms", "despawned", "timer", "arm-shutdown" -> {
                    check(Bukkit.getPluginManager().isPluginEnabled("CMI")
                                    && Bukkit.getPluginManager().isPluginEnabled("CMILib"),
                            "The integrated probe requires both optional plugins");
                    // Resolve CMI classes only on this integrated path so the
                    // same probe also loads with no optional plugins installed.
                    CmiChecks.run(this, args[0], args.length == 2 ? Integer.parseInt(args[1]) : null);
                }
                case "async" -> {
                    // Intentionally call the plugin's fail-closed API from a
                    // worker. The null block must never reach Bukkit world code.
                    Bukkit.getScheduler().runTaskAsynchronously(this, () -> {
                        try {
                            check(LootChestAPI.createLootChest(null, "must_not_exist") == null,
                                    "Off-thread creation was accepted");
                            getLogger().info("PROBE PASS async API refused before world access");
                        } catch (Throwable failure) {
                            getLogger().log(Level.SEVERE, "PROBE FAIL async", failure);
                        }
                    });
                }
                default -> throw new IllegalArgumentException("Unknown probe operation");
            }
        } catch (Throwable failure) {
            getLogger().log(Level.SEVERE, "PROBE FAIL " + args[0], failure);
        }
        return true;
    }

    private static void verifyBolt() throws ReflectiveOperationException, org.bukkit.event.EventException {
        Plugin bolt = Objects.requireNonNull(Bukkit.getPluginManager().getPlugin("Bolt"));
        Lootchest chest = Objects.requireNonNull(LootChestAPI.getLootChest(FIXTURE));
        Block block = chest.getActualLocation().getBlock();
        Inventory physical = ((Container) block.getState()).getInventory();
        ItemStack[] contents = physical.getContents();
        long lastReset = chest.getLastReset();
        UUID owner = UUID.randomUUID();
        UUID guest = UUID.randomUUID();
        Player player = (Player) Proxy.newProxyInstance(Player.class.getClassLoader(), new Class<?>[] {Player.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getUniqueId" -> guest;
                    case "getName", "toString" -> "BoltSmokeGuest";
                    case "hasPermission", "isOp" -> false;
                    case "hashCode" -> guest.hashCode();
                    case "equals" -> proxy == args[0];
                    default -> throw new UnsupportedOperationException(method.toString());
                });

        // Load only Bolt's public API when the actual optional test JAR is present.
        ClassLoader loader = bolt.getClass().getClassLoader();
        Class<?> api = Class.forName("org.popcraft.bolt.BoltAPI", false, loader);
        Class<?> protectionType = Class.forName("org.popcraft.bolt.protection.Protection", false, loader);
        var find = api.getMethod("findProtection", Block.class);
        var remove = api.getMethod("removeProtection", protectionType);
        check(find.invoke(bolt, block) == null, "Synthetic chest already has a Bolt protection");
        Object protection = api.getMethod("createProtection", Block.class, UUID.class, String.class)
                .invoke(bolt, block, owner, "private");
        try {
            api.getMethod("saveProtection", protectionType).invoke(bolt, protection);
            Object installed = Objects.requireNonNull(find.invoke(bolt, block), "Bolt protection did not register");
            var canAccess = api.getMethod("canAccess", protectionType, UUID.class, String[].class);
            check(Boolean.TRUE.equals(canAccess.invoke(bolt, installed, owner, new String[] {"open", "destroy"})),
                    "Fixture owner lacks Bolt access");
            InventoryOpenEvent opening = new InventoryOpenEvent(
                    AutoSellRuntimeChecks.view(player, physical, Bukkit.createInventory(null, 36)));
            checkBoltCancellation(bolt, opening);
            checkBoltCancellation(bolt, new BlockBreakEvent(block, player));
            check(LootChestUtils.isLootChest(block.getLocation()) == chest
                            && chest.getLastReset() == lastReset
                            && block.getState() instanceof Container remaining
                            && Arrays.equals(contents, remaining.getInventory().getContents()),
                    "Denied Bolt action changed the chest, its loot, or its respawn clock");
        } finally {
            remove.invoke(bolt, protection);
        }
        check(find.invoke(bolt, block) == null, "Synthetic Bolt protection was not removed");
    }

    private static <T extends Event & Cancellable> void checkBoltCancellation(Plugin bolt, T event)
            throws org.bukkit.event.EventException {
        check(!event.isCancelled(), "Bolt test event must start uncancelled");
        for (var listener : event.getHandlers().getRegisteredListeners()) {
            if (listener.getPlugin() == bolt) {
                listener.callEvent(event);
            } else if (listener.getPlugin() == Main.getInstance()) {
                check(event.isCancelled(), "Bolt did not cancel " + event.getEventName() + " before LootChest");
                listener.callEvent(event);
            }
        }
        check(event.isCancelled(), "Bolt did not cancel " + event.getEventName());
    }

    private static void prepare() {
        Lootchest previousFixture = LootChestAPI.getLootChest(FIXTURE);
        if (previousFixture != null) {
            check(previousFixture.getPosition().getWorld().getName().equals("spawn")
                    && previousFixture.getPosition().getBlockX() == 8
                    && previousFixture.getPosition().getBlockY() == 200
                    && previousFixture.getPosition().getBlockZ() == -40,
                    "Refuse to replace a fixture at an unexpected location");
            verify();
            LootChestAPI.removeLootChest(previousFixture);
            check(LootChestAPI.getLootChest(FIXTURE) == null, "Old test fixture was not removed");
        }
        check(!fr.black_eyes.lootchest.Main.getInstance().getConfigFiles().hasSavedChestDefinition(FIXTURE),
                "The probe name is reserved by an inactive definition");
        Block block = Objects.requireNonNull(Bukkit.getWorld("spawn")).getBlockAt(8, 200, -40);
        ItemStack[] items = expectedItems();
        if (block.getType().isAir()) {
            block.setType(Material.CHEST);
        } else {
            // A failed creation can leave our exact physical fixture behind.
            // Recover only that fixture; never replace arbitrary existing loot.
            check(block.getType() == Material.CHEST, "The disposable probe location is occupied");
            Inventory previous = ((InventoryHolder) block.getState()).getInventory();
            for (int slot = 0; slot < previous.getSize(); slot++) {
                ItemStack expected = slot < items.length ? items[slot] : null;
                check(Objects.equals(expected, previous.getItem(slot)),
                        "The occupied probe location contains unrelated items");
            }
        }
        Inventory inventory = ((InventoryHolder) block.getState()).getInventory();
        inventory.setItem(0, items[0]);
        inventory.setItem(1, items[1]);
        Lootchest chest = Objects.requireNonNull(LootChestAPI.createSavedLootChest(block, FIXTURE));
        check(chest.getWorld().equals(block.getWorld().getName()),
                "New chest world identity differs from its Bukkit saved name: " + chest.getWorld());
        chest.getChances()[0] = 100;
        chest.getChances()[1] = 100;
        chest.setMaxFilledSlots(0);
        chest.setTime(60);
        check(chest.spawn(true), "Probe chest could not spawn");
        LootChestAPI.saveLootChest(chest);
    }

    private static void verify() {
        Lootchest chest = Objects.requireNonNull(LootChestAPI.getLootChest(FIXTURE),
                "Metadata fixture missing after reload/restart");
        ItemStack[] expected = expectedItems();
        Inventory physical = ((InventoryHolder) chest.getActualLocation().getBlock().getState()).getInventory();
        Inventory delivery = Bukkit.createInventory(null, 27);
        LootChestUtils.fillInventory(chest, delivery, true, null);
        for (int slot = 0; slot < expected.length; slot++) {
            check(expected[slot].equals(chest.getInv().getItem(slot)), "Saved template metadata changed at " + slot);
            check(expected[slot].equals(physical.getItem(slot)), "Spawned item metadata changed at " + slot);
            check(expected[slot].equals(delivery.getItem(slot)), "Delivered item metadata changed at " + slot);
        }
        ItemStack delivered = delivery.getItem(0);
        Objects.requireNonNull(delivered).editPersistentDataContainer(pdc ->
                pdc.set(FOREIGN_KEY, PersistentDataType.STRING, "recipient-only-change"));
        delivery.setItem(0, delivered);
        check(expected[0].equals(chest.getInv().getItem(0)), "Delivery modified the reward template");
    }

    private static Lootchest verifyFallback(boolean despawned) {
        Main plugin = Main.getInstance();
        check(Main.configs.usehologram && !plugin.isCmiHologramsAvailable(),
                "Expected a configured hologram preference and an unavailable integration");
        check(plugin.getTaskRegistry().hasTask("particles"), "Fallback stopped the particle task");
        for (Lootchest chest : LootChestAPI.getAllLootChests().values()) {
            check(!chest.getHologram().isActive() && !chest.getHologram().isExpectedActive()
                            && !plugin.getTaskRegistry().hasTask("hologram-timer:" + chest.getName()),
                    "Fallback retained a hologram or countdown: " + chest.getName());
            check(LootChestUtils.hasRespawnTask(chest), "Fallback lost a chest respawn task: " + chest.getName());
        }

        Lootchest fixture = Objects.requireNonNull(LootChestAPI.getLootChest(FIXTURE));
        Block block = fixture.getActualLocation().getBlock();
        Particle particle = plugin.getPart().get(fixture.getParticleLocation());
        if (despawned) {
            check(block.getType().isAir() && particle == null, "Despawn left the chest or its particle behind");
        } else {
            check(block.getType() == Material.CHEST && particle == Particle.FLAME,
                    "Fallback lost the chest or its configured particle");
            Inventory physical = ((Container) block.getState()).getInventory();
            Inventory delivery = Bukkit.createInventory(null, 27);
            LootChestUtils.fillInventory(fixture, delivery, true, null);
            ItemStack loot = ItemStack.of(Material.COBBLESTONE);
            check(loot.equals(fixture.getInv().getItem(0)) && loot.equals(physical.getItem(0))
                            && loot.equals(delivery.getItem(0)), "Fallback lost or changed the fixture loot");
        }
        return fixture;
    }

    private void verifyFallbackTimer() {
        Lootchest fixture = verifyFallback(false);
        Block block = fixture.getActualLocation().getBlock();
        ((Container) block.getState()).getInventory().clear(0);
        long nearRespawn = System.currentTimeMillis() - (fixture.getTime() * 60 - 1) * 1000;
        fixture.setLastReset(nearRespawn);
        LootChestUtils.scheduleReSpawn(fixture);
        Bukkit.getScheduler().runTaskLater(this, () -> {
            try {
                check(fixture.getLastReset() > nearRespawn, "Scheduled fallback respawn did not advance the clock");
                verifyFallback(false);
                getLogger().info("PROBE PASS fallback scheduled respawn restored loot and effects");
            } catch (Throwable failure) {
                getLogger().log(Level.SEVERE, "PROBE FAIL fallback timer", failure);
            }
        }, 180L);
    }

    private static ItemStack[] expectedItems() {
        ItemStack tool = ItemStack.of(Material.DIAMOND_SWORD);
        tool.editMeta(meta -> {
            meta.displayName(Component.text("Stable compatibility fixture"));
            meta.lore(List.of(Component.text("Preserve third-party data")));
            meta.addEnchant(Enchantment.SHARPNESS, 3, true);
            ((Damageable) meta).setDamage(17);
        });
        tool.editPersistentDataContainer(pdc -> {
            pdc.set(FOREIGN_KEY, PersistentDataType.STRING, "opaque-third-party-value");
            pdc.set(new NamespacedKey("unrelated_plugin", "bytes"), PersistentDataType.BYTE_ARRAY,
                    new byte[] {0, 1, 42, -1});
        });
        tool.setData(DataComponentTypes.CUSTOM_MODEL_DATA,
                CustomModelData.customModelData().addFloat(1.25F).addFlag(true).build());
        tool.setData(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, false);
        ItemStack container = ItemStack.of(Material.BLUE_SHULKER_BOX);
        BlockStateMeta meta = (BlockStateMeta) container.getItemMeta();
        ShulkerBox state = (ShulkerBox) meta.getBlockState();
        state.getInventory().setItem(4, tool.clone());
        meta.setBlockState(state);
        container.setItemMeta(meta);
        container.editPersistentDataContainer(pdc ->
                pdc.set(FOREIGN_KEY, PersistentDataType.STRING, "nested-container"));
        return new ItemStack[] {tool, container};
    }

    private static void verifyCopperReactivation() {
        verify();
        Lootchest fixture = Objects.requireNonNull(LootChestAPI.getLootChest(FIXTURE));
        Block block = fixture.getActualLocation().getBlock();
        BlockState previousBlock = block.getState();
        check(previousBlock instanceof Container, "The disposable metadata fixture must be a container");
        Material previousType = fixture.getType();
        boolean previousHologram = fixture.getHologram().isActive();
        var particles = Main.getInstance().getPart();
        var particleLocation = fixture.getParticleLocation();
        var previousParticle = particles.get(particleLocation);
        try {
            // Snapshot the original tile state before emptying the live block.
            // Type changes must not drop the fixture's metadata-bearing rewards.
            ((Container) block.getState()).getInventory().clear();
            fixture.setType(Material.COPPER_CHEST);
            for (Material state : List.of(
                    Material.COPPER_CHEST, Material.EXPOSED_COPPER_CHEST,
                    Material.WEATHERED_COPPER_CHEST, Material.OXIDIZED_COPPER_CHEST,
                    Material.WAXED_COPPER_CHEST, Material.WAXED_EXPOSED_COPPER_CHEST,
                    Material.WAXED_WEATHERED_COPPER_CHEST, Material.WAXED_OXIDIZED_COPPER_CHEST)) {
                block.setType(state, false);
                check(fixture.isGoodType(block),
                        "Saved COPPER_CHEST rejects its physical oxidation/wax state: " + state);
                fixture.getHologram().remove();
                particles.remove(particleLocation);
                fixture.reactivateEffects();
                if (Main.getInstance().isCmiHologramsAvailable()) {
                    CmiChecks.verifyFixtureRegistration(fixture, state);
                } else {
                    check(!fixture.getHologram().isActive(),
                            "Standalone reactivation unexpectedly enabled a hologram");
                }
                if (fixture.getParticle() != null) {
                    check(particles.get(particleLocation) == fixture.getParticle(),
                            "Copper reactivation lost particles for " + state);
                }
            }
            block.setType(Material.BARREL, false);
            check(!fixture.isGoodType(block), "A barrel was accepted as the saved copper chest");
            fixture.getHologram().remove();
            particles.remove(particleLocation);
            fixture.reactivateEffects();
            check(!fixture.getHologram().isActive() && !particles.containsKey(particleLocation),
                    "An unrelated barrel reactivated copper chest effects");
        } finally {
            fixture.getHologram().remove();
            fixture.setType(previousType);
            check(previousBlock.update(true, false), "Could not restore the original metadata fixture block");
            if (previousHologram) {
                fixture.reactivateEffects();
            }
            if (previousParticle == null) {
                particles.remove(particleLocation);
            } else {
                particles.put(particleLocation, previousParticle);
            }
            verify();
        }
    }

    private static final class CmiChecks {
        private static final String PREFIX = "LootChest-";

        private static void verifyFixtureRegistration(Lootchest fixture, Material state) {
            var registered = com.Zrips.CMI.CMI.getInstance().getHologramManager()
                    .getByName(PREFIX + FIXTURE);
            check(fixture.getHologram().isActive() && registered != null,
                    "Copper reactivation did not register its hologram for " + state);
            check(!registered.getSettings().isSaveToFile(),
                    "Copper reactivation made its hologram persistent for " + state);
        }

        private static void run(PaperRuntimeProbe probe, String operation, Integer expectedCount)
                throws InvalidConfigurationException {
            var manager = com.Zrips.CMI.CMI.getInstance().getHologramManager();
            check(manager != null && Main.getInstance().isCmiHologramsAvailable(), "CMI integration is unavailable");
            if (operation.equals("arm-shutdown")) {
                armShutdown(probe);
                return;
            }
            Set<String> expected = new HashSet<>();
            for (Lootchest chest : LootChestAPI.getAllLootChests().values()) {
                String name = PREFIX + chest.getName();
                var registered = manager.getByName(name);
                var snapshot = LifecycleAuditor.inspect(Main.getInstance(), chest).snapshot();
                String detail = name + " (ownHandle=" + chest.getHologram().isActive()
                        + ", state=" + snapshot.containerState() + ", actual=" + snapshot.actualType()
                        + ", registered=" + (registered != null) + ")";
                if (operation.equals("despawned")) {
                    check(!chest.getHologram().isActive(), "LootChest retained a despawned hologram: " + detail);
                    check(!Main.getInstance().getTaskRegistry().hasTask("hologram-timer:" + chest.getName()),
                            "LootChest retained a despawned timer: " + name);
                } else if (snapshot.containerState() == ContainerState.PRESENT && snapshot.hologramExpected()) {
                    expected.add(name);
                    check(chest.getHologram().isActive() && registered != null,
                            "CMI lost an active LootChest hologram: " + detail
                                    + "; registry=" + manager.getHolograms().keySet());
                    check(manager.getHolograms().values().stream().anyMatch(value -> value == registered),
                            "CMI name lookup and registry disagree: " + name);
                    check(!registered.getSettings().isSaveToFile(), "Transient hologram became persistent: " + name);
                    check(registered.getWorldName().equals(chest.getActualLocation().getWorld().getName()),
                            "Hologram world changed: " + name);
                    if (expectedCount != null) {
                        var expectedLocation = chest.getActualLocation().clone()
                                .add(0.5, Main.configs.Hologram_distance_to_chest + 0.5, 0.5);
                        var actualLocation = registered.getLocation();
                        check(actualLocation != null && actualLocation.distanceSquared(expectedLocation) < 1e-12,
                                "Wrong CMI hologram position for " + name + ": " + actualLocation
                                        + ", expected " + expectedLocation);
                        check(Main.getInstance().getTaskRegistry().hasTask("hologram-timer:" + chest.getName()),
                                "Active fixture has no countdown task: " + name);
                    }
                } else {
                    check(snapshot.containerState() != ContainerState.UNAVAILABLE,
                            "Cannot inspect hologram ownership in an unloaded fixture chunk: " + detail);
                    check(!chest.getHologram().isActive(),
                            "LootChest retained a hologram for an inactive container: " + detail);
                }
            }
            Set<String> actual = new HashSet<>();
            for (var registered : manager.getHolograms().values()) {
                if (registered.getName().startsWith(PREFIX)) {
                    check(actual.add(registered.getName()), "Duplicate CMI hologram: " + registered.getName());
                }
            }
            check(actual.equals(expected), "CMI registry differs: expected " + expected + ", actual " + actual);
            if (operation.equals("despawned")) {
                probe.getLogger().info("PROBE PASS CMI registry empty after despawn");
                return;
            }
            check(!expected.isEmpty(), "Integrated smoke did not exercise any holograms");
            check(expectedCount == null || actual.size() == expectedCount,
                    "Expected " + expectedCount + " active CMI holograms, got " + actual.size());
            Lootchest fixture = Objects.requireNonNull(LootChestAPI.getLootChest(FIXTURE));
            if (operation.equals("timer")) {
                verifyTimer(probe, fixture);
                return;
            }
            var registered = Objects.requireNonNull(manager.getByName(PREFIX + FIXTURE));
            String originalText = fixture.getHologram().getText();
            String changed = "<#55ff55>CMI text-update probe";
            try {
                fixture.getHologram().setText(changed);
                check(manager.getByName(PREFIX + FIXTURE) == registered,
                        "Text update unexpectedly replaced the registered hologram");
                check(registered.getPages().getLines().equals(List.of(Messages.legacy(changed))),
                        "LootChest updated a stale CMI object instead of the registered hologram");
            } finally {
                fixture.getHologram().setText(originalText);
            }
            probe.getLogger().info("PROBE PASS CMI registry, transience and text updates ("
                    + actual.size() + " holograms)");
        }

        private static void armShutdown(PaperRuntimeProbe probe) {
            var cmi = com.Zrips.CMI.CMI.getInstance();
            var manager = cmi.getHologramManager();
            var lootChest = Main.getInstance();
            var active = List.copyOf(LootChestAPI.getAllLootChests().values());
            var logger = probe.getLogger();
            check(!active.isEmpty() && manager.getHolograms().values().stream()
                            .anyMatch(hologram -> hologram.getName().startsWith(PREFIX)),
                    "Shutdown test requires live LootChest holograms");
            // Paper fires PluginDisableEvent before onDisable. CMI owns this
            // test listener so it can observe the registry after the dependent
            // probe and LootChest stop, but before CMI does its own cleanup.
            Bukkit.getPluginManager().registerEvent(PluginDisableEvent.class, new Listener() {},
                    EventPriority.MONITOR, (listener, event) -> {
                        if (((PluginDisableEvent) event).getPlugin() != cmi) {
                            return;
                        }
                        try {
                            check(!lootChest.isEnabled() && cmi.isEnabled(),
                                    "Shutdown listener did not observe the expected disable order");
                            check(manager.getHolograms().values().stream()
                                            .noneMatch(hologram -> hologram.getName().startsWith(PREFIX)),
                                    "CMI retained LootChest holograms after LootChest shutdown");
                            for (Lootchest chest : active) {
                                check(!chest.getHologram().isActive()
                                                && !lootChest.getTaskRegistry().hasTask("hologram-timer:" + chest.getName()),
                                        "LootChest retained a hologram or countdown at shutdown: " + chest.getName());
                            }
                            logger.info("PROBE PASS CMI registry and LootChest tasks empty before CMI disable");
                        } catch (Throwable failure) {
                            logger.log(Level.SEVERE, "PROBE FAIL CMI shutdown", failure);
                        }
                    }, cmi);
            logger.info("PROBE PASS CMI shutdown check armed");
        }

        private static void verifyTimer(PaperRuntimeProbe probe, Lootchest fixture)
                throws InvalidConfigurationException {
            Config previousConfig = Main.configs;
            boolean previousTimer = previousConfig.timerShowTimer;
            check(previousConfig.timerFormat.contains("%Seconds"),
                    "The smoke timer format must expose seconds");
            if (!previousTimer) {
                YamlConfiguration timerConfiguration = new YamlConfiguration();
                timerConfiguration.loadFromString(Main.getInstance().getConfigFiles().getConfig().saveToString());
                timerConfiguration.set("Timer_on_hologram.Show_Timer_On_Hologram", true);
                Config timerConfig = new Config(timerConfiguration);
                timerConfig.usehologram = previousConfig.usehologram;
                timerConfig.worldborderCheckForSpawn = previousConfig.worldborderCheckForSpawn;
                // Start a temporary timer without rewriting the saved config.
                try {
                    Main.configs = timerConfig;
                    fixture.getHologram().setLoc(fixture.getActualLocation());
                } finally {
                    Main.configs = previousConfig;
                }
            }
            String timerKey = "hologram-timer:" + FIXTURE;
            check(Main.getInstance().getTaskRegistry().hasTask(timerKey), "Fixture timer was not registered");
            probe.getServer().getScheduler().runTaskLater(probe, () -> {
                try {
                    var manager = com.Zrips.CMI.CMI.getInstance().getHologramManager();
                    var hologram = Objects.requireNonNull(manager.getByName(PREFIX + FIXTURE));
                    List<String> first = List.copyOf(hologram.getPages().getLines());
                    probe.getServer().getScheduler().runTaskLater(probe, () -> {
                        try {
                            check(manager.getByName(PREFIX + FIXTURE) == hologram,
                                    "Timer replaced or lost its registered hologram");
                            List<String> later = List.copyOf(hologram.getPages().getLines());
                            check(!first.equals(later), "Timer text did not advance");
                            check(first.size() == 1 && later.size() == 1
                                            && !first.getFirst().equals(Messages.legacy(fixture.getHolo()))
                                            && !later.getFirst().equals(Messages.legacy(fixture.getHolo())),
                                    "Expected a countdown on both reads: " + first + " and " + later);
                            check(later.stream().noneMatch(line -> line.contains("%Seconds")
                                            || line.contains("%Hologram")),
                                    "Timer left unresolved placeholders");
                            if (!previousTimer) {
                                fixture.getHologram().setLoc(fixture.getActualLocation());
                            }
                            check(Main.getInstance().getTaskRegistry().hasTask(timerKey) == previousTimer,
                                    "Temporary timer state was not restored");
                            probe.getLogger().info("PROBE PASS CMI timer updates and cleanup: " + first + " -> " + later);
                        } catch (Throwable failure) {
                            probe.getLogger().log(Level.SEVERE, "PROBE FAIL timer", failure);
                        } finally {
                            if (!previousTimer) {
                                fixture.getHologram().setLoc(fixture.getActualLocation());
                            }
                        }
                    }, 45L);
                } catch (Throwable failure) {
                    if (!previousTimer) {
                        fixture.getHologram().setLoc(fixture.getActualLocation());
                    }
                    probe.getLogger().log(Level.SEVERE, "PROBE FAIL timer", failure);
                }
            }, 22L);
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new IllegalStateException(message);
        }
    }
}
