package com.example.domainmod.entity;

import com.example.domainmod.domain.DomainManager;
import com.example.domainmod.registry.ModEntities;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.List;

public class FugaArrowEntity extends ProjectileEntity {

    private static final TrackedData<Boolean> DATA_DOMAIN_BOOSTED =
            DataTracker.registerData(FugaArrowEntity.class, TrackedDataHandlerRegistry.BOOLEAN);

    private static final int MAX_LIFETIME_TICKS = 80;
    private static final boolean DESTROY_TERRAIN = false; // Aman untuk block rollback Domain

    private boolean detonated = false;

    public FugaArrowEntity(EntityType<? extends FugaArrowEntity> type, World world) {
        super(type, world);
    }

    public FugaArrowEntity(World world, LivingEntity owner, boolean domainBoosted) {
        this(ModEntities.FUGA_ARROW, world);
        this.setOwner(owner);
        this.dataTracker.set(DATA_DOMAIN_BOOSTED, domainBoosted);
        Vec3d eye = owner.getEyePos();
        Vec3d look = owner.getRotationVector();
        this.setPosition(eye.x + look.x * 1.2D, eye.y - 0.15D + look.y * 1.2D, eye.z + look.z * 1.2D);
        this.setVelocity(look.x, look.y, look.z, 2.6F, 0.0F);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        builder.add(DATA_DOMAIN_BOOSTED, false);
    }

    public boolean isDomainBoosted() {
        return this.dataTracker.get(DATA_DOMAIN_BOOSTED);
    }

    @Override
    public void tick() {
        super.tick();

        if (!this.getEntityWorld().isClient() && this.age >= MAX_LIFETIME_TICKS) {
            detonate();
            return;
        }

        Vec3d motion = this.getVelocity();
        double horiz = motion.horizontalLength();
        this.setYaw((float) (MathHelper.atan2(motion.x, motion.z) * (180.0D / Math.PI)));
        this.setPitch((float) (MathHelper.atan2(motion.y, horiz) * (180.0D / Math.PI)));
        if (this.age == 1) {
            this.lastYaw = this.getYaw();
            this.lastPitch = this.getPitch();
        }

        HitResult hitResult = ProjectileUtil.getCollision(this, this::canHit);
        if (hitResult.getType() != HitResult.Type.MISS) {
            this.onCollision(hitResult);
            if (this.isRemoved()) return;
        }

        if (this.getEntityWorld() instanceof ServerWorld serverWorld) {
            DustParticleEffect coreGold = new DustParticleEffect(0xFFA614, 1.9F);
            DustParticleEffect outerRed = new DustParticleEffect(0xF22905, 2.3F);
            serverWorld.spawnParticles(ParticleTypes.FLAME, this.getX(), this.getY(), this.getZ(), 8, 0.25D, 0.25D, 0.25D, 0.04D);
            serverWorld.spawnParticles(coreGold, this.getX(), this.getY(), this.getZ(), 6, 0.2D, 0.2D, 0.2D, 0.01D);
            serverWorld.spawnParticles(outerRed, this.getX(), this.getY(), this.getZ(), 5, 0.35D, 0.35D, 0.35D, 0.02D);
        }

        this.setPosition(this.getX() + motion.x, this.getY() + motion.y, this.getZ() + motion.z);
    }

    @Override
    protected boolean canHit(Entity target) {
        return super.canHit(target) && target != this.getOwner();
    }

    @Override
    protected void onCollision(HitResult hitResult) {
        super.onCollision(hitResult);
        if (!this.getEntityWorld().isClient()) {
            if (hitResult instanceof EntityHitResult entityHit && entityHit.getEntity() == this.getOwner()) {
                return;
            }
            detonate();
        }
    }

