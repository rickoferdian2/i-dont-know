package com.example.domainmod.entity;

import com.example.domainmod.domain.DomainManager;
import com.example.domainmod.domain.DomainType;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.entity.ai.goal.RevengeGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.boss.ServerBossBar;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.particle.SimpleParticleType;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class MahoragaEntity extends HostileEntity {

    // === KONSTANTA BOSS VS 1/4 KEKUATAN MEGUMI ===
    public static final int SUMMON_DURATION = 90; // 4.5 detik
    public static final double BOSS_MAX_HEALTH = 400.0D;
    public static final double BOSS_ATTACK_DAMAGE = 24.0D;
    public static final double BOSS_ARMOR = 12.0D;

    // === TRACKED DATA (SINKRON SERVER <-> CLIENT) ===
    private static final TrackedData<Boolean> DATA_IS_SUMMONING =
            DataTracker.registerData(MahoragaEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private static final TrackedData<Integer> DATA_SUMMON_TICKS =
            DataTracker.registerData(MahoragaEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Boolean> DATA_IS_TAMED =
            DataTracker.registerData(MahoragaEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private static final TrackedData<String> DATA_OWNER_UUID =
            DataTracker.registerData(MahoragaEntity.class, TrackedDataHandlerRegistry.STRING);
    private static final TrackedData<Integer> DATA_SHIKIGAMI_LIFE =
            DataTracker.registerData(MahoragaEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Integer> DATA_WHEEL_CLICKS =
            DataTracker.registerData(MahoragaEntity.class, TrackedDataHandlerRegistry.INTEGER);

    private static final String[] ADAPT_CATEGORIES = {"melee", "projectile", "fire", "explosion", "magic", "domain"};

    private final Map<String, Integer> adaptationHits = new HashMap<>();
    private final Map<String, Integer> adaptationStages = new HashMap<>();

    private final ServerBossBar bossBar = new ServerBossBar(
            Text.literal("§6Mahoraga §7| Adaptasi: 0/6"),
            BossBar.Color.YELLOW,
            BossBar.Style.NOTCHED_10
    );

    private boolean hasPlayedSummon = false;
    private boolean isFugaBurst = false;
    private boolean fugaDomainBoosted = false;

    public MahoragaEntity(EntityType<? extends HostileEntity> entityType, World world) {
        super(entityType, world);
        this.experiencePoints = 120;
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return HostileEntity.createHostileAttributes()
                .add(EntityAttributes.MAX_HEALTH, BOSS_MAX_HEALTH)
                .add(EntityAttributes.ATTACK_DAMAGE, BOSS_ATTACK_DAMAGE)
                .add(EntityAttributes.ARMOR, BOSS_ARMOR)
                .add(EntityAttributes.MOVEMENT_SPEED, 0.34D)
                .add(EntityAttributes.KNOCKBACK_RESISTANCE, 0.85D)
                .add(EntityAttributes.FOLLOW_RANGE, 40.0D);
    }

    @Override
    protected void initGoals() {
        this.goalSelector.add(1, new MeleeAttackGoal(this, 1.25D, true));
        this.goalSelector.add(5, new WanderAroundFarGoal(this, 0.85D));
        this.goalSelector.add(6, new LookAtEntityGoal(this, PlayerEntity.class, 16.0F));
        this.goalSelector.add(7, new LookAroundGoal(this));

        this.targetSelector.add(1, new RevengeGoal(this) {
            @Override
            public boolean canStart() {
                if (MahoragaEntity.this.isTamedShikigami() && MahoragaEntity.this.getAttacker() != null) {
                    if (MahoragaEntity.this.isFriendlyToOwner(MahoragaEntity.this.getAttacker())) {
                        return false;
                    }
                }
                return super.canStart();
            }
        });
        this.targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, true,
                (entity, world) -> !this.isTamedShikigami()));
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(DATA_IS_SUMMONING, false);
        builder.add(DATA_SUMMON_TICKS, 0);
        builder.add(DATA_IS_TAMED, false);
        builder.add(DATA_OWNER_UUID, "");
        builder.add(DATA_SHIKIGAMI_LIFE, 0);
        builder.add(DATA_WHEEL_CLICKS, 0);
    }

    // === API ANIMASI & MODE SHIKIGAMI 1/4 ===
    public void startSummonAnimation() {
        this.hasPlayedSummon = true;
        this.dataTracker.set(DATA_IS_SUMMONING, true);
        this.dataTracker.set(DATA_SUMMON_TICKS, 0);
        this.setInvulnerable(true);
        this.getNavigation().stop();
        this.setTarget(null);
    }

    public boolean isSummoning() { return this.dataTracker.get(DATA_IS_SUMMONING); }
    public int getSummonTicks() { return this.dataTracker.get(DATA_SUMMON_TICKS); }
    public boolean isTamedShikigami() { return this.dataTracker.get(DATA_IS_TAMED); }
    public int getShikigamiLifeRemaining() { return this.dataTracker.get(DATA_SHIKIGAMI_LIFE); }
    public int getWheelClickCount() { return this.dataTracker.get(DATA_WHEEL_CLICKS); }

    @Nullable
    public UUID getOwnerUuid() {
        String raw = this.dataTracker.get(DATA_OWNER_UUID);
        if (raw == null || raw.isEmpty()) return null;
        try {
            return UUID.fromString(raw);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    public float getAdaptationPowerMultiplier() {
        return isTamedShikigami() ? 0.25F : 1.0F;
    }

    public void extendShikigamiLife(int extraTicks) {
        if (isTamedShikigami()) {
            int updated = Math.min(1800, this.dataTracker.get(DATA_SHIKIGAMI_LIFE) + extraTicks);
            this.dataTracker.set(DATA_SHIKIGAMI_LIFE, updated);
        }
    }

    public void setTamedBy(ServerPlayerEntity owner, int lifetimeTicks) {
        this.dataTracker.set(DATA_IS_TAMED, true);
        this.dataTracker.set(DATA_OWNER_UUID, owner.getUuid().toString());
        this.dataTracker.set(DATA_SHIKIGAMI_LIFE, lifetimeTicks);
        this.setPersistent();
        this.experiencePoints = 0;

        if (this.getAttributeInstance(EntityAttributes.MAX_HEALTH) != null) {
            this.getAttributeInstance(EntityAttributes.MAX_HEALTH).setBaseValue(BOSS_MAX_HEALTH * 0.25D);
        }
        if (this.getAttributeInstance(EntityAttributes.ATTACK_DAMAGE) != null) {
            this.getAttributeInstance(EntityAttributes.ATTACK_DAMAGE).setBaseValue(BOSS_ATTACK_DAMAGE * 0.25D);
        }
        if (this.getAttributeInstance(EntityAttributes.ARMOR) != null) {
            this.getAttributeInstance(EntityAttributes.ARMOR).setBaseValue(BOSS_ARMOR * 0.25D);
        }
        this.setHealth(this.getMaxHealth());
        this.setCustomName(Text.literal("§5Mahoraga §7(1/4)"));
        this.setCustomNameVisible(true);
        this.bossBar.clearPlayers();
        this.calculateDimensions();
    }

    // === SISTEM ADAPTASI 4 TAHAP & RODA DHARMA ===
    public boolean isAdaptedToDomain() {
        return adaptationStages.getOrDefault("domain", 0) >= 4;
    }

    public void recordDomainExposure() {
        if (this.getEntityWorld() instanceof ServerWorld serverWorld) {
            advanceAdaptation(serverWorld, "domain");
        }
    }

    private String categorizeDamage(DamageSource source) {
        if (source.isIn(DamageTypeTags.IS_EXPLOSION)) return "explosion";
        if (source.isIn(DamageTypeTags.IS_FIRE)) return "fire";
        if (source.isIn(DamageTypeTags.IS_PROJECTILE)) return "projectile";
        if (source.isIn(DamageTypeTags.BYPASSES_ARMOR) || source.isIn(DamageTypeTags.WITCH_RESISTANT_TO)) return "magic";
        return "melee";
    }

    private void advanceAdaptation(ServerWorld serverWorld, String category) {
        int currentStage = adaptationStages.getOrDefault(category, 0);
        if (currentStage >= 4) return;

        int hits = adaptationHits.getOrDefault(category, 0) + 1;
        adaptationHits.put(category, hits);

        // Naik tahap setiap 2 serangan/paparan pada kategori yang sama
        if (hits >= 2) {
            adaptationHits.put(category, 0);
            int nextStage = currentStage + 1;
            adaptationStages.put(category, nextStage);

            int totalClicks = this.dataTracker.get(DATA_WHEEL_CLICKS) + 1;
            this.dataTracker.set(DATA_WHEEL_CLICKS, totalClicks);

            serverWorld.playSound(null, this.getX(), this.getY() + 2.8D, this.getZ(),
                    SoundEvents.BLOCK_ANVIL_LAND, SoundCategory.HOSTILE, 1.3F, 1.55F);
            serverWorld.playSound(null, this.getX(), this.getY() + 2.8D, this.getZ(),
                    SoundEvents.BLOCK_BELL_RESONATE, SoundCategory.HOSTILE, 1.6F, 1.25F);

            DustParticleEffect ringColor = new DustParticleEffect(
                    isTamedShikigami() ? 0xA855F7 : 0xFFD23F, 1.6F);
            spawnParticleRing(serverWorld, this.getX(), this.getY() + 3.2D, this.getZ(),
                    1.3D, 16, ringColor, ParticleTypes.END_ROD);

            if (!isTamedShikigami()) {
                for (ServerPlayerEntity p : serverWorld.getPlayers()) {
                    if (p.squaredDistanceTo(this) <= 36.0D * 36.0D) {
                        String label = nextStage == 4 ? "§6[ADAPTASI SEMPURNA]" : "§e[Roda Berputar]";
                        p.sendMessage(Text.literal(label + " §fMahoraga beradaptasi terhadap §b"
                                + category.toUpperCase() + " §7(Tahap " + nextStage + "/4)"), true);
                    }
                }
            }
        }
    }

    private float getStageReductionBase(int stage) {
        return switch (stage) {
            case 1 -> 0.20F;
            case 2 -> 0.45F;
            case 3 -> 0.75F;
            case 4 -> 1.00F;
            default -> 0.0F;
        };
    }

    public boolean hurtFugaBurst(ServerWorld serverWorld, DamageSource source, float rawDamage, boolean domainBoosted) {
        this.isFugaBurst = true;
        this.fugaDomainBoosted = domainBoosted;
        try {
            return this.damage(serverWorld, source, rawDamage);
        } finally {
            this.isFugaBurst = false;
            this.fugaDomainBoosted = false;
        }
    }

    @Override
    public boolean damage(ServerWorld world, DamageSource source, float amount) {
        if (this.isSummoning() && !this.isFugaBurst) {
            return false;
        }

        // Anti friendly-fire dengan pemilik
        if (this.isTamedShikigami() && source.getAttacker() != null) {
            UUID ownerId = getOwnerUuid();
            if (ownerId != null && ownerId.equals(source.getAttacker().getUuid())) {
                return false;
            }
        }

        String category = categorizeDamage(source);
        int stage = adaptationStages.getOrDefault(category, 0);
        float mult = getAdaptationPowerMultiplier();

        float adjusted = amount;
        if (this.isFugaBurst) {
            // Fuga thermal burst menembus adaptasi api/ledakan
            if (stage >= 4) {
                adjusted = amount * (this.fugaDomainBoosted ? 0.65F : 0.45F);
            } else if (stage >= 1) {
                adjusted = amount * 0.90F;
            }
        } else if (stage > 0) {
            float reduction = Math.min(1.0F, getStageReductionBase(stage) * mult);
            if (stage >= 4) {
                this.heal(6.0F * mult);
            }
            adjusted = amount * (1.0F - reduction);
            if (adjusted <= 0.05F) {
                world.spawnParticles(ParticleTypes.ENCHANT, this.getX(), this.getY() + 1.5D, this.getZ(),
                        10, 0.5D, 0.8D, 0.5D, 0.1D);
                return false;
            }
        }

        boolean didHurt = super.damage(world, source, adjusted);
        if (didHurt && !this.isDead()) {
            advanceAdaptation(world, category);
        }
        return didHurt;
    }

    @Override
    public void tick() {
        super.tick();

        // Mainkan animasi muncul 1 kali jika dipanggil lewat Spawn Egg
        if (!this.getEntityWorld().isClient() && !this.hasPlayedSummon && this.age == 1 && !this.isTamedShikigami()) {
            startSummonAnimation();
        }

        if (this.isSummoning()) {
            tickSummonSequence();
            return;
        }

        if (this.getEntityWorld() instanceof ServerWorld serverWorld) {
            if (this.isTamedShikigami()) {
                tickTamedBehavior(serverWorld);
            } else {
                updateBossBar();
            }
        }
    }

    private void tickSummonSequence() {
        int ticks = this.dataTracker.get(DATA_SUMMON_TICKS) + 1;
        this.dataTracker.set(DATA_SUMMON_TICKS, ticks);
        this.setVelocity(Vec3d.ZERO);
        this.getNavigation().stop();
        this.setTarget(null);

        if (!(this.getEntityWorld() instanceof ServerWorld serverWorld)) {
            return;
        }

        double x = this.getX();
        double y = this.getY();
        double z = this.getZ();
        boolean tamed = this.isTamedShikigami();

        DustParticleEffect mainDust = tamed
                ? new DustParticleEffect(0x731AD9, 1.8F)
                : new DustParticleEffect(0xF2C72E, 2.0F);

        if (ticks == 1) {
            serverWorld.playSound(null, x, y, z, SoundEvents.ENTITY_EVOKER_PREPARE_SUMMON, SoundCategory.HOSTILE, 2.0F, 0.6F);
            serverWorld.playSound(null, x, y, z, SoundEvents.BLOCK_BELL_RESONATE, SoundCategory.HOSTILE, 2.2F, 0.7F);
        }
        if (ticks <= 35) {
            double radius = 1.0D + (ticks / 35.0D) * (tamed ? 3.5D : 5.5D);
            spawnParticleRing(serverWorld, x, y + 0.1D, z, radius, 20, mainDust, ParticleTypes.SQUID_INK);
        }
        if (ticks == 36) {
            serverWorld.playSound(null, x, y, z, SoundEvents.ENTITY_WARDEN_EMERGE, SoundCategory.HOSTILE, 2.5F, 0.8F);
            serverWorld.playSound(null, x, y, z, SoundEvents.ENTITY_WITHER_SPAWN, SoundCategory.HOSTILE, 1.4F, 0.65F);
        }
        if (ticks > 35 && ticks <= 75) {
            double progress = (ticks - 35) / 40.0D;
            double colH = progress * (tamed ? 2.4D : 3.2D);
            serverWorld.spawnParticles(ParticleTypes.LARGE_SMOKE, x, y + colH * 0.5D, z, 10, 0.8D, 0.4D, 0.8D, 0.06D);
            serverWorld.spawnParticles(mainDust, x, y + colH, z, 14, 1.1D, 0.25D, 1.1D, 0.02D);
            spawnParticleRing(serverWorld, x, y + 0.15D, z, tamed ? 3.8D : 5.5D, 16, mainDust, ParticleTypes.SOUL);
        }
        if (ticks == 76) {
            serverWorld.playSound(null, x, y, z, SoundEvents.BLOCK_ANVIL_LAND, SoundCategory.HOSTILE, 2.0F, 0.5F);
            serverWorld.playSound(null, x, y, z, SoundEvents.BLOCK_BEACON_ACTIVATE, SoundCategory.HOSTILE, 2.0F, 1.2F);
            serverWorld.playSound(null, x, y, z, SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.HOSTILE, 1.6F, 0.7F);
            serverWorld.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, x, y + 1.0D, z, 2, 0.5D, 0.5D, 0.5D, 0.0D);

            double pushRadius = tamed ? 6.0D : 9.0D;
            UUID ownerId = getOwnerUuid();
            List<LivingEntity> nearby = serverWorld.getEntitiesByClass(
                    LivingEntity.class,
                    this.getBoundingBox().expand(pushRadius, 3.0D, pushRadius),
                    e -> e != this && (ownerId == null || !ownerId.equals(e.getUuid()))
            );
            for (LivingEntity target : nearby) {
                Vec3d away = target.getEntityPos().subtract(this.getEntityPos()).normalize();
                target.addVelocity(away.x * 1.4D, 0.45D, away.z * 1.4D);
                target.velocityModified = true;
            }
        }
        if (ticks >= SUMMON_DURATION) {
            this.dataTracker.set(DATA_IS_SUMMONING, false);
            this.setInvulnerable(false);
        }
    }

    private void tickTamedBehavior(ServerWorld serverWorld) {
        int life = this.dataTracker.get(DATA_SHIKIGAMI_LIFE) - 1;
        this.dataTracker.set(DATA_SHIKIGAMI_LIFE, life);

        UUID ownerId = getOwnerUuid();
        Entity ownerEnt = ownerId != null ? serverWorld.getEntity(ownerId) : null;

        if (life <= 0 || !(ownerEnt instanceof ServerPlayerEntity owner) || !owner.isAlive()) {
            dismissWithShadowEffect(serverWorld);
            return;
        }

        if (this.age % 8 == 0) {
            serverWorld.spawnParticles(ParticleTypes.SQUID_INK, this.getX(), this.getY() + 1.0D, this.getZ(),
                    3, 0.45D, 0.7D, 0.45D, 0.01D);
            if (DomainManager.isInsideDomainOfType(serverWorld, this.getBlockPos(), DomainType.CHIMERA_SHADOW_GARDEN)) {
                serverWorld.spawnParticles(new DustParticleEffect(0xA855F7, 1.3F),
                        this.getX(), this.getY() + 1.4D, this.getZ(), 4, 0.5D, 0.5D, 0.5D, 0.02D);
            }
        }

        LivingEntity currentTarget = this.getTarget();
        if (currentTarget != null && (!currentTarget.isAlive() || isFriendlyToOwner(currentTarget))) {
            this.setTarget(null);
            currentTarget = null;
        }

        if (currentTarget == null) {
            LivingEntity attacker = owner.getAttacker();
            LivingEntity victim = owner.getAttacking();
            if (attacker != null && attacker.isAlive() && !isFriendlyToOwner(attacker)) {
                this.setTarget(attacker);
            } else if (victim != null && victim.isAlive() && !isFriendlyToOwner(victim)) {
                this.setTarget(victim);
            } else {
                // Bantu serang mob agresif di sekitar owner
                List<MobEntity> mobs = serverWorld.getEntitiesByClass(
                        MobEntity.class, owner.getBoundingBox().expand(14.0D, 4.0D, 14.0D),
                        m -> m instanceof HostileEntity && m.isAlive() && !isFriendlyToOwner(m)
                );
                if (!mobs.isEmpty()) {
                    this.setTarget(mobs.get(0));
                }
            }
        }

        double distSq = this.squaredDistanceTo(owner);
        if (distSq > 24.0D * 24.0D) {
            this.refreshPositionAndAngles(owner.getX() + 2.0D, owner.getY(), owner.getZ() + 2.0D, owner.getYaw(), 0.0F);
            this.getNavigation().stop();
        } else if (this.getTarget() == null && distSq > 6.0D * 6.0D) {
            this.getNavigation().startMovingTo(owner, 1.15D);
        }
    }

    private boolean isFriendlyToOwner(LivingEntity entity) {
        UUID ownerId = getOwnerUuid();
        if (ownerId == null) return false;
        if (entity.getUuid().equals(ownerId)) return true;
        if (entity instanceof MahoragaEntity other && other.isTamedShikigami()) {
            return ownerId.equals(other.getOwnerUuid());
        }
        return false;
    }

    public void dismissWithShadowEffect(ServerWorld serverWorld) {
        serverWorld.spawnParticles(ParticleTypes.LARGE_SMOKE, this.getX(), this.getY() + 1.0D, this.getZ(),
                28, 0.6D, 0.9D, 0.6D, 0.05D);
        serverWorld.spawnParticles(ParticleTypes.SQUID_INK, this.getX(), this.getY() + 1.0D, this.getZ(),
                20, 0.5D, 0.8D, 0.5D, 0.03D);
        serverWorld.playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.PARTICLE_SOUL_ESCAPE.value(), SoundCategory.PLAYERS, 1.5F, 0.7F);
        this.discard();
    }

    private void updateBossBar() {
        int fullAdapted = 0;
        for (String cat : ADAPT_CATEGORIES) {
            if (adaptationStages.getOrDefault(cat, 0) >= 4) fullAdapted++;
        }
        this.bossBar.setPercent(Math.max(0.0F, Math.min(1.0F, this.getHealth() / this.getMaxHealth())));
        this.bossBar.setName(Text.literal("§6Mahoraga §7| Adaptasi Penuh: §e" + fullAdapted + "/" + ADAPT_CATEGORIES.length));
    }

    @Override
    public void onStartedTrackingBy(ServerPlayerEntity player) {
        super.onStartedTrackingBy(player);
        if (!isTamedShikigami()) {
            this.bossBar.addPlayer(player);
        }
    }

    @Override
    public void onStoppedTrackingBy(ServerPlayerEntity player) {
        super.onStoppedTrackingBy(player);
        this.bossBar.removePlayer(player);
    }

    private static void spawnParticleRing(ServerWorld world, double cx, double cy, double cz,
                                          double radius, int points, DustParticleEffect dust,
                                          SimpleParticleType secondary) {
        for (int i = 0; i < points; i++) {
            double ang = (2.0D * Math.PI * i) / points;
            double px = cx + Math.cos(ang) * radius;
            double pz = cz + Math.sin(ang) * radius;
            world.spawnParticles(dust, px, cy, pz, 1, 0.0D, 0.05D, 0.0D, 0.0D);
            if (i % 2 == 0) {
                world.spawnParticles(secondary, px, cy, pz, 1, 0.0D, 0.1D, 0.0D, 0.01D);
            }
        }
    }

    @Override
    protected void writeCustomData(WriteView view) {
        super.writeCustomData(view);
        view.putBoolean("HasPlayedSummon", hasPlayedSummon);
        view.putBoolean("IsSummoning", isSummoning());
        view.putInt("SummonTicks", getSummonTicks());
        view.putBoolean("IsTamedShikigami", isTamedShikigami());
        view.putString("OwnerUUID", this.dataTracker.get(DATA_OWNER_UUID));
        view.putInt("ShikigamiLife", getShikigamiLifeRemaining());
        view.putInt("WheelClicks", getWheelClickCount());
        for (String cat : ADAPT_CATEGORIES) {
            view.putInt("AdaptHits_" + cat, adaptationHits.getOrDefault(cat, 0));
            view.putInt("AdaptStage_" + cat, adaptationStages.getOrDefault(cat, 0));
        }
    }

    @Override
    protected void readCustomData(ReadView view) {
        super.readCustomData(view);
        this.hasPlayedSummon = view.getBoolean("HasPlayedSummon", false);
        this.dataTracker.set(DATA_IS_SUMMONING, view.getBoolean("IsSummoning", false));
        this.dataTracker.set(DATA_SUMMON_TICKS, view.getInt("SummonTicks", 0));
        this.dataTracker.set(DATA_IS_TAMED, view.getBoolean("IsTamedShikigami", false));
        this.dataTracker.set(DATA_OWNER_UUID, view.getString("OwnerUUID", ""));
        this.dataTracker.set(DATA_SHIKIGAMI_LIFE, view.getInt("ShikigamiLife", 0));
        this.dataTracker.set(DATA_WHEEL_CLICKS, view.getInt("WheelClicks", 0));
        for (String cat : ADAPT_CATEGORIES) {
            adaptationHits.put(cat, view.getInt("AdaptHits_" + cat, 0));
            adaptationStages.put(cat, view.getInt("AdaptStage_" + cat, 0));
        }
    }
}
