package com.quiu;

import net.minecraft.item.ArmorItem;
import net.minecraft.item.ArmorMaterial;
import net.minecraft.item.Item;
import net.minecraft.recipe.Ingredient;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.sound.SoundEvents;

import java.util.EnumMap;
import java.util.List;

/** Armadura primitiva: material y piezas. Valores de proteccion provisionales (ajustables aqui). */
public final class QuiuArmor {
    private QuiuArmor() {}

    /** Multiplicador de durabilidad (diamante 33, netherite 37). */
    private static final int DURABILITY = 37;

    public static final RegistryEntry<ArmorMaterial> PRIMITIVA = Registry.registerReference(Registries.ARMOR_MATERIAL,
            QuiuMod.id("primitiva"), new ArmorMaterial(
                    new EnumMap<>(java.util.Map.of(
                            ArmorItem.Type.HELMET, 3,
                            ArmorItem.Type.CHESTPLATE, 8,
                            ArmorItem.Type.LEGGINGS, 6,
                            ArmorItem.Type.BOOTS, 3,
                            ArmorItem.Type.BODY, 11)),
                    15,
                    SoundEvents.ITEM_ARMOR_EQUIP_NETHERITE,
                    () -> Ingredient.ofItems(QuiuMod.GIGANTO_FRUTA),
                    List.of(new ArmorMaterial.Layer(QuiuMod.id("primitiva"))),
                    3.0F,
                    0.05F));

    private static Item piece(String name, ArmorItem.Type type) {
        return Registry.register(Registries.ITEM, QuiuMod.id(name),
                new ArmorItem(PRIMITIVA, type, new Item.Settings().maxDamage(type.getMaxDamage(DURABILITY))));
    }

    public static final Item CASCO = piece("casco_primitivo", ArmorItem.Type.HELMET);
    public static final Item PECHERA = piece("pechera_primitiva", ArmorItem.Type.CHESTPLATE);
    public static final Item PANTALONES = piece("pantalones_primitivos", ArmorItem.Type.LEGGINGS);
    public static final Item BOTAS = piece("botas_primitivas", ArmorItem.Type.BOOTS);

    /** Fuerza la carga de la clase (registra material e items). */
    public static void init() {}
}
