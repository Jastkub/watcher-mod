package pl.jastk.watcher.entity;

import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import pl.jastk.watcher.ai.WatcherAiState;
import pl.jastk.watcher.client.animation.WatcherAnimationState;
import pl.jastk.watcher.core.FearSystem;
import pl.jastk.watcher.core.HuntTimerSystem;
import pl.jastk.watcher.core.WatcherAngerSystem;
import pl.jastk.watcher.core.WatcherDirective;
import pl.jastk.watcher.core.WatcherMessages;
import pl.jastk.watcher.event.WatcherWorldEvents;
import pl.jastk.watcher.registry.ModSounds;
import pl.jastk.watcher.util.SoundUtil;

public class WatcherEntity extends Monster {
    private static final EntityDataAccessor<Integer> DATA_JUMPSCARE_TICKS =
            SynchedEntityData.defineId(WatcherEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_CHARGING =
            SynchedEntityData.defineId(WatcherEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_ILLUSION =
            SynchedEntityData.defineId(WatcherEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_ANIM_STATE =
            SynchedEntityData.defineId(WatcherEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_TELEPORT_ANIM =
            SynchedEntityData.defineId(WatcherEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_AI_STATE =
            SynchedEntityData.defineId(WatcherEntity.class, EntityDataSerializers.INT);

    private int ambienceCooldown;
    private int terrorCooldown;
    private int closeMusicCooldown;
    private int messageCooldown;
    private int slowPulseCooldown;
    private int watchedTicks;
    private int throwCooldown;
    int pauseTicks;
    private int relocateCooldown;
    private int blinkCooldown;
    private int chargeCooldown;
    private int chargeWindupTicks;
    private int chargeActiveTicks;
    private int jumpscareTriggerCooldown;
    private int noSightTicks;
    private int animStateTicks;

    public WatcherEntity(EntityType<? extends Monster> entityType, Level level) {
        super(entityType, level);
        this.xpReward = 20;
        if (this.getNavigation() instanceof GroundPathNavigation navigation) {
            navigation.setCanFloat(true);
        }
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 60.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.24D)
                .add(Attributes.FOLLOW_RANGE, 128.0D)
                .add(Attributes.ATTACK_DAMAGE, 6.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.85D);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_JUMPSCARE_TICKS, 0);
        this.entityData.define(DATA_CHARGING, false);
        this.entityData.define(DATA_ILLUSION, false);
        this.entityData.define(DATA_ANIM_STATE, WatcherAnimationState.IDLE.id());
        this.entityData.define(DATA_TELEPORT_ANIM, 0);
        this.entityData.define(DATA_AI_STATE, WatcherAiState.OBSERVING.ordinal());
    }

    public boolean isIllusion() {
        return this.entityData.get(DATA_ILLUSION);
    }

    public void setIllusion(boolean illusion) {
        this.entityData.set(DATA_ILLUSION, illusion);
        if (illusion && !this.level().isClientSide) {
            this.setHealth(1.0F);
        }
    }

    public WatcherAnimationState getAnimationState() {
        return WatcherAnimationState.fromId(this.entityData.get(DATA_ANIM_STATE));
    }

    public void setAnimationState(WatcherAnimationState state) {
        this.entityData.set(DATA_ANIM_STATE, state.id());
        this.animStateTicks = 0;
        if (state == WatcherAnimationState.TELEPORT) {
            this.entityData.set(DATA_TELEPORT_ANIM, 12);
        }
    }

    public int getTeleportAnimTicks() {
        return this.entityData.get(DATA_TELEPORT_ANIM);
    }

    public int getJumpscareTicks() {
        return this.entityData.get(DATA_JUMPSCARE_TICKS);
    }

    public WatcherAiState getAiState() {
        int id = this.entityData.get(DATA_AI_STATE);
        WatcherAiState[] values = WatcherAiState.values();
        return id >= 0 && id < values.length ? values[id] : WatcherAiState.OBSERVING;
    }

    public void setAiState(WatcherAiState state) {
        this.entityData.set(DATA_AI_STATE, state.ordinal());
    }

    public boolean isChargingVisual() {
        return this.entityData.get(DATA_CHARGING);
    }

    public void setPauseTicks(int ticks) {
        this.pauseTicks = Math.max(this.pauseTicks, ticks);
    }

    public void triggerJumpscare(int ticks) {
        int current = this.entityData.get(DATA_JUMPSCARE_TICKS);
        this.entityData.set(DATA_JUMPSCARE_TICKS, Math.max(current, ticks));
    }

    @Override
    protected void registerGoals() {
        if (!this.isIllusion()) {
            this.goalSelector.addGoal(1, new StalkNearestPlayerGoal(this));
        }
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 32.0F, 1.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    @Override
    public void tick() {
        super.tick();

        int jumpscareTicks = this.entityData.get(DATA_JUMPSCARE_TICKS);
        if (jumpscareTicks > 0) {
            this.entityData.set(DATA_JUMPSCARE_TICKS, jumpscareTicks - 1);
        }

        int teleportAnim = this.entityData.get(DATA_TELEPORT_ANIM);
        if (teleportAnim > 0) {
            this.entityData.set(DATA_TELEPORT_ANIM, teleportAnim - 1);
        }

        this.animStateTicks++;
        if (!this.level().isClientSide) {
            if (this.isIllusion()) {
                this.tickIllusion();
            } else {
                this.tickAiState();
                this.tickTerrorEvents();
                this.tickCombatAbilities();
            }
        }
    }

    private void tickAiState() {
        Player target = this.level().getNearestPlayer(this, 96.0D);
        if (!(target instanceof ServerPlayer serverPlayer)) {
            setAiState(WatcherAiState.OBSERVING);
            return;
        }
        if (HuntTimerSystem.isActive(serverPlayer)) {
            setAiState(WatcherAiState.HUNTING);
        } else if (WatcherAngerSystem.get(serverPlayer) > 65.0F) {
            setAiState(WatcherAiState.PLAYING_WITH_PLAYER);
        } else if (this.hasLineOfSight(target) && this.distanceTo(target) > 18.0D) {
            setAiState(WatcherAiState.OBSERVING);
        } else {
            setAiState(WatcherAiState.STALKING);
        }
    }

    private void tickIllusion() {
        Player target = this.level().getNearestPlayer(this, 48.0D);
        if (target == null) {
            return;
        }
        this.getLookControl().setLookAt(target, 30.0F, 30.0F);
        if (this.tickCount % 45 == 0 && this.random.nextInt(3) == 0) {
            SoundUtil.playWatcher((ServerLevel) this.level(), this, ModSounds.BREATH, SoundEvents.WARDEN_AMBIENT, 0.4F, 0.5F);
        }
        if (this.tickCount > 500 + this.random.nextInt(200)) {
            this.playTeleportEffects(this.blockPosition());
            this.discard();
        }
    }

    public boolean isInCombatMove() {
        return this.chargeWindupTicks > 0 || this.chargeActiveTicks > 0;
    }

    private void tickCombatAbilities() {
        Player target = this.level().getNearestPlayer(this, 80.0D);
        if (target == null || target.isCreative() || target.isSpectator()) {
            return;
        }
        if (target instanceof ServerPlayer serverPlayer) {
            FearSystem.onSeeWatcher(serverPlayer, this);
        }

        double distance = this.distanceTo(target);
        this.tickCharge(target, distance);
        if (!this.isInCombatMove()) {
            this.tryBlinkBehind(target, distance);
            this.tryProximityJumpscare(target, distance);
            this.tickNoSightBlink(target, distance);
            this.tryStrikeAttack(target, distance);
            this.tryPhantomScream(target, distance);
        }
    }

    private void tickCharge(Player target, double distance) {
        if (this.chargeCooldown > 0) {
            this.chargeCooldown--;
        }

        if (this.chargeWindupTicks > 0) {
            this.chargeWindupTicks--;
            this.getNavigation().stop();
            this.pauseTicks = Math.max(this.pauseTicks, 2);
            this.getLookControl().setLookAt(target, 30.0F, 30.0F);
            this.setAnimationState(WatcherAnimationState.CHARGE);
            if (this.chargeWindupTicks == 14) {
                SoundUtil.playHorror((ServerLevel) this.level(), this.blockPosition(), ModSounds.CHARGE_RUSH, SoundEvents.WARDEN_SONIC_CHARGE, 1.2F, 0.5F);
            }
            if (this.chargeWindupTicks <= 0) {
                this.chargeActiveTicks = 18;
                this.entityData.set(DATA_CHARGING, true);
                SoundUtil.playHorror((ServerLevel) this.level(), this.blockPosition(), ModSounds.CHARGE_RUSH, SoundEvents.RAVAGER_ROAR, 0.8F, 0.35F);
                target.displayClientMessage(Component.literal("RUN!"), true);
            }
            return;
        }

        if (this.chargeActiveTicks <= 0) {
            if (this.entityData.get(DATA_CHARGING)) {
                this.entityData.set(DATA_CHARGING, false);
                this.setAnimationState(WatcherAnimationState.IDLE);
            }
            if (this.chargeCooldown > 0 || distance < 4.0D || distance > 28.0D || !this.hasLineOfSight(target)) {
                return;
            }
            int chance = 220;  // Reduced from 150 - less frequent charges
            if (this.random.nextInt(chance) != 0) {
                return;
            }
            this.chargeWindupTicks = 32;
            this.chargeCooldown = 480;  // Increased from 380
            this.getNavigation().stop();
            target.displayClientMessage(Component.literal("Something stirs..."), true);
            return;
        }

        this.chargeActiveTicks--;
        this.getNavigation().stop();
        this.getLookControl().setLookAt(target, 30.0F, 30.0F);

        Vec3 toTarget = target.position().add(0.0D, target.getBbHeight() * 0.5D, 0.0D).subtract(this.position());
        if (toTarget.lengthSqr() > 0.01D) {
            float huntSpeed = target instanceof ServerPlayer sp && HuntTimerSystem.isActive(sp) ? HuntTimerSystem.getHuntSpeedMultiplier(sp) : 1.0F;
            Vec3 dash = toTarget.normalize().scale(1.85D * huntSpeed);
            this.setDeltaMovement(dash.x, Math.min(dash.y * 0.4D, 0.22D), dash.z);
            this.move(MoverType.SELF, this.getDeltaMovement());
            this.hurtMarked = true;
        }

        if (distance < 3.2D) {
            this.applyChargeHit(target, toTarget);
            this.chargeActiveTicks = 0;
            this.entityData.set(DATA_CHARGING, false);
            this.setAnimationState(WatcherAnimationState.IDLE);
            this.chargeCooldown = 450 + this.random.nextInt(380);
            this.pauseTicks = 30 + this.random.nextInt(25);
        } else if (this.chargeActiveTicks <= 0) {
            this.entityData.set(DATA_CHARGING, false);
            this.setAnimationState(WatcherAnimationState.IDLE);
            this.pauseTicks = 18 + this.random.nextInt(18);
        }
    }

    private void applyChargeHit(Player target, Vec3 toTarget) {
        float damage = (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE);
        float healthAfter = target.getHealth() - damage;
        if (healthAfter <= 0.0F && this.random.nextInt(7) == 0) {
            target.setHealth(1.0F);
        } else {
            this.doHurtTarget(target);
        }

        target.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 90, 0, true, false, true));
        target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 70, 0, true, false, true));
        Vec3 knockback = toTarget.lengthSqr() > 0.01D
                ? toTarget.normalize().scale(1.65D).add(0.0D, 0.95D, 0.0D)
                : new Vec3(0.0D, 0.95D, 0.0D);
        target.setDeltaMovement(knockback);
        target.hurtMarked = true;
        SoundUtil.playHorror((ServerLevel) this.level(), target.blockPosition(), ModSounds.JUMPSCARE_SCREAM, SoundEvents.WARDEN_ATTACK_IMPACT, 1.3F, 0.6F);
        this.triggerJumpscare(26);
        target.displayClientMessage(Component.literal(WatcherMessages.randomHerobrineFlavor(this.random)), true);
    }

