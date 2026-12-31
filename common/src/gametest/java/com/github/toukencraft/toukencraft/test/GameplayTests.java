package com.github.toukencraft.toukencraft.test;

import com.github.toukencraft.toukencraft.ToukenCraft;
import com.github.toukencraft.toukencraft.data.ToukenEnum;
import com.github.toukencraft.toukencraft.data.TousouEnum;
import com.github.toukencraft.toukencraft.entity.ToukenEntity;
import com.github.toukencraft.toukencraft.init.ToukenCraftEntities;
import com.github.toukencraft.toukencraft.init.ToukenCraftItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

public final class GameplayTests {
    private static void check(boolean ok, String message) {
        if (!ok) throw new IllegalStateException(message);
    }

    private static void pass(GameTestHelper helper, String name) {
        ToukenCraft.LOGGER.info("Gameplay checks passed: {}", name);
        helper.succeed();
    }

    public static void recipes(GameTestHelper helper) {
        var level = helper.getLevel();
        recipe(level, "kashuu_kiyomitsu", "  I", "C  ", " FW");
        recipe(level, "kasen_kanesada", "  I", "   ", "CFW");
        recipe(level, "mutsunokami_yoshiyuki", "  W", " I ", "C F");
        recipe(level, "yamanbagiri_kunihiro", "  F", "C I", " W ");
        recipe(level, "hachisuka_kotetsu", "CI ", "   ", " WF");
        recipe(level, "uchiko", " P ", "PFP", "SP ");
        recipe(level, "tousou_bronze", "CB", "WF");
        recipe(level, "tousou_silver", "CI", "WF");
        recipe(level, "tousou_gold", "CG", "WF");
        pass(helper, "recipes");
    }

