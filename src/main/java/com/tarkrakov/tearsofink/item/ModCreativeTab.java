package com.tarkrakov.tearsofink.item;

import com.tarkrakov.tearsofink.TearsOfInk;
import com.tarkrakov.tearsofink.block.ModBlocks;
import com.tarkrakov.tearsofink.block.WoodSet;
import com.tarkrakov.tearsofink.pantheon.LegendMemories;
import com.tarkrakov.tearsofink.pantheon.PrestigeReward;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

import java.util.function.Supplier;

/** Предметы Tears of Ink распределены по тематическим творческим вкладкам.
 * Старый ID main сохранён за строительной вкладкой; скрытые legacy/служебные предметы не выставляются.
 */
public final class ModCreativeTab {
	public static final CreativeModeTab TAB = register("main", () -> new ItemStack(ModBlocks.BIG_WALL_MAIN), (params, output) -> {
		output.accept(ModBlocks.PANTHEON_COLUMN_SHAFT);
		output.accept(ModBlocks.PANTHEON_COLUMN_CAPITAL);
		output.accept(ModBlocks.BIG_WALL_MAIN);
		output.accept(ModBlocks.BIG_WALL_MAIN_STAIRS);
		output.accept(ModBlocks.BIG_WALL_MAIN_SLAB);
		output.accept(ModBlocks.BIG_WALL_MAIN_WALL);
		output.accept(ModBlocks.BIG_WALL_MAIN_OLD);
		output.accept(ModBlocks.BIG_WALL_MAIN_OLD_STAIRS);
		output.accept(ModBlocks.BIG_WALL_MAIN_OLD_SLAB);
		output.accept(ModBlocks.BIG_WALL_MAIN_OLD_WALL);
		output.accept(ModBlocks.BIG_WALL_DOP);
		output.accept(ModBlocks.BIG_WALL_DOP_STAIRS);
		output.accept(ModBlocks.BIG_WALL_DOP_SLAB);
		output.accept(ModBlocks.BIG_WALL_DOP_WALL);
		output.accept(ModBlocks.BIG_WALL_DOP_OLD);
		output.accept(ModBlocks.BIG_WALL_DOP_OLD_STAIRS);
		output.accept(ModBlocks.BIG_WALL_DOP_OLD_SLAB);
		output.accept(ModBlocks.BIG_WALL_DOP_OLD_WALL);
		output.accept(ModBlocks.BIG_WALL_RESHETKA);
		output.accept(ModBlocks.SANCTUM_FLOOR_TILE);
		output.accept(ModBlocks.SANCTUM_TILE);
		output.accept(ModBlocks.SANCTUM_CARVED_TILE);
		output.accept(ModBlocks.SANCTUM_WALL);
		output.accept(ModBlocks.SANCTUM_BRICK);
		output.accept(ModBlocks.SANCTUM_FLOOR_TILE_STAIRS);
		output.accept(ModBlocks.SANCTUM_FLOOR_TILE_SLAB);
		output.accept(ModBlocks.SANCTUM_FLOOR_TILE_WALL);
		output.accept(ModBlocks.SANCTUM_TILE_STAIRS);
		output.accept(ModBlocks.SANCTUM_TILE_SLAB);
		output.accept(ModBlocks.SANCTUM_TILE_WALL);
		output.accept(ModBlocks.SANCTUM_CARVED_TILE_STAIRS);
		output.accept(ModBlocks.SANCTUM_CARVED_TILE_SLAB);
		output.accept(ModBlocks.SANCTUM_CARVED_TILE_WALL);
		output.accept(ModBlocks.SANCTUM_WALL_STAIRS);
		output.accept(ModBlocks.SANCTUM_WALL_SLAB);
		output.accept(ModBlocks.SANCTUM_WALL_WALL);
		output.accept(ModBlocks.SANCTUM_BRICK_STAIRS);
		output.accept(ModBlocks.SANCTUM_BRICK_SLAB);
		output.accept(ModBlocks.SANCTUM_BRICK_WALL);
		output.accept(ModBlocks.RUIN_BRICKS);
		output.accept(ModBlocks.CRACKED_RUIN_BRICKS);
		output.accept(ModBlocks.OVERGROWN_RUIN_BRICKS);
		output.accept(ModBlocks.RUIN_TILES);
		output.accept(ModBlocks.CRACKED_RUIN_TILES);
		output.accept(ModBlocks.RUIN_PATTERN);
		output.accept(ModBlocks.CRACKED_RUIN_PATTERN);
		output.accept(ModBlocks.RUIN_PILLAR);
		output.accept(ModBlocks.CRACKED_RUIN_PILLAR);
		output.accept(ModBlocks.RUIN_BRICK_STAIRS);
		output.accept(ModBlocks.RUIN_BRICK_SLAB);
		output.accept(ModBlocks.RUIN_BRICK_WALL);
		output.accept(ModBlocks.CRACKED_RUIN_BRICK_STAIRS);
		output.accept(ModBlocks.CRACKED_RUIN_BRICK_SLAB);
		output.accept(ModBlocks.CRACKED_RUIN_BRICK_WALL);
		output.accept(ModBlocks.OVERGROWN_RUIN_BRICK_STAIRS);
		output.accept(ModBlocks.OVERGROWN_RUIN_BRICK_SLAB);
		output.accept(ModBlocks.OVERGROWN_RUIN_BRICK_WALL);
		output.accept(ModBlocks.RUIN_TILE_SLAB);
		output.accept(ModBlocks.CRACKED_RUIN_TILE_SLAB);
		output.accept(ModBlocks.PALE_LOG);
		output.accept(ModBlocks.STRIPPED_PALE_LOG);
		output.accept(ModBlocks.PALE_WOOD);
		output.accept(ModBlocks.STRIPPED_PALE_WOOD);
		output.accept(ModBlocks.PALE_PLANKS);
		output.accept(ModBlocks.PALE_STAIRS);
		output.accept(ModBlocks.PALE_SLAB);
		output.accept(ModBlocks.PALE_FENCE);
		output.accept(ModBlocks.PALE_FENCE_GATE);
		output.accept(ModBlocks.PALE_DOOR);
		output.accept(ModBlocks.PALE_TRAPDOOR);
		output.accept(ModBlocks.PALE_PRESSURE_PLATE);
		output.accept(ModBlocks.PALE_BUTTON);
		// Woodworking blocks; living foliage and saplings are in Nature.
		for (WoodSet wood : new WoodSet[]{ModBlocks.SCARLET, ModBlocks.INK}) {
		    for (var block : wood.all()) {
		        if (block != wood.leaves() && block != wood.sapling()) output.accept(block);
		    }
		}
	});