    private void tryStrikeAttack(Player target, double distance) {
        if (distance > 4.0D || distance < 0.5D || this.random.nextInt(280) != 0) {
            return;
        }
        if (!(target instanceof ServerPlayer serverPlayer) || !(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        // Swift strike with knockback
        target.displayClientMessage(Component.literal("Strike!"), true);
        this.doHurtTarget(target);
        Vec3 knockback = this.position().subtract(target.position()).normalize().scale(1.2D).add(0.0D, 0.6D, 0.0D);
        target.setDeltaMovement(knockback);
        target.hurtMarked = true;
        target.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 15, 0, true, false, true));
        this.triggerJumpscare(8);
        SoundUtil.playHorror(serverLevel, target.blockPosition(), ModSounds.JUMPSCARE_SCREAM, SoundEvents.WARDEN_ATTACK_IMPACT, 0.9F, 0.7F);
        this.pauseTicks = 20;
    }

    private void tryPhantomScream(Player target, double distance) {
        if (distance > 35.0D || !this.hasLineOfSight(target) || this.random.nextInt(320) != 0) {
            return;
        }
        if (!(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        // Terrifying phantom screech from distance
        target.displayClientMessage(Component.literal("SCREEEECH..."), true);
        SoundUtil.playHorror(serverLevel, target.blockPosition(), ModSounds.JUMPSCARE_SCREAM, SoundEvents.SCULK_SHRIEKER_SHRIEK, 1.1F, 0.4F);
        target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 40, 0, true, false, true));
        this.triggerJumpscare(6);
        this.setAnimationState(WatcherAnimationState.HEAD_TILT);
    }

