package com.tarkrakov.tearsofink.entity;

import com.tarkrakov.tearsofink.block.ModBlocks;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static com.tarkrakov.tearsofink.entity.ThirstyRules.*;

public final class ThirstyGameTests implements FabricGameTest {
    // Reserve the actual fixture volume, rather than constructing eight-block arenas
    // outside the tiny Fabric empty template (including the ascent clearance).
    private static final String ARENA = "toi-thirsty-tests:arena";
    @GameTest(template = EMPTY_STRUCTURE)
    public void roundAndSpawnLimits(GameTestHelper test) {
        UUID first = UUID.randomUUID(), second = UUID.randomUUID(), third = UUID.randomUUID();
        Set<UUID> all = Set.of(first, second, third);
        Round round = new Round(List.of(first, second, third), 10);
        check(test, !round.begin(first, 9) && round.begin(first, 10), "Round opening");
        check(test, !round.begin(second, 10 + STAGGER - 1) && round.begin(second, 10 + STAGGER), "Stagger");
        round.retreat(first); // The result of contact, including a miss, does not change the protocol.
        check(test, !round.complete(all, 55) && !round.begin(first, 55), "One attempt, and retreat still pending");
        round.finish(first);
        check(test, round.done(first) && !round.begin(first, 60), "A returned hunter cannot attack twice");
        check(test, round.complete(Set.of(first), 60), "Death and unload release slots");
        check(test, PLAYER_DETECT > DETECT && PLAYER_LEASH >= PLAYER_DETECT, "Player detection range");
        check(test, !canLaunch(true, true, false) && canLaunch(true, true, true)
                && !canLaunch(true, false, true) && canLaunch(false, true, false),
                "Player pounce requires actual canopy support, wildlife may launch from ground");
        check(test, !round.begin(third, 61), "A reloaded member cannot rejoin this round");
        Round next = new Round(List.of(first, third), 100);
        check(test, next.begin(first, 100), "Next round permits a fresh attempt");
        check(test, !next.complete(Set.of(first, third), next.deadline - 1)
                && next.complete(Set.of(first, third), next.deadline), "Timeout clears a blocked approach");

        check(test, packSize(0, 2) == 1 && packSize(1, 0) == 3 && packSize(9, 2) == 5, "Natural pack sizes");
        check(test, !spawnDistance(SPAWN_MIN * SPAWN_MIN - 1) && spawnDistance(SPAWN_MIN * SPAWN_MIN)
                && spawnDistance(SPAWN_MAX * SPAWN_MAX) && !spawnDistance(SPAWN_MAX * SPAWN_MAX + 1)
                && !separates(PACK_SPACING * PACK_SPACING - 1) && separates(PACK_SPACING * PACK_SPACING),
                "Spawn and spacing boundaries");
        Arc drop = new Arc(6, -5, 0, 15);
        double height = 0;
        for (int i = 1; i <= drop.ticks(); i++) height += drop.rise(i);
        check(test, Math.abs(height + 5) < .00001 && drop.rise(1) > 0 && drop.rise(15) < 0
                && drop.withinSpeed(.92, 1.48), "Ballistic descent reaches the predicted landing");
        test.succeed();
    }

    @GameTest(template = ARENA, timeoutTicks = 135)
    public void pounceThroughLeavesAndLand(GameTestHelper test) {
        setupPounce(test);
        ThirstyEntity mob = test.spawn(ModMobs.THIRSTY, new BlockPos(1, 4, 3));
        Cow prey = test.spawnWithNoFreeWill(EntityType.COW, new BlockPos(6, 1, 3));
        preparePounceRound(test, mob, prey);
        float health = prey.getHealth();
        var level = test.getLevel();
        BlockPos perch = test.absolutePos(new BlockPos(1, 4, 3));
        check(test, ThirstyTerrain.supported(level, perch), "Leaf perch was rejected");
        check(test, !ThirstyTerrain.supported(level, perch.above()), "An unsupported landing was accepted");
        check(test, !ThirstyTerrain.supported(level, test.absolutePos(new BlockPos(3, 1, 3))),
                "A body intersecting leaves was accepted as a landing");
        boolean[] airborne = {false}, crossed = {false};
        test.onEachTick(() -> {
            if (mob.clip() == ThirstyEntity.Clip.POUNCE_AIR && !mob.onGround()) {
                airborne[0] = true;
                if (mob.ignoresLeaves() && ThirstyTerrain.inLeaves(level, mob.getBoundingBox())) crossed[0] = true;
            }
        });
        test.succeedWhen(() -> {
            check(test, airborne[0] && crossed[0], "No physical leap through the leaf curtain");
            check(test, prey.getHealth() == health - 6, "Expected one pounce hit for 6 damage");
            check(test, mob.onGround() && !mob.ignoresLeaves(), "The hunter has not recovered normal footing");
        });
    }

