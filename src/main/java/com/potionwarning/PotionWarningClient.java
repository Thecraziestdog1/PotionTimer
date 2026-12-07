package com.potionwarning;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class PotionWarningClient implements ClientModInitializer {
	public static final String MOD_ID = "potionwarning";

	private static KeyBinding openSettingsKey;
	private static boolean openSettingsNextTick = false;

	@Override
	public void onInitializeClient() {
		PotionWarningConfig.load();

		// Draw right after the vanilla crosshair.
		HudElementRegistry.attachElementAfter(
			VanillaHudElements.CROSSHAIR,
			Identifier.of(MOD_ID, "expiry_warning"),
			WarningHud::render
		);

		// Unbound by default. Set a key in Options > Controls > Key Binds if you want one.
		KeyBinding.Category category = KeyBinding.Category.create(Identifier.of(MOD_ID, "main"));
		openSettingsKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
			"key.potionwarning.open_settings",
			InputUtil.Type.KEYSYM,
			GLFW.GLFW_KEY_UNKNOWN,
			category
		));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			WarningHud.tick(client);

			if (openSettingsNextTick) {
				openSettingsNextTick = false;
				client.setScreen(new SettingsScreen(null));
			}
			while (openSettingsKey.wasPressed()) {
				client.setScreen(new SettingsScreen(client.currentScreen));
			}
		});

		// /potionwarn            -> open settings
		// /potionwarn toggle     -> turn warnings on/off
		// /potionwarn preview    -> show a demo warning for a few seconds
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
			dispatcher.register(
				ClientCommandManager.literal("potionwarn")
					.executes(context -> {
						// Opened on the next tick, otherwise the closing chat screen would replace it.
						openSettingsNextTick = true;
						return 1;
					})
					.then(ClientCommandManager.literal("toggle").executes(context -> {
						PotionWarningConfig cfg = PotionWarningConfig.get();
						cfg.enabled = !cfg.enabled;
						PotionWarningConfig.save();
						context.getSource().sendFeedback(
							Text.literal("Potion Warning " + (cfg.enabled ? "enabled" : "disabled")));
						return 1;
					}))
					.then(ClientCommandManager.literal("preview").executes(context -> {
						WarningHud.startPreview();
						return 1;
					}))
			)
		);
	}
}