    public void forceChargeAttack(ServerPlayer target) {
        this.chargeWindupTicks = 8;
        this.chargeActiveTicks = 0;
        this.entityData.set(DATA_CHARGING, false);
        this.setAnimationState(WatcherAnimationState.CHARGE);
        this.getNavigation().stop();
        this.setAiState(WatcherAiState.HUNTING);
    }

    public void vanishAfterHunt(ServerLevel level) {
        this.playTeleportEffects(this.blockPosition());
        WatcherWorldEvents.delayNextSpawnRandom(level);
        this.discard();
    }

    public void teleportBehind(ServerPlayer player) {
        if (!(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        BlockPos blink = findBlinkPosBehind(serverLevel, player, 3.0D + this.random.nextDouble() * 2.5D);
        if (blink == null) {
            return;
        }
        this.playTeleportEffects(this.blockPosition());
        this.moveTo(blink.getX() + 0.5D, blink.getY(), blink.getZ() + 0.5D, this.getYRot(), 0.0F);
        this.getNavigation().stop();
        this.setAnimationState(WatcherAnimationState.TELEPORT);
        this.playTeleportEffects(blink);
    }

    private void tryBlinkBehind(Player target, double distance) {
        if (this.blinkCooldown > 0) {
            this.blinkCooldown--;
        }
        if (this.blinkCooldown > 0 || distance < 5.0D || distance > 34.0D || this.random.nextInt(28) != 0) {
            return;
        }
        if (!(target instanceof ServerPlayer serverPlayer) || !(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        BlockPos blinkPos = findBlinkPosBehind(serverLevel, serverPlayer, 3.5D + this.random.nextDouble() * 3.0D);
        if (blinkPos == null) {
            this.blinkCooldown = 120;
            return;
        }

        this.playTeleportEffects(this.blockPosition());
        this.moveTo(blinkPos.getX() + 0.5D, blinkPos.getY(), blinkPos.getZ() + 0.5D, this.getYRot(), 0.0F);
        this.getNavigation().stop();
        this.setAnimationState(WatcherAnimationState.TELEPORT);
        this.playTeleportEffects(blinkPos);
        SoundUtil.playHorror(serverLevel, blinkPos, ModSounds.GLITCH, SoundEvents.ENDERMAN_TELEPORT, 0.9F, 0.45F);
        target.displayClientMessage(Component.literal(WatcherMessages.textForDirective(WatcherDirective.I_AM_BEHIND_YOU)), true);
        this.blinkCooldown = FearSystem.scaledCooldown(340, serverPlayer);
        this.pauseTicks = 35 + this.random.nextInt(30);
        if (this.distanceTo(target) < 9.0D) {
            this.triggerJumpscare(18);
        }
    }

    private void tickNoSightBlink(Player target, double distance) {
        if (distance > 45.0D || this.hasLineOfSight(target)) {
            this.noSightTicks = 0;
            return;
        }
        this.noSightTicks++;
        if (this.noSightTicks < 90 || this.blinkCooldown > 0 || this.random.nextInt(35) != 0) {
            return;
        }
        if (!(target instanceof ServerPlayer serverPlayer) || !(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        BlockPos closer = WatcherWorldEvents.findStalkerSpawnPos(serverLevel, serverPlayer);
        if (closer == null) {
            return;
        }

        this.playTeleportEffects(this.blockPosition());
        this.moveTo(closer.getX() + 0.5D, closer.getY(), closer.getZ() + 0.5D, this.getYRot(), 0.0F);
        this.getNavigation().stop();
        this.setAnimationState(WatcherAnimationState.TELEPORT);
        this.playTeleportEffects(closer);
        this.noSightTicks = 0;
        this.blinkCooldown = 240 + this.random.nextInt(180);
        if (this.distanceTo(target) < 14.0D) {
            this.triggerJumpscare(14);
        }
    }

    private void tryProximityJumpscare(Player target, double distance) {
        if (this.jumpscareTriggerCooldown > 0) {
            this.jumpscareTriggerCooldown--;
        }
        if (this.jumpscareTriggerCooldown > 0 || distance > 4.5D || !this.hasLineOfSight(target) || this.random.nextInt(120) != 0) {
            return;
        }
        this.triggerJumpscare(12);
        this.jumpscareTriggerCooldown = 280 + this.random.nextInt(280);
        SoundUtil.playHorror((ServerLevel) this.level(), target.blockPosition(), ModSounds.JUMPSCARE_SCREAM, SoundEvents.WARDEN_AGITATED, 0.8F, 0.5F);
        target.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 20, 0, true, false, true));
        this.setAnimationState(WatcherAnimationState.HEAD_TILT);
    }

    @Nullable
    private BlockPos findBlinkPosBehind(ServerLevel level, ServerPlayer player, double behindDistance) {
        Vec3 look = player.getLookAngle();
        Vec3 horizontal = new Vec3(look.x, 0.0D, look.z);
        if (horizontal.lengthSqr() < 0.01D) {
            horizontal = new Vec3(0.0D, 0.0D, 1.0D);
        } else {
            horizontal = horizontal.normalize();
        }

        Vec3 behind = player.position().subtract(horizontal.scale(behindDistance));
        BlockPos candidate = BlockPos.containing(behind.x, player.getY(), behind.z);

        for (int yOffset = 0; yOffset <= 4; yOffset++) {
            BlockPos ground = candidate.below(yOffset);
            BlockPos feet = ground.above();
            if (level.getBlockState(ground).isSolid() && level.getBlockState(feet).isAir() && level.getBlockState(feet.above()).isAir()) {
                if (feet.distSqr(player.blockPosition()) >= 4.0D && level.getWorldBorder().isWithinBounds(feet)) {
                    return feet;
                }
            }
        }

        BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(candidate.getX(), 0, candidate.getZ()));
        BlockPos feet = top.above();
        if (level.getBlockState(feet.below()).isSolid() && level.getBlockState(feet).isAir() && feet.distSqr(player.blockPosition()) >= 4.0D) {
            return feet;
        }
        return null;
    }

    public void playTeleportEffects(BlockPos pos) {
        if (!(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        serverLevel.sendParticles(net.minecraft.core.particles.ParticleTypes.SCULK_SOUL,
                pos.getX() + 0.5D, pos.getY() + 1.2D, pos.getZ() + 0.5D,
                16, 0.4D, 0.65D, 0.4D, 0.03D);
    }

    private void tickTerrorEvents() {
        Player target = this.level().getNearestPlayer(this, 80.0D);
        if (target == null || target.isCreative() || target.isSpectator()) {
            this.ambienceCooldown = Math.max(this.ambienceCooldown, 60);
            return;
        }

        double distance = this.distanceTo(target);
        this.tickStareVanish(target, distance);
        this.tryThrowAndVanish(target, distance);
        this.tryRelocate(target, distance);

        if (distance < 30.0D && --this.slowPulseCooldown <= 0) {
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 0, true, false, true));
            this.slowPulseCooldown = 35;
        }

        if (--this.terrorCooldown <= 0) {
            this.terrorCooldown = distance < 14.0D ? 85 : 130;
            if (distance < 18.0D) {
                target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 35, 0, true, false, true));
            }
            if (distance < 11.0D) {
                target.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 20, 0, true, false, true));
            }
        }

