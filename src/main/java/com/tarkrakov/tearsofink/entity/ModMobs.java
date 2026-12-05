package com.tarkrakov.tearsofink.entity;

import com.tarkrakov.tearsofink.TearsOfInk;
import com.tarkrakov.tearsofink.entity.orion.OrionEntity;
import com.tarkrakov.tearsofink.entity.berengar.BerengarEntity;
import com.tarkrakov.tearsofink.world.ModBiomes;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.levelgen.Heightmap;

/** Существа мода: регистрация, характеристики, где появляются. */
public final class ModMobs {
	public static final EntityType<CaterpillarEntity> CATERPILLAR = Registry.register(BuiltInRegistries.ENTITY_TYPE,
			TearsOfInk.id("caterpillar"),
			EntityType.Builder.of(CaterpillarEntity::new, MobCategory.CREATURE)
					.sized(0.45f, 0.3f).clientTrackingRange(8).build("caterpillar"));

	/** Бледная сова — мирная летающая фауна. */
	public static final EntityType<PaleOwlEntity> PALE_OWL = Registry.register(BuiltInRegistries.ENTITY_TYPE,
			TearsOfInk.id("pale_owl"),
			EntityType.Builder.of(PaleOwlEntity::new, MobCategory.CREATURE)
					.sized(0.75f, 0.85f).clientTrackingRange(10).updateInterval(2).build("pale_owl"));

	/** Бледный олень — собственные территориальные стада, вне общего CREATURE-лимита. */
	public static final EntityType<PaleDeerEntity> PALE_DEER = Registry.register(BuiltInRegistries.ENTITY_TYPE,
			TearsOfInk.id("pale_deer"),
			EntityType.Builder.of(PaleDeerEntity::new, MobCategory.MISC)
					.sized((float) PaleDeerTuning.WIDTH, (float) PaleDeerTuning.HEIGHT).clientTrackingRange(12).updateInterval(2).build("pale_deer"));

	/** Скиталец — атмосферные встречи и хор вне безопасной зоны храмов. */
	public static final EntityType<PaleStriderEntity> PALE_STRIDER = Registry.register(BuiltInRegistries.ENTITY_TYPE,
			TearsOfInk.id("pale_strider"),
			EntityType.Builder.of(PaleStriderEntity::new, MobCategory.MISC)
					.sized(1.5f, 7.75f).clientTrackingRange(12).build("pale_strider"));

	/** Бледный копейщик — патруль дорог Бледнолесья. */
	public static final EntityType<com.tarkrakov.tearsofink.entity.spearman.PaleSpearmanEntity> PALE_SPEARMAN = Registry.register(
			BuiltInRegistries.ENTITY_TYPE, TearsOfInk.id("pale_spearman"),
			EntityType.Builder.of(com.tarkrakov.tearsofink.entity.spearman.PaleSpearmanEntity::new, MobCategory.MONSTER)
					.sized(0.6f, 1.7f).clientTrackingRange(10).build("pale_spearman"));

