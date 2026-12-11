package com.quiu;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

/** Fruta de Quiu: con clic derecho das un keep inventory (se usa en tu proxima muerte). */
public class FrutaDeQuiuItem extends Item {
    public FrutaDeQuiuItem(Settings settings) {
        super(settings);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (!world.isClient() && user instanceof ServerPlayerEntity sp) {
            if (QuiuKeepInventory.has(sp)) {
                sp.sendMessage(Text.translatable("message.quiu.keep_inventory_already"), false);
                return TypedActionResult.fail(stack);
            }
            QuiuKeepInventory.give(sp);
            sp.sendMessage(Text.translatable("message.quiu.keep_inventory_obtained"), false);
            world.playSound(null, sp.getBlockPos(), SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.PLAYERS, 1.0F, 1.2F);
            if (!user.getAbilities().creativeMode) {
                stack.decrement(1);
            }
        }
        return TypedActionResult.success(stack, world.isClient());
    }
}
