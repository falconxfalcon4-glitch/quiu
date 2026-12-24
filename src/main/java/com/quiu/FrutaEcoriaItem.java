package com.quiu;

import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.AxeItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.ShearsItem;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

/**
 * Fruta ecoria: se come normal, pero con la fruta en la mano principal y unas tijeras o un hacha
 * en la mano secundaria, el clic derecho la esquila y da "pelo ecoria" (gasta 1 fruta y 1 de durabilidad).
 */
public class FrutaEcoriaItem extends Item {
    public FrutaEcoriaItem(Settings settings) {
        super(settings);
    }

    private static boolean isShearTool(ItemStack s) {
        return s.isOf(Items.SHEARS) || s.getItem() instanceof ShearsItem
                || s.getItem() instanceof AxeItem || s.isIn(ItemTags.AXES);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack fruit = user.getStackInHand(hand);
        ItemStack tool = user.getOffHandStack();
        if (hand == Hand.MAIN_HAND && isShearTool(tool)) {
            if (!world.isClient()) {
                boolean creative = user.getAbilities().creativeMode;
                if (!creative) {
                    tool.damage(1, user, EquipmentSlot.OFFHAND);
                    fruit.decrement(1);
                }
                user.getInventory().offerOrDrop(new ItemStack(QuiuMod.PELO_ECORIA));
                world.playSound(null, user.getBlockPos(), SoundEvents.ENTITY_SHEEP_SHEAR, SoundCategory.PLAYERS, 1.0F, 1.0F);
            }
            return TypedActionResult.success(fruit, world.isClient());
        }
        return super.use(world, user, hand);
    }
}
