package com.example.bodymod.client;

import org.lwjgl.glfw.GLFW;

import com.example.bodymod.AbilityHandler;
import com.example.bodymod.BodySlot;
import com.example.bodymod.BodyStatePayload;
import com.example.bodymod.UseAbilityPayload;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;

public class BodyModClient implements ClientModInitializer {
	private static final String CATEGORY = "key.categories.bodymod";
	/** Порядок совпадает с AbilityHandler.GROUP_SLOTS. */
	private static final String[] KEY_NAMES = { "right_arm", "left_arm", "right_leg", "left_leg", "head", "torso", "spine" };
	private static final int[] KEY_DEFAULTS = {
			GLFW.GLFW_KEY_R, GLFW.GLFW_KEY_G, GLFW.GLFW_KEY_V,
			GLFW.GLFW_KEY_B, GLFW.GLFW_KEY_Z, GLFW.GLFW_KEY_X, GLFW.GLFW_KEY_C };
	private static final KeyBinding[] KEYS = new KeyBinding[KEY_NAMES.length];

	@Override
	public void onInitializeClient() {
		for (int i = 0; i < KEYS.length; i++) {
			KEYS[i] = KeyBindingHelper.registerKeyBinding(new KeyBinding(
					"key.bodymod." + KEY_NAMES[i], InputUtil.Type.KEYSYM, KEY_DEFAULTS[i], CATEGORY));
		}

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			for (int i = 0; i < KEYS.length; i++) {
				boolean first = false;
				while (KEYS[i].wasPressed()) {
					first = true;
				}
				if (client.player == null || client.currentScreen != null) {
					continue;
				}
				if (first || KEYS[i].isPressed()) {
					ClientPlayNetworking.send(new UseAbilityPayload(i, first));
				}
			}
		});

		// Сервер прислал состояние имплантов: открыть меню или обновить уже открытое
		ClientPlayNetworking.registerGlobalReceiver(BodyStatePayload.ID, (payload, context) -> {
			MinecraftClient client = context.client();
			String[] state = BenchScreen.parse(payload.data());
			if (client.currentScreen instanceof BenchScreen screen) {
				screen.setState(state);
			} else if (payload.open()) {
				client.setScreen(new BenchScreen(state));
			}
		});
	}

	/** Название клавиши способности для слота (или null, если слот без клавиши). */
	public static Text keyFor(BodySlot slot) {
		for (int i = 0; i < AbilityHandler.GROUP_SLOTS.length; i++) {
			if (AbilityHandler.GROUP_SLOTS[i] == slot) {
				return KEYS[i].getBoundKeyLocalizedText();
			}
		}
		return null;
	}
}
