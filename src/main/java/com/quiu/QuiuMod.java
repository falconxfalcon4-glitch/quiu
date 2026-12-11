package com.quiu;

import com.quiu.entity.ChoneliaEntity;
import com.quiu.entity.DactyloBebeEntity;
import com.quiu.entity.DactyloCuboEntity;
import com.quiu.entity.DinoNaranjaEntity;
import com.quiu.entity.FluviosaurusEntity;
import com.quiu.entity.GigantoceratopsEntity;
import com.quiu.entity.MolluscoRocosoEntity;
import com.quiu.entity.NarvalEntity;
import com.quiu.entity.ZarinosaEntity;
import com.quiu.entity.ReptisaurioSalvajeEntity;
import com.quiu.net.StainPayload;
import com.quiu.entity.PlumosaurioEntity;
import com.quiu.entity.VelociraptorVerdeEntity;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.SpawnLocationTypes;
import net.minecraft.entity.SpawnRestriction;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.util.Rarity;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.LeavesBlock;
import net.minecraft.block.PillarBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.piston.PistonBehavior;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.chunk.WorldChunk;

public class QuiuMod implements ModInitializer {
    public static final String MODID = "quiu";

    public static Identifier id(String path) {
        return Identifier.of(MODID, path);
    }

    public static final RegistryKey<World> QUIU_WORLD = RegistryKey.of(RegistryKeys.WORLD, id("hollow_earth"));
    public static final RegistryKey<Biome> RED_BIOME = RegistryKey.of(RegistryKeys.BIOME, id("bosque_rojizo"));

    public static final RegistryKey<Biome> YERMO_BIOME = RegistryKey.of(RegistryKeys.BIOME, id("yermo_marron"));

    private static <T extends Block> T register(String name, T block) {
        Registry.register(Registries.BLOCK, id(name), block);
        Registry.register(Registries.ITEM, id(name), new BlockItem(block, new Item.Settings()));
        return block;
    }

    public static final Block GRASS = register("grass", new Block(AbstractBlock.Settings.copy(Blocks.DIRT).sounds(BlockSoundGroup.GRASS)));
    public static final Block DIRT = register("dirt", new Block(AbstractBlock.Settings.copy(Blocks.DIRT)));
    public static final Block RED_DIRT = register("red_dirt", new Block(AbstractBlock.Settings.copy(Blocks.DIRT)));

    public static final Block TREE_A_LOG = register("tree_a_log", new PillarBlock(AbstractBlock.Settings.copy(Blocks.OAK_LOG)));
    public static final Block TREE_A_LEAVES = register("tree_a_leaves", new LeavesBlock(AbstractBlock.Settings.copy(Blocks.OAK_LEAVES)));
    public static final Block TREE_B_LOG = register("tree_b_log", new PillarBlock(AbstractBlock.Settings.copy(Blocks.OAK_LOG)));
    public static final Block TREE_B_LEAVES = register("tree_b_leaves", new LeavesBlock(AbstractBlock.Settings.copy(Blocks.OAK_LEAVES)));

    public static final Block PORTAL = register("portal", new QuiuPortalBlock(
            AbstractBlock.Settings.create().noCollision().strength(-1.0F, 3600000.0F).dropsNothing()
                    .luminance(state -> 8).pistonBehavior(PistonBehavior.BLOCK)));
    public static final Block ROPE = register("rope", new RopeBlock(
            AbstractBlock.Settings.create().noCollision().nonOpaque().strength(0.4F)
                    .sounds(BlockSoundGroup.LADDER).pistonBehavior(PistonBehavior.DESTROY)));

    public static final EntityType<PlumosaurioEntity> PLUMOSAURIO = Registry.register(Registries.ENTITY_TYPE, id("plumosaurio"),
            EntityType.Builder.create(PlumosaurioEntity::new, SpawnGroup.CREATURE)
                    .dimensions(5.7F, 10.0F).maxTrackingRange(16).build("plumosaurio"));
    public static final Item PLUMOSAURIO_SPAWN_EGG = Registry.register(Registries.ITEM, id("plumosaurio_spawn_egg"),
            new SpawnEggItem(PLUMOSAURIO, 0x5B1A8C, 0xB9B4C8, new Item.Settings()));

