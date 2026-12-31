package com.github.toukencraft.toukencraft.test.manual.environment;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.phys.AABB;

public final class TestWorld {
    public static final int Y = -59;
    public static final String NAME = "ToukenCraft-Manual";
    public static BlockPos floor(int x, int z) { return new BlockPos(x, Y - 1, z); }

    public static void reset(ServerLevel level) {
        var server = level.getServer();
        server.setDifficulty(Difficulty.NORMAL, true);
        level.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, server);
        level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, server);
        level.getGameRules().getRule(GameRules.RULE_WEATHER_CYCLE).set(false, server);
        level.getGameRules().getRule(GameRules.RULE_ANNOUNCE_ADVANCEMENTS).set(false, server);
        level.setWeatherParameters(6000, 0, false, false);
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), "time set noon");
        var area = new AABB(-40, Y - 6, -40, 41, Y + 30, 41);
        level.getEntities((Entity) null, area, e -> !(e instanceof Player)).forEach(Entity::discard);
        for (int x = -12; x <= 12; x++) {
            for (int z = -18; z <= 18; z++) {
                var block = (Math.abs(x) == 12 || Math.abs(z) == 18) ? Blocks.SMOOTH_STONE
                        : (z % 5 == 0 ? Blocks.LIGHT_GRAY_CONCRETE : Blocks.WHITE_CONCRETE);
                level.setBlockAndUpdate(floor(x, z), block.defaultBlockState());
                for (int h = 1; h <= 5; h++) {
                    var pos = floor(x, z).above(h);
                    if (!level.isEmptyBlock(pos)) level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
                }
            }
        }
    }
}