	public static final CreativeModeTab NATURE = register("nature", () -> new ItemStack(ModBlocks.PALE_SAPLING), (params, output) -> {
		output.accept(ModBlocks.ASHEN_SOIL);
		output.accept(ModBlocks.ASH);
		output.accept(ModBlocks.ASHEN_PATH);
		output.accept(ModBlocks.INK_PUDDLE);
		output.accept(ModBlocks.BLOOD_SOIL);
		output.accept(ModBlocks.TAR_SOIL);
		output.accept(ModBlocks.PALE_GRASS);
		output.accept(ModBlocks.TALL_PALE_GRASS);
		output.accept(ModBlocks.SCARLET_GRASS);
		output.accept(ModBlocks.TALL_SCARLET_GRASS);
		output.accept(ModBlocks.INK_GRASS);
		output.accept(ModBlocks.TALL_INK_GRASS);
		output.accept(ModBlocks.SHORE_REED);
		output.accept(ModBlocks.TALL_SHORE_REED);
		output.accept(ModBlocks.TEARBLOOM);
		output.accept(ModBlocks.BLOODROOT);
		output.accept(ModBlocks.FLESHBERRY);
		output.accept(ModBlocks.INKROOT);
		output.accept(ModBlocks.TARWEED);
		output.accept(ModBlocks.WATERBLOOM);
		output.accept(ModItems.BOGLEAF);
		output.accept(ModBlocks.DUCKWEED);
		output.accept(ModBlocks.ASPHODELITE_ROCK);
		output.accept(ModBlocks.ASPHODELITE_ORE);
		output.accept(ModBlocks.DEEPSLATE_ASPHODELITE_ORE);
		output.accept(ModBlocks.ASPHODELITE_COAL_ORE);
		output.accept(ModBlocks.ASPHODELITE_IRON_ORE);
		output.accept(ModBlocks.ASPHODELITE_COPPER_ORE);
		output.accept(ModBlocks.ASPHODELITE_GOLD_ORE);
		output.accept(ModBlocks.ASPHODELITE_REDSTONE_ORE);
		output.accept(ModBlocks.ASPHODELITE_LAPIS_ORE);
		output.accept(ModBlocks.ASPHODELITE_DIAMOND_ORE);
		output.accept(ModBlocks.ASPHODELITE_EMERALD_ORE);
		output.accept(ModBlocks.PALE_ORE);
		output.accept(ModBlocks.BLOOD_ORE);
		output.accept(ModBlocks.GOLDEN_SCARLET_LEAVES);
		output.accept(ModBlocks.PALE_LEAVES);
		output.accept(ModBlocks.PALE_SAPLING);
		output.accept(ModBlocks.SCARLET.leaves());
		output.accept(ModBlocks.SCARLET.sapling());
		output.accept(ModBlocks.INK.leaves());
		output.accept(ModBlocks.INK.sapling());
	});

