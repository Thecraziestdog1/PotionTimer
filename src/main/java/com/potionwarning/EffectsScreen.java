package com.potionwarning;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;

/**
 * Per-effect on/off list. Green = you get warned, red = ignored.
 */
public class EffectsScreen extends Screen {
	private static final int PER_PAGE = 12;

	private final Screen parent;
	private final List<StatusEffect> effects = new ArrayList<>();
	private final List<ButtonWidget> effectButtons = new ArrayList<>();
	private ButtonWidget prevButton;
	private ButtonWidget nextButton;
	private int page = 0;
	private int listTop = 44;

	public EffectsScreen(Screen parent) {
		super(Text.literal("Warn me about these effects"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		PotionWarningConfig cfg = PotionWarningConfig.get();

		this.effects.clear();
		this.effectButtons.clear();
		for (StatusEffect effect : Registries.STATUS_EFFECT) {
			if (effect.getCategory() == StatusEffectCategory.BENEFICIAL && !effect.isInstant()) {
				this.effects.add(effect);
			}
		}
		this.effects.sort((a, b) -> a.getName().getString().compareToIgnoreCase(b.getName().getString()));

		int colW = 150;
		int gap = 10;
		int step = 24;
		int left = this.width / 2 - colW - gap / 2;
		int right = this.width / 2 + gap / 2;
		this.listTop = Math.max(44, this.height / 2 - 88);

		for (int i = 0; i < this.effects.size(); i++) {
			StatusEffect effect = this.effects.get(i);
			String id = idOf(effect);
			int slot = i % PER_PAGE;
			int x = (slot % 2 == 0) ? left : right;
			int y = this.listTop + (slot / 2) * step;

			boolean warned = !cfg.ignoredEffects.contains(id);
			ButtonWidget button = ButtonWidget.builder(label(effect, warned), b -> {
				boolean nowWarned;
				if (cfg.ignoredEffects.contains(id)) {
					cfg.ignoredEffects.remove(id);
					nowWarned = true;
				} else {
					cfg.ignoredEffects.add(id);
					nowWarned = false;
				}
				b.setMessage(label(effect, nowWarned));
			}).dimensions(x, y, colW, 20).build();

			this.effectButtons.add(button);
			addDrawableChild(button);
		}

		int navY = this.listTop + 6 * step + 12;
		this.prevButton = addDrawableChild(ButtonWidget.builder(Text.literal("< Prev"), b -> {
			this.page--;
			updatePage();
		}).dimensions(this.width / 2 - 155, navY, 70, 20).build());

		addDrawableChild(ButtonWidget.builder(Text.literal("Back"), b -> this.close())
			.dimensions(this.width / 2 - 75, navY, 150, 20).build());

		this.nextButton = addDrawableChild(ButtonWidget.builder(Text.literal("Next >"), b -> {
			this.page++;
			updatePage();
		}).dimensions(this.width / 2 + 85, navY, 70, 20).build());

		updatePage();
	}

	private int pageCount() {
		return Math.max(1, (this.effects.size() + PER_PAGE - 1) / PER_PAGE);
	}

	private void updatePage() {
		this.page = Math.max(0, Math.min(this.page, pageCount() - 1));
		for (int i = 0; i < this.effectButtons.size(); i++) {
			this.effectButtons.get(i).visible = (i / PER_PAGE) == this.page;
		}
		this.prevButton.active = this.page > 0;
		this.nextButton.active = this.page < pageCount() - 1;
	}

	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
		super.render(context, mouseX, mouseY, delta);

		drawCentered(context, this.title, this.listTop - 26, 0xFFFFFFFF);
		drawCentered(context, Text.literal("Green = warn, red = ignore"), this.listTop - 14, 0xFFAAAAAA);
		drawCentered(context, Text.literal("Page " + (this.page + 1) + "/" + pageCount()),
			this.listTop + 6 * 24, 0xFFAAAAAA);
	}

	private void drawCentered(DrawContext context, Text text, int y, int color) {
		int width = this.textRenderer.getWidth(text);
		context.drawText(this.textRenderer, text, this.width / 2 - width / 2, y, color, true);
	}

	@Override
	public void close() {
		PotionWarningConfig.save();
		this.client.setScreen(this.parent);
	}

	private static String idOf(StatusEffect effect) {
		Identifier id = Registries.STATUS_EFFECT.getId(effect);
		return id == null ? effect.getTranslationKey() : id.toString();
	}

	private static Text label(StatusEffect effect, boolean warned) {
		return Text.empty()
			.append(effect.getName())
			.append(Text.literal(": "))
			.append(Text.literal(warned ? "ON" : "OFF").formatted(warned ? Formatting.GREEN : Formatting.RED));
	}
}