    @GameTest(template = ARENA, timeoutTicks = 150)
    public void solidWallStopsAnAirbornePounce(GameTestHelper test) {
        setupPounce(test);
        ThirstyEntity mob = test.spawn(ModMobs.THIRSTY, new BlockPos(1, 4, 3));
        Cow prey = test.spawnWithNoFreeWill(EntityType.COW, new BlockPos(6, 1, 3));
        var pack = preparePounceRound(test, mob, prey);
        float health = prey.getHealth();
        boolean[] wall = {false}, approached = {false};
        double wallX = test.absolutePos(new BlockPos(4, 1, 3)).getX();
        test.onEachTick(() -> {
            if (!wall[0] && mob.clip() == ThirstyEntity.Clip.POUNCE_AIR) {
                wall[0] = true;
                for (int y = 1; y <= 7; y++) for (int z = 1; z <= 6; z++) test.setBlock(4, y, z, Blocks.STONE);
            }
            if (!wall[0]) return;
            // Observe the actual interrupted flight and its landing, not a later
            // retreat or legal climb. The whole body must stay before the wall.
            check(test, prey.getHealth() == health, "Pounce damaged a target behind solid stone");
            check(test, mob.getBoundingBox().maxX <= wallX + .01, "Pounce crossed solid stone");
            check(test, !mob.noPhysics && !mob.phasingUp(), "Pounce enabled emergency ascent noclip");
            if (mob.getBoundingBox().maxX >= wallX - .12) approached[0] = true;
            if (mob.clip() != ThirstyEntity.Clip.POUNCE_AIR && mob.onGround() && !mob.ignoresLeaves()) {
                check(test, approached[0], "The interrupted pounce never reached the wall");
                test.succeed();
            }
        });
        test.runAtTickTime(145, () -> test.fail("Interrupted pounce did not finish: wallPlaced="
                + wall[0] + ", approached=" + approached[0] + ", clip=" + mob.clip()
                + ", position=" + mob.position() + ", wallX=" + wallX
                + ", ground=" + mob.onGround() + ", leaves=" + mob.ignoresLeaves()
                + ", target=" + mob.getTarget() + ", round=" + (pack.round == null ? "none"
                : pack.round.waiting(mob.getUUID()) ? "waiting" : pack.round.attacking(mob.getUUID())
                ? "attacking" : pack.round.withdrawing(mob.getUUID()) ? "withdrawing" : "other")));
    }

    @GameTest(template = ARENA, timeoutTicks = 190)
    public void sharedAlarmAndStaggeredLaunch(GameTestHelper test) {
        arena(test);
        Cow prey = test.spawnWithNoFreeWill(EntityType.COW, new BlockPos(6, 1, 4));
        prey.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(100);
        prey.setHealth(100);
        // Keep the intended target in the test area even after an actual hit.
        prey.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);