	public static final CreativeModeTab WEAPONS = register("weapons", () -> new ItemStack(ModItems.PALE_LONGSWORD), (params, output) -> {
		output.accept(ModItems.INK_LONGKNIFE);
		output.accept(ModItems.INK_CROSSBOW);
		output.accept(ModItems.BLOOD_THROWING_DAGGER);
		output.accept(ModItems.HOLY_PISTOL);
		output.accept(ModItems.INK_QUIVER);
		output.accept(ModItems.HOLY_BANDOLIER);
		output.accept(ModItems.PALE_BULLET);
		output.accept(ModItems.RAM_SHIELD);
		output.accept(ModItems.RADIANT_SHIELD);
		output.accept(ModItems.MERCY_SHIELD);
		output.accept(ModItems.REPEL_SHIELD);
		output.accept(ModItems.WORN_RAM_SHIELD);
		output.accept(ModItems.WORN_MERCY_SHIELD);
		output.accept(ModItems.DIM_SCIMITAR);
		output.accept(ModItems.WAVE_GREATSWORD);
		output.accept(ModItems.CLEAVE_GREATSWORD);
		output.accept(ModItems.ROARING_AXE);
		output.accept(ModItems.RAPID_KNIFE);
		output.accept(ModItems.BLOOD_TALVAR);
		output.accept(ModItems.BLOOD_DUSSAK);
		output.accept(ModItems.PALE_MISERICORDE);
		output.accept(ModItems.PALE_LONGSWORD);
		output.accept(ModItems.PALE_LINEAR_GREATSWORD);
		output.accept(ModItems.BLOOD_KATAR);
		output.accept(ModItems.BLOOD_PATA);
		output.accept(ModItems.BLOOD_CURVED_GREATSWORD);
	});

	public static final CreativeModeTab ARMOR = register("armor", () -> new ItemStack(ModArmor.items().get(0)), (params, output) -> {
		ModArmor.items().stream().filter(item -> !RetiredEquipment.contains(item)).forEach(output::accept);
		ModHunterArmor.items().forEach(output::accept);
	});

	public static final CreativeModeTab MATERIALS = register("materials", () -> new ItemStack(ModItems.PALE_INGOT), (params, output) -> {
		output.accept(ModItems.BLOODROOT_CLOT);
		output.accept(ModItems.INKROOT_ROOT);
		output.accept(ModItems.TARWEED_EXTRACT);
		output.accept(ModItems.WATERBLOOM_JUICE);
		output.accept(ModItems.DUCKWEED_PODS);
		output.accept(ModItems.ASPHODA);
		output.accept(ModItems.PIGMENT);
		output.accept(ModItems.RAW_PALE_METAL);
		output.accept(ModItems.PALE_INGOT);
		output.accept(ModItems.RAW_BLOOD_METAL);
		output.accept(ModItems.BLOOD_INGOT);
		output.accept(ModItems.RAW_INK_METAL);
		output.accept(ModItems.INK_INGOT);
		output.accept(ModItems.MADNESS_SHARD);
		output.accept(ModItems.INK_ECHO);
		output.accept(ModItems.CRIMSON_FLOWER);
		output.accept(ModItems.VALOR_SIGIL);
		output.accept(ModItems.HOPE_ESSENCE);
		output.accept(ModItems.HOPE_MOTE);
		output.accept(ModItems.SILK_THREAD);
		output.accept(ModItems.BLOOD_CLOT);
		output.accept(ModItems.BLOOD_CRYSTAL);
		output.accept(ModItems.INK);
	});

	public static final CreativeModeTab CONSUMABLES = register("consumables", () -> new ItemStack(ModItems.TEARBLOOM_BREW), (params, output) -> {
		output.accept(ModItems.FLESHBERRY_PULP);
		output.accept(ModItems.ROASTED_FLESHBERRY);
		output.accept(ModItems.ATONEMENT);
		output.accept(ModItems.SEAL_OF_RESOLVE);
		output.accept(ModItems.INK_HEART);
		output.accept(ModItems.RAW_CATERPILLAR_MEAT);
		output.accept(ModItems.COOKED_CATERPILLAR_MEAT);
		output.accept(ModItems.PALE_DEER_MEAT_RAW);
		output.accept(ModItems.PALE_DEER_MEAT_FRIED);
		output.accept(ModItems.EMPTY_FLASK);
		output.accept(ModItems.TEARBLOOM_BREW);
		output.accept(ModItems.STRONG_TEARBLOOM_BREW);
	});

