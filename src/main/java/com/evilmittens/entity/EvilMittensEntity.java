package com.evilmittens.entity;

import com.evilmittens.network.ModNetwork;
import com.evilmittens.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.Optional;
import java.util.UUID;

public class EvilMittensEntity extends Monster {
    public static final float MAX_HP = 1000.0F;
    private static final int MAX_STALK_TELEPORTS = 3;
    private static final int CHASE_ESCAPE_TICKS = 20 * 60 * 5;
    private static final int STUN_DURATION_TICKS = 20 * 5;
    private static final int LASER_COOLDOWN_TICKS = 60;

    private static final EntityDataAccessor<Optional<UUID>> TARGET_UUID =
            SynchedEntityData.defineId(EvilMittensEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Boolean> IS_EVIL_FORM =
            SynchedEntityData.defineId(EvilMittensEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> IS_STUNNED =
            SynchedEntityData.defineId(EvilMittensEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> PHASE =
            SynchedEntityData.defineId(EvilMittensEntity.class, EntityDataSerializers.INT);

    private int stalkTeleportsUsed = 0;
    private int approachCount = 0;
    private int approachCooldown = 0;
    private int transformTicksLeft = 0;
    private int stunTicksLeft = 0;
    private int chaseTicks = 0;
    private int laserCooldown = 0;
    private int meleeCooldown = 0;
    private boolean hasStruckTarget = false;
    private int animTicks = 0;

    public EvilMittensEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 0;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, MAX_HP)
                .add(Attributes.MOVEMENT_SPEED, 0.25D)
                .add(Attributes.ATTACK_DAMAGE, 5.0D)
                .add(Attributes.FOLLOW_RANGE, 48.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.85D);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(TARGET_UUID, Optional.empty());
        this.entityData.define(IS_EVIL_FORM, false);
        this.entityData.define(IS_STUNNED, false);
        this.entityData.define(PHASE, 0);
    }

    public void setTargetPlayerUUID(UUID uuid) {
        this.entityData.set(TARGET_UUID, Optional.ofNullable(uuid));
    }

    @Nullable
    public UUID getTargetPlayerUUID() {
        return this.entityData.get(TARGET_UUID).orElse(null);
    }

    public boolean isEvilForm() {
        return this.entityData.get(IS_EVIL_FORM);
    }

    public boolean isStunned() {
        return this.entityData.get(IS_STUNNED);
    }

    public int getAnimTicks() {
        return animTicks;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            animTicks++;
            return;
        }

        ServerPlayer target = findTargetPlayer();
        if (target == null || !target.isAlive()) return;

        double targetSpeed = hasStruckTarget ? 0.34D : 0.23D;
        if (target.hasEffect(MobEffects.MOVEMENT_SPEED)) {
            int amp = target.getEffect(MobEffects.MOVEMENT_SPEED).getAmplifier();
            if (amp >= 2) {
                targetSpeed = hasStruckTarget ? 0.34D : 0.23D;
            }
        }
        this.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(targetSpeed);

        if (approachCooldown > 0) approachCooldown--;
        if (laserCooldown > 0) laserCooldown--;
        if (meleeCooldown > 0) meleeCooldown--;

        if (stunTicksLeft > 0) {
            stunTicksLeft--;
            this.getNavigation().stop();
            if (stunTicksLeft == 0) {
                this.entityData.set(IS_STUNNED, false);
            }
            return;
        }

        if (transformTicksLeft > 0) {
            this.getNavigation().stop();
            transformTicksLeft--;
            if (transformTicksLeft == 0) {
                this.entityData.set(IS_EVIL_FORM, true);
                this.entityData.set(PHASE, 2);
                chaseTicks = 0;
                ModNetwork.sendScreenText(target, "RUN", 0xFFFF0000, 60);
            }
            return;
        }

        double dist = this.distanceTo(target);
        int phase = this.entityData.get(PHASE);

        if (dist <= 7.0D && approachCooldown == 0 && phase < 2) {
            approachCount++;
            approachCooldown = 200;

            if (approachCount == 1) {
                this.entityData.set(PHASE, 1);
                level().playSound(null, target.blockPosition(), ModSounds.FREE_WILL.get(), SoundSource.HOSTILE, 1.0F, 1.0F);
            } else if (approachCount >= 2) {
                transformTicksLeft = 40;
                return;
            }
        }

        if (phase == 0 || phase == 1) {
            handleStalking(target, dist);
        } else if (phase == 2) {
            handleChase(target, dist);
        }
    }

