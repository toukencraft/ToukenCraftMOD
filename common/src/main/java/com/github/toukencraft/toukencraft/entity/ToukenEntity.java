package com.github.toukencraft.toukencraft.entity;

import com.github.toukencraft.toukencraft.ToukenCraft;
import com.github.toukencraft.toukencraft.data.BladeHealth;
import com.github.toukencraft.toukencraft.init.ToukenCraftDataComponents;
import com.github.toukencraft.toukencraft.init.ToukenCraftItems;
import com.github.toukencraft.toukencraft.item.BladeContents;
import com.github.toukencraft.toukencraft.item.ToukenItem;
import com.github.toukencraft.toukencraft.menu.ToukenGuiData;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.*;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.npc.InventoryCarrier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public final class ToukenEntity extends TamableAnimal implements InventoryCarrier {
    private static final String CARGO = "ToukenInventory";
    private final SimpleContainer cargo = new SimpleContainer(BladeContents.SIZE);

    public ToukenEntity(EntityType<? extends ToukenEntity> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        xpReward = 0;
    }

    @Override
    public SimpleContainer getInventory() {
        return cargo;
    }

    public void manifest(ServerPlayer owner, ItemStack blade) {
        float yaw = owner.getYRot() + 180.0f;
        moveTo(position(), yaw, 0);
        setYBodyRot(yaw);
        setYHeadRot(yaw);
        yBodyRotO = yHeadRotO = yaw;
        setLeftHanded(false);
        setTame(true, true);
        setOwnerUUID(owner.getUUID());

        // Only one live inventory. Transfer the contents out of the blade until dismissed.
        var items = blade.remove(DataComponents.CONTAINER);
        if (items != null) setItemSlot(EquipmentSlot.CHEST, BladeContents.restore(items, cargo));
        for (String tag : blade.getOrDefault(ToukenCraftDataComponents.TOUKEN_TAG.get(), List.<String>of())) addTag(tag);
        setItemInHand(InteractionHand.MAIN_HAND, blade);
        setCustomName(blade.get(DataComponents.CUSTOM_NAME));
        int max = blade.getMaxDamage();
        setHealth(BladeHealth.health(max - blade.getDamageValue(), max, getMaxHealth()));
    }

    private void dismiss(ServerPlayer owner, InteractionHand hand) {
        ItemStack blade = getMainHandItem();
        if (!(blade.getItem() instanceof ToukenItem) || !owner.getItemInHand(hand).isEmpty()) return;
        syncDamage();
        BladeContents.store(blade, cargo, getItemBySlot(EquipmentSlot.CHEST));
        blade.set(ToukenCraftDataComponents.TOUKEN_TAG.get(), List.copyOf(getTags()));
        setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
        cargo.clearContent();
        owner.setItemInHand(hand, blade);
        discard();
    }

    @Override
    public void setHealth(float health) {
        super.setHealth(health);
        // LivingEntity sets health before Mob has initialized its equipment.
        if (cargo != null && getHealth() > 0 && !level().isClientSide()) syncDamage();
    }

    private void syncDamage() {
        ItemStack blade = getMainHandItem();
        if (blade.getItem() instanceof ToukenItem) {
            int max = blade.getMaxDamage();
            blade.setDamageValue(max - BladeHealth.remaining(getHealth(), getMaxHealth(), max));
        }
    }

    @Override
    public void setCustomName(@Nullable Component name) {
        super.setCustomName(name);
        if (cargo == null || level().isClientSide()) return;
        var blade = getMainHandItem();
        if (blade.getItem() instanceof ToukenItem) {
            if (name == null) blade.remove(DataComponents.CUSTOM_NAME);
            else blade.set(DataComponents.CUSTOM_NAME, name);
        }
    }

    public boolean mayOpen(Player player) {
        return isAlive() && player.isAlive() && player.level() == level()
                && isOwnedBy(player) && player.canInteractWithEntity(this, 4.0);
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (!isAlive() || !player.isAlive() || isRemoved()) return InteractionResult.FAIL;
        var held = player.getItemInHand(hand);
        // Name tags are handled by Mob before mobInteract, and also by Player on PASS.
        if (held.is(Items.NAME_TAG)) {
            if (!isOwnedBy(player)) return InteractionResult.SUCCESS;
            if (held.has(DataComponents.CUSTOM_NAME)) return super.interact(player, hand);
            if (!level().isClientSide()) setCustomName(null);
            return InteractionResult.SUCCESS;
        }
        if (!isOwnedBy(player)) return InteractionResult.SUCCESS;
        if (held.is(ToukenCraftItems.UCHIKO.get())) {
            if (player instanceof ServerPlayer owner) maintain(owner, hand);
        } else if (player.isShiftKeyDown()) {
            if (player instanceof ServerPlayer owner && mayOpen(owner)) {
                ToukenCraft.platform().openMenu(owner, this, new ToukenGuiData(getId(), getUUID()));
            }
        } else if (held.isEmpty()) {
            if (player instanceof ServerPlayer owner) dismiss(owner, hand);
        } else {
            return super.interact(player, hand);
        }
        return InteractionResult.SUCCESS;
    }

    private void maintain(ServerPlayer owner, InteractionHand hand) {
        ServerLevel level = owner.serverLevel();
        level.sendParticles(ParticleTypes.FIREWORK, getX(), getY(0.5), getZ(), 1, 0.25, 0.35, 0.25, 0.0);
        float before = getHealth();
        if (before >= getMaxHealth()) return;
        heal(1.0f);
        if (getHealth() <= before) return;
        owner.getItemInHand(hand).hurtAndBreak(1, owner, getSlotForHand(hand));
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getEyeY(), getZ(),
                getHealth() >= getMaxHealth() ? 15 : 1, 0.35, 0.25, 0.35, 0.0);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag output) {
        super.addAdditionalSaveData(output);
        output.put(CARGO, ItemContainerContents.CODEC.encodeStart(registryAccess().createSerializationContext(NbtOps.INSTANCE),
                BladeContents.snapshot(cargo, ItemStack.EMPTY)).getOrThrow());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag input) {
        super.readAdditionalSaveData(input);
        if (input.contains(CARGO)) {
            var items = ItemContainerContents.CODEC.parse(registryAccess().createSerializationContext(NbtOps.INSTANCE),
                    input.get(CARGO)).getOrThrow();
            BladeContents.restore(items, cargo);
        } else {
            readInventoryFromTag(input, registryAccess());
        }
        var blade = getMainHandItem();
        if (blade.getItem() instanceof ToukenItem) {
            blade.remove(DataComponents.CONTAINER);
            setCustomName(getCustomName());
            if (getHealth() > 0) syncDamage();
        }
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean killedByPlayer) {
        // Skip Mob's random equipment drops and durability changes.
    }

    @Override
    protected void dropEquipment() {
        if (!(level() instanceof ServerLevel level)) return;
        // Called even with mob_drops=false. Clear the slots before returning their contents.
        setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        ItemStack armor = getItemBySlot(EquipmentSlot.CHEST);
        setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
        BladeContents.drop(level, this, armor);
        for (int slot = 0; slot < cargo.getContainerSize(); slot++) {
            BladeContents.drop(level, this, cargo.removeItemNoUpdate(slot));
        }
    }

    @Override
    protected void dropExperience( @Nullable Entity killer) {
        // Equipment never awards extra experience.
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ITEM_BREAK;
    }

    @Override
    public void hurtArmor(DamageSource source, float damage) {
        var armor = getItemBySlot(EquipmentSlot.CHEST);
        if (armor.getItem() instanceof com.github.toukencraft.toukencraft.item.equipment.TousouItem && armor.canBeHurtBy(source)) {
            armor.hurtAndBreak(Math.max(1, (int) (damage / 4)), this, EquipmentSlot.CHEST);
        }
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.2, false));
        goalSelector.addGoal(3, new FollowOwnerGoal(this, 1.0, 10, 2));
        goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 1.0));
        goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 8));
        goalSelector.addGoal(5, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new OwnerHurtTargetGoal(this));
        targetSelector.addGoal(2, new OwnerHurtByTargetGoal(this));
        targetSelector.addGoal(3, new HurtByTargetGoal(this).setAlertOthers());
        targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, AbstractSkeleton.class, false));
    }

    @Override
    public boolean wantsToAttack(LivingEntity target, LivingEntity owner) {
        if (target == owner || target instanceof Creeper || target instanceof Ghast) return false;
        if (target instanceof Player other && owner instanceof Player player && !player.canHarmPlayer(other)) return false;
        if (target instanceof AbstractHorse horse && horse.isTamed()) return false;
        if (target instanceof TamableAnimal pet && pet.isTame()) return false;
        return super.wantsToAttack(target, owner);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        updateSwingTime();
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return false;
    }

    @Override
    public @Nullable AgeableMob getBreedOffspring(ServerLevel level, AgeableMob mate) {
        return null;
    }
}
