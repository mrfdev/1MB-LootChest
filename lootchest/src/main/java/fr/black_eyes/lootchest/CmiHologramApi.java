package fr.black_eyes.lootchest;

import java.util.List;

import com.Zrips.CMI.CMI;
import com.Zrips.CMI.Modules.Holograms.CMIHologram;
import com.Zrips.CMI.Modules.Holograms.HologramManager;
import com.Zrips.CMI.Modules.ModuleHandling.CMIModule;
import org.bukkit.Location;
import org.bukkit.plugin.Plugin;

/** Keeps the optional CMI API behind a hook that is opened only when both plugins are enabled. */
final class CmiHologramApi {

	private final HologramManager manager;

	private CmiHologramApi(HologramManager manager) {
		this.manager = manager;
	}

	static CmiHologramApi connect(Plugin plugin) {
		CMI cmi = CMI.getInstance();
		if (cmi != plugin) {
			throw new IllegalStateException("CMI API plugin instance is unavailable");
		}
		if (!CMIModule.holograms.isEnabled()) {
			throw new IllegalStateException("CMI's hologram module is disabled");
		}
		HologramManager manager = cmi.getHologramManager();
		if (manager == null) {
			throw new IllegalStateException("CMI's hologram manager is unavailable");
		}
		return new CmiHologramApi(manager);
	}

	Hologram create(String name, Location location, String text) {
		CMIHologram existing = manager.getByName(name);
		if (existing != null) {
			manager.remove(existing);
		}
		CMIHologram hologram = new CMIHologram(name, location);
		hologram.getSettings().setSaveToFile(false);
		hologram.getPages().setLines(List.of(text));
		Hologram handle = new Hologram(this, name, hologram);
		try {
			manager.add(hologram, true, true);
			if (manager.getByName(name) != hologram) {
				throw new IllegalStateException("CMI did not register hologram " + name);
			}
		} catch (RuntimeException | LinkageError failure) {
			try {
				handle.remove();
			} catch (RuntimeException | LinkageError cleanupFailure) {
				if (failure != cleanupFailure) {
					failure.addSuppressed(cleanupFailure);
				}
			}
			throw failure;
		}
		return handle;
	}

	static final class Hologram {
		private final CmiHologramApi api;
		private final String name;
		private final CMIHologram hologram;

		private Hologram(CmiHologramApi api, String name, CMIHologram hologram) {
			this.api = api;
			this.name = name;
			this.hologram = hologram;
		}

		void updateLine(String text) {
			hologram.getPages().setLines(List.of(text));
			hologram.update();
		}

		void remove() {
			if (api.manager.getByName(name) == hologram) {
				api.manager.remove(hologram);
			}
		}
	}
}
