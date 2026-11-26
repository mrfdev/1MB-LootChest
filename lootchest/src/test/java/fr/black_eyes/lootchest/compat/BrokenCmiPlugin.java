package fr.black_eyes.lootchest.compat;

import org.bukkit.plugin.java.JavaPlugin;

/** An enabled test plugin named CMI with no CMI hologram API classes. */
public final class BrokenCmiPlugin extends JavaPlugin {
    @Override
    public void onEnable() {
        if (!Boolean.getBoolean("lootchest.smoke") || !getServer().getIp().equals("127.0.0.1")) {
            throw new IllegalStateException("The failed-hook fixture requires an opted-in loopback smoke server");
        }
        getLogger().info("Failed-hook fixture enabled without the CMI hologram API");
    }
}
