package com.quiu;

import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.ShortPlantBlock;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;

/** Plantas propias de la dimension Quiu. */
public final class QuiuPlantas {
    private QuiuPlantas() {}

    public static final Block HELECHO = planta("helecho_quiu");
    public static final Block FLOR = planta("flor_cretacica");
    public static final Block MATORRAL = planta("arbusto_seco_quiu");

    private static Block planta(String nombre) {
        Block b = Registry.register(Registries.BLOCK, QuiuMod.id(nombre),
                new ShortPlantBlock(AbstractBlock.Settings.copy(Blocks.SHORT_GRASS)) {});
        Registry.register(Registries.ITEM, QuiuMod.id(nombre), new BlockItem(b, new Item.Settings()));
        return b;
    }

    /** Fuerza el registro al iniciar el mod. */
    public static void register() {}
}
