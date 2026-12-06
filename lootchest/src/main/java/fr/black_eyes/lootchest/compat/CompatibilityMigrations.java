package fr.black_eyes.lootchest.compat;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

/** Deterministic migrations for legacy LootChest YAML files. */
public final class CompatibilityMigrations {
    private static final Map<String, String> AUTOSELL_MESSAGES = Map.of(
            "AutoSellCannotOpen", "<#f38ba8>You cannot open this LootChest yet because AutoSell is on. Run <#89dceb>\"/autosell toggle\"<#f38ba8> to turn it off, then try again.",
            "AutoSellCannotCollect", "<#f38ba8>You cannot collect this loot while AutoSell is on. Run <#89dceb>\"/autosell toggle\"<#f38ba8> to turn it off, then try again.",
            "AutoSellBusy", "<#f9e2af>AutoSell is finishing a transaction or saving its off setting. Your loot has not been taken. Please try again shortly.",
            "AutoSellUnavailable", "<#f38ba8>AutoSell safety could not be checked, so this loot stays protected. Please ask staff for help.",
            "AutoSellGiveBlocked", "<#f38ba8>Loot was not given to [Player] because the AutoSell safety check blocked collection. The player has been told how to retry.");
    private static final String CHANCES_LORE = "Menu.chances.lore";
    private static final String HELP = "help";
    private static final String OLD_AUDIT_HELP =
            "<#a6e3a1>/lc audit <#6c7086>- Inspect lifecycle consistency without making changes";
    private static final String TARGETED_AUDIT_HELP =
            "<#a6e3a1>/lc audit <#bac2de>[chest] <#6c7086>- Inspect all Lootboxes or one named Lootbox";
    private static final String OLD_RELOAD_HELP =
            "<#a6e3a1>/lc reload <#6c7086>- Reload and respawn all Lootboxes";
    private static final String RELOAD_HELP =
            "<#a6e3a1>/lc reload <#bac2de>[--warn-unloaded] <#6c7086>- Reload Lootbox and optionally show unloaded-world warnings";
    private static final String OLD_AUDIT_SUMMARY =
            "<#a6e3a1>Loaded <#89dceb>[Total] <#6c7086>| <#a6e3a1>present <#89dceb>[Present] "
                    + "<#6c7086>| <#a6e3a1>absent <#89dceb>[Absent] <#6c7086>| <#a6e3a1>wrong "
                    + "<#89dceb>[Wrong] <#6c7086>| <#a6e3a1>unavailable <#89dceb>[Unavailable] "
                    + "<#6c7086>| <#a6e3a1>issues <#89dceb>[Issues]";
    private static final String BRIGHT_AUDIT_SUMMARY =
            "<#a6e3a1>Loaded <#89dceb>[Total] <#bac2de>| <#a6e3a1>present <#89dceb>[Present] "
                    + "<#bac2de>| <#a6e3a1>absent <#89dceb>[Absent] <#bac2de>| <#a6e3a1>wrong "
                    + "<#89dceb>[Wrong] <#bac2de>| <#a6e3a1>unavailable <#89dceb>[Unavailable] "
                    + "<#bac2de>| <#a6e3a1>issues <#89dceb>[Issues]";
    private static final String OLD_AUDIT_FINDING =
            "<#f6c177>- <#f38ba8>[Code] <#89dceb>[Chest]<#6c7086>: [Detail]";
    private static final String BRIGHT_AUDIT_FINDING =
            "<#f6c177>- <#f38ba8>[Code] <#89dceb>[Chest]<#cdd6f4>: [Detail]";
    private static final String OLD_AUDIT_READ_ONLY =
            "<#6c7086>Read-only audit complete; no chest, display, task, configuration, or saved data was changed.";
    private static final String BRIGHT_AUDIT_READ_ONLY =
            "<#bac2de>Read-only audit complete; no chest, display, task, configuration, or saved data was changed.";

    private CompatibilityMigrations() {
    }

