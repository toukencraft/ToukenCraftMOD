package com.github.toukencraft.toukencraft.test.manual.environment;

import com.mojang.serialization.Lifecycle;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

public final class TestWorld {
    // Keep worlds created with the experimental all-dimensions preset separate.
    public static final String NAME = "ToukenCraft-Manual-Flat";

    // Use the flat generator's original surface, so resetting never stacks another floor.
    public static int feetY(ServerLevel level) {
        return level.getChunkSource().getGenerator().getSpawnHeight(level) + 1;
    }

    public static BlockPos floor(ServerLevel level, int x, int z) {
        return new BlockPos(x, feetY(level) - 1, z);
    }

    public static void reset(ServerLevel level, boolean check) {
        var server = level.getServer();
        if (check && server.getWorldData().worldGenSettingsLifecycle() != Lifecycle.stable()) {
            throw new IllegalStateException("Manual test world uses non-stable generation settings");
        }
        server.setDifficulty(Difficulty.NORMAL, true);
        server.getGameRules().set(GameRules.SPAWN_MOBS, false, server);
        server.getGameRules().set(GameRules.ADVANCE_TIME, false, server);
        server.getGameRules().set(GameRules.ADVANCE_WEATHER, false, server);
        server.getGameRules().set(GameRules.SHOW_ADVANCEMENT_MESSAGES, false, server);
        server.setWeatherParameters(6000, 0, false, false);
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), "time set noon");
        int y = feetY(level);
        // Include actors left below ground by earlier versions of the manual test.
        var area = new AABB(-40, level.getMinY(), -40, 41, y + 30, 41);
        level.getEntities((Entity) null, area, e -> !(e instanceof Player)).forEach(Entity::discard);
        for (int x = -12; x <= 12; x++) {
            for (int z = -18; z <= 18; z++) {
                var block = (Math.abs(x) == 12 || Math.abs(z) == 18) ? Blocks.SMOOTH_STONE
                        : (z % 5 == 0 ? Blocks.CONCRETE.lightGray() : Blocks.CONCRETE.white());
                var floor = floor(level, x, z);
                level.setBlockAndUpdate(floor, block.defaultBlockState());
                for (int h = 1; h <= 5; h++) {
                    var pos = floor.above(h);
                    if (!level.isEmptyBlock(pos)) level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
                }
                if (check && level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) != y) {
                    throw new IllegalStateException("Manual test floor is not exposed at " + floor);
                }
            }
        }
    }
}