        if (distance < 24.0D && --this.messageCooldown <= 0) {
            target.displayClientMessage(Component.literal(WatcherMessages.textForDirective(WatcherDirective.I_SEE_YOU)), true);
            this.messageCooldown = FearSystem.scaledCooldown(180, target instanceof ServerPlayer sp ? sp : null);
            if (this.random.nextInt(4) == 0) {
                this.setAnimationState(WatcherAnimationState.HEAD_TILT);
            }
        }

        if (--this.ambienceCooldown <= 0) {
            if (this.hasLineOfSight(target)) {
                SoundUtil.playHorror((ServerLevel) this.level(), target.blockPosition(), ModSounds.HEARTBEAT, SoundEvents.WARDEN_HEARTBEAT, 1.3F, 0.6F);
                if (distance < 24.0D) {
                    SoundUtil.playHorror((ServerLevel) this.level(), target.blockPosition(), ModSounds.BREATH, SoundEvents.WARDEN_LISTENING_ANGRY, 0.9F, 0.5F);
                }
                this.ambienceCooldown = distance < 20.0D ? 100 + this.random.nextInt(100) : 200 + this.random.nextInt(180);
            } else {
                this.ambienceCooldown = 70;
            }
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.isIllusion()) {
            if (!this.level().isClientSide) {
                SoundUtil.playHorror((ServerLevel) this.level(), this.blockPosition(), ModSounds.GLITCH, SoundEvents.GLASS_BREAK, 0.8F, 0.5F);
                this.playTeleportEffects(this.blockPosition());
                this.discard();
            }
            return true;
        }
        return super.hurt(source, amount);
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!this.level().isClientSide && !this.isIllusion() && this.level() instanceof ServerLevel serverLevel) {
            WatcherQueries.onWatcherRemoved(serverLevel);
            if (reason == RemovalReason.KILLED || reason == RemovalReason.DISCARDED) {
                WatcherWorldEvents.delayNextSpawnRandom(serverLevel);
            }
        }
        super.remove(reason);
    }

    @Override
    public void travel(Vec3 travelVector) {
        if (this.isInCombatMove()) {
            return;
        }
        if (this.isInWater()) {
            this.moveRelative(0.02F, travelVector);
            this.move(MoverType.SELF, this.getDeltaMovement());
            this.setDeltaMovement(this.getDeltaMovement().scale(0.84D));
            return;
        }
        super.travel(travelVector);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.WARDEN_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return SoundEvents.WARDEN_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.WARDEN_DEATH;
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                        @Nullable SpawnGroupData spawnData, @Nullable net.minecraft.nbt.CompoundTag tag) {
        this.ambienceCooldown = 50 + this.random.nextInt(100);
        this.terrorCooldown = 20;
        this.messageCooldown = 50;
        this.slowPulseCooldown = 20;
        this.watchedTicks = 0;
        this.throwCooldown = 160 + this.random.nextInt(160);
        this.pauseTicks = 0;
        this.relocateCooldown = 400 + this.random.nextInt(360);
        this.blinkCooldown = 160 + this.random.nextInt(180);
        this.chargeCooldown = 140 + this.random.nextInt(140);
        this.jumpscareTriggerCooldown = 60;
        this.noSightTicks = 0;
        return super.finalizeSpawn(level, difficulty, reason, spawnData, tag);
    }

    private void tickStareVanish(Player target, double distance) {
        if (distance > 42.0D || !this.hasLineOfSight(target) || !this.isPlayerWatching(target)) {
            this.watchedTicks = Math.max(0, this.watchedTicks - 2);
            return;
        }

        this.watchedTicks++;
        this.setAnimationState(WatcherAnimationState.HEAD_TILT);
        if (this.watchedTicks == 25) {
            target.displayClientMessage(Component.literal("It sees you too"), true);
            SoundUtil.playHorror((ServerLevel) this.level(), target.blockPosition(), ModSounds.HEARTBEAT, SoundEvents.WARDEN_HEARTBEAT, 1.6F, 0.45F);
        }

        if (this.watchedTicks >= 60 && this.level() instanceof ServerLevel serverLevel) {
            target.displayClientMessage(Component.literal("Don't look"), true);
            this.triggerJumpscare(22);
            WatcherWorldEvents.delayNextSpawnRandom(serverLevel);
            this.discard();
        }
    }

    private boolean isPlayerWatching(Player player) {
        Vec3 look = player.getViewVector(1.0F).normalize();
        Vec3 toWatcher = this.getEyePosition().subtract(player.getEyePosition()).normalize();
        return look.dot(toWatcher) > 0.985D;
    }

    private void tryThrowAndVanish(Player target, double distance) {
        if (this.throwCooldown > 0) {
            this.throwCooldown--;
        }
        if (this.throwCooldown > 0 || distance > 7.0D || this.random.nextInt(22) != 0 || !(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        Vec3 away = target.position().subtract(this.position());
        if (away.lengthSqr() < 0.01D) {
            away = new Vec3(this.random.nextDouble() - 0.5D, 0.0D, this.random.nextDouble() - 0.5D);
        }
        Vec3 launch = away.normalize().scale(0.9D).add(0.0D, 1.2D, 0.0D);
        target.setDeltaMovement(launch);
        target.hurtMarked = true;
        target.displayClientMessage(Component.literal("It passed through you"), true);
        target.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 45, 0, true, false, true));
        this.triggerJumpscare(24);
        WatcherWorldEvents.delayNextSpawnRandom(serverLevel);
        this.discard();
    }

    private void tryRelocate(Player target, double distance) {
        if (this.relocateCooldown > 0) {
            this.relocateCooldown--;
        }
        if (this.relocateCooldown > 0 || distance < 18.0D || this.random.nextInt(25) != 0 || !(target instanceof ServerPlayer serverPlayer)) {
            return;
        }
        if (!(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        BlockPos newPos = WatcherWorldEvents.findStalkerSpawnPos(serverLevel, serverPlayer);
        if (newPos == null) {
            this.relocateCooldown = 200;
            return;
        }

        this.playTeleportEffects(this.blockPosition());
        this.moveTo(newPos.getX() + 0.5D, newPos.getY(), newPos.getZ() + 0.5D, this.random.nextFloat() * 360.0F, 0.0F);
        this.getNavigation().stop();
        this.setAnimationState(WatcherAnimationState.TELEPORT);
        this.playTeleportEffects(newPos);
        target.displayClientMessage(Component.literal("It vanished... elsewhere."), true);
        this.relocateCooldown = 480 + this.random.nextInt(520);
        this.pauseTicks = 50 + this.random.nextInt(45);
    }

    private static class StalkNearestPlayerGoal extends Goal {
        private final WatcherEntity watcher;
        private Player target;
        private int repathDelay;
        private int attackCooldown;

        StalkNearestPlayerGoal(WatcherEntity watcher) {
            this.watcher = watcher;
            this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            this.target = this.findTarget();
            return this.target != null;
        }

        @Override
        public boolean canContinueToUse() {
            if (this.target == null || !this.target.isAlive() || this.target.isSpectator() || this.target.isCreative()) {
                return false;
            }
            return this.watcher.distanceToSqr(this.target) < 128.0D * 128.0D;
        }

        @Override
        public void tick() {
            if (this.target == null) {
                return;
            }

            this.watcher.getLookControl().setLookAt(this.target, 20.0F, 20.0F);
            if (this.watcher.isInCombatMove()) {
                return;
            }
            if (this.watcher.pauseTicks > 0) {
                this.watcher.pauseTicks--;
                this.watcher.getNavigation().stop();
                return;
            }

            double distance = this.watcher.distanceToSqr(this.target);
            if (distance > 64.0D && distance < 900.0D && this.watcher.random.nextInt(90) == 0) {
                this.watcher.pauseTicks = 35 + this.watcher.random.nextInt(45);
                this.watcher.getNavigation().stop();
                return;
            }

            if (--this.repathDelay <= 0) {
                this.repathDelay = distance > 256.0D ? 10 : 18;
                this.watcher.getNavigation().moveTo(this.target, distance > 16.0D ? 0.95D : 0.65D);
            }

            if (this.attackCooldown > 0) {
                this.attackCooldown--;
            }
            if (distance <= 2.0D * 2.0D && this.attackCooldown <= 0 && !this.watcher.isInCombatMove()) {
                this.watcher.doHurtTarget(this.target);
                this.attackCooldown = 28;
            }
        }

        @Override
        public void stop() {
            this.target = null;
            this.watcher.getNavigation().stop();
        }

        @Nullable
        private Player findTarget() {
            Level level = this.watcher.level();
            AABB searchBox = this.watcher.getBoundingBox().inflate(96.0D, 32.0D, 96.0D);
            List<Player> players = level.getEntitiesOfClass(Player.class, searchBox,
                    player -> player.isAlive() && !player.isCreative() && !player.isSpectator());
            Player nearest = null;
            double nearestDistance = Double.MAX_VALUE;
            for (Player player : players) {
                double dist = this.watcher.distanceToSqr(player);
                if (dist < nearestDistance) {
                    nearest = player;
                    nearestDistance = dist;
                }
            }
            return nearest;
        }
    }
}