    private void handleStalking(ServerPlayer target, double dist) {
        this.getLookControl().setLookAt(target, 30.0F, 30.0F);
        boolean playerLooking = isPlayerLookingAtMe(target);

        if (playerLooking && dist < 24.0D && stalkTeleportsUsed < MAX_STALK_TELEPORTS) {
            teleportBehindCover(target);
            stalkTeleportsUsed++;
        } else if (stalkTeleportsUsed >= MAX_STALK_TELEPORTS) {
            this.getNavigation().moveTo(target, 0.85D);
        }
    }

    private void handleChase(ServerPlayer target, double dist) {
        chaseTicks++;
        if (chaseTicks >= CHASE_ESCAPE_TICKS) {
            ModNetwork.sendScreenText(target, "So next time", 0xFFFF0000, 80);
            this.discard();
            return;
        }

        this.getNavigation().moveTo(target, 1.15D);

        if (dist <= 5.0D && laserCooldown == 0) {
            laserCooldown = LASER_COOLDOWN_TICKS;
            level().playSound(null, this.blockPosition(), ModSounds.LASER_BEAM.get(), SoundSource.HOSTILE, 1.4F, 1.0F);
            target.hurt(this.damageSources().mobAttack(this), 10000.0F);
            return;
        }

        if (dist <= 2.4D && meleeCooldown == 0) {
            meleeCooldown = 25;
            hasStruckTarget = true;
            level().playSound(null, target.blockPosition(), ModSounds.CLAW_SLASH.get(), SoundSource.HOSTILE, 1.0F, 1.0F);
            target.hurt(this.damageSources().mobAttack(this), 5.0F);
            ModNetwork.sendClawOverlay(target, 35);
        }
    }

    private void teleportBehindCover(ServerPlayer target) {
        if (!(level() instanceof ServerLevel serverLevel)) return;
        serverLevel.playSound(null, this.blockPosition(), ModSounds.TELEPORT_POOF.get(), SoundSource.HOSTILE, 1.0F, 1.0F);

        Vec3 look = target.getLookAngle().normalize();
        double nx = target.getX() - look.x * 14.0D + (random.nextDouble() - 0.5D) * 8.0D;
        double nz = target.getZ() - look.z * 14.0D + (random.nextDouble() - 0.5D) * 8.0D;
        double ny = serverLevel.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) nx, (int) nz);
        this.teleportTo(nx, ny, nz);

        serverLevel.playSound(null, BlockPos.containing(nx, ny, nz), ModSounds.TELEPORT_POOF.get(), SoundSource.HOSTILE, 1.0F, 1.0F);
    }

    private boolean isPlayerLookingAtMe(ServerPlayer player) {
        Vec3 view = player.getViewVector(1.0F).normalize();
        Vec3 toBoss = this.getEyePosition().subtract(player.getEyePosition()).normalize();
        return view.dot(toBoss) > 0.92D;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.level().isClientSide) return false;

        if (isStunned()) {
            return super.hurt(source, amount);
        }

        if (source.getEntity() instanceof LivingEntity attacker) {
            Vec3 look = attacker.getViewVector(1.0F).normalize();
            Vec3 eyePos = this.position().add(0, 1.65, 0);
            double distToEye = eyePos.distanceTo(attacker.getEyePosition().add(look.scale(attacker.distanceTo(this))));
            if (distToEye <= 0.65D) {
                this.stunTicksLeft = STUN_DURATION_TICKS;
                this.entityData.set(IS_STUNNED, true);
                return super.hurt(source, amount);
            }
        }
        return false;
    }

    @Nullable
    private ServerPlayer findTargetPlayer() {
        UUID uuid = getTargetPlayerUUID();
        if (uuid == null || !(level() instanceof ServerLevel serverLevel)) return null;
        return serverLevel.getServer().getPlayerList().getPlayer(uuid);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (getTargetPlayerUUID() != null) tag.putUUID("TargetUUID", getTargetPlayerUUID());
        tag.putInt("StalkTeleports", stalkTeleportsUsed);
        tag.putInt("ApproachCount", approachCount);
        tag.putBoolean("HasStruck", hasStruckTarget);
        tag.putInt("ChaseTicks", chaseTicks);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("TargetUUID")) setTargetPlayerUUID(tag.getUUID("TargetUUID"));
        stalkTeleportsUsed = tag.getInt("StalkTeleports");
        approachCount = tag.getInt("ApproachCount");
        hasStruckTarget = tag.getBoolean("HasStruck");
        chaseTicks = tag.getInt("ChaseTicks");
    }
}

