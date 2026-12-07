package com.potionwarning;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Settings, saved to config/potionwarning.json
 */
public final class PotionWarningConfig {
	private static final Logger LOGGER = LoggerFactory.getLogger("potionwarning");
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static PotionWarningConfig instance = new PotionWarningConfig();

	/** Master switch. */
	public boolean enabled = true;
	/** Start warning when this many seconds are left. */
	public int warnSeconds = 10;
	/** Warning text turns red when this many seconds (or fewer) are left. */
	public int urgentSeconds = 3;
	/** Show the level, e.g. "Strength II". */
	public boolean showLevel = true;
	/** Beacon / conduit effects are constantly refreshed, so they are ignored by default. */
	public boolean includeBeaconEffects = false;
	/** Text size in percent. */
	public int scalePercent = 100;
	/** Pixels right of the crosshair (negative = left). */
	public int offsetX = 0;
	/** Pixels below the crosshair (negative = above). */
	public int offsetY = 24;
	/** Quiet double-click sound when a new warning appears. */
	public boolean playSound = false;
	/** Effect ids that should NOT be warned about, e.g. "minecraft:night_vision". */
	public List<String> ignoredEffects = new ArrayList<>();

	public static PotionWarningConfig get() {
		return instance;
	}

	public static void resetToDefaults() {
		instance = new PotionWarningConfig();
		save();
	}

	private static Path path() {
		return FabricLoader.getInstance().getConfigDir().resolve("potionwarning.json");
	}

	public static void load() {
		Path file = path();
		if (Files.exists(file)) {
			try (Reader reader = Files.newBufferedReader(file)) {
				PotionWarningConfig loaded = GSON.fromJson(reader, PotionWarningConfig.class);
				if (loaded != null) {
					instance = loaded;
				}
			} catch (Exception e) {
				LOGGER.warn("Could not read potionwarning.json, using defaults", e);
				instance = new PotionWarningConfig();
			}
		}
		instance.sanitize();
		save();
	}

	public static void save() {
		instance.sanitize();
		try {
			Path file = path();
			Files.createDirectories(file.getParent());
			try (Writer writer = Files.newBufferedWriter(file)) {
				GSON.toJson(instance, writer);
			}
		} catch (Exception e) {
			LOGGER.warn("Could not save potionwarning.json", e);
		}
	}

	private void sanitize() {
		warnSeconds = clamp(warnSeconds, 2, 60);
		urgentSeconds = clamp(urgentSeconds, 1, 15);
		scalePercent = clamp(scalePercent, 50, 200);
		offsetX = clamp(offsetX, -200, 200);
		offsetY = clamp(offsetY, -200, 200);
		if (ignoredEffects == null) {
			ignoredEffects = new ArrayList<>();
		}
	}

	private static int clamp(int value, int min, int max) {
		return Math.max(min, Math.min(max, value));
	}
}
