package com.example.bodymod;

import java.util.HashMap;
import java.util.Map;

import com.mojang.serialization.Codec;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

/** Хранение установленных имплантов на игроке (Fabric Data Attachment API). */
public final class BodyData {
	/** slot name -> implant name. Сохраняется в NBT игрока и переживает смерть. */
	public static final AttachmentType<Map<String, String>> IMPLANTS = AttachmentRegistry.<Map<String, String>>builder()
			.persistent(Codec.unboundedMap(Codec.STRING, Codec.STRING))
			.copyOnDeath()
			.initializer(HashMap::new)
			.buildAndRegister(Identifier.of(BodyMod.MOD_ID, "implants"));

	private BodyData() {
	}

	public static void init() {
		// форсирует инициализацию класса (регистрацию attachment)
	}

	public static Implant get(PlayerEntity player, BodySlot slot) {
		Map<String, String> map = player.getAttachedOrElse(IMPLANTS, Map.of());
		String name = map.get(slot.name());
		return name == null ? null : Implant.byName(name);
	}

	public static void set(PlayerEntity player, BodySlot slot, Implant implant) {
		Map<String, String> map = new HashMap<>(player.getAttachedOrElse(IMPLANTS, Map.of()));
		if (implant == null) {
			map.remove(slot.name());
		} else {
			map.put(slot.name(), implant.name());
		}
		player.setAttached(IMPLANTS, map);
	}

	public static boolean negatesFall(PlayerEntity player) {
		for (BodySlot slot : BodySlot.values()) {
			Implant implant = get(player, slot);
			if (implant != null && implant.negatesFall()) {
				return true;
			}
		}
		return false;
	}

	/** Накладывает пассивные баффы от всех установленных имплантов. */
	public static void applyPassives(ServerPlayerEntity player) {
		for (BodySlot slot : BodySlot.values()) {
			Implant implant = get(player, slot);
			if (implant == null) {
				continue;
			}
			for (PassiveEffect pe : implant.effects) {
				// 260 тиков: ночное зрение не мерцает, пока оставшееся время > 200
				player.addStatusEffect(new StatusEffectInstance(pe.effect(), 260, pe.amplifier(), true, false, true));
			}
		}
	}

	/** Снимает эффекты удалённого импланта (оставшиеся импланты переналожат свои сразу после). */
	public static void clearPassives(ServerPlayerEntity player, Implant implant) {
		for (PassiveEffect pe : implant.effects) {
			player.removeStatusEffect(pe.effect());
		}
	}
}
