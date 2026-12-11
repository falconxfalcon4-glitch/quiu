package com.quiu;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.world.GameRules;

/**
 * Keep inventory de un solo uso, dado por la Fruta de Quiu.
 * Se guarda como etiqueta del jugador (persiste al cerrar el mundo) y se gasta en la siguiente muerte.
 */
public final class QuiuKeepInventory {
    public static final String TAG = "quiu_keep_inventory";

    private static boolean restoreRule = false;

    private QuiuKeepInventory() {}

    public static boolean has(ServerPlayerEntity player) {
        return player.getCommandTags().contains(TAG);
    }

    public static void give(ServerPlayerEntity player) {
        player.addCommandTag(TAG);
    }

    public static void register() {
        // Al morir con la etiqueta, el keep inventory se activa solo durante ese tick para que no se suelte nada.
        ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> {
            if (entity instanceof ServerPlayerEntity sp && has(sp)) {
                MinecraftServer server = sp.getServer();
                if (server != null) {
                    GameRules.BooleanRule rule = server.getGameRules().get(GameRules.KEEP_INVENTORY);
                    if (!rule.get()) {
                        rule.set(true, server);
                        restoreRule = true;
                    }
                }
            }
            return true;
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (restoreRule) {
                server.getGameRules().get(GameRules.KEEP_INVENTORY).set(false, server);
                restoreRule = false;
            }
        });

        // Al reaparecer: devolver inventario y experiencia, y gastar el keep inventory.
        ServerPlayerEvents.COPY_FROM.register((oldPlayer, newPlayer, alive) -> {
            if (!alive && has(oldPlayer)) {
                newPlayer.getInventory().clone(oldPlayer.getInventory());
                newPlayer.addExperience(oldPlayer.totalExperience);
                newPlayer.removeCommandTag(TAG);
            }
        });
    }
}
