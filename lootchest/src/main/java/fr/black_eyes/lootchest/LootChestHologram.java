package fr.black_eyes.lootchest;

import java.util.List;

import org.bukkit.Location;

import lombok.Getter;

/** Owns the optional hologram and countdown for one LootChest. */
public class LootChestHologram {

	private static final List<String> NULL_NAME = List.of("\"\"", "\" \"", "null", "", " ", "_", "none");
	private static final double DEFAULT_RATE = 0.5;

	@Getter private String text;
	@Getter private Location location;
	private final Lootchest chest;
	private CmiHologramApi.Hologram hologram;

	public LootChestHologram(Lootchest chest) {
		this.chest = chest;
		this.location = chest.getActualLocation();
	}

	public void setLoc(Location location) {
		if (!Main.getInstance().isCmiHologramsAvailable()) {
			return;
		}
		this.location = location.clone().add(0.5, Main.configs.Hologram_distance_to_chest + DEFAULT_RATE, 0.5);
		remove();
		setText(chest.getHolo());
		if (isActive() && Main.configs.timerShowTimer && chest.getTime() != -1) {
			startShowTime();
		}
	}

	public boolean isActive() {
		return hologram != null;
	}

	public boolean isExpectedActive() {
		return Main.getInstance().isCmiHologramsAvailable() && hasText(chest.getHolo());
	}

	public void remove() {
		Main plugin = Main.getInstance();
		plugin.getTaskRegistry().cancel(timerTaskKey());
		CmiHologramApi.Hologram active = hologram;
		hologram = null;
		if (active != null) {
			try {
				active.remove();
			} catch (RuntimeException | LinkageError failure) {
				plugin.disableCmiHolograms(failure);
			}
		}
	}

	public void setText(String name) {
		text = name;
		CmiHologramApi api = Main.getInstance().getCmiHologramApi();
		if (api == null) {
			return;
		}
		if (!hasText(name)) {
			remove();
			return;
		}

		String line = Messages.legacy(name);
		try {
			if (hologram == null) {
				hologram = api.create("LootChest-" + chest.getName(), location, line);
			}
			hologram.updateLine(line);
		} catch (RuntimeException | LinkageError failure) {
			handleFailure(failure);
		}
	}

	private static boolean hasText(String name) {
		return name != null && !NULL_NAME.contains(name);
	}

	private void startShowTime() {
		Main.getInstance().getTaskRegistry().runRepeating(timerTaskKey(), this::updateCountdown, 0L, 20L);
	}

	private void updateCountdown() {
		long elapsedSeconds = System.currentTimeMillis() / 1000 - chest.getLastReset() / 1000;
		long remainingSeconds = chest.getTime() * 60L - elapsedSeconds;
		String line = Main.configs.timerFormat;
		if (line != null && Main.configs.timerHSep != null && Main.configs.timerMSep != null && Main.configs.timerSSep != null) {
			long hours = remainingSeconds / 3600;
			long minutes = remainingSeconds % 3600 / 60;
			long seconds = remainingSeconds % 60;
			if (hours < 1) {
				line = line.replace("%Hours", "").replace("%Hsep", "");
			}
			if (minutes < 1) {
				line = line.replace("%Minutes", "").replace("%Msep", "");
			}
			line = line.replace("%Hours", Long.toString(hours)).replace("%Hsep", Main.configs.timerHSep)
					.replace("%Minutes", Long.toString(minutes)).replace("%Msep", Main.configs.timerMSep)
					.replace("%Seconds", Long.toString(seconds)).replace("%Ssep", Main.configs.timerSSep)
					.replace("%Hologram", text);
			String formatted = Messages.legacy(line);
			try {
				hologram.updateLine(formatted);
			} catch (RuntimeException | LinkageError failure) {
				handleFailure(failure);
			}
		}
		if (remainingSeconds <= 0) {
			Main.getInstance().getTaskRegistry().cancel(timerTaskKey());
		}
	}

	private void handleFailure(Throwable failure) {
		Main.getInstance().disableCmiHolograms(failure);
		remove();
	}

	private String timerTaskKey() {
		return "hologram-timer:" + chest.getName();
	}
}
