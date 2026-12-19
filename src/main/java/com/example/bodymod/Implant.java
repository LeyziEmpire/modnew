package com.example.bodymod;

import java.util.Locale;

import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;

/**
 * Все импланты. Чтобы добавить новый: добавь константу сюда,
 * добавь его в tools/gen_assets.py (текстура, lang, рецепт) и перегенерируй ресурсы.
 */
public enum Implant {
	// ---- Голова ----
	CYBER_EYE(PartKind.HEAD, Ability.NONE, eff(StatusEffects.NIGHT_VISION, 0)),
	GILL_IMPLANT(PartKind.HEAD, Ability.NONE, eff(StatusEffects.WATER_BREATHING, 0)),
	NEURAL_CORE(PartKind.HEAD, Ability.NONE, eff(StatusEffects.HASTE, 0), eff(StatusEffects.LUCK, 0)),
	SONAR_VISOR(PartKind.HEAD, Ability.SONAR),
	ABYSS_LENS(PartKind.HEAD, Ability.NONE, eff(StatusEffects.CONDUIT_POWER, 0)),
	OPTIC_CAMO(PartKind.HEAD, Ability.OPTIC),

	// ---- Торс ----
	TITANIUM_RIBS(PartKind.TORSO, Ability.NONE, eff(StatusEffects.RESISTANCE, 0)),
	REACTOR_HEART(PartKind.TORSO, Ability.NONE, eff(StatusEffects.HEALTH_BOOST, 1), eff(StatusEffects.REGENERATION, 0)),
	OVERDRIVE_CORE(PartKind.TORSO, Ability.OVERDRIVE),
	SHOCK_CHASSIS(PartKind.TORSO, Ability.SHOCKWAVE),
	EMP_CHASSIS(PartKind.TORSO, Ability.EMP),
	ADRENAL_PUMP(PartKind.TORSO, Ability.ADRENALINE),

	// ---- Позвоночник ----
	SANDEVISTAN(PartKind.SPINE, Ability.SANDEVISTAN),
	APOGEUS_SANDEVISTAN(PartKind.SPINE, Ability.APOGEUS),
	REFLEX_SPINE(PartKind.SPINE, Ability.NONE, eff(StatusEffects.SPEED, 0), eff(StatusEffects.HASTE, 0)),
	KINETIC_SPINE(PartKind.SPINE, Ability.NONE, eff(StatusEffects.STRENGTH, 0), eff(StatusEffects.RESISTANCE, 0)),

	// ---- Руки ----
	PISTOL_ARM(PartKind.ARM, Ability.PISTOL),
	GRAVITY_ARM(PartKind.ARM, Ability.GRAVITY),
	PORTAL_ARM(PartKind.ARM, Ability.PORTAL),
	FLAME_ARM(PartKind.ARM, Ability.FLAME),
	BLADE_ARM(PartKind.ARM, Ability.BLADE),
	TITAN_ARM(PartKind.ARM, Ability.NONE, eff(StatusEffects.STRENGTH, 1), eff(StatusEffects.HASTE, 0)),
	GRAPPLE_ARM(PartKind.ARM, Ability.GRAPPLE),
	LIGHTNING_ARM(PartKind.ARM, Ability.LIGHTNING),
	FREEZE_ARM(PartKind.ARM, Ability.FREEZE),
	GRENADE_ARM(PartKind.ARM, Ability.GRENADE),
	MEDIC_ARM(PartKind.ARM, Ability.MEDIC),
	RAILGUN_ARM(PartKind.ARM, Ability.RAILGUN),
	SHIELD_ARM(PartKind.ARM, Ability.SHIELD),
	TOXIN_ARM(PartKind.ARM, Ability.TOXIN),

	// ---- Ноги ----
	SPRING_LEGS(PartKind.LEG, Ability.NONE, eff(StatusEffects.JUMP_BOOST, 1)),
	TURBO_LEGS(PartKind.LEG, Ability.DASH, eff(StatusEffects.SPEED, 0)),
	ROCKET_LEGS(PartKind.LEG, Ability.ROCKET),
	AQUA_LEGS(PartKind.LEG, Ability.NONE, eff(StatusEffects.DOLPHINS_GRACE, 0)),
	LAVA_LEGS(PartKind.LEG, Ability.NONE, eff(StatusEffects.FIRE_RESISTANCE, 0)),
	FEATHER_LEGS(PartKind.LEG, Ability.NONE, eff(StatusEffects.SLOW_FALLING, 0)),
	STOMP_LEGS(PartKind.LEG, Ability.STOMP),
	BLINK_LEGS(PartKind.LEG, Ability.BLINK),
	SPRINTER_LEGS(PartKind.LEG, Ability.NONE, eff(StatusEffects.SPEED, 1)),
	HOVER_LEGS(PartKind.LEG, Ability.HOVER);

	public final PartKind kind;
	public final Ability ability;
	public final PassiveEffect[] effects;

	Implant(PartKind kind, Ability ability, PassiveEffect... effects) {
		this.kind = kind;
		this.ability = ability;
		this.effects = effects;
	}

	private static PassiveEffect eff(RegistryEntry<StatusEffect> effect, int amplifier) {
		return new PassiveEffect(effect, amplifier);
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	public MutableText displayName() {
		return Text.translatable("item.bodymod." + id());
	}

	/** Отменяет ли имплант урон от падения. */
	public boolean negatesFall() {
		return this == SPRING_LEGS || this == ROCKET_LEGS || this == STOMP_LEGS;
	}

	public static Implant byName(String name) {
		try {
			return valueOf(name);
		} catch (IllegalArgumentException e) {
			return null;
		}
	}
}
