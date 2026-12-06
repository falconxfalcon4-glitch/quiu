package com.quiu;

import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;

public final class QuiuTeleport {
    private QuiuTeleport() {}

    /** Lleva al jugador al punto fijo de llegada (cae al charco con caida lenta). */
    public static void toQuiu(ServerPlayerEntity player) {
        MinecraftServer server = player.getServer();
        if (server == null) return;
        ServerWorld quiu = server.getWorld(QuiuMod.QUIU_WORLD);
        if (quiu == null) {
            player.sendMessage(Text.literal("[Centro Quiu] La dimension no esta cargada."), true);
            return;
        }
        int g = QuiuArrival.prepare(quiu);
        player.teleport(quiu, QuiuArrival.CX + 0.5, g + 2, QuiuArrival.CZ + QuiuArrival.R + 2.5, player.getYaw(), player.getPitch());
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, 400, 0, false, false));
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 200, 4, false, false));
        player.sendMessage(Text.literal("Centro Quiu"), true);
    }

    /** Regresa al jugador al punto guardado con /quiu setreturn (o al spawn del mundo). */
    public static void toOverworld(ServerPlayerEntity player) {
        MinecraftServer server = player.getServer();
        if (server == null) return;
        ServerWorld ow = server.getOverworld();
        BlockPos r = QuiuConfig.getReturn(ow);
        player.teleport(ow, r.getX() + 0.5, r.getY(), r.getZ() + 0.5, player.getYaw(), player.getPitch());
        player.removeStatusEffect(StatusEffects.SLOW_FALLING);
        player.sendMessage(Text.literal("Has vuelto a la superficie"), true);
    }

    /** Cada medio segundo: si alguien llega a la cima de las sogas, lo regresa. */
    public static void tick(MinecraftServer server) {
        if (server.getTicks() % 10 != 0) return;
        ServerWorld quiu = server.getWorld(QuiuMod.QUIU_WORLD);
        if (quiu == null || quiu.getPlayers().isEmpty()) return;
        for (ServerPlayerEntity p : new java.util.ArrayList<>(quiu.getPlayers())) {
            double dx = p.getX() - (QuiuArrival.RX + 0.5);
            double dz = p.getZ() - (QuiuArrival.RZ + 0.5);
            if (dx * dx + dz * dz > 16) continue;
            int t = QuiuArrival.topY(quiu, Heightmap.Type.WORLD_SURFACE, QuiuArrival.RX, QuiuArrival.RZ);
            if (!quiu.getBlockState(new BlockPos(QuiuArrival.RX, t - 1, QuiuArrival.RZ)).isOf(QuiuMod.ROPE)) continue;
            if (p.getY() >= t - 2) {
                toOverworld(p);
            }
        }
    }
}
