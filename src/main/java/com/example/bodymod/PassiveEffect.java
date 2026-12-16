package com.example.bodymod;

import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.registry.entry.RegistryEntry;

/** Пассивный бафф импланта. */
public record PassiveEffect(RegistryEntry<StatusEffect> effect, int amplifier) {
}