	public static final CreativeModeTab UTILITY = register("utility", () -> new ItemStack(ModBlocks.INK_ANVIL), (params, output) -> {
		output.accept(ModItems.DIM_HAND_LANTERN);
		output.accept(ModBlocks.INK_ANVIL);
		output.accept(ModBlocks.CURSED_ALTAR);
		output.accept(ModBlocks.INK_LANTERN);
		output.accept(ModBlocks.ETERNAL_LANTERN);
		output.accept(ModBlocks.INK_FOUNTAIN);
		output.accept(ModItems.HAND_LANTERN);
		output.accept(ModItems.BRIGHT_HAND_LANTERN);
		output.accept(ModBlocks.BLOOD_PUMP);
		output.accept(ModBlocks.BLOOD_TANK);
		output.accept(ModBlocks.ALCHEMY_TABLE);
	});

	public static final CreativeModeTab STORY = register("story", () -> new ItemStack(ModItems.DIARY), (params, output) -> {
		output.accept(ModItems.SEALED_LETTER);
		output.accept(ModItems.INVITATION_LETTER);
		output.accept(ModItems.DIM_MIRROR);
		output.accept(ModItems.WORN_SATCHEL);
		output.accept(VictoryPrizeItem.create("orion_trial"));
		output.accept(VictoryPrizeItem.create("berengar_trial"));
		output.accept(ModItems.PILGRIM_BUNDLE);
		output.accept(ModItems.DIARY);
		ModItems.SRETENIE_SHARDS.forEach(output::accept);
		output.accept(ModItems.HOWLING_AMULET);
		output.accept(ModItems.INK_TEAR);
		output.accept(ModItems.SHARD_OF_HOPE);
		output.accept(ModItems.SALVATION_PENDANT);
		output.accept(ModItems.CRIMSON_GIFT);
		output.accept(ModItems.FULFILLED_CONTRACT);
		output.accept(ModItems.SKILL_BOOK_INK_JUMP);
		output.accept(ModItems.SKILL_BOOK_ASCENSION);
		output.accept(ModItems.SKILL_BOOK_INK_GRASP);
		output.accept(ModItems.SKILL_BOOK_PREDATOR_TRAIL);
		output.accept(ModItems.SKILL_BOOK_WEIGHTLESSNESS);
		output.accept(ModItems.SKILL_BOOK_AGONY);
		output.accept(ModItems.SKILL_BOOK_CLEANSING);
		output.accept(ModItems.SKILL_BOOK_GRACE);
		output.accept(ModItems.SKILL_BOOK_REPULSION);
		output.accept(ModItems.SKILL_BOOK_TEMPERED_SPIRIT);
		output.accept(ModItems.SKILL_BOOK_LAST_BASTION);
	});

	public static final CreativeModeTab RELICS = register("relics", () -> new ItemStack(ModItems.PANTHEON_TEST_RELIC), (params, output) -> {
		output.accept(ModItems.PANTHEON_TEST_RELIC);
		output.accept(ModItems.BERENGAR_TEST_RELIC);
		output.accept(ModItems.AZATOTH_TEST_RELIC);
		for (var reward : PrestigeReward.ALL) output.accept(LegendMemories.item(reward));
		output.accept(ModItems.HOWLING_AMULET);
	});

	public static final CreativeModeTab MOBS = register("mobs", () -> new ItemStack(ModItems.TROLL_SPAWN_EGG), (params, output) -> {
		output.accept(ModItems.GUIDE_SPAWN_EGG);
		output.accept(ModItems.CATERPILLAR_SPAWN_EGG);
		output.accept(ModItems.PALE_OWL_SPAWN_EGG);
		output.accept(ModItems.PALE_DEER_SPAWN_EGG);
		output.accept(ModItems.PALE_STRIDER_SPAWN_EGG);
		output.accept(ModItems.MOROK_SPAWN_EGG);
		output.accept(ModItems.TROLL_SPAWN_EGG);
		output.accept(ModItems.THIRSTY_SPAWN_EGG);
		output.accept(ModItems.PALE_SPEARMAN_SPAWN_EGG);
		output.accept(ModItems.PALE_SHIELDBEARER_SPAWN_EGG);
		output.accept(ModItems.PALE_CROSSBOWMAN_SPAWN_EGG);
	});

	private static CreativeModeTab register(String id, Supplier<ItemStack> icon, CreativeModeTab.DisplayItemsGenerator entries) {
		return Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, TearsOfInk.id(id),
				FabricItemGroup.builder()
						.title(Component.translatable("itemGroup.tears-of-ink." + id))
						.icon(icon)
						.displayItems(entries)
						.build());
	}

	private ModCreativeTab() {}

	public static void init() {
	}
}
