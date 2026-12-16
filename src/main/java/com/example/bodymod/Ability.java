package com.example.bodymod;

/** Активные способности (по нажатию клавиши). */
public enum Ability {
	NONE(0, false),
	PISTOL(8, true),
	GRAVITY(20, false),
	PORTAL(12, false),
	FLAME(4, true),
	BLADE(12, false),
	DASH(30, false),
	ROCKET(50, false);

	/** Перезарядка в тиках. */
	public final int cooldown;
	/** Срабатывает ли при удержании клавиши. */
	public final boolean holdable;

	Ability(int cooldown, boolean holdable) {
		this.cooldown = cooldown;
		this.holdable = holdable;
	}
}
