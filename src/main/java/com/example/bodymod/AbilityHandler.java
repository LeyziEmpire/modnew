package com.example.bodymod;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

/** Серверная логика активных способностей. */
public final class AbilityHandler {
	private static final Map<String, Long> COOLDOWNS = new HashMap<>();

	private AbilityHandler() {
	}

	public static void clear() {
		COOLDOWNS.clear();
	}

	public static void handle(ServerPlayerEntity player, int group, boolean first) {
		if (player.isSpectator() || !player.isAlive()) {
			return;
		}
		BodySlot slot = switch (group) {
			case 0 -> BodySlot.RIGHT_ARM;
			case 1 -> BodySlot.LEFT_ARM;
			case 2 -> legSlotWithAbility(player);
			default -> null;
		};
		if (slot == null) {
			return;
		}
		Implant implant = BodyData.get(player, slot);
		if (implant == null || implant.ability == Ability.NONE) {
			return;
		}
		Ability ability = implant.ability;
		if (!first && !ability.holdable) {
			return;
		}

		ServerWorld world = (ServerWorld) player.getWorld();
		long now = world.getTime();
		String key = player.getUuidAsString() + ":" + slot.name();
		if (COOLDOWNS.getOrDefault(key, 0L) > now) {
			return;
		}
		COOLDOWNS.put(key, now + ability.cooldown);

		switch (ability) {
			case PISTOL -> pistol(player, world);
			case GRAVITY -> gravity(player, world);
			case PORTAL -> PortalManager.shoot(player, world);
			case FLAME -> flame(player, world);
			case BLADE -> blade(player, world);
			case DASH -> dash(player, world);
			case ROCKET -> rocket(player, world);
			default -> {
			}
		}
	}

	private static BodySlot legSlotWithAbility(ServerPlayerEntity player) {
		for (BodySlot s : new BodySlot[] { BodySlot.RIGHT_LEG, BodySlot.LEFT_LEG }) {
			Implant i = BodyData.get(player, s);
			if (i != null && i.ability != Ability.NONE) {
				return s;
			}
		}
		return null;
	}

