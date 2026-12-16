package com.example.bodymod.client;

import org.lwjgl.glfw.GLFW;

import com.example.bodymod.UseAbilityPayload;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;

public class BodyModClient implements ClientModInitializer {
	private static final String CATEGORY = "key.categories.bodymod";
	private static final KeyBinding[] KEYS = new KeyBinding[3];

	@Override
	public void onInitializeClient() {
		// 0 = правая рука (R), 1 = левая рука (G), 2 = ноги (V)
		KEYS[0] = KeyBindingHelper.registerKeyBinding(
				new KeyBinding("key.bodymod.right_arm", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_R, CATEGORY));
		KEYS[1] = KeyBindingHelper.registerKeyBinding(
				new KeyBinding("key.bodymod.left_arm", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_G, CATEGORY));
		KEYS[2] = KeyBindingHelper.registerKeyBinding(
				new KeyBinding("key.bodymod.legs", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_V, CATEGORY));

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
	}
}
