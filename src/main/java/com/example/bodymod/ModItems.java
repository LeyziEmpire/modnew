package com.example.bodymod;

import java.util.EnumMap;
import java.util.Map;

import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public final class ModItems {
	public static final Map<Implant, Item> IMPLANTS = new EnumMap<>(Implant.class);

	private ModItems() {
	}

	public static void register() {
		for (Implant implant : Implant.values()) {
			Item item = Registry.register(Registries.ITEM, Identifier.of(BodyMod.MOD_ID, implant.id()),
					new ImplantItem(new Item.Settings().maxCount(16), implant));
			IMPLANTS.put(implant, item);
		}
	}

	public static Item get(Implant implant) {
		return IMPLANTS.get(implant);
	}
}