    public static boolean migrateConfig(FileConfiguration config) {
        boolean changed = false;

        if (config.getInt("Particles.respawn_ticks") == 5) {
            changed |= set(config, "Particles.respawn_ticks", 20);
        }
        if (config.isSet("RemoveChestAfterFirstOpenning")) {
            boolean removeAfterOpening = config.getBoolean("RemoveChestAfterFirstOpenning");
            changed |= remove(config, "RemoveChestAfterFirstOpenning");
            changed |= set(config, "RemoveChestAfterFirstOpening", removeAfterOpening);
        }

        changed |= set(config, "Fall_Effect.Enabled", false);
        changed |= remove(config, "Fall_Effect.Let_Block_Above_Chest_After_Fall");
        changed |= remove(config, "Fall_Effect.Optionnal_Color_If_Block_Is_Wool");
        changed |= remove(config, "respawn_notify.bungee_broadcast");
        changed |= remove(config, "EnableLootin");
        changed |= remove(config, "Prevent_Chest_Spawn_In_Protected_Places");
        return changed;
    }

    public static boolean migrateLanguage(FileConfiguration language) {
        boolean changed = false;
        for (var entry : AUTOSELL_MESSAGES.entrySet()) {
            if (!language.isSet(entry.getKey())) changed |= set(language, entry.getKey(), entry.getValue());
        }
        String chancesLore = language.getString(CHANCES_LORE);
        if (chancesLore != null && chancesLore.contains("%")) {
            changed |= set(language, CHANCES_LORE, chancesLore.replace("%", ""));
        }

        List<String> help = new ArrayList<>(language.getStringList(HELP));
        boolean helpChanged = help.removeIf(line -> {
            String normalized = line.toLowerCase(Locale.ROOT);
            return normalized.contains("togglefall") || normalized.contains("removeallholo");
        });
        if (helpChanged) {
            changed |= set(language, HELP, help);
        }
        for (int index = 0; index < help.size(); index++) {
            if (Objects.equals(help.get(index), "<#6c7086>Paper 26.2 / Java 25 edition")) {
                help.set(index, "<#6c7086>Paper 26.3 / Java 25 edition");
                changed |= set(language, HELP, help);
            }
            if (Objects.equals(help.get(index), OLD_AUDIT_HELP)) {
                help.set(index, TARGETED_AUDIT_HELP);
                changed |= set(language, HELP, help);
            }
            if (Objects.equals(help.get(index), OLD_RELOAD_HELP)) {
                help.set(index, RELOAD_HELP);
                changed |= set(language, HELP, help);
            }
        }

        changed |= remove(language, "enabledFallEffect");
        changed |= remove(language, "disabledFallEffect");
        changed |= remove(language, "Menu.main.disable_fall");
        changed |= remove(language, "Menu.main.enable_fall");
        changed |= replaceExact(language, "audit.summary", OLD_AUDIT_SUMMARY, BRIGHT_AUDIT_SUMMARY);
        changed |= replaceExact(language, "audit.finding", OLD_AUDIT_FINDING, BRIGHT_AUDIT_FINDING);
        changed |= replaceExact(language, "audit.read_only", OLD_AUDIT_READ_ONLY, BRIGHT_AUDIT_READ_ONLY);
        return changed;
    }

    public static boolean migrateSavedChestData(FileConfiguration data) {
        ConfigurationSection chests = data.getConfigurationSection("chests");
        if (chests == null) {
            return false;
        }

        return migrateSavedChestData(data, chests.getKeys(false));
    }

    /**
     * Applies saved-data migrations only to definitions that passed structural
     * validation. Rejected definitions remain untouched at the configuration
     * value level so an automatic migration cannot conceal the operator input.
     */
    public static boolean migrateSavedChestData(
            FileConfiguration data,
            Collection<String> acceptedChestNames) {
        ConfigurationSection chests = data.getConfigurationSection("chests");
        if (chests == null) {
            return false;
        }

        boolean changed = false;
        for (String chestName : acceptedChestNames) {
            Object rawDefinition = chests.getValues(false).get(chestName);
            if (rawDefinition instanceof ConfigurationSection definition) {
                changed |= set(definition, "fall", false);
            }
        }
        return changed;
    }

    private static boolean set(ConfigurationSection section, String path, Object value) {
        if (Objects.equals(section.get(path), value)) {
            return false;
        }
        section.set(path, value);
        return true;
    }

    private static boolean remove(ConfigurationSection section, String path) {
        if (!section.isSet(path)) {
            return false;
        }
        section.set(path, null);
        return true;
    }

    private static boolean replaceExact(
            ConfigurationSection section,
            String path,
            String oldValue,
            String newValue) {
        if (!Objects.equals(section.getString(path), oldValue)) {
            return false;
        }
        return set(section, path, newValue);
    }
}