    public static final EntityType<VelociraptorVerdeEntity> VELOCIRAPTOR_VERDE = Registry.register(Registries.ENTITY_TYPE, id("velociraptor_verde"),
            EntityType.Builder.create(VelociraptorVerdeEntity::new, SpawnGroup.CREATURE)
                    .dimensions(1.4F, 3.3F).maxTrackingRange(10).build("velociraptor_verde"));
    public static final Item VELOCIRAPTOR_VERDE_SPAWN_EGG = Registry.register(Registries.ITEM, id("velociraptor_verde_spawn_egg"),
            new SpawnEggItem(VELOCIRAPTOR_VERDE, 0x2F7D2A, 0xB0206A, new Item.Settings()));

    public static final EntityType<DinoNaranjaEntity> DINO_NARANJA = Registry.register(Registries.ENTITY_TYPE, id("dino_naranja"),
            EntityType.Builder.create(DinoNaranjaEntity::new, SpawnGroup.CREATURE)
                    .dimensions(1.4F, 2.8F).maxTrackingRange(10).build("dino_naranja"));
    public static final Item DINO_NARANJA_SPAWN_EGG = Registry.register(Registries.ITEM, id("dino_naranja_spawn_egg"),
            new SpawnEggItem(DINO_NARANJA, 0xE0600F, 0x1E4FB0, new Item.Settings()));

    public static final EntityType<ReptisaurioSalvajeEntity> REPTISAURIO_SALVAJE = Registry.register(Registries.ENTITY_TYPE, id("reptisaurio_salvaje"),
            EntityType.Builder.create(ReptisaurioSalvajeEntity::new, SpawnGroup.CREATURE)
                    .dimensions(1.2F, 2.3F).maxTrackingRange(10).build("reptisaurio_salvaje"));
    public static final Item REPTISAURIO_SALVAJE_SPAWN_EGG = Registry.register(Registries.ITEM, id("reptisaurio_salvaje_spawn_egg"),
            new SpawnEggItem(REPTISAURIO_SALVAJE, 0x3F4A20, 0xB8B020, new Item.Settings()));

    public static final EntityType<DactyloBebeEntity> DACTYLO_BEBE = Registry.register(Registries.ENTITY_TYPE, id("dactylo_bebe"),
            EntityType.Builder.create(DactyloBebeEntity::new, SpawnGroup.CREATURE)
                    .dimensions(1.2F, 1.8F).maxTrackingRange(10).build("dactylo_bebe"));
    public static final Item DACTYLO_BEBE_SPAWN_EGG = Registry.register(Registries.ITEM, id("dactylo_bebe_spawn_egg"),
            new SpawnEggItem(DACTYLO_BEBE, 0x8B4A24, 0xB020B0, new Item.Settings()));

    public static final EntityType<ChoneliaEntity> CHELONIA = Registry.register(Registries.ENTITY_TYPE, id("chelonia"),
            EntityType.Builder.create(ChoneliaEntity::new, SpawnGroup.WATER_CREATURE)
                    .dimensions(2.5F, 1.4F).maxTrackingRange(10).build("chelonia"));
    public static final Item CHELONIA_SPAWN_EGG = Registry.register(Registries.ITEM, id("chelonia_spawn_egg"),
            new SpawnEggItem(CHELONIA, 0x4F5A22, 0xB8B4A8, new Item.Settings()));

    public static final EntityType<NarvalEntity> NARVAL = Registry.register(Registries.ENTITY_TYPE, id("narval"),
            EntityType.Builder.create(NarvalEntity::new, SpawnGroup.WATER_CREATURE)
                    .dimensions(1.6F, 1.2F).maxTrackingRange(10).build("narval"));
    public static final Item NARVAL_SPAWN_EGG = Registry.register(Registries.ITEM, id("narval_spawn_egg"),
            new SpawnEggItem(NARVAL, 0x1B1F6B, 0xC9C9C9, new Item.Settings()));

    public static final EntityType<ZarinosaEntity> ZARINOSA_ESPIGUEYA = Registry.register(Registries.ENTITY_TYPE, id("zarinosa_espigueya"),
            EntityType.Builder.create(ZarinosaEntity::new, SpawnGroup.MONSTER)
                    .dimensions(0.7F, 0.5F).maxTrackingRange(10).build("zarinosa_espigueya"));
    public static final Item ZARINOSA_ESPIGUEYA_SPAWN_EGG = Registry.register(Registries.ITEM, id("zarinosa_espigueya_spawn_egg"),
            new SpawnEggItem(ZARINOSA_ESPIGUEYA, 0x3C9E1B, 0xE8D86A, new Item.Settings()));