	/** Бледный щитовик — танк отряда. */
	public static final EntityType<com.tarkrakov.tearsofink.entity.patrol.PaleShieldbearerEntity> PALE_SHIELDBEARER = Registry.register(
			BuiltInRegistries.ENTITY_TYPE, TearsOfInk.id("pale_shieldbearer"),
			EntityType.Builder.of(com.tarkrakov.tearsofink.entity.patrol.PaleShieldbearerEntity::new, MobCategory.MONSTER)
					.sized(0.8f, 2.1f).clientTrackingRange(10).build("pale_shieldbearer"));
	/** Бледный арбалетчик. */
	public static final EntityType<com.tarkrakov.tearsofink.entity.patrol.PaleCrossbowmanEntity> PALE_CROSSBOWMAN = Registry.register(
			BuiltInRegistries.ENTITY_TYPE, TearsOfInk.id("pale_crossbowman"),
			EntityType.Builder.of(com.tarkrakov.tearsofink.entity.patrol.PaleCrossbowmanEntity::new, MobCategory.MONSTER)
					.sized(0.6f, 1.7f).clientTrackingRange(10).build("pale_crossbowman"));
	/** Господин Проводник (Преддверие). */
	public static final EntityType<com.tarkrakov.tearsofink.prologue.GuideEntity> GUIDE = Registry.register(
			BuiltInRegistries.ENTITY_TYPE, TearsOfInk.id("guide"),
			EntityType.Builder.of(com.tarkrakov.tearsofink.prologue.GuideEntity::new, MobCategory.MISC)
					.sized(0.8f, 2.6f).clientTrackingRange(10).build("guide"));
	/** Торговка душами (проступает у фонтанов). */
	public static final EntityType<com.tarkrakov.tearsofink.trader.SoulTraderEntity> SOUL_TRADER = Registry.register(
			BuiltInRegistries.ENTITY_TYPE, TearsOfInk.id("soul_trader"),
			EntityType.Builder.of(com.tarkrakov.tearsofink.trader.SoulTraderEntity::new, MobCategory.MISC)
					.sized(0.7f, 2.3f).clientTrackingRange(10).build("soul_trader"));
	/** Хранитель Алой Жатвы (Арена Храбрецов). */
	public static final EntityType<com.tarkrakov.tearsofink.hunt.HarvestKeeperEntity> HARVEST_KEEPER = Registry.register(
			BuiltInRegistries.ENTITY_TYPE, TearsOfInk.id("harvest_keeper"),
			EntityType.Builder.of(com.tarkrakov.tearsofink.hunt.HarvestKeeperEntity::new, MobCategory.MISC)
					.sized(0.7f, 2.3f).clientTrackingRange(10).build("harvest_keeper"));
	/** Охотник (Охота). */
	public static final EntityType<com.tarkrakov.tearsofink.hunt.HunterEntity> HUNTER = Registry.register(
			BuiltInRegistries.ENTITY_TYPE, TearsOfInk.id("hunter"),
			EntityType.Builder.of(com.tarkrakov.tearsofink.hunt.HunterEntity::new, MobCategory.MISC)
					.sized(0.6f, 1.8f).clientTrackingRange(10).build("hunter"));
	/** Арбалетный болт. */
	public static final EntityType<com.tarkrakov.tearsofink.entity.patrol.PaleBoltEntity> PALE_BOLT = Registry.register(
			BuiltInRegistries.ENTITY_TYPE, TearsOfInk.id("pale_bolt"),
			EntityType.Builder.<com.tarkrakov.tearsofink.entity.patrol.PaleBoltEntity>of(com.tarkrakov.tearsofink.entity.patrol.PaleBoltEntity::new, MobCategory.MISC)
					.sized(0.5f, 0.5f).clientTrackingRange(4).updateInterval(20).build("pale_bolt"));

    public static final EntityType<com.tarkrakov.tearsofink.entity.azatoth.AzatothEntity> AZATOTH =
            Registry.register(BuiltInRegistries.ENTITY_TYPE, TearsOfInk.id("azatoth"),
                    EntityType.Builder.of(com.tarkrakov.tearsofink.entity.azatoth.AzatothEntity::new, MobCategory.MISC)
                            .sized(1.65f, 4.65f).clientTrackingRange(12).updateInterval(1).build("azatoth"));
    public static final EntityType<com.tarkrakov.tearsofink.entity.azatoth.AzatothCrystal> AZATOTH_CRYSTAL =
            Registry.register(BuiltInRegistries.ENTITY_TYPE, TearsOfInk.id("azatoth_crystal"),
                    EntityType.Builder.of(com.tarkrakov.tearsofink.entity.azatoth.AzatothCrystal::new, MobCategory.MISC)
                            .sized(1.1f, 1.8f).clientTrackingRange(10).noSave().build("azatoth_crystal"));

    public static final EntityType<BerengarEntity> BERENGAR = Registry.register(BuiltInRegistries.ENTITY_TYPE,
            TearsOfInk.id("berengar"), EntityType.Builder.of(BerengarEntity::new, MobCategory.MISC)
                    .sized(2.15f, 4.5f).clientTrackingRange(12).updateInterval(1).build("berengar"));

	public static final EntityType<OrionEntity> ORION = Registry.register(BuiltInRegistries.ENTITY_TYPE,
			TearsOfInk.id("orion"), EntityType.Builder.of(OrionEntity::new, MobCategory.MISC)
					.sized(1.38f, 2.84f).clientTrackingRange(12).updateInterval(1).build("orion"));

	public static final EntityType<MorokEntity> MOROK = Registry.register(BuiltInRegistries.ENTITY_TYPE,
            TearsOfInk.id("morok"), EntityType.Builder.of(MorokEntity::new, MobCategory.MONSTER)
                .sized(.65f,.65f).clientTrackingRange(10).updateInterval(2).build("morok"));
    public static final EntityType<SretenieEntity> SRETENIE = Registry.register(BuiltInRegistries.ENTITY_TYPE,
            TearsOfInk.id("sretenie"), EntityType.Builder.of(SretenieEntity::new, MobCategory.MISC)
                    .sized(SretenieEntity.WIDTH, SretenieEntity.HEIGHT)
                    .clientTrackingRange(12).updateInterval(1).noSave().build("sretenie"));
    public static final EntityType<TrollEntity> TROLL = Registry.register(BuiltInRegistries.ENTITY_TYPE,
        TearsOfInk.id("troll"), EntityType.Builder.of(TrollEntity::new, MobCategory.MONSTER)
            .sized(TrollEntity.WIDTH,TrollEntity.HEIGHT).clientTrackingRange(12).updateInterval(2).build("troll"));
    public static final EntityType<ThirstyEntity> THIRSTY = Registry.register(BuiltInRegistries.ENTITY_TYPE,
        TearsOfInk.id("thirsty"), EntityType.Builder.of(ThirstyEntity::new, MobCategory.MONSTER)
            .sized(ThirstyEntity.WIDTH, ThirstyEntity.HEIGHT).clientTrackingRange(10).updateInterval(2).build("thirsty"));
	private ModMobs() {}

