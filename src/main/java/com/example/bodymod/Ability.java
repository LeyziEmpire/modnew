package com.example.bodymod;

/** Активные способности (по нажатию клавиши). */
public enum Ability {
	NONE(0, false),
	// руки
	PISTOL(8, true),
	GRAVITY(20, false),
	PORTAL(12, false),
	FLAME(4, true),
	BLADE(12, false),
	GRAPPLE(20, false),
	LIGHTNING(60, false),
	FREEZE(6, true),
	GRENADE(40, false),
	MEDIC(200, false),
	// ноги
	DASH(30, false),
	ROCKET(50, false),
	STOMP(80, false),
	BLINK(40, false),
	// голова
	SONAR(200, false),
	// торс
	OVERDRIVE(600, false),
	SHOCKWAVE(120, false),
	EMP(160, false),
	ADRENALINE(500, false),
	// позвоночник
	SANDEVISTAN(600, false),
	APOGEUS(500, false),
	// новые
	OPTIC(300, false),
	RAILGUN(50, false),
	SHIELD(300, false),
	TOXIN(8, true),
	HOVER(100, false);

	/** Перезарядка в тиках. */
	public final int cooldown;
	/** Срабатывает ли при удержании клавиши. */
	public final boolean holdable;

	Ability(int cooldown, boolean holdable) {
		this.cooldown = cooldown;
		this.holdable = holdable;
	}
}
