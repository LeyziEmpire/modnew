package com.example.bodymod;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.TntEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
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
	/** Номер группы (клавиши) -> слот тела. Порядок совпадает с клавишами на клиенте. */
	public static final BodySlot[] GROUP_SLOTS = {
			BodySlot.RIGHT_ARM, BodySlot.LEFT_ARM, BodySlot.RIGHT_LEG,
			BodySlot.LEFT_LEG, BodySlot.HEAD, BodySlot.TORSO, BodySlot.SPINE };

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
		if (group < 0 || group >= GROUP_SLOTS.length) {
			return;
		}
		BodySlot slot = GROUP_SLOTS[group];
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
			case GRAPPLE -> grapple(player, world);
			case LIGHTNING -> lightning(player, world);
			case FREEZE -> freeze(player, world);
			case GRENADE -> grenade(player, world);
			case MEDIC -> medic(player, world);
			case DASH -> dash(player, world);
			case ROCKET -> rocket(player, world);
			case STOMP -> blast(player, world, 5.0, 5.0f, 1.2);
			case BLINK -> blink(player, world);
			case SONAR -> sonar(player, world);
			case OVERDRIVE -> overdrive(player, world);
			case SHOCKWAVE -> blast(player, world, 6.0, 6.0f, 1.6);
			case SANDEVISTAN -> SandevistanManager.activate(player, 160, 20);
			case APOGEUS -> SandevistanManager.activate(player, 240, 30);
			case OPTIC -> optic(player, world);
			case EMP -> emp(player, world);
			case ADRENALINE -> adrenaline(player, world);
			case RAILGUN -> railgun(player, world);
			case SHIELD -> shield(player, world);
			case TOXIN -> toxin(player, world);
			case HOVER -> hover(player, world);
			default -> {
			}
		}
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

	/** Точка, в которую целится игрок (сущность или блок), либо null. */
	private static Vec3d aimPoint(ServerPlayerEntity player, ServerWorld world, double range) {
		Vec3d start = player.getEyePos();
		Vec3d dir = player.getRotationVec(1.0f);
		Vec3d end = start.add(dir.multiply(range));
		BlockHitResult block = world.raycast(new RaycastContext(start, end,
				RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, player));
		boolean hitBlock = block.getType() != HitResult.Type.MISS;
		Vec3d limit = hitBlock ? block.getPos() : end;
		EntityHitResult eh = ProjectileUtil.raycast(player, start, limit,
				player.getBoundingBox().stretch(dir.multiply(range)).expand(1.0),
				e -> !e.isSpectator() && e.canHit(), start.squaredDistanceTo(limit));
		if (eh != null) {
			return eh.getPos();
		}
		return hitBlock ? block.getPos() : null;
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

	// ---------------- Ледяной луч ----------------
	private static void freeze(ServerPlayerEntity player, ServerWorld world) {
		Vec3d eye = player.getEyePos();
		Vec3d dir = player.getRotationVec(1.0f);
		double range = 12;

		for (double d = 0.8; d <= range; d += 0.8) {
			Vec3d p = eye.add(dir.multiply(d)).add(0, -0.3, 0);
			double spread = 0.03 + d * 0.025;
			world.spawnParticles(ParticleTypes.SNOWFLAKE, p.x, p.y, p.z, 2, spread, spread, spread, 0.01);
		}

		Box box = player.getBoundingBox().stretch(dir.multiply(range)).expand(2);
		for (Entity e : world.getOtherEntities(player, box, x -> x instanceof LivingEntity && !x.isSpectator())) {
			Vec3d to = e.getPos().add(0, e.getHeight() / 2.0, 0).subtract(eye);
			if (to.length() > range || to.normalize().dotProduct(dir) < 0.92) {
				continue;
			}
			LivingEntity living = (LivingEntity) e;
			living.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 80, 3));
			living.damage(world.getDamageSources().playerAttack(player), 1.0f);
		}
		sound(world, player, SoundEvents.BLOCK_GLASS_BREAK, 1.8f);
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

	// ---------------- Крюк-кошка ----------------
	private static void grapple(ServerPlayerEntity player, ServerWorld world) {
		Vec3d target = aimPoint(player, world, 40);
		if (target == null) {
			return;
		}
		Vec3d from = player.getPos().add(0, 1.0, 0);
		Vec3d to = target.subtract(from);
		double dist = to.length();
		if (dist < 1.5) {
			return;
		}
		Vec3d v = to.normalize().multiply(Math.min(2.4, 0.9 + dist * 0.06)).add(0, 0.25, 0);
		push(player, v);
		player.fallDistance = 0;

		Vec3d eye = player.getEyePos();
		Vec3d line = target.subtract(eye);
		double len = line.length();
		Vec3d step = line.normalize();
		for (double d = 1.0; d < len; d += 1.0) {
			Vec3d p = eye.add(step.multiply(d));
			world.spawnParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 1, 0, 0, 0, 0);
		}
		sound(world, player, SoundEvents.ENTITY_FISHING_BOBBER_THROW, 0.8f);
	}

	// ---------------- Молния ----------------
	private static void lightning(ServerPlayerEntity player, ServerWorld world) {
		Vec3d target = aimPoint(player, world, 40);
		if (target == null) {
			return;
		}
		LightningEntity bolt = EntityType.LIGHTNING_BOLT.create(world);
		if (bolt != null) {
			bolt.refreshPositionAfterTeleport(target);
			bolt.setChanneler(player);
			world.spawnEntity(bolt);
		}
	}

	// ---------------- Граната ----------------
	private static void grenade(ServerPlayerEntity player, ServerWorld world) {
		Vec3d eye = player.getEyePos();
		Vec3d dir = player.getRotationVec(1.0f);
		TntEntity tnt = new TntEntity(world, eye.x, eye.y - 0.2, eye.z, player);
		tnt.setFuse(30);
		tnt.setVelocity(dir.multiply(1.6).add(0, 0.15, 0));
		world.spawnEntity(tnt);
		sound(world, player, SoundEvents.ENTITY_SNOWBALL_THROW, 0.7f);
	}

	// ---------------- Лечение ----------------
	private static void medic(ServerPlayerEntity player, ServerWorld world) {
		player.heal(8.0f);
		player.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 100, 1));
		world.spawnParticles(ParticleTypes.HEART, player.getX(), player.getY() + 1.2, player.getZ(), 8, 0.4, 0.4, 0.4, 0.05);
		sound(world, player, SoundEvents.ENTITY_PLAYER_LEVELUP, 1.4f);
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

	// ---------------- Блинк ----------------
	private static void blink(ServerPlayerEntity player, ServerWorld world) {
		Vec3d start = player.getPos();
		Vec3d dir = player.getRotationVec(1.0f);
		EntityDimensions dims = player.getDimensions(player.getPose());
		for (double d = 12; d >= 2; d -= 1) {
			Vec3d t = start.add(dir.multiply(d));
			if (!world.isSpaceEmpty(player, dims.getBoxAt(t.x, t.y, t.z))) {
				continue;
			}
			world.spawnParticles(ParticleTypes.REVERSE_PORTAL, start.x, start.y + 1, start.z, 30, 0.3, 0.6, 0.3, 0.1);
			player.networkHandler.requestTeleport(t.x, t.y, t.z, player.getYaw(), player.getPitch());
			player.fallDistance = 0;
			world.spawnParticles(ParticleTypes.REVERSE_PORTAL, t.x, t.y + 1, t.z, 30, 0.3, 0.6, 0.3, 0.1);
			world.playSound(null, t.x, t.y, t.z, SoundEvents.ENTITY_ENDERMAN_TELEPORT, SoundCategory.PLAYERS, 1.0f, 1.4f);
			return;
		}
	}

	// ---------------- Ударная волна (торс и ноги-топтуны) ----------------
	private static void blast(ServerPlayerEntity player, ServerWorld world, double radius, float damage, double strength) {
		for (LivingEntity e : world.getEntitiesByClass(LivingEntity.class, player.getBoundingBox().expand(radius),
				x -> x != player && x.isAlive() && !x.isSpectator())) {
			if (e.squaredDistanceTo(player) > radius * radius) {
				continue;
			}
			Vec3d away = e.getPos().subtract(player.getPos());
			Vec3d h = new Vec3d(away.x, 0, away.z);
			h = h.lengthSquared() < 0.01 ? Vec3d.ZERO : h.normalize();
			e.damage(world.getDamageSources().playerAttack(player), damage);
			push(e, h.multiply(strength).add(0, 0.6, 0));
		}
		for (int r = 1; r <= (int) radius; r++) {
			for (int i = 0; i < 16; i++) {
				double a = 2 * Math.PI * i / 16;
				world.spawnParticles(ParticleTypes.CLOUD,
						player.getX() + Math.cos(a) * r, player.getY() + 0.2, player.getZ() + Math.sin(a) * r,
						1, 0.1, 0.05, 0.1, 0.02);
			}
		}
		world.spawnParticles(ParticleTypes.EXPLOSION, player.getX(), player.getY() + 0.5, player.getZ(), 3, 0.8, 0.2, 0.8, 0);
		sound(world, player, SoundEvents.BLOCK_ANVIL_LAND, 0.6f);
	}

	// ---------------- Сонар ----------------
	private static void sonar(ServerPlayerEntity player, ServerWorld world) {
		for (LivingEntity e : world.getEntitiesByClass(LivingEntity.class, player.getBoundingBox().expand(24),
				x -> x != player && x.isAlive() && !x.isSpectator())) {
			if (e.squaredDistanceTo(player) <= 24 * 24) {
				e.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, 160, 0, false, false, false));
			}
		}
		for (int i = 0; i < 40; i++) {
			double a = 2 * Math.PI * i / 40;
			world.spawnParticles(ParticleTypes.END_ROD,
					player.getX() + Math.cos(a) * 3, player.getY() + 1.0, player.getZ() + Math.sin(a) * 3,
					1, 0, 0, 0, 0.02);
		}
		sound(world, player, SoundEvents.BLOCK_BEACON_ACTIVATE, 1.6f);
	}

	// ---------------- Оптический камуфляж ----------------
	private static void optic(ServerPlayerEntity player, ServerWorld world) {
		player.addStatusEffect(new StatusEffectInstance(StatusEffects.INVISIBILITY, 200, 0, false, false, true));
		world.spawnParticles(ParticleTypes.SMOKE, player.getX(), player.getY() + 1.0, player.getZ(), 25, 0.3, 0.7, 0.3, 0.02);
		sound(world, player, SoundEvents.BLOCK_BEACON_DEACTIVATE, 1.6f);
	}

	// ---------------- ЭМИ ----------------
	private static void emp(ServerPlayerEntity player, ServerWorld world) {
		double radius = 10;
		for (LivingEntity e : world.getEntitiesByClass(LivingEntity.class, player.getBoundingBox().expand(radius),
				x -> x != player && x.isAlive() && !x.isSpectator())) {
			if (e.squaredDistanceTo(player) > radius * radius) {
				continue;
			}
			e.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 120, 1));
			e.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 120, 2));
			e.damage(world.getDamageSources().playerAttack(player), 2.0f);
		}
		for (int i = 0; i < 48; i++) {
			double a = 2 * Math.PI * i / 48;
			for (int r = 2; r <= 10; r += 4) {
				world.spawnParticles(ParticleTypes.ELECTRIC_SPARK,
						player.getX() + Math.cos(a) * r, player.getY() + 1.0, player.getZ() + Math.sin(a) * r,
						1, 0.1, 0.3, 0.1, 0.05);
			}
		}
		sound(world, player, SoundEvents.BLOCK_BEACON_POWER_SELECT, 0.6f);
	}

	// ---------------- Адреналин ----------------
	private static void adrenaline(ServerPlayerEntity player, ServerWorld world) {
		player.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 160, 1));
		player.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 160, 1));
		player.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 400, 0));
		world.spawnParticles(ParticleTypes.HEART, player.getX(), player.getY() + 1.2, player.getZ(), 10, 0.4, 0.5, 0.4, 0.05);
		sound(world, player, SoundEvents.ENTITY_PLAYER_LEVELUP, 0.7f);
	}

	// ---------------- Рельсотрон (пробивает всё) ----------------
	private static void railgun(ServerPlayerEntity player, ServerWorld world) {
		Vec3d start = player.getEyePos();
		Vec3d dir = player.getRotationVec(1.0f);
		double range = 64;
		Vec3d end = start.add(dir.multiply(range));
		BlockHitResult block = world.raycast(new RaycastContext(start, end,
				RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, player));
		Vec3d limit = block.getType() == HitResult.Type.MISS ? end : block.getPos();

		Box box = player.getBoundingBox().stretch(dir.multiply(range)).expand(1.0);
		for (Entity e : world.getOtherEntities(player, box, x -> !x.isSpectator() && x.canHit())) {
			if (e.getBoundingBox().expand(e.getTargetingMargin()).raycast(start, limit).isPresent()) {
				e.damage(world.getDamageSources().playerAttack(player), 14.0f);
			}
		}

		double dist = start.distanceTo(limit);
		for (double d = 1.0; d < dist; d += 0.5) {
			Vec3d p = start.add(dir.multiply(d));
			world.spawnParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 1, 0, 0, 0, 0);
			world.spawnParticles(ParticleTypes.ELECTRIC_SPARK, p.x, p.y, p.z, 1, 0.05, 0.05, 0.05, 0.02);
		}
		sound(world, player, SoundEvents.ENTITY_FIREWORK_ROCKET_BLAST, 0.6f);
	}

	// ---------------- Щит ----------------
	private static void shield(ServerPlayerEntity player, ServerWorld world) {
		player.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 200, 1));
		player.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 100, 2));
		world.spawnParticles(ParticleTypes.ENCHANTED_HIT, player.getX(), player.getY() + 1.0, player.getZ(), 30, 0.5, 0.8, 0.5, 0.1);
		sound(world, player, SoundEvents.BLOCK_BEACON_POWER_SELECT, 1.4f);
	}

	// ---------------- Токсичное облако ----------------
	private static void toxin(ServerPlayerEntity player, ServerWorld world) {
		Vec3d eye = player.getEyePos();
		Vec3d dir = player.getRotationVec(1.0f);
		double range = 8;

		for (double d = 0.8; d <= range; d += 0.8) {
			Vec3d p = eye.add(dir.multiply(d)).add(0, -0.3, 0);
			double spread = 0.05 + d * 0.05;
			world.spawnParticles(ParticleTypes.COMPOSTER, p.x, p.y, p.z, 2, spread, spread, spread, 0.01);
		}
		Box box = player.getBoundingBox().stretch(dir.multiply(range)).expand(2);
		for (Entity e : world.getOtherEntities(player, box, x -> x instanceof LivingEntity && !x.isSpectator())) {
			Vec3d to = e.getPos().add(0, e.getHeight() / 2.0, 0).subtract(eye);
			if (to.length() > range || to.normalize().dotProduct(dir) < 0.88) {
				continue;
			}
			((LivingEntity) e).addStatusEffect(new StatusEffectInstance(StatusEffects.POISON, 100, 1));
		}
		sound(world, player, SoundEvents.ENTITY_SLIME_SQUISH, 0.8f);
	}

	// ---------------- Ховер-прыжок ----------------
	private static void hover(ServerPlayerEntity player, ServerWorld world) {
		Vec3d v = player.getVelocity();
		push(player, new Vec3d(v.x * 0.3, 0.75, v.z * 0.3));
		player.fallDistance = 0;
		player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, 100, 0, false, false, true));
		world.spawnParticles(ParticleTypes.CLOUD, player.getX(), player.getY(), player.getZ(), 15, 0.3, 0.05, 0.3, 0.05);
		sound(world, player, SoundEvents.ENTITY_PLAYER_ATTACK_KNOCKBACK, 0.7f);
	}

	// ---------------- Форсаж ----------------
	private static void overdrive(ServerPlayerEntity player, ServerWorld world) {
		player.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 200, 1));
		player.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 200, 0));
		world.spawnParticles(ParticleTypes.ELECTRIC_SPARK, player.getX(), player.getY() + 1.0, player.getZ(), 30, 0.4, 0.8, 0.4, 0.1);
		sound(world, player, SoundEvents.BLOCK_BEACON_POWER_SELECT, 1.2f);
	}
}