	/** Толкнуть сущность (с отправкой пакета игроку). */
	public static void push(Entity entity, Vec3d velocity) {
		entity.setVelocity(velocity);
		entity.velocityModified = true;
		if (entity instanceof ServerPlayerEntity sp) {
			sp.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(sp));
		}
	}

	private static void sound(ServerWorld world, ServerPlayerEntity p, SoundEvent ev, float pitch) {
		world.playSound(null, p.getX(), p.getY(), p.getZ(), ev, SoundCategory.PLAYERS, 1.0f, pitch);
	}

	// ---------------- Пистолет ----------------
	private static void pistol(ServerPlayerEntity player, ServerWorld world) {
		Vec3d start = player.getEyePos();
		Vec3d dir = player.getRotationVec(1.0f);
		double range = 48;
		Vec3d end = start.add(dir.multiply(range));

		BlockHitResult block = world.raycast(new RaycastContext(start, end,
				RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, player));
		Vec3d limit = block.getType() == HitResult.Type.MISS ? end : block.getPos();

		EntityHitResult hit = ProjectileUtil.raycast(player, start, limit,
				player.getBoundingBox().stretch(dir.multiply(range)).expand(1.0),
				e -> !e.isSpectator() && e.canHit(), start.squaredDistanceTo(limit));

		Vec3d impact = limit;
		if (hit != null) {
			impact = hit.getPos();
			hit.getEntity().damage(world.getDamageSources().playerAttack(player), 7.0f);
		}

		double dist = start.distanceTo(impact);
		for (double d = 1.0; d < dist; d += 0.75) {
			Vec3d p = start.add(dir.multiply(d));
			world.spawnParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 1, 0, 0, 0, 0);
		}
		world.spawnParticles(ParticleTypes.CRIT, impact.x, impact.y, impact.z, 6, 0.1, 0.1, 0.1, 0.1);
		sound(world, player, SoundEvents.ENTITY_FIREWORK_ROCKET_BLAST, 1.6f);
	}

	// ---------------- Гравитационная пушка ----------------
	private static void gravity(ServerPlayerEntity player, ServerWorld world) {
		Vec3d eye = player.getEyePos();
		Vec3d dir = player.getRotationVec(1.0f);
		boolean pull = player.isSneaking();
		Box box = player.getBoundingBox().stretch(dir.multiply(14)).expand(4);

		for (Entity e : world.getOtherEntities(player, box, x -> !x.isSpectator())) {
			Vec3d to = e.getPos().add(0, e.getHeight() / 2.0, 0).subtract(eye);
			double dist = to.length();
			if (dist > 14 || dist < 0.01) {
				continue;
			}
			if (to.normalize().dotProduct(dir) < 0.75) {
				continue;
			}
			Vec3d v = pull
					? eye.subtract(e.getPos()).normalize().multiply(1.6).add(0, 0.2, 0)
					: dir.multiply(2.2).add(0, 0.35, 0);
			push(e, v);
			e.fallDistance = 0;
		}

		for (double d = 1.0; d < 12; d += 1.0) {
			Vec3d p = eye.add(dir.multiply(d)).add(0, -0.3, 0);
			world.spawnParticles(ParticleTypes.REVERSE_PORTAL, p.x, p.y, p.z, 3, 0.2, 0.2, 0.2, 0.02);
		}
		sound(world, player, SoundEvents.ENTITY_ENDER_DRAGON_FLAP, pull ? 1.6f : 0.7f);
	}

	// ---------------- Огнемёт ----------------
	private static void flame(ServerPlayerEntity player, ServerWorld world) {
		Vec3d eye = player.getEyePos();
		Vec3d dir = player.getRotationVec(1.0f);
		double range = 7;

		for (double d = 0.8; d <= range; d += 0.7) {
			Vec3d p = eye.add(dir.multiply(d)).add(0, -0.3, 0);
			double spread = 0.05 + d * 0.04;
			world.spawnParticles(ParticleTypes.FLAME, p.x, p.y, p.z, 2, spread, spread, spread, 0.01);
		}

		Box box = player.getBoundingBox().stretch(dir.multiply(range)).expand(2);
		for (Entity e : world.getOtherEntities(player, box, x -> x instanceof LivingEntity && !x.isSpectator())) {
			Vec3d to = e.getPos().add(0, e.getHeight() / 2.0, 0).subtract(eye);
			if (to.length() > range || to.normalize().dotProduct(dir) < 0.85) {
				continue;
			}
			e.setOnFireFor(6);
			e.damage(world.getDamageSources().playerAttack(player), 1.5f);
		}
		sound(world, player, SoundEvents.ENTITY_BLAZE_SHOOT, 1.2f);
	}

	// ---------------- Лезвие ----------------
	private static void blade(ServerPlayerEntity player, ServerWorld world) {
		Vec3d eye = player.getEyePos();
		Vec3d dir = player.getRotationVec(1.0f);

		for (Entity e : world.getOtherEntities(player, player.getBoundingBox().expand(3.5),
				x -> x instanceof LivingEntity && !x.isSpectator())) {
			Vec3d to = e.getPos().add(0, e.getHeight() / 2.0, 0).subtract(eye);
			if (to.length() > 4.0 || to.normalize().dotProduct(dir) < 0.3) {
				continue;
			}
			e.damage(world.getDamageSources().playerAttack(player), 9.0f);
			push(e, new Vec3d(dir.x, 0.25, dir.z).multiply(0.6));
		}
		Vec3d at = eye.add(dir.multiply(1.8));
		world.spawnParticles(ParticleTypes.SWEEP_ATTACK, at.x, at.y - 0.3, at.z, 1, 0, 0, 0, 0);
		sound(world, player, SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, 1.0f);
	}

	// ---------------- Рывок ----------------
	private static void dash(ServerPlayerEntity player, ServerWorld world) {
		Vec3d dir = player.getRotationVec(1.0f);
		Vec3d h = new Vec3d(dir.x, 0, dir.z);
		if (h.length() < 0.01) {
			return;
		}
		h = h.normalize().multiply(1.9);
		push(player, new Vec3d(h.x, Math.max(0.15, player.getVelocity().y), h.z));
		world.spawnParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 0.2, player.getZ(), 10, 0.3, 0.1, 0.3, 0.05);
		sound(world, player, SoundEvents.ENTITY_PLAYER_ATTACK_KNOCKBACK, 1.0f);
	}

	// ---------------- Ракетные ноги ----------------
	private static void rocket(ServerPlayerEntity player, ServerWorld world) {
		Vec3d v = player.getVelocity();
		push(player, new Vec3d(v.x * 0.5, 1.4, v.z * 0.5));
		player.fallDistance = 0;
		world.spawnParticles(ParticleTypes.FLAME, player.getX(), player.getY(), player.getZ(), 25, 0.25, 0.05, 0.25, 0.08);
		world.spawnParticles(ParticleTypes.SMOKE, player.getX(), player.getY(), player.getZ(), 10, 0.25, 0.05, 0.25, 0.05);
		sound(world, player, SoundEvents.ENTITY_FIREWORK_ROCKET_LAUNCH, 1.0f);
	}
}
