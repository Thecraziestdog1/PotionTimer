package com.potionwarning;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.registry.Registries;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Finds beneficial effects that are about to expire (every tick) and draws them under the crosshair.
 */
public final class WarningHud {
	private static final int WARN_COLOR = 0xFFFFC857;   // soft amber
	private static final int URGENT_COLOR = 0xFFFF5555; // red
	private static final int LINE_HEIGHT = 11;
	private static final int MAX_LINES = 6;

	private record Entry(String key, String name, int amplifier, int ticksLeft) {
		int secondsLeft() {
			return (ticksLeft + 19) / 20;
		}
	}

	private static List<Entry> current = List.of();
	private static final Set<String> warned = new HashSet<>();
	private static long previewUntil = 0L;
	private static int chimeFollowup = 0;

	private WarningHud() {
	}

	/** Show demo warnings for a few seconds so settings can be checked. */
	public static void startPreview() {
		previewUntil = System.currentTimeMillis() + 6000L;
	}

	// ---------------------------------------------------------------- tick

	public static void tick(MinecraftClient client) {
		PotionWarningConfig cfg = PotionWarningConfig.get();

		if (chimeFollowup > 0) {
			chimeFollowup--;
			if (chimeFollowup == 0 && cfg.playSound) {
				client.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK, 1.6F));
			}
		}

		ClientPlayerEntity player = client.player;
		if (player == null || !cfg.enabled) {
			current = List.of();
			warned.clear();
			return;
		}

		List<Entry> now = collect(player, cfg);
		boolean fresh = false;
		Set<String> keys = new HashSet<>();
		for (Entry entry : now) {
			keys.add(entry.key());
			if (warned.add(entry.key())) {
				fresh = true;
			}
		}
		warned.retainAll(keys);
		current = now;

		if (fresh && cfg.playSound) {
			client.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK, 1.2F));
			chimeFollowup = 4;
		}
	}

	private static List<Entry> collect(ClientPlayerEntity player, PotionWarningConfig cfg) {
		List<Entry> result = new ArrayList<>();
		int limitTicks = cfg.warnSeconds * 20;

		for (StatusEffectInstance instance : player.getStatusEffects()) {
			if (instance.isInfinite()) {
				continue;
			}
			if (instance.isAmbient() && !cfg.includeBeaconEffects) {
				continue;
			}
			StatusEffect type = instance.getEffectType().value();
			if (type.getCategory() != StatusEffectCategory.BENEFICIAL) {
				continue;
			}
			int ticks = instance.getDuration();
			if (ticks <= 0 || ticks > limitTicks) {
				continue;
			}
			Identifier id = Registries.STATUS_EFFECT.getId(type);
			String key = id == null ? type.getTranslationKey() : id.toString();
			if (cfg.ignoredEffects.contains(key)) {
				continue;
			}
			result.add(new Entry(key, type.getName().getString(), instance.getAmplifier(), ticks));
		}

		result.sort(Comparator.comparingInt(Entry::ticksLeft));
		return result;
	}

	// -------------------------------------------------------------- render

	public static void render(DrawContext context, RenderTickCounter tickCounter) {
		MinecraftClient client = MinecraftClient.getInstance();
		PotionWarningConfig cfg = PotionWarningConfig.get();
		if (client.player == null || client.options.hudHidden) {
			return;
		}

		List<Entry> entries;
		if (System.currentTimeMillis() < previewUntil) {
			entries = demoEntries(cfg);
		} else if (cfg.enabled) {
			entries = current;
		} else {
			return;
		}
		if (entries.isEmpty()) {
			return;
		}

		TextRenderer textRenderer = client.textRenderer;
		float scale = cfg.scalePercent / 100.0F;
		float originX = context.getScaledWindowWidth() / 2.0F + cfg.offsetX;
		float originY = context.getScaledWindowHeight() / 2.0F + cfg.offsetY;

		context.getMatrices().pushMatrix();
		context.getMatrices().translate(originX, originY);
		context.getMatrices().scale(scale, scale);

		int y = 0;
		int lines = 0;
		for (Entry entry : entries) {
			if (lines >= MAX_LINES) {
				break;
			}
			String text = describe(entry, cfg);
			int color = entry.secondsLeft() <= cfg.urgentSeconds ? URGENT_COLOR : WARN_COLOR;
			int width = textRenderer.getWidth(text);
			context.drawText(textRenderer, text, -width / 2, y, color, true);
			y += LINE_HEIGHT;
			lines++;
		}

		context.getMatrices().popMatrix();
	}

	private static List<Entry> demoEntries(PotionWarningConfig cfg) {
		return List.of(
			new Entry("demo:strength", "Strength", 1, cfg.warnSeconds * 20),
			new Entry("demo:fire_resistance", "Fire Resistance", 0, cfg.urgentSeconds * 20 - 10)
		);
	}

	private static String describe(Entry entry, PotionWarningConfig cfg) {
		StringBuilder sb = new StringBuilder(entry.name());
		if (cfg.showLevel && entry.amplifier() > 0) {
			sb.append(' ').append(roman(entry.amplifier() + 1));
		}
		sb.append(" ends in ").append(entry.secondsLeft()).append('s');
		return sb.toString();
	}

	private static String roman(int n) {
		String[] numerals = {"", "", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};
		return (n >= 2 && n <= 10) ? numerals[n] : String.valueOf(n);
	}
}