	public static void init() {
        FabricDefaultAttributeRegistry.register(MOROK,MorokEntity.createAttributes());
        MorokEncounters.init();
        FabricDefaultAttributeRegistry.register(SRETENIE, SretenieEntity.attributes());
        SreteniePopulation.init();
        FabricDefaultAttributeRegistry.register(TROLL,TrollEntity.createAttributes());
        TrollEncounters.init();
        FabricDefaultAttributeRegistry.register(THIRSTY, ThirstyEntity.createAttributes());
        ThirstyEncounters.init();
        FabricDefaultAttributeRegistry.register(AZATOTH, com.tarkrakov.tearsofink.entity.azatoth.AzatothEntity.attributes());
        FabricDefaultAttributeRegistry.register(AZATOTH_CRYSTAL, com.tarkrakov.tearsofink.entity.azatoth.AzatothCrystal.attributes());
        FabricDefaultAttributeRegistry.register(BERENGAR, BerengarEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(ORION, OrionEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(CATERPILLAR, CaterpillarEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(PALE_OWL, PaleOwlEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(PALE_STRIDER, PaleStriderEntity.createAttributes());
		PaleStriderEncounters.init();
		PaleOwlEncounters.init();
		FabricDefaultAttributeRegistry.register(PALE_DEER, PaleDeerEntity.createAttributes());
		PaleDeerEncounters.init();
		FabricDefaultAttributeRegistry.register(PALE_SPEARMAN, com.tarkrakov.tearsofink.entity.spearman.PaleSpearmanEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(PALE_SHIELDBEARER, com.tarkrakov.tearsofink.entity.patrol.PaleShieldbearerEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(PALE_CROSSBOWMAN, com.tarkrakov.tearsofink.entity.patrol.PaleCrossbowmanEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(GUIDE, com.tarkrakov.tearsofink.prologue.GuideEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(SOUL_TRADER, com.tarkrakov.tearsofink.trader.SoulTraderEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(HARVEST_KEEPER, com.tarkrakov.tearsofink.trader.SoulTraderEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(HUNTER, com.tarkrakov.tearsofink.hunt.HunterEntity.createAttributes());
		com.tarkrakov.tearsofink.entity.patrol.SquadPatrols.init();
		com.tarkrakov.tearsofink.entity.patrol.Outposts.init();
		SpawnPlacements.register(CATERPILLAR, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
				(type, level, reason, pos, random) -> {
					BlockPos below = pos.below();
					return level.getBlockState(below).isFaceSturdy(level, below, net.minecraft.core.Direction.UP);
				});
		BiomeModifications.addSpawn(BiomeSelectors.includeByKey(ModBiomes.PALE_FOREST), MobCategory.CREATURE,
				CATERPILLAR, EntityTuning.PALE_WEIGHT, 2, 4);
		SpawnPlacements.register(PALE_OWL, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING,
				(type, level, reason, pos, random) -> {
					BlockPos below = pos.below();
					return com.tarkrakov.tearsofink.world.ModDimensions.isLands(level.getLevel())
							&& level.getBiome(pos).is(ModBiomes.PALE_FOREST)
							&& level.getFluidState(pos).isEmpty()
							&& level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()
							&& (level.getBlockState(below).isFaceSturdy(level, below, net.minecraft.core.Direction.UP)
								|| level.getBlockState(below).is(net.minecraft.tags.BlockTags.LEAVES));
				});
		BiomeModifications.addSpawn(BiomeSelectors.includeByKey(ModBiomes.PALE_FOREST), MobCategory.CREATURE,
				PALE_OWL, PaleOwlTuning.SPAWN_WEIGHT, PaleOwlTuning.GROUP_MIN, PaleOwlTuning.GROUP_MAX);
		BiomeModifications.addSpawn(BiomeSelectors.includeByKey(ModBiomes.INKWOOD), MobCategory.CREATURE,
				CATERPILLAR, EntityTuning.INK_WEIGHT, 2, 4);
		BiomeModifications.addSpawn(BiomeSelectors.includeByKey(ModBiomes.BLOODWOOD), MobCategory.CREATURE,
				CATERPILLAR, EntityTuning.BLOOD_WEIGHT, 2, 3);
	}
}
