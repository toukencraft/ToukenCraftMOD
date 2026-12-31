package com.github.toukencraft.toukencraft.item;

import com.github.toukencraft.toukencraft.entity.ToukenEntity;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Blocks;
import java.util.List;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;

import java.util.function.Supplier;

public final class ToukenItem extends SwordItem {
    public static final Tier TIER = new Tier() {
        public int getUses() { return Tiers.DIAMOND.getUses(); }
        public float getSpeed() { return Tiers.IRON.getSpeed(); }
        public float getAttackDamageBonus() { return Tiers.IRON.getAttackDamageBonus(); }
        public int getEnchantmentValue() { return Tiers.IRON.getEnchantmentValue(); }
        public net.minecraft.tags.TagKey<net.minecraft.world.level.block.Block> getIncorrectBlocksForDrops() {
            return Tiers.IRON.getIncorrectBlocksForDrops();
        }
        public net.minecraft.world.item.crafting.Ingredient getRepairIngredient() { return Tiers.IRON.getRepairIngredient(); }
    };

    private final Supplier<EntityType<ToukenEntity>> type;

    public ToukenItem(Properties properties, Supplier<EntityType<ToukenEntity>> type) {
        super(TIER, properties);
        this.type = type;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        // In 1.21 the box, not the container component, formats the contents.
        Blocks.SHULKER_BOX.appendHoverText(stack, context, lines, flag);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        var player = context.getPlayer();
        if (player == null) return InteractionResult.PASS;
        if (context.getLevel().isClientSide()) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer owner) || !owner.isAlive()) return InteractionResult.FAIL;
        ServerLevel level = owner.serverLevel();
        var hand = context.getHand();
        ItemStack blade = context.getItemInHand();
        if (level != context.getLevel() || !blade.is(this) || owner.getItemInHand(hand) != blade) {
            return InteractionResult.FAIL;
        }

        var pos = context.getClickedPos().relative(context.getClickedFace());
        var entity = type.get().create(level, null, pos, MobSpawnType.MOB_SUMMONED, true, true);
        if (entity == null) return failure(owner, "failed");
        if (!level.noBlockCollision(entity, entity.getBoundingBox())) return failure(owner, "space");
        if (!level.getWorldBorder().isWithinBounds(entity.getBoundingBox())) return failure(owner, "failed");

        // Work on a copy so a rejected add cannot mutate the player's blade or its cargo.
        entity.manifest(owner, blade.copy());
        if (!level.addFreshEntity(entity)) return failure(owner, "failed");

        owner.setItemInHand(hand, ItemStack.EMPTY);
        level.sendParticles(ParticleTypes.CHERRY_LEAVES, entity.getX(), entity.getEyeY(), entity.getZ(),
                20, 0.4, 0.45, 0.4, 0.05);
        return InteractionResult.CONSUME;
    }

    private static InteractionResult failure(ServerPlayer player, String reason) {
        player.displayClientMessage(Component.translatable("message.toukencraft.summon." + reason), true);
        player.connection.send(new ClientboundSoundPacket(SoundEvents.NOTE_BLOCK_BASEDRUM, SoundSource.PLAYERS,
                player.getX(), player.getY(), player.getZ(), 0.6f, 1.0f, player.getRandom().nextLong()));
        return InteractionResult.FAIL;
    }
}
