package com.quiu;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.nio.file.Files;
import java.nio.file.Path;

/** Guarda el punto de regreso (el crater) en config/quiu.json. Si no existe, usa el spawn del mundo. */
public final class QuiuConfig {
    private QuiuConfig() {}

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("quiu.json");
    }

    public static BlockPos getReturn(ServerWorld overworld) {
        try {
            Path f = file();
            if (Files.exists(f)) {
                JsonObject o = JsonParser.parseString(Files.readString(f)).getAsJsonObject();
                return new BlockPos(o.get("x").getAsInt(), o.get("y").getAsInt(), o.get("z").getAsInt());
            }
        } catch (Exception ignored) {
        }
        return overworld.getSpawnPos();
    }

    public static void setReturn(BlockPos pos) {
        try {
            JsonObject o = new JsonObject();
            o.addProperty("x", pos.getX());
            o.addProperty("y", pos.getY());
            o.addProperty("z", pos.getZ());
            Files.writeString(file(), o.toString());
        } catch (Exception e) {
            System.err.println("[Quiu] No se pudo guardar el punto de regreso: " + e);
        }
    }
}