    // Independent patterns from the specification. CraftingInput trims the empty outer rows and columns.
    private static void recipe(ServerLevel level, String name, String... rows) {
        var expected = BuiltInRegistries.ITEM.getValue(ToukenCraft.id(name));
        for (int size = rows.length; size <= 3; size++) {
            for (int x = 0; x <= size - rows.length; x++) {
                for (int y = 0; y <= size - rows.length; y++) {
                    for (boolean mirror : new boolean[]{false, true}) {
                        var grid = new ArrayList<ItemStack>();
                        for (int i = 0; i < size * size; i++) grid.add(ItemStack.EMPTY);
                        for (int r = 0; r < rows.length; r++) {
                            for (int c = 0; c < rows.length; c++) {
                                var item = switch (rows[r].charAt(c)) {
                                    case 'C' -> Items.CHARCOAL;
                                    case 'I' -> Items.IRON_INGOT;
                                    case 'G' -> Items.GOLD_INGOT;
                                    case 'B' -> Items.COPPER_INGOT;
                                    case 'W' -> Items.WATER_BUCKET;
                                    case 'F' -> Items.FLINT;
                                    case 'P' -> Items.PAPER;
                                    case 'S' -> Items.STICK;
                                    case ' ' -> Items.AIR;
                                    default -> throw new IllegalArgumentException(name);
                                };
                                int column = mirror ? rows.length - 1 - c : c;
                                grid.set((y + r) * size + x + column, new ItemStack(item));
                            }
                        }
                        var label = name + " grid=" + size + " offset=" + x + "," + y + " mirror=" + mirror;
                        var input = CraftingInput.of(size, size, grid);
                        var recipe = level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, level)
                                .orElseThrow(() -> new IllegalStateException(label)).value();
                        var result = recipe.assemble(input);
                        check(result.is(expected) && result.getCount() == 1, label + " result " + result);
                        var rest = recipe.getRemainingItems(input);
                        for (int i = 0; i < input.size(); i++) {
                            var left = rest.get(i);
                            check(input.getItem(i).is(Items.WATER_BUCKET)
                                    ? left.is(Items.BUCKET) && left.getCount() == 1 : left.isEmpty(), label + " residue " + i);
                        }
                        var wrong = new ArrayList<>(grid);
                        wrong.set((y + 1) * size + x + 1, new ItemStack(Items.DIRT));
                        check(level.recipeAccess().getRecipeFor(RecipeType.CRAFTING,
                                CraftingInput.of(size, size, wrong), level).isEmpty(), label + " wrong input");
                    }
                }
            }
        }
    }

    public static void anvil(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        for (var blade : ToukenCraftItems.TOUKEN.values()) {
            repair(player, blade.get(), Items.IRON_INGOT, 390);
            repair(player, blade.get(), Items.DIAMOND, 0);
        }
        var bronze = ToukenCraftItems.TOUSOU.get(TousouEnum.BRONZE).get();
        repair(player, bronze, Items.COPPER_ORE, 120);
        repair(player, bronze, Items.DEEPSLATE_COPPER_ORE, 120);
        repair(player, bronze, Items.COPPER_INGOT, 0);
        repair(player, ToukenCraftItems.TOUSOU.get(TousouEnum.SILVER).get(), Items.IRON_INGOT, 192);
        repair(player, ToukenCraftItems.TOUSOU.get(TousouEnum.GOLD).get(), Items.GOLD_INGOT, 264);
        pass(helper, "anvil");
    }

    private static void repair(Player player, Item item, Item material, int gain) {
        var menu = new AnvilMenu(1, player.getInventory());
        var damaged = new ItemStack(item);
        int damage = damaged.getMaxDamage() - 1;
        damaged.setDamageValue(damage);
        menu.getSlot(AnvilMenu.INPUT_SLOT).set(damaged);
        menu.getSlot(AnvilMenu.ADDITIONAL_SLOT).set(new ItemStack(material));
        menu.createResult();
        var out = menu.getSlot(AnvilMenu.RESULT_SLOT).getItem();
        check(gain == 0 ? out.isEmpty() : out.is(item) && out.getDamageValue() == damage - gain && menu.getCost() == 1,
                item + " using " + material + " result=" + out + " cost=" + menu.getCost());
    }

    private static ToukenEntity danshi(GameTestHelper helper) {
        var mob = ToukenCraftEntities.TOUKEN_DANSHI.get(ToukenEnum.TEST).get()
                .create(helper.getLevel(), EntitySpawnReason.COMMAND);
        mob.snapTo(Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(2, 3, 2))));
        return mob;
    }

    public static void armor(GameTestHelper helper) {
        hit(helper, null, 4, 0, false);
        hit(helper, TousouEnum.BRONZE, 14, 0, false);
        hit(helper, TousouEnum.SILVER, 19, 1, false);
        hit(helper, TousouEnum.GOLD, 24, 2, false);
        hit(helper, TousouEnum.GOLD, 24, 2, true);
        pass(helper, "armor");
    }

    private static void hit(GameTestHelper helper, TousouEnum type, int armor, int toughness, boolean bypass) {
        var mob = danshi(helper);
        mob.setNoAi(true);
        mob.getInventory().setItem(0, new ItemStack(ToukenCraftItems.TOUSOU.get(TousouEnum.GOLD).get()));
        if (type != null) mob.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ToukenCraftItems.TOUSOU.get(type).get()));
        mob.tick(); // Apply attributes of the equipped stack.
        check(mob.getArmorValue() == armor && mob.getAttributeValue(Attributes.ARMOR_TOUGHNESS) == toughness,
                type + " defense " + mob.getArmorValue());
        var attacker = EntityTypes.ZOMBIE.create(helper.getLevel(), EntitySpawnReason.COMMAND);
        attacker.snapTo(mob.position().add(1, 0, 0));
        var damage = bypass ? mob.damageSources().magic() : mob.damageSources().mobAttack(attacker);
        check(damage.is(net.minecraft.tags.DamageTypeTags.BYPASSES_ARMOR) == bypass, "damage type");
        float before = mob.getHealth();
        float expected = bypass ? 10 : CombatRules.getDamageAfterAbsorb(mob, 10, damage, armor, toughness);
        check(mob.hurtServer(helper.getLevel(), damage, 10), "hit " + type);
        check(Math.abs(before - mob.getHealth() - expected) < 0.0001, type + " expected damage " + expected
                + " actual " + (before - mob.getHealth()));
        check(mob.getItemBySlot(EquipmentSlot.CHEST).getDamageValue() == (type == null || bypass ? 0 : 2),
                type + " armor wear bypass=" + bypass);
        check(mob.getInventory().getItem(0).getDamageValue() == 0, "cargo wear");
    }

    // Access the actual protected selectors without changing the production entity or registering duplicate goals.
    private static GoalSelector selector(Mob mob, String name) {
        try {
            var field = Mob.class.getDeclaredField(name);
            field.setAccessible(true);
            return (GoalSelector) field.get(mob);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(name, e);
        }
    }

    private static Player bind(GameTestHelper helper, ToukenEntity mob) {
        var owner = helper.makeMockPlayer(GameType.SURVIVAL);
        owner.snapTo(mob.position().add(1, 0, 0));
        mob.setTame(true, true);
        mob.setOwner(owner);
        owner.tickCount = mob.tickCount = 10; // A combat event at tick zero looks like no event to the goals.
        return owner;
    }

    public static void follow(GameTestHelper helper) {
        var mob = danshi(helper);
        var owner = bind(helper, mob);
        var goal = selector(mob, "goalSelector").getAvailableGoals().stream().map(WrappedGoal::getGoal)
                .filter(FollowOwnerGoal.class::isInstance).findFirst().orElseThrow();
        owner.snapTo(mob.position().add(9.99, 0, 0));
        check(!goal.canUse(), "started below 10");
        owner.snapTo(mob.position().add(10, 0, 0));
        check(goal.canUse(), "did not start at 10");
        goal.start();
        // A pending path isolates the stop distance from path completion.
        var pos = mob.blockPosition().east(4);
        var path = new Path(List.of(new Node(pos.getX(), pos.getY(), pos.getZ())), pos, true);
        check(mob.getNavigation().moveTo(path, 1), "test path");
        owner.snapTo(mob.position().add(2.01, 0, 0));
        check(goal.canContinueToUse(), "stopped above 2");
        owner.snapTo(mob.position().add(2, 0, 0));
        check(!goal.canContinueToUse(), "did not stop at 2");
        goal.stop();
        owner.snapTo(mob.position().add(11.99, 0, 0));
        check(!mob.shouldTryTeleportToOwner(), "teleport below 12");
        owner.snapTo(mob.position().add(12, 0, 0));
        check(mob.shouldTryTeleportToOwner(), "teleport at 12");
        pass(helper, "follow");
    }

    public static void targets(GameTestHelper helper) {
        var level = helper.getLevel();
        var mob = danshi(helper);
        var owner = bind(helper, mob);
        var first = EntityTypes.ZOMBIE.create(level, EntitySpawnReason.COMMAND);
        var second = EntityTypes.ZOMBIE.create(level, EntitySpawnReason.COMMAND);
        first.snapTo(mob.position().add(1, 0, 0));
        second.snapTo(mob.position().add(0, 0, 1));
        check(!mob.wantsToAttack(owner, owner), "attacking owner");
        check(!mob.wantsToAttack(EntityTypes.CREEPER.create(level, EntitySpawnReason.COMMAND), owner), "creeper");
        check(!mob.wantsToAttack(EntityTypes.GHAST.create(level, EntitySpawnReason.COMMAND), owner), "ghast");
        var horse = EntityTypes.HORSE.create(level, EntitySpawnReason.COMMAND);
        horse.setTamed(true);
        check(!mob.wantsToAttack(horse, owner), "tamed horse");
        var pet = danshi(helper);
        bind(helper, pet);
        check(!mob.wantsToAttack(pet, owner), "tamed animal");
        owner.setLastHurtMob(first);
        // Vanilla checks the damage source as well as the last attacker.
        check(owner.hurtServer(level, owner.damageSources().mobAttack(second), 1), "owner hit");
        selector(mob, "targetSelector").tick();
        check(mob.getTarget() == first, "owner attack priority");

        var guard = danshi(helper);
        var guarded = bind(helper, guard);
        check(guarded.hurtServer(level, guarded.damageSources().mobAttack(second), 1), "guarded owner hit");
        guard.setLastHurtByMob(first);
        selector(guard, "targetSelector").tick();
        check(guard.getTarget() == second, "defense priority");

        var defender = danshi(helper);
        bind(helper, defender);
        defender.setLastHurtByMob(first);
        selector(defender, "targetSelector").tick();
        check(defender.getTarget() == first, "retaliation");

        var scout = danshi(helper);
        bind(helper, scout);
        var goals = selector(scout, "targetSelector");
        var skeleton = EntityTypes.SKELETON.create(level, EntitySpawnReason.COMMAND);
        skeleton.snapTo(second.position());
        try {
            check(level.addFreshEntity(first), "zombie spawn");
            scout.getRandom().setSeed(1234);
            // NearestAttackableTargetGoal polls on randomized intervals.
            for (int i = 0; i < 100; i++) goals.tick();
            check(scout.getTarget() == null, "unprovoked zombie");
            check(level.addFreshEntity(skeleton), "skeleton spawn");
            for (int i = 0; i < 100 && scout.getTarget() == null; i++) goals.tick();
            check(scout.getTarget() == skeleton, "skeleton priority");
        } finally {
            first.discard();
            skeleton.discard();
        }
        pass(helper, "targets");
    }
}
