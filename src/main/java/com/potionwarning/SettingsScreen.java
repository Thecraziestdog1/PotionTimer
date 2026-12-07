package com.potionwarning;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

/**
 * Main settings screen. Open with /potionwarn or a key bound in Controls.
 */
public class SettingsScreen extends Screen {
	private final Screen parent;
	private int titleY = 20;

	public SettingsScreen(Screen parent) {
		super(Text.literal("Potion Warning Settings"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		PotionWarningConfig cfg = PotionWarningConfig.get();

		int colW = 150;
		int gap = 10;
		int step = 24;
		int left = this.width / 2 - colW - gap / 2;
		int right = this.width / 2 + gap / 2;
		int y = Math.max(40, this.height / 2 - 84);
		this.titleY = y - 18;

		// Row 1
		addDrawableChild(toggle(left, y, colW, "Warnings", () -> cfg.enabled, v -> cfg.enabled = v));
		addDrawableChild(new IntSlider(right, y, colW, "Text size", "%", 50, 200, cfg.scalePercent, false,
			v -> cfg.scalePercent = v));
		y += step;

		// Row 2
		addDrawableChild(new IntSlider(left, y, colW, "Warn at", "s", 2, 60, cfg.warnSeconds, false,
			v -> cfg.warnSeconds = v));
		addDrawableChild(new IntSlider(right, y, colW, "Left/Right", "", -200, 200, cfg.offsetX, true,
			v -> cfg.offsetX = v));
		y += step;

		// Row 3
		addDrawableChild(new IntSlider(left, y, colW, "Turn red at", "s", 1, 15, cfg.urgentSeconds, false,
			v -> cfg.urgentSeconds = v));
		addDrawableChild(new IntSlider(right, y, colW, "Up/Down", "", -200, 200, cfg.offsetY, true,
			v -> cfg.offsetY = v));
		y += step;

		// Row 4
		addDrawableChild(toggle(left, y, colW, "Show level", () -> cfg.showLevel, v -> cfg.showLevel = v));
		addDrawableChild(toggle(right, y, colW, "Sound", () -> cfg.playSound, v -> cfg.playSound = v));
		y += step;

		// Row 5
		addDrawableChild(toggle(left, y, colW, "Beacon effects", () -> cfg.includeBeaconEffects,
			v -> cfg.includeBeaconEffects = v));
		addDrawableChild(ButtonWidget.builder(Text.literal("Reset to defaults"), button -> {
			PotionWarningConfig.resetToDefaults();
			this.client.setScreen(new SettingsScreen(this.parent));
		}).dimensions(right, y, colW, 20).build());
		y += step;

		// Row 6
		addDrawableChild(ButtonWidget.builder(Text.literal("Choose which effects to warn about..."), button ->
			this.client.setScreen(new EffectsScreen(this))
		).dimensions(left, y, colW * 2 + gap, 20).build());
		y += step;

		// Row 7
		addDrawableChild(ButtonWidget.builder(Text.literal("Preview"), button -> {
			PotionWarningConfig.save();
			WarningHud.startPreview();
			this.client.setScreen(null);
		}).dimensions(left, y, colW, 20).build());
		addDrawableChild(ButtonWidget.builder(Text.literal("Done"), button -> this.close())
			.dimensions(right, y, colW, 20).build());
	}

	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
		super.render(context, mouseX, mouseY, delta);
		int titleWidth = this.textRenderer.getWidth(this.title);
		context.drawText(this.textRenderer, this.title, this.width / 2 - titleWidth / 2, this.titleY, 0xFFFFFFFF, true);
	}

	@Override
	public void close() {
		PotionWarningConfig.save();
		this.client.setScreen(this.parent);
	}

	// ------------------------------------------------------------ helpers

	private static Text toggleText(String label, boolean on) {
		return Text.literal(label + ": ")
			.append(Text.literal(on ? "ON" : "OFF").formatted(on ? Formatting.GREEN : Formatting.RED));
	}

	private static ButtonWidget toggle(int x, int y, int width, String label, BooleanSupplier getter,
									   Consumer<Boolean> setter) {
		return ButtonWidget.builder(toggleText(label, getter.getAsBoolean()), button -> {
			boolean value = !getter.getAsBoolean();
			setter.accept(value);
			button.setMessage(toggleText(label, value));
		}).dimensions(x, y, width, 20).build();
	}

	/** A slider that snaps to whole numbers. */
	private static final class IntSlider extends SliderWidget {
		private final String label;
		private final String suffix;
		private final int min;
		private final int max;
		private final boolean signed;
		private final IntConsumer onChange;

		IntSlider(int x, int y, int width, String label, String suffix, int min, int max, int current,
				  boolean signed, IntConsumer onChange) {
			super(x, y, width, 20, Text.empty(),
				Math.max(0.0, Math.min(1.0, (current - min) / (double) (max - min))));
			this.label = label;
			this.suffix = suffix;
			this.min = min;
			this.max = max;
			this.signed = signed;
			this.onChange = onChange;
			updateMessage();
		}

		private int currentValue() {
			return this.min + (int) Math.round(this.value * (this.max - this.min));
		}

		@Override
		protected void updateMessage() {
			int v = currentValue();
			String number = (this.signed && v > 0 ? "+" : "") + v;
			setMessage(Text.literal(this.label + ": " + number + this.suffix));
		}

		@Override
		protected void applyValue() {
			int v = currentValue();
			this.value = (v - this.min) / (double) (this.max - this.min);
			this.onChange.accept(v);
		}
	}
}
