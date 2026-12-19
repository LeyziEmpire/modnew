package com.example.bodymod;

import java.util.Locale;

import net.minecraft.text.MutableText;
import net.minecraft.text.Text;

/** Какой тип части тела заменяет имплант. */
public enum PartKind {
	HEAD, TORSO, SPINE, ARM, LEG;

	public MutableText displayName() {
		return Text.translatable("bodymod.kind." + name().toLowerCase(Locale.ROOT));
	}
}
