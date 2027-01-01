package com.github.toukencraft.toukencraft.test;

import com.github.toukencraft.toukencraft.ToukenCraft;
import com.github.toukencraft.toukencraft.data.*;
import com.github.toukencraft.toukencraft.entity.ToukenEntity;
import com.github.toukencraft.toukencraft.init.*;
import com.github.toukencraft.toukencraft.item.BladeContents;
import com.github.toukencraft.toukencraft.menu.ToukenGuiMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class MigrationTest {
    private static final InteractionHand HAND = InteractionHand.MAIN_HAND;

    private static void check(boolean valid, String name) {
        if (!valid) throw new IllegalStateException(name);
    }

    static ItemStack blade() {
        return new ItemStack(ToukenCraftItems.TOUKEN.get(ToukenEnum.TEST).get());
    }

    static void pack(ItemStack blade) {
        var cargo = new SimpleContainer(15);
        cargo.setItem(0, new ItemStack(Items.DIRT, 2));
        cargo.setItem(14, new ItemStack(Items.DIRT, 3));
        var armor = new ItemStack(ToukenCraftItems.TOUSOU.get(TousouEnum.GOLD).get());
        armor.setDamageValue(12);
        BladeContents.store(blade, cargo, armor);
    }

    static void checkSlots(ToukenEntity entity) {
        var cargo = entity.getInventory();
        for (int i = 0; i < 15; i++) {
            check(cargo.getItem(i).getCount() == (i == 0 ? 2 : i == 14 ? 3 : 0), "cargo slot " + i);
        }
        check(entity.getItemBySlot(EquipmentSlot.CHEST).getDamageValue() == 12, "armor durability");
    }

    private static InteractionResult use(ServerPlayer player, BlockPos floor) {
        var hit = new BlockHitResult(Vec3.atCenterOf(floor).add(0, 0.5, 0), Direction.UP, floor, false);
        return player.getMainHandItem().useOn(new UseOnContext(player, HAND, hit));
    }

    private static void checkDrops(ServerLevel level, BlockPos pos, int expectedDamage, String scenario) {
        int dirt = 0;
        int armor = 0;
        for (var item : level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(5))) {
            var stack = item.getItem();
            if (stack.is(Items.DIRT)) dirt += stack.getCount();
            else if (stack.is(ToukenCraftItems.TOUSOU.get(TousouEnum.GOLD).get())) {
                check(stack.getDamageValue() == expectedDamage, scenario + ": dropped armor durability");
                armor += stack.getCount();
            } else throw new IllegalStateException(scenario + ": unexpected drop " + stack);
            item.discard();
        }
        check(dirt == 5 && armor == 1, scenario + ": expected five dirt and one armor, got " + dirt + " and " + armor);
    }

    private static void interactions(GameTestHelper helper, ServerPlayer owner, ToukenEntity mob) {
        var other = helper.makeMockPlayer(GameType.SURVIVAL);
        other.snapTo(owner.position());
        var name = Component.literal("A");
        var tag = new ItemStack(Items.NAME_TAG);
        tag.set(DataComponents.CUSTOM_NAME, name);
        other.setItemInHand(HAND, tag);
        other.interactOn(mob, HAND, Vec3.ZERO);
        check(!mob.hasCustomName() && tag.getCount() == 1, "denied rename");
        owner.setItemInHand(HAND, tag.copy());
        owner.interactOn(mob, HAND, Vec3.ZERO);
        check(owner.getMainHandItem().isEmpty() && name.equals(mob.getCustomName())
                && name.equals(mob.getMainHandItem().getCustomName()), "name tag");
        other.setItemInHand(HAND, new ItemStack(Items.NAME_TAG));
        other.interactOn(mob, HAND, Vec3.ZERO);
        check(name.equals(mob.getCustomName()) && !mob.mayOpen(other), "denied clear / inventory access");
        owner.setItemInHand(HAND, new ItemStack(Items.NAME_TAG));
        owner.interactOn(mob, HAND, Vec3.ZERO);
        check(!mob.hasCustomName() && !mob.getMainHandItem().has(DataComponents.CUSTOM_NAME)
                && owner.getMainHandItem().getCount() == 1, "name clear");
        var powder = new ItemStack(ToukenCraftItems.UCHIKO.get());
        other.setItemInHand(HAND, powder.copy());
        other.interactOn(mob, HAND, Vec3.ZERO);
        check(mob.getHealth() == 20 && other.getMainHandItem().getDamageValue() == 0, "denied treatment");
        owner.setItemInHand(HAND, powder);
        owner.setShiftKeyDown(true);
        owner.interactOn(mob, HAND, Vec3.ZERO);
        check(mob.getHealth() == 21 && powder.getDamageValue() == 1, "treatment while sneaking");
        mob.setHealth(40);
        owner.interactOn(mob, HAND, Vec3.ZERO);
        check(powder.getDamageValue() == 1, "full health treatment");
        owner.setShiftKeyDown(false);
        owner.setItemInHand(HAND, ItemStack.EMPTY);
        other.setItemInHand(HAND, ItemStack.EMPTY);
        other.interactOn(mob, HAND, Vec3.ZERO);
        check(mob.isAlive() && other.getMainHandItem().isEmpty(), "denied dismissal");
        mob.setHealth(20);
    }

    private static void equipment(ServerPlayer owner, ToukenEntity mob, ToukenGuiMenu menu) {
        var armorSlot = menu.getSlot(52);
        check(armorSlot.getMaxStackSize() == 1, "single armor slot");
        for (var item : BuiltInRegistries.ITEM) {
            var stack = item.getDefaultInstance();
            check(armorSlot.mayPlace(stack) == stack.is(ToukenCraftTags.TOUSOU_ITEMS), "armor tag: " + item);
        }
        check(!menu.quickMoveStack(owner, 52).isEmpty(), "remove armor");
        check(mob.getItemBySlot(EquipmentSlot.CHEST).isEmpty()
                && owner.getInventory().getItem(8).getDamageValue() == 12, "armor to hotbar");
        check(!menu.quickMoveStack(owner, 50).isEmpty(), "equip from hotbar");
        checkSlots(mob);
        owner.getInventory().setItem(9, new ItemStack(Items.COBBLESTONE));
        menu.quickMoveStack(owner, 15);
        check(mob.getInventory().getItem(1).is(Items.COBBLESTONE), "pack from inventory");
        menu.quickMoveStack(owner, 1);
        checkSlots(mob);
        owner.getInventory().setItem(8, ItemStack.EMPTY);
    }

    // 26.1.2's plain makeMockPlayer does not provide the server connection needed for menu packets.
    @SuppressWarnings("removal")
    public static void run(GameTestHelper helper) {
        int max = blade().getMaxDamage();
        check(max == 1561, "max damage");
        for (int remaining = 1; remaining <= max; remaining++) {
            float health = BladeHealth.health(remaining, max, 40);
            check(BladeHealth.remaining(health, 40, max) == remaining, "round trip: " + remaining);
        }
        ServerLevel level = helper.getLevel();
        // GameTest waits for the structure chunk only. Both death and blade-break
        // drops must be visible to entity queries in the same tick.
        BlockPos floor = helper.absolutePos(new BlockPos(0, 2, 0));
        BlockPos beside = ChunkPos.containing(floor).contains(floor.east()) ? floor.east() : floor.west();
        for (int i = 1; i <= 4; i++) level.setBlockAndUpdate(floor.above(i), Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(floor, Blocks.STONE.defaultBlockState());
        var owner = helper.makeMockServerPlayerInLevel();
        owner.getAbilities().instabuild = false;
        owner.snapTo(Vec3.atBottomCenterOf(beside.above()));
        var sword = blade();
        sword.setDamageValue(max - 1);
        pack(sword);
        owner.setItemInHand(HAND, sword);
        level.setBlockAndUpdate(floor.above(2), Blocks.STONE.defaultBlockState());
        var before = sword.copy();
        check(use(owner, floor) == InteractionResult.FAIL, "blocked summon");
        check(ItemStack.matches(before, owner.getMainHandItem()), "blocked summon mutated stack");
        level.setBlockAndUpdate(floor.above(2), Blocks.AIR.defaultBlockState());
        check(use(owner, floor).consumesAction() && owner.getMainHandItem().isEmpty(), "summon");
        var entities = level.getEntitiesOfClass(ToukenEntity.class, new AABB(floor).inflate(4));
        check(entities.size() == 1, "entity count");
        var mob = entities.getFirst();
        check(mob.isOwnedBy(owner) && mob.getHealth() > 0 && mob.getHealth() < 0.03f, "owner / low HP");
        checkSlots(mob);
        mob.addTag("tc_check");
        mob.setHealth(20);
        interactions(helper, owner, mob);
        var data = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
        check(mob.save(data), "entity save");
        var input = TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), data.buildResult());
        mob.getInventory().clearContent();
        mob.load(input);
        checkSlots(mob);
        check(mob.isOwnedBy(owner) && mob.getHealth() == 20, "reload");
        var menu = new ToukenGuiMenu(7, owner.getInventory(), mob);
        check(menu.stillValid(owner) && menu.slots.size() == 53, "menu validity");
        menu.clicked(51, 0, ContainerInput.PICKUP, owner);
        check(menu.quickMoveStack(owner, 51).isEmpty() && !mob.getMainHandItem().isEmpty(), "fixed blade slot");
        equipment(owner, mob, menu);
        owner.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ToukenCraftItems.UCHIKO.get()));
        mob.interact(owner, HAND, Vec3.ZERO);
        check(owner.getOffhandItem().getDamageValue() == 0, "other hand unchanged");
        check(!menu.stillValid(owner), "stale menu");
        check(owner.getMainHandItem().getDamageValue() == max - 781, "dismiss rounding");
        check(use(owner, floor).consumesAction(), "resummon");
        var next = level.getEntitiesOfClass(ToukenEntity.class, new AABB(floor).inflate(4)).getFirst();
        checkSlots(next);
        check(next.entityTags().contains("tc_check") && !next.getUUID().equals(mob.getUUID()), "identity");
        boolean drops = level.getGameRules().get(GameRules.MOB_DROPS);
        try {
            level.getGameRules().set(GameRules.MOB_DROPS, false, level.getServer());
            var cursed = new ItemStack(Items.IRON_SWORD);
            cursed.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                    .getOrThrow(Enchantments.VANISHING_CURSE), 1);
            next.getInventory().setItem(1, cursed);
            next.kill(level);
            checkDrops(level, floor, 12, "death with mob_drops disabled");
            level.getGameRules().set(GameRules.MOB_DROPS, true, level.getServer());
            var offhand = blade();
            pack(offhand);
            owner.setItemInHand(InteractionHand.OFF_HAND, offhand);
            var hit = new BlockHitResult(Vec3.atCenterOf(floor).add(0, 0.5, 0), Direction.UP, floor, false);
            check(offhand.useOn(new UseOnContext(owner, InteractionHand.OFF_HAND, hit)).consumesAction()
                    && owner.getOffhandItem().isEmpty(), "offhand summon");
            var last = level.getEntitiesOfClass(ToukenEntity.class, new AABB(floor).inflate(4)).stream()
                    .filter(ToukenEntity::isAlive).findFirst().orElseThrow();
            last.hurtServer(level, level.damageSources().playerAttack(owner), 1000);
            check(!last.isAlive(), "player kill");
            check(level.getEntitiesOfClass(ExperienceOrb.class, new AABB(floor).inflate(5)).isEmpty(), "no XP");
            checkDrops(level, floor, 12 + 250, "player kill");
        } finally {
            level.getGameRules().set(GameRules.MOB_DROPS, drops, level.getServer());
        }
        for (boolean mining : new boolean[] {false, true}) {
            var weapon = blade();
            pack(weapon);
            weapon.setDamageValue(max - 1);
            owner.setItemInHand(HAND, weapon);
            if (mining) weapon.mineBlock(level, Blocks.STONE.defaultBlockState(), floor, owner);
            else weapon.postHurtEnemy(next, owner);
            check(weapon.isEmpty(), "weapon broke");
            checkDrops(level, floor, 12, mining ? "blade broke mining" : "blade broke attacking");
        }
        // Keep the mock owner on solid ground while the server ticks.
        level.setBlockAndUpdate(beside, Blocks.STONE.defaultBlockState());
        var sequence = helper.startSequence();
        for (int remaining : new int[] {1, 38, 39, 40}) {
            sequence.thenExecute(() -> {
                var damaged = blade();
                damaged.setDamageValue(max - remaining);
                pack(damaged);
                owner.setItemInHand(HAND, damaged);
                check(use(owner, floor).consumesAction(), "low HP summon " + remaining);
                checkHealth(level, floor, owner, remaining);
            }).thenIdle(5).thenExecute(() -> {
                var active = checkHealth(level, floor, owner, remaining);
                check(active.tickCount > 0, "entity did not tick");
                reloadHealth(level, active);
                checkHealth(level, floor, owner, remaining);
            }).thenIdle(5).thenExecute(() -> {
                var active = checkHealth(level, floor, owner, remaining);
                active.interact(owner, HAND, Vec3.ZERO);
                var returned = owner.getMainHandItem();
                check(active.isRemoved() && returned.is(blade().getItem())
                        && returned.getDamageValue() == max - remaining, "low HP dismissal " + remaining);

                check(use(owner, floor).consumesAction(), "low HP resummon");
                var patient = checkHealth(level, floor, owner, remaining);
                float hp = patient.getHealth();
                var powder = new ItemStack(ToukenCraftItems.UCHIKO.get());
                owner.setItemInHand(HAND, powder);
                owner.interactOn(patient, HAND, Vec3.ZERO);
                check(patient.getHealth() == hp + 1 && powder.getDamageValue() == 1, "low HP treatment");
                owner.setItemInHand(HAND, ItemStack.EMPTY);
                patient.interact(owner, HAND, Vec3.ZERO);
                check(patient.isRemoved() && owner.getMainHandItem().getDamageValue() == max - remaining - 39,
                        "treated blade durability " + remaining);

                var fragile = blade();
                fragile.setDamageValue(max - remaining);
                pack(fragile);
                owner.setItemInHand(HAND, fragile);
                check(use(owner, floor).consumesAction(), "low HP death setup");
                var victim = checkHealth(level, floor, owner, remaining);
                victim.hurtServer(level, level.damageSources().playerAttack(owner), 1000);
                check(!victim.isAlive(), "low HP lethal hit");
                checkDrops(level, floor, 12 + 250, "low HP death");
                check(level.getEntitiesOfClass(ExperienceOrb.class, new AABB(floor).inflate(5)).isEmpty(), "low HP XP");
                victim.discard();
                ToukenCraft.LOGGER.info("Low HP checks passed: remaining={}, HP={}", remaining, hp);
            });
        }
        sequence.thenExecute(() -> ToukenCraft.LOGGER.info("Migration checks passed, including all {} durability values", max))
                .thenSucceed();
    }

    private static ToukenEntity checkHealth(ServerLevel level, BlockPos floor, ServerPlayer owner, int remaining) {
        var living = level.getEntitiesOfClass(ToukenEntity.class, new AABB(floor).inflate(4)).stream()
                .filter(ToukenEntity::isAlive).toList();
        check(living.size() == 1 && owner.getMainHandItem().isEmpty(), "living summon " + remaining);
        var entity = living.getFirst();
        check(entity.isOwnedBy(owner) && entity.getHealth() == 40f * remaining / 1561,
                "remaining " + remaining + " actual HP " + entity.getHealth());
        checkSlots(entity);
        return entity;
    }

    private static void reloadHealth(ServerLevel level, ToukenEntity mob) {
        var data = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
        check(mob.save(data), "save low HP");
        var input = TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), data.buildResult());
        // A missing Health field must not pass just because we reload the same object.
        mob.setHealth(40);
        mob.getInventory().clearContent();
        mob.load(input);
    }
}