    private void detonate() {
        if (this.detonated) return;
        this.detonated = true;

        if (!(this.getEntityWorld() instanceof ServerWorld serverWorld)) {
            this.discard();
            return;
        }

        boolean boosted = this.isDomainBoosted() || DomainManager.isInsideAnyDomain(serverWorld, this.getBlockPos());
        double radius = boosted ? 18.0D : 10.0D;
        float maxDamage = boosted ? 450.0F : 250.0F;
        Entity owner = this.getOwner();

        double cx = this.getX();
        double cy = this.getY();
        double cz = this.getZ();

        serverWorld.playSound(null, cx, cy, cz, SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.PLAYERS, 4.0F, 0.45F);
        serverWorld.playSound(null, cx, cy, cz, SoundEvents.ENTITY_WARDEN_SONIC_BOOM, SoundCategory.PLAYERS, 2.8F, 0.6F);
        serverWorld.playSound(null, cx, cy, cz, SoundEvents.ENTITY_ENDER_DRAGON_GROWL, SoundCategory.PLAYERS, 2.2F, 0.55F);

        DustParticleEffect flameCore = new DustParticleEffect(0xFFD940, 3.0F);
        DustParticleEffect crimsonFlame = new DustParticleEffect(0xFF3805, 3.5F);
        int pillarHeight = boosted ? 24 : 16;

        for (int h = 0; h < pillarHeight; h += 2) {
            double spread = boosted ? 3.8D : 2.2D;
            serverWorld.spawnParticles(ParticleTypes.FLAME, cx, cy + h, cz, 26, spread, 1.0D, spread, 0.18D);
            serverWorld.spawnParticles(flameCore, cx, cy + h, cz, 18, spread * 0.7D, 1.0D, spread * 0.7D, 0.04D);
            serverWorld.spawnParticles(crimsonFlame, cx, cy + h, cz, 14, spread * 1.1D, 1.0D, spread * 1.1D, 0.05D);
            if (h % 4 == 0) {
                serverWorld.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, cx, cy + h, cz, 2, 1.5D, 0.5D, 1.5D, 0.0D);
            }
        }

        int ringPoints = 48;
        for (int i = 0; i < ringPoints; i++) {
            double ang = (2.0D * Math.PI * i) / ringPoints;
            double rx = cx + Math.cos(ang) * radius * 0.75D;
            double rz = cz + Math.sin(ang) * radius * 0.75D;
            serverWorld.spawnParticles(ParticleTypes.LAVA, rx, cy + 0.4D, rz, 2, 0.2D, 0.3D, 0.2D, 0.1D);
            serverWorld.spawnParticles(crimsonFlame, rx, cy + 0.8D, rz, 3, 0.3D, 0.5D, 0.3D, 0.05D);
        }

        if (DESTROY_TERRAIN) {
            serverWorld.createExplosion(this, cx, cy, cz, (float) (radius * 0.45D), true, World.ExplosionSourceType.TNT);
        }

        DamageSource source = serverWorld.getDamageSources().explosion(this, owner);
        Box area = this.getBoundingBox().expand(radius, radius * 0.75D, radius);
        List<LivingEntity> targets = serverWorld.getEntitiesByClass(LivingEntity.class, area, e -> e != owner);

        for (LivingEntity target : targets) {
            double dist = target.distanceTo(this);
            if (dist > radius) continue;

            float falloff = MathHelper.clamp((float) (1.0D - (dist / radius) * 0.65D), 0.35F, 1.0F);
            float damage = maxDamage * falloff;

            target.setOnFireFor(boosted ? 15.0F : 10.0F);
            if (target instanceof MahoragaEntity mahoraga) {
                mahoraga.hurtFugaBurst(serverWorld, source, damage, boosted);
            } else {
                target.damage(serverWorld, source, damage);
            }

            Vec3d knock = target.getEntityPos().subtract(cx, cy, cz).normalize();
            target.addVelocity(knock.x * 1.9D, 0.75D, knock.z * 1.9D);
            target.velocityModified = true;
        }

        this.discard();
    }

    @Override
    protected void writeCustomData(WriteView view) {
        super.writeCustomData(view);
        view.putBoolean("DomainBoosted", isDomainBoosted());
    }

    @Override
    protected void readCustomData(ReadView view) {
        super.readCustomData(view);
        this.dataTracker.set(DATA_DOMAIN_BOOSTED, view.getBoolean("DomainBoosted", false));
    }
}