    public static final EntityType<MolluscoRocosoEntity> MOLUSCO_ROCOSO = Registry.register(Registries.ENTITY_TYPE, id("molusco_rocoso"),
            EntityType.Builder.create(MolluscoRocosoEntity::new, SpawnGroup.MONSTER)
                    .dimensions(1.8F, 1.9F).maxTrackingRange(10).build("molusco_rocoso"));
    public static final Item MOLUSCO_ROCOSO_SPAWN_EGG = Registry.register(Registries.ITEM, id("molusco_rocoso_spawn_egg"),
            new SpawnEggItem(MOLUSCO_ROCOSO, 0x6B3A2C, 0xD8C3A5, new Item.Settings()));

    public static final EntityType<FluviosaurusEntity> FLUVIOSAURUS = Registry.register(Registries.ENTITY_TYPE, id("fluviosaurus"),
            EntityType.Builder.create(FluviosaurusEntity::new, SpawnGroup.MONSTER)
                    .dimensions(1.8F, 0.8F).maxTrackingRange(10).build("fluviosaurus"));
    public static final Item FLUVIOSAURUS_SPAWN_EGG = Registry.register(Registries.ITEM, id("fluviosaurus_spawn_egg"),
            new SpawnEggItem(FLUVIOSAURUS, 0x5A1E8C, 0xF0E21A, new Item.Settings()));

    public static final EntityType<GigantoceratopsEntity> GIGANTOCERATOPS = Registry.register(Registries.ENTITY_TYPE, id("gigantoceratops"),
            EntityType.Builder.create(GigantoceratopsEntity::new, SpawnGroup.CREATURE)
                    .dimensions(2.4F, 3.0F).maxTrackingRange(16).build("gigantoceratops"));
    public static final Item GIGANTOCERATOPS_SPAWN_EGG = Registry.register(Registries.ITEM, id("gigantoceratops_spawn_egg"),
            new SpawnEggItem(GIGANTOCERATOPS, 0x2B2B2E, 0x2E6BFF, new Item.Settings()));

    public static final EntityType<DactyloCuboEntity> DACTYLO_CUBO = Registry.register(Registries.ENTITY_TYPE, id("dactylo_cubo"),
            EntityType.Builder.create(DactyloCuboEntity::new, SpawnGroup.MISC)
                    .dimensions(0.3F, 0.3F).maxTrackingRange(4).trackingTickInterval(10).build("dactylo_cubo"));

