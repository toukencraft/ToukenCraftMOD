package com.github.toukencraft.toukencraft.item;

import com.github.toukencraft.toukencraft.entity.ToukenEntity;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;

import java.util.function.Supplier;

public final class ToukenItem extends Item {
    private final Supplier<EntityType<ToukenEntity>> type;

    public ToukenItem(Properties properties, Supplier<EntityType<ToukenEntity>> type) {
        super(properties);
        this.type = type;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        var player = context.getPlayer();
        if (player == null) return InteractionResult.PASS;
        if (context.getLevel().isClientSide()) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer owner) || !owner.isAlive()) return InteractionResult.FAIL;
        ServerLevel level = owner.level();
        var hand = context.getHand();
        ItemStack blade = context.getItemInHand();
        if (level != context.getLevel() || !blade.is(this) || owner.getItemInHand(hand) != blade) {
            return InteractionResult.FAIL;
        }

        var pos = context.getClickedPos().relative(context.getClickedFace());
        var entity = type.get().create(level, null, pos, EntitySpawnReason.MOB_SUMMONED, true, true);
        if (entity == null) return failure(owner, "failed");
        if (!level.noBlockCollision(entity, entity.getBoundingBox())) return failure(owner, "space");
        if (!level.getWorldBorder().isWithinBounds(entity.getBoundingBox())) return failure(owner, "failed");

        // Work on a copy so a rejected add cannot mutate the player's blade or its cargo.
        entity.manifest(owner, blade.copy());
        if (!level.addFreshEntity(entity)) return failure(owner, "failed");

        owner.setItemInHand(hand, ItemStack.EMPTY);
        level.sendParticles(ParticleTypes.CHERRY_LEAVES, entity.getX(), entity.getEyeY(), entity.getZ(),
                20, 0.4, 0.45, 0.4, 0.05);
        return InteractionResult.SUCCESS_SERVER;
    }

    private static InteractionResult failure(ServerPlayer player, String reason) {
        player.displayClientMessage(Component.translatable("message.toukencraft.summon." + reason), true);
        player.connection.send(new ClientboundSoundPacket(SoundEvents.NOTE_BLOCK_BASEDRUM, SoundSource.PLAYERS,
                player.getX(), player.getY(), player.getZ(), 0.6f, 1.0f, player.getRandom().nextLong()));
        return InteractionResult.FAIL;
    }
}
