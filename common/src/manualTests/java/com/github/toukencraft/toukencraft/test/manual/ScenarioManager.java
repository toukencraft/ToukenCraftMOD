package com.github.toukencraft.toukencraft.test.manual;

import com.github.toukencraft.toukencraft.ToukenCraft;
import com.github.toukencraft.toukencraft.test.manual.environment.TestPlayer;
import com.github.toukencraft.toukencraft.test.manual.environment.TestWorld;
import com.github.toukencraft.toukencraft.test.manual.scenario.*;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;

import java.util.function.Supplier;

// All mutations happen on the integrated server thread.
public final class ScenarioManager {
    public enum Entry {
        Model(ModelScenario::new),
        Ride(RideScenario::new),
        Manifest(() -> new ManifestScenario(false)),
        Blocked(() -> new ManifestScenario(true)),
        Maintenance(MaintenanceScenario::new),
        Break(BreakScenario::new),
        Inventory(InventoryScenario::new),
        Tooltip(TooltipScenario::new),
        Follow(() -> new FollowScenario(false)),
        Restricted(() -> new FollowScenario(true)),
        Combat(CombatScenario::new);
        final Supplier<Scenario> factory;
        Entry(Supplier<Scenario> factory) { this.factory = factory; }
        public Component title() { return Component.translatable("toukencraft_test." + name()); }
    }

    private Scenario scenario;
    private long start;
    private int elapsed;
    private int revision = -1;

    public boolean update(ServerPlayer p, int request, Entry entry, boolean auto, boolean check, boolean repeat) {
        var server = p.serverLevel().getServer();
        if (p.serverLevel() != server.overworld() || server.isPublished()
                || !server.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize().getFileName().toString().equals(TestWorld.NAME)
                || !server.getWorldData().getLevelName().equals(TestWorld.NAME)) {
            return false;
        }
        if (revision != request) {
            revision = request;
            TestPlayer.reset(p);
            TestWorld.reset(p.serverLevel());
            scenario = entry.factory.get();
            scenario.setup(p);
            p.connection.send(new ClientboundSetCarriedItemPacket(0));
            p.inventoryMenu.broadcastChanges();
            p.sendSystemMessage(entry.title().copy().append(repeat ? " [↻] " : auto ? "  /  " : " [OFF] ").append(Component.translatable("toukencraft_test." + entry.name() + ".hint")));
            p.displayClientMessage(Component.translatable("toukencraft_test.keys"), true);
            start = p.serverLevel().getGameTime();
            elapsed = 0;
            ToukenCraft.LOGGER.info("Manual scenario ready: {} ({})", entry, p.getUUID());
        }
        long age = p.serverLevel().getGameTime() - start;
        // Catch up after slow rendering without executing an action twice.
        while (elapsed < Math.min(100, age)) {
            elapsed++;
            if (auto || entry == Entry.Combat) scenario.tick(p, elapsed);
        }
        if (check && elapsed >= 85) {
            scenario.verify(p);
            return true;
        }
        return repeat && age >= 140 && entry != Entry.Inventory && entry != Entry.Tooltip;
    }
}
