package com.livingbuddy.entity;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.nbt.NbtCompound;
import java.util.UUID;
import net.minecraft.world.World;

import java.util.EnumSet;

public final class LivingBuddyEntity extends PathAwareEntity {
    private PlayerEntity followTarget;
    private UUID ownerUuid;
    private int idleBlinkTicks;
    private boolean blinking;

    public LivingBuddyEntity(EntityType<? extends PathAwareEntity> type, World world) {
        super(type, world);
        this.setPersistent();
        this.setCustomName(net.minecraft.text.Text.literal("Living Buddy"));
        this.setCustomNameVisible(true);
        this.setCustomName(net.minecraft.text.Text.literal("Living Buddy"));
        this.setCustomNameVisible(true);
    }

    public static DefaultAttributeContainer.Builder createBuddyAttributes() {
        return MobEntity.createMobAttributes()
                .add(EntityAttributes.MAX_HEALTH, 24.0)
                .add(EntityAttributes.MOVEMENT_SPEED, 0.30)
                .add(EntityAttributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    protected void initGoals() {
        this.goalSelector.add(0, new SwimGoal(this));
        this.goalSelector.add(2, new FollowNearbyPlayerGoal(this, 1.12, 3.0F, 22.0F));
        this.goalSelector.add(7, new LookAtEntityGoal(this, PlayerEntity.class, 10.0F));
        this.goalSelector.add(8, new WanderAroundFarGoal(this, 0.75));
        this.goalSelector.add(9, new LookAroundGoal(this));
    }


    @Override
    public ActionResult interactMob(PlayerEntity player, Hand hand) {
                if (this.getEntityWorld().isClient()) {

            return this.ownerUuid == null || this.ownerUuid.equals(player.getUuid())
                    ? ActionResult.SUCCESS : ActionResult.PASS;
        }
        if (this.ownerUuid == null) {
            this.ownerUuid = player.getUuid();
            this.setCustomName(net.minecraft.text.Text.literal(player.getName().getString() + "'s Buddy"));
            this.getLookControl().lookAt(player, 30.0F, 30.0F);
            player.sendMessage(net.minecraft.text.Text.literal("Living Buddy: Теперь я пойду с тобой!"), false);
            return ActionResult.SUCCESS;
        }
        if (this.ownerUuid.equals(player.getUuid())) {
            player.sendMessage(net.minecraft.text.Text.literal("Living Buddy: Я рядом! Не потеряй меня."), false);
            return ActionResult.SUCCESS;
        }
        player.sendMessage(net.minecraft.text.Text.literal("Этот друг уже привязан к другому игроку."), true);
        return ActionResult.PASS;
    }

     @Override
    protected void writeCustomData(net.minecraft.storage.WriteView view) {
        super.writeCustomData(view);
        if (ownerUuid != null) {
            view.put("BuddyOwner", net.minecraft.util.Uuids.CODEC, ownerUuid);
        }
    }

    @Override
    protected void readCustomData(net.minecraft.storage.ReadView view) {
        super.readCustomData(view);
        ownerUuid = view.read("BuddyOwner", net.minecraft.util.Uuids.CODEC).orElse(null);
    }

    private PlayerEntity findOwner() {
        if (ownerUuid == null) return null;
                return this.getEntityWorld().getPlayerByUuid(ownerUuid);
    }

    @Override
    public boolean canBreatheInWater() {
        return false;
    }

    @Override
    public boolean canImmediatelyDespawn(double distanceSquared) {
        return false;
    }

    public PlayerEntity getFollowTarget() {
        return followTarget;
    }

    private static final class FollowNearbyPlayerGoal extends Goal {
        private final LivingBuddyEntity buddy;
        private final double speed;
        private final float startDistance;
        private final float stopDistance;
        private PlayerEntity target;
        private int repathDelay;

        private FollowNearbyPlayerGoal(LivingBuddyEntity buddy, double speed, float startDistance, float stopDistance) {
            this.buddy = buddy;
            this.speed = speed;
            this.startDistance = startDistance;
            this.stopDistance = stopDistance;
            this.setControls(EnumSet.of(Control.MOVE, Control.LOOK));
        }

        @Override
        public boolean canStart() {
                           if (buddy.getEntityWorld().isClient()) return false;
            PlayerEntity player = buddy.ownerUuid == null
                                    ? buddy.getEntityWorld().getClosestPlayer(buddy, stopDistance)
                    : buddy.findOwner();
            if (player == null || !player.isAlive() || player.isSpectator()
                    || buddy.squaredDistanceTo(player) < startDistance * startDistance) {
                return false;
            }
            target = player;
            return true;
        }

        @Override
        public boolean shouldContinue() {
            return target != null && target.isAlive() && !target.isSpectator()
                    && (buddy.ownerUuid == null || buddy.ownerUuid.equals(target.getUuid()))
                    && buddy.squaredDistanceTo(target) > (startDistance * startDistance * 0.55)
                    && buddy.squaredDistanceTo(target) < (stopDistance * stopDistance * 1.8);
        }

        @Override
        public void start() {
            buddy.followTarget = target;
            repathDelay = 0;
        }

        @Override
        public void stop() {
            buddy.followTarget = null;
            target = null;
            buddy.getNavigation().stop();
        }

        @Override
        public void tick() {
            if (target == null) return;
            buddy.getLookControl().lookAt(target, 30.0F, 30.0F);
            if (--repathDelay <= 0) {
                repathDelay = 10;
                buddy.getNavigation().startMovingTo(target, speed);
            }
        }
    }
}