        ThirstyEntity[] pack = new ThirstyEntity[3];
        UUID id = UUID.randomUUID();
        BlockPos home = test.absolutePos(new BlockPos(3, 1, 4));
        for (int i = 0; i < pack.length; i++) {
            Vec3 at = Vec3.atBottomCenterOf(test.absolutePos(new BlockPos(3, 1, i + 3)));
            ThirstyEntity member = ModMobs.THIRSTY.create(test.getLevel());
            member.moveTo(at);
            member.bind(id, home, false);
            test.getLevel().addFreshEntity(member);
            pack[i] = member;
        }
        // All members are in their shared open-ground staging area before the
        // staggered scan. A random pre-alarm stroll must not turn this test into
        // an unrelated wall-climbing scenario.
        var group = ThirstyPacks.of(test.getLevel()).get(id);
        check(test, group != null && group.members.size() == pack.length, "Pack membership was not registered");
        group.destination = home;
        long[] screams = {-1, -1, -1}, starts = {-1, -1, -1};
        test.onEachTick(() -> {
            for (int i = 0; i < pack.length; i++) {
                if (pack[i].clip() == ThirstyEntity.Clip.SCREAM && screams[i] < 0) screams[i] = pack[i].clipStart();
                if (pack[i].clip() == ThirstyEntity.Clip.POUNCE_AIR && starts[i] < 0) starts[i] = pack[i].clipStart();
            }
        });
        test.succeedWhen(() -> {
            long[] order = starts.clone();
            java.util.Arrays.sort(order);
            long lastScream = Math.max(screams[0], Math.max(screams[1], screams[2]));
            check(test, screams[0] >= 0 && screams[1] >= 0 && screams[2] >= 0, "A pack member did not answer");
            check(test, order[0] >= 0, "Not every pack member launched: " + java.util.Arrays.toString(starts));
            check(test, order[0] >= lastScream + ThirstyEntity.Clip.SCREAM.ticks,
                    "A member attacked before the pack's signal ended");
            check(test, order[1] - order[0] >= STAGGER && order[2] - order[1] >= STAGGER,
                    "Pack launches were not staggered");
        });
    }

    // Canopy routing reads the world heightmap, so the fixture needs an open sky.
    @GameTest(template = ARENA, timeoutTicks = 140, skyAccess = true)
    public void climbAndHopBetweenCrowns(GameTestHelper test) {
        arena(test);
        for (int y = 1; y <= 3; y++) test.setBlock(2, y, 2, ModBlocks.PALE_LOG);
        test.setBlock(2, 3, 3, ModBlocks.PALE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
        test.setBlock(6, 3, 3, ModBlocks.PALE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
        var level = test.getLevel();
        ThirstyEntity mob = test.spawn(ModMobs.THIRSTY, new BlockPos(2, 1, 3));
        BlockPos first = test.absolutePos(new BlockPos(2, 4, 3));
        BlockPos second = test.absolutePos(new BlockPos(6, 4, 3));
        ThirstyPacks.of(level).get(mob.getUUID()).destination = second;
        var route = ThirstyTerrain.climbAt(level, first.getX(), first.getZ());
        BlockPos trunk = test.absolutePos(new BlockPos(2, 1, 2));
        BlockPos foot = test.absolutePos(new BlockPos(2, 1, 3));
        var chunk = LoadedFaunaTerrain.chunk(level, foot);
        check(test, route != null && route.crown().equals(first) && route.foot().equals(foot)
                        && route.foot().relative(route.towardTrunk()).equals(trunk),
                "Climbing route missed the face of the trunk: " + route
                + ", expected crown=" + first + ", expected foot=" + foot
                + ", crown surface=" + ThirstyTerrain.surface(level, first.getX(), first.getZ(), true)
                + ", ground surface=" + ThirstyTerrain.surface(level, foot.getX(), foot.getZ(), false)
                + ", raw crown Y=" + (chunk == null ? "unloaded" : LoadedFaunaTerrain.surface(chunk, Heightmap.Types.MOTION_BLOCKING, first.getX(), first.getZ()))
                + ", raw ground Y=" + (chunk == null ? "unloaded" : LoadedFaunaTerrain.surface(chunk, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, foot.getX(), foot.getZ()))
                + ", crown support=" + ThirstyTerrain.supported(level, first)
                + ", foot support=" + ThirstyTerrain.supported(level, foot)
                + ", crown floor=" + level.getBlockState(first.below())
                + ", foot floor=" + level.getBlockState(foot.below())
                + ", trunk=" + level.getBlockState(trunk)
                + ", trunk tagged=" + level.getBlockState(trunk).is(BlockTags.LOGS)
                + ", chunks loaded=" + LoadedFaunaTerrain.loaded(level, ThirstyTerrain.body(Vec3.atBottomCenterOf(foot)), 2));

        boolean[] climbed = {false}, jumped = {false};
        test.onEachTick(() -> {
            if (mob.clip() == ThirstyEntity.Clip.CLIMB && mob.ignoresLeaves()
                    && ThirstyTerrain.inLeaves(level, mob.getBoundingBox())) climbed[0] = true;
            if (mob.clip() == ThirstyEntity.Clip.JUMP_AIR && !mob.ignoresLeaves()
                    && mob.getX() > first.getX() + 1) jumped[0] = true;
        });
        test.succeedWhen(() -> {
            check(test, climbed[0], "No physical climb through the canopy");
            check(test, jumped[0], "No physical leap between crowns");
            check(test, mob.onGround() && !mob.ignoresLeaves() && mob.blockPosition().equals(second),
                    "Canopy jump missed its physical leaf support");
        });
    }

    @GameTest(template = ARENA, timeoutTicks = 160)
    public void climbSolidWallWithoutPhasing(GameTestHelper test) {
        arena(test);
        for (int y = 1; y <= 5; y++) for (int z = 2; z <= 5; z++) test.setBlock(4, y, z, Blocks.STONE);
        for (int y = 6; y <= 9; y++) for (int z = 2; z <= 5; z++) test.setBlock(4, y, z, Blocks.AIR);
        ThirstyEntity mob = test.spawn(ModMobs.THIRSTY, new BlockPos(3, 1, 3));
        var level = test.getLevel();
        BlockPos top = test.absolutePos(new BlockPos(4, 6, 3));
        ThirstyPacks.of(level).get(mob.getUUID()).destination = top;
        boolean[] climbed = {false};
        test.onEachTick(() -> {
            if (mob.clip() == ThirstyEntity.Clip.CLIMB && mob.getY() > top.getY() - 3) {
                climbed[0] = true;
                check(test, !mob.ignoresLeaves(), "Wall climbing enabled leaf phasing");
                check(test, level.noBlockCollision(mob, mob.getBoundingBox().deflate(.005)),
                        "Wall climbing intersected solid blocks");
            }
        });
        test.succeedWhen(() -> {
            check(test, climbed[0] && mob.getY() >= top.getY() - .1 && mob.onGround(),
                    "The hunter did not physically climb and land atop the stone wall");
        });
    }

    @GameTest(template = ARENA, timeoutTicks = 220)
    public void blockedAscentPhasesThroughOverhang(GameTestHelper test) {
        arena(test);
        for (int z = 2; z <= 5; z++) {
            for (int y = 1; y <= 6; y++) test.setBlock(4, y, z, Blocks.STONE);
            for (int y = 3; y <= 5; y++) test.setBlock(3, y, z, Blocks.STONE);
            for (int y = 6; y <= 20; y++) test.setBlock(3, y, z, Blocks.AIR);
            for (int y = 7; y <= 20; y++) test.setBlock(4, y, z, Blocks.AIR);
        }
        var level = test.getLevel();
        ThirstyEntity mob = test.spawn(ModMobs.THIRSTY, new BlockPos(3, 1, 3));
        BlockPos top = test.absolutePos(new BlockPos(4, 7, 3));
        ThirstyPacks.of(level).get(mob.getUUID()).destination = top;
        long[] climbStarted = {-1};
        boolean[] phased = {false}, crossed = {false};
        test.onEachTick(() -> {
            if (mob.clip() == ThirstyEntity.Clip.CLIMB && climbStarted[0] < 0)
                climbStarted[0] = mob.clipStart();
            if (mob.phasingUp()) {
                if (!phased[0]) {
                    long elapsed = level.getGameTime() - climbStarted[0];
                    check(test, climbStarted[0] >= 0 && elapsed >= ThirstyEntity.STUCK_ASCENT_TICKS
                            && elapsed <= 20, "Blocked ascent did not recover promptly: " + elapsed);
                }
                phased[0] = true;
                if (!level.noBlockCollision(mob, mob.getBoundingBox().deflate(.005))) crossed[0] = true;
            }
            check(test, !mob.noPhysics, "Noclip leaked outside the recovery move");
        });
        test.succeedWhen(() -> {
            check(test, phased[0] && crossed[0], "Hunter did not phase through the solid overhang");
            check(test, !mob.phasingUp() && !mob.noPhysics && level.noBlockCollision(mob, mob.getBoundingBox().deflate(.005)),
                    "Hunter did not restore ordinary collision at the exit");
            check(test, mob.getY() >= top.getY() - 1.1, "Hunter did not reach the upper surface");
        });
    }

    @GameTest(template = ARENA, timeoutTicks = 100)
    public void diagonalTrunkGripReachesTop(GameTestHelper test) {
        arena(test);
        for (int y = 1; y <= 5; y++) test.setBlock(4, y, 4, Blocks.OAK_LOG);
        var level = test.getLevel();
        BlockPos top = test.absolutePos(new BlockPos(4, 6, 4));
        ThirstyEntity mob = test.spawn(ModMobs.THIRSTY, new BlockPos(3, 1, 3));
        ThirstyPacks.of(level).get(mob.getUUID()).destination = top;
        double[] highest = {mob.getY()};
        boolean[] climbed = {false};
        test.onEachTick(() -> {
            if (mob.clip() == ThirstyEntity.Clip.CLIMB) climbed[0] = true;
            if (climbed[0]) {
                // A short controlled settling step is normal; a fall back
                // down the trunk during the ascent is not.
                check(test, mob.getY() >= highest[0] - .35, "Hunter lost its grip at the trunk corner");
                highest[0] = Math.max(highest[0], mob.getY());
            }
            check(test, !mob.noPhysics, "Emergency movement leaked noclip");
        });
        test.succeedWhen(() -> {
            check(test, climbed[0] && mob.getY() >= top.getY() - .05 && mob.onGround()
                    && mob.blockPosition().equals(top) && !mob.phasingUp(),
                    "Hunter did not reach stable footing above the diagonal trunk");
            check(test, level.noBlockCollision(mob, mob.getBoundingBox().deflate(.005)),
                    "Hunter left recovery while intersecting a solid block");
        });
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void unloadedMemberKeepsPackSlot(GameTestHelper test) {
        var level = test.getLevel();
        BlockPos home = test.absolutePos(new BlockPos(2, 1, 2));
        ThirstyEntity member = ModMobs.THIRSTY.create(level);
        UUID id = UUID.randomUUID();
        member.bind(id, home, true);
        member.moveTo(Vec3.atBottomCenterOf(home));
        level.addFreshEntity(member);
        ThirstyPacks data = ThirstyPacks.of(level);
        check(test, !data.separated(home, null) && data.get(id).members.contains(member.getUUID()), "Pack was not reserved");
        data.get(id).round = new Round(List.of(member.getUUID()), level.getGameTime());
        member.remove(Entity.RemovalReason.UNLOADED_TO_CHUNK);
        check(test, data.get(id).members.contains(member.getUUID()) && !data.separated(home, null),
                "Unloading lost a member or permitted a replacement");
        check(test, !data.get(id).round.includes(member.getUUID()), "Unloading did not release the round slot");
        data.remove(id, member.getUUID());
        test.succeed();
    }

    private static ThirstyPacks.Pack preparePounceRound(GameTestHelper test, ThirstyEntity mob, Cow prey) {
        // Start after prey discovery and the alarm. The pack test covers both
        // naturally; here the entity still plans and executes the actual jump.
        var level = test.getLevel();
        var pack = ThirstyPacks.of(level).get(mob.getUUID());
        check(test, pack != null, "Pounce test pack not registered");
        pack.prey = prey.getUUID();
        pack.announcedPrey = prey.getUUID();
        pack.round = new Round(List.of(mob.getUUID()), level.getGameTime());
        return pack;
    }

    private static void setupPounce(GameTestHelper test) {
        arena(test);
        test.setBlock(1, 3, 3, Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
        for (int z = 2; z <= 4; z++) for (int y = 1; y <= 6; y++)
            test.setBlock(3, y, z, ModBlocks.PALE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
    }

    private static void arena(GameTestHelper test) {
        for (int x = 0; x < 8; x++) for (int z = 0; z < 8; z++) {
            test.setBlock(x, 0, z, Blocks.STONE);
            boolean edge = x == 0 || x == 7 || z == 0 || z == 7;
            for (int y = 1; y <= 20; y++) {
                test.setBlock(x, y, z, edge && y <= 7 ? Blocks.STONE : Blocks.AIR);
            }
        }
    }

    private static void check(GameTestHelper test, boolean condition, String message) {
        if (!condition) test.fail(message);
    }
}
