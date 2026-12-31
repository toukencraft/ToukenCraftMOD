package com.github.toukencraft.toukencraft.test;

import com.github.toukencraft.toukencraft.ToukenCraft;
import com.github.toukencraft.toukencraft.data.ToukenEnum;
import com.github.toukencraft.toukencraft.init.ToukenCraftEntities;
import com.github.toukencraft.toukencraft.item.BladeContents;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.config.PrepareSpawnTask;
import net.minecraft.server.players.NameAndId;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;

public final class ReconnectTest {
    private static void check(boolean ok, String message) {
        if (!ok) throw new IllegalStateException("reconnect: " + message);
    }

    // The mock server player has the connection required by PlayerList.remove.
    @SuppressWarnings("removal")
    public static void run(GameTestHelper helper) {
        var level = helper.getLevel();
        var server = level.getServer();
        var players = server.getPlayerList();
        var first = helper.makeMockServerPlayerInLevel();
        // Reuse the profile only within this run so stale player files cannot satisfy the test.
        var profile = first.getGameProfile();
        var pos = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(2, 3, 2)));
        first.snapTo(pos.add(1, 0, 0));

        var stored = MigrationTest.blade();
        stored.set(DataComponents.CUSTOM_NAME, Component.literal("Stored"));
        stored.setDamageValue(200);
        var cargo = new SimpleContainer(15);
        cargo.setItem(7, new ItemStack(Items.EMERALD, 4));
        BladeContents.store(stored, cargo, ItemStack.EMPTY);
        first.getInventory().setItem(9, stored.copy());

        var active = MigrationTest.blade();
        MigrationTest.pack(active);
        var expectedContents = active.get(DataComponents.CONTAINER);
        var mob = ToukenCraftEntities.TOUKEN_DANSHI.get(ToukenEnum.TEST).get()
                .create(level, EntitySpawnReason.COMMAND);
        mob.snapTo(pos);
        mob.setNoGravity(true);
        mob.setNoAi(true);
        mob.manifest(first, active);
        check(level.addFreshEntity(mob), "spawn");
        check(mob.mayOpen(first), "initial owner");
        MigrationTest.checkSlots(mob);

        // PrepareSpawnTask needs this area. Generate it before the uncapped GameTest
        // tick loop can outrun asynchronous chunk generation on a busy machine.
        ChunkPos.rangeClosed(first.chunkPosition(), PrepareSpawnTask.PREPARE_CHUNK_RADIUS)
                .forEach(chunk -> level.getChunk(chunk.x(), chunk.z()));
        players.remove(first);
        check(players.getPlayer(profile.id()) == null && first.isRemoved(), "logout");
        var login = new PrepareSpawnTask(server, new NameAndId(profile));
        login.start(packet -> {});
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(login.tick(), "waiting for spawn"))
                .thenExecute(() -> {
                    var connection = new Connection(PacketFlow.SERVERBOUND);
                    var channel = new EmbeddedChannel(connection);
                    try {
                        var second = login.spawnPlayer(connection, CommonListenerCookie.createInitial(profile, false));
                        check(second != first && players.getPlayer(profile.id()) == second, "same UUID, new session");
                        check(ItemStack.matches(stored, second.getInventory().getItem(9)), "stored blade and cargo");
                        check(level.getEntity(mob.getUUID()) == mob && mob.mayOpen(second), "owner access");
                        MigrationTest.checkSlots(mob);
                        mob.interact(second, InteractionHand.MAIN_HAND, Vec3.ZERO);
                        check(mob.isRemoved() && expectedContents.equals(second.getMainHandItem().get(DataComponents.CONTAINER)),
                                "returned cargo and armor");
                    } finally {
                        var online = players.getPlayer(profile.id());
                        if (online != null) players.remove(online);
                        if (!mob.isRemoved()) mob.discard();
                        login.close();
                        channel.finishAndReleaseAll();
                    }
                    ToukenCraft.LOGGER.info("Reconnect checks passed");
                }).thenSucceed();
    }
}