    // Manzana ambar: un poco mejor que la manzana dorada (mas comida/saturacion, regeneracion mas larga y resistencia al fuego).
    public static final Item MANZANA_AMBAR = Registry.register(Registries.ITEM, id("manzana_ambar"),
            new Item(new Item.Settings().rarity(Rarity.RARE).maxCount(64).food(new FoodComponent.Builder()
                    .nutrition(6).saturationModifier(1.4F).alwaysEdible()
                    .statusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 200, 1), 1.0F)
                    .statusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 2400, 1), 1.0F)
                    .statusEffect(new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, 1200, 0), 1.0F)
                    .build())));

    public static final Item GIGANTO_FRUTA = Registry.register(Registries.ITEM, id("giganto_fruta"),
            new Item(new Item.Settings()));

    public static final Item PLANTILLA_MEJORA_PRIMITIVA = Registry.register(Registries.ITEM, id("plantilla_mejora_primitiva"),
            new Item(new Item.Settings()));

    // Fruta vivina: cura 2 muslitos de hambre y da Respiracion acuatica por 1:30.
    public static final Item FRUTA_VIVINA = Registry.register(Registries.ITEM, id("fruta_vivina"),
            new Item(new Item.Settings().food(new FoodComponent.Builder()
                    .nutrition(4).saturationModifier(0.3F)
                    .statusEffect(new StatusEffectInstance(StatusEffects.WATER_BREATHING, 1800, 0), 1.0F)
                    .build())));

    // Fruta solaria: item normal, sirve para alimentar al Plumosaurio.
    public static final Item FRUTA_SOLARIA = Registry.register(Registries.ITEM, id("fruta_solaria"),
            new Item(new Item.Settings()));

    // Fruta ecoria: 2 corazones extra (Absorcion I = 4 de vida) por 1:30.
    public static final Item FRUTA_ECORIA = Registry.register(Registries.ITEM, id("fruta_ecoria"),
            new Item(new Item.Settings().food(new FoodComponent.Builder()
                    .nutrition(2).saturationModifier(0.3F).alwaysEdible()
                    .statusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 1800, 0), 1.0F)
                    .build())));

    // Fruta visionera: Vision nocturna por 3:50 (4600 ticks).
    public static final Item FRUTA_VISIONERA = Registry.register(Registries.ITEM, id("fruta_visionera"),
            new Item(new Item.Settings().food(new FoodComponent.Builder()
                    .nutrition(2).saturationModifier(0.3F).alwaysEdible()
                    .statusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 4600, 0), 1.0F)
                    .build())));

    // Fruta de Quiu: clic derecho = keep inventory para la proxima muerte. Se craftea con las demas frutas.
    public static final Item FRUTA_DE_QUIU = Registry.register(Registries.ITEM, id("fruta_de_quiu"),
            new FrutaDeQuiuItem(new Item.Settings().rarity(Rarity.EPIC).maxCount(16)));

    // Armadura primitiva (material y piezas en QuiuArmor)
    private static final Item[] ARMADURA_PRIMITIVA = {QuiuArmor.CASCO, QuiuArmor.PECHERA, QuiuArmor.PANTALONES, QuiuArmor.BOTAS};

    public static final ItemGroup GROUP = Registry.register(Registries.ITEM_GROUP, id("main"),
            FabricItemGroup.builder()
                    .displayName(Text.translatable("itemGroup.quiu"))
                    .icon(() -> new ItemStack(GRASS))
                    .entries((ctx, entries) -> {
                        entries.add(PORTAL);
                        entries.add(ROPE);
                        entries.add(MANZANA_AMBAR);
                        entries.add(GIGANTO_FRUTA);
                        entries.add(PLANTILLA_MEJORA_PRIMITIVA);
                        entries.add(FRUTA_VIVINA);
                        entries.add(FRUTA_SOLARIA);
                        entries.add(FRUTA_ECORIA);
                        entries.add(FRUTA_VISIONERA);
                        entries.add(FRUTA_DE_QUIU);
                        for (Item armor : ARMADURA_PRIMITIVA) entries.add(armor);
                        entries.add(GRASS);
                        entries.add(DIRT);
                        entries.add(RED_DIRT);
                        entries.add(TREE_A_LOG);
                        entries.add(TREE_A_LEAVES);
                        entries.add(TREE_B_LOG);
                        entries.add(TREE_B_LEAVES);
                        entries.add(PLUMOSAURIO_SPAWN_EGG);
                        entries.add(VELOCIRAPTOR_VERDE_SPAWN_EGG);
                        entries.add(DINO_NARANJA_SPAWN_EGG);
                        entries.add(DACTYLO_BEBE_SPAWN_EGG);
                        entries.add(REPTISAURIO_SALVAJE_SPAWN_EGG);
                        entries.add(CHELONIA_SPAWN_EGG);
                        entries.add(NARVAL_SPAWN_EGG);
                        entries.add(ZARINOSA_ESPIGUEYA_SPAWN_EGG);
                        entries.add(MOLUSCO_ROCOSO_SPAWN_EGG);
                        entries.add(FLUVIOSAURUS_SPAWN_EGG);
                        entries.add(GIGANTOCERATOPS_SPAWN_EGG);
                    }).build());

    @Override
    public void onInitialize() {
        QuiuKeepInventory.register();
        ServerChunkEvents.CHUNK_LOAD.register(QuiuMod::onChunkLoad);
        ServerTickEvents.END_SERVER_TICK.register(QuiuTeleport::tick);
        CommandRegistrationCallback.EVENT.register(QuiuCommands::register);

        FabricDefaultAttributeRegistry.register(PLUMOSAURIO, PlumosaurioEntity.createAttributes());
        SpawnRestriction.register(PLUMOSAURIO, SpawnLocationTypes.ON_GROUND,
                Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, MobEntity::canMobSpawn);
        BiomeModifications.addSpawn(BiomeSelectors.includeByKey(
                RegistryKey.of(RegistryKeys.BIOME, id("selva_quiu")), RED_BIOME, YERMO_BIOME),
                SpawnGroup.CREATURE, PLUMOSAURIO, 10, 1, 1);

        FabricDefaultAttributeRegistry.register(VELOCIRAPTOR_VERDE, VelociraptorVerdeEntity.createAttributes());
        SpawnRestriction.register(VELOCIRAPTOR_VERDE, SpawnLocationTypes.ON_GROUND,
                Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, MobEntity::canMobSpawn);
        BiomeModifications.addSpawn(BiomeSelectors.includeByKey(
                RegistryKey.of(RegistryKeys.BIOME, id("selva_quiu")), RED_BIOME, YERMO_BIOME),
                SpawnGroup.CREATURE, VELOCIRAPTOR_VERDE, 12, 2, 3);

        FabricDefaultAttributeRegistry.register(DINO_NARANJA, DinoNaranjaEntity.createAttributes());
        SpawnRestriction.register(DINO_NARANJA, SpawnLocationTypes.ON_GROUND,
                Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, MobEntity::canMobSpawn);
        BiomeModifications.addSpawn(BiomeSelectors.includeByKey(
                RegistryKey.of(RegistryKeys.BIOME, id("selva_quiu")), RED_BIOME, YERMO_BIOME),
                SpawnGroup.CREATURE, DINO_NARANJA, 12, 1, 2);

        PayloadTypeRegistry.playS2C().register(StainPayload.ID, StainPayload.CODEC);

        FabricDefaultAttributeRegistry.register(DACTYLO_BEBE, DactyloBebeEntity.createAttributes());
        SpawnRestriction.register(DACTYLO_BEBE, SpawnLocationTypes.ON_GROUND,
                Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, MobEntity::canMobSpawn);
        BiomeModifications.addSpawn(BiomeSelectors.includeByKey(
                RegistryKey.of(RegistryKeys.BIOME, id("selva_quiu")), RED_BIOME, YERMO_BIOME),
                SpawnGroup.CREATURE, DACTYLO_BEBE, 8, 1, 2);

        FabricDefaultAttributeRegistry.register(REPTISAURIO_SALVAJE, ReptisaurioSalvajeEntity.createAttributes());
        SpawnRestriction.register(REPTISAURIO_SALVAJE, SpawnLocationTypes.ON_GROUND,
                Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, MobEntity::canMobSpawn);
        BiomeModifications.addSpawn(BiomeSelectors.includeByKey(
                RegistryKey.of(RegistryKeys.BIOME, id("selva_quiu")), RED_BIOME, YERMO_BIOME),
                SpawnGroup.CREATURE, REPTISAURIO_SALVAJE, 6, 1, 1);

        // Chelonia y Narval son de agua: aparecen en el charco central y en los lagos de Quiu.
        FabricDefaultAttributeRegistry.register(CHELONIA, ChoneliaEntity.createAttributes());
        SpawnRestriction.register(CHELONIA, SpawnLocationTypes.IN_WATER,
                Heightmap.Type.OCEAN_FLOOR, NarvalEntity::canSpawnInWater);
        BiomeModifications.addSpawn(BiomeSelectors.includeByKey(
                RegistryKey.of(RegistryKeys.BIOME, id("selva_quiu")), RED_BIOME, YERMO_BIOME),
                SpawnGroup.WATER_CREATURE, CHELONIA, 10, 1, 2);

        FabricDefaultAttributeRegistry.register(NARVAL, NarvalEntity.createAttributes());
        SpawnRestriction.register(NARVAL, SpawnLocationTypes.IN_WATER,
                Heightmap.Type.OCEAN_FLOOR, NarvalEntity::canSpawnInWater);
        BiomeModifications.addSpawn(BiomeSelectors.includeByKey(
                RegistryKey.of(RegistryKeys.BIOME, id("selva_quiu")), RED_BIOME, YERMO_BIOME),
                SpawnGroup.WATER_CREATURE, NARVAL, 10, 1, 2);

        // Zarinosa espigueya: vive en las cuevas (bajo tierra) de Quiu.
        FabricDefaultAttributeRegistry.register(ZARINOSA_ESPIGUEYA, ZarinosaEntity.createAttributes());
        SpawnRestriction.register(ZARINOSA_ESPIGUEYA, SpawnLocationTypes.ON_GROUND,
                Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, ZarinosaEntity::canSpawnInCave);
        BiomeModifications.addSpawn(BiomeSelectors.includeByKey(
                RegistryKey.of(RegistryKeys.BIOME, id("selva_quiu")), RED_BIOME, YERMO_BIOME),
                SpawnGroup.MONSTER, ZARINOSA_ESPIGUEYA, 40, 1, 2);

        // Molusco rocoso: cuevas del Overworld y cuevas del Centro Quiu.
        FabricDefaultAttributeRegistry.register(MOLUSCO_ROCOSO, MolluscoRocosoEntity.createAttributes());
        SpawnRestriction.register(MOLUSCO_ROCOSO, SpawnLocationTypes.ON_GROUND,
                Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, MolluscoRocosoEntity::canSpawnInCave);
        BiomeModifications.addSpawn(BiomeSelectors.foundInOverworld().or(BiomeSelectors.includeByKey(
                RegistryKey.of(RegistryKeys.BIOME, id("selva_quiu")), RED_BIOME, YERMO_BIOME)),
                SpawnGroup.MONSTER, MOLUSCO_ROCOSO, 12, 1, 1);

        // Fluviosaurus: rios/lagos y cuevas altas del Centro Quiu.
        FabricDefaultAttributeRegistry.register(FLUVIOSAURUS, FluviosaurusEntity.createAttributes());
        SpawnRestriction.register(FLUVIOSAURUS, SpawnLocationTypes.UNRESTRICTED,
                Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, FluviosaurusEntity::canSpawnHere);
        BiomeModifications.addSpawn(BiomeSelectors.includeByKey(
                RegistryKey.of(RegistryKeys.BIOME, id("selva_quiu")), RED_BIOME, YERMO_BIOME),
                SpawnGroup.MONSTER, FLUVIOSAURUS, 8, 1, 1);

        // Gigantoceratops: gigante que embiste; vive en la superficie de Quiu como los demas dinosaurios.
        FabricDefaultAttributeRegistry.register(GIGANTOCERATOPS, GigantoceratopsEntity.createAttributes());
        SpawnRestriction.register(GIGANTOCERATOPS, SpawnLocationTypes.ON_GROUND,
                Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, MobEntity::canMobSpawn);
        BiomeModifications.addSpawn(BiomeSelectors.includeByKey(
                RegistryKey.of(RegistryKeys.BIOME, id("selva_quiu")), RED_BIOME, YERMO_BIOME),
                SpawnGroup.CREATURE, GIGANTOCERATOPS, 4, 1, 1);
    }

    /** Cambia el pasto/tierra de vanilla por los bloques de Quiu, solo dentro de la dimension. */
    private static void onChunkLoad(ServerWorld world, WorldChunk chunk) {
        if (!world.getRegistryKey().equals(QUIU_WORLD)) return;

        boolean[] filled = QuiuWorldFix.fillOcean(chunk);

        ChunkPos cp = chunk.getPos();
        int minX = cp.getStartX();
        int minZ = cp.getStartZ();
        BlockState grass = GRASS.getDefaultState();
        BlockState dirt = DIRT.getDefaultState();
        BlockState red = RED_DIRT.getDefaultState();
        BlockPos.Mutable pos = new BlockPos.Mutable();

        for (int dx = 0; dx < 16; dx++) {
            for (int dz = 0; dz < 16; dz++) {
                int x = minX + dx;
                int z = minZ + dz;
                int top = chunk.sampleHeightmap(Heightmap.Type.OCEAN_FLOOR, x, z);
                boolean redZone = chunk.getBiomeForNoiseGen(x >> 2, top >> 2, z >> 2).matchesKey(RED_BIOME)
                        || chunk.getBiomeForNoiseGen(x >> 2, top >> 2, z >> 2).matchesKey(YERMO_BIOME);
                boolean seenGround = false;
                for (int y = top; y > top - 48 && y > chunk.getBottomY(); y--) {
                    pos.set(x, y, z);
                    BlockState s = chunk.getBlockState(pos);
                    BlockState rep = null;
                    if (s.isOf(Blocks.GRASS_BLOCK)) {
                        rep = redZone ? red : grass;
                    } else if (s.isOf(Blocks.DIRT) || s.isOf(Blocks.COARSE_DIRT) || s.isOf(Blocks.PODZOL) || s.isOf(Blocks.ROOTED_DIRT)) {
                        rep = redZone ? red : dirt;
                    }
                    if (rep != null) {
                        chunk.setBlockState(pos, rep, false);
                        seenGround = true;
                    } else if (seenGround) {
                        break;
                    }
                }
            }
        }

        QuiuWorldFix.decorate(chunk);
        QuiuWorldFix.trees(chunk, filled);
        QuiuWorldFix.ceiling(chunk);
    }
}
