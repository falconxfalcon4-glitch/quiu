package com.quiu.net;

import com.quiu.QuiuMod;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

/** Servidor -> cliente: "te dio un cubo morado, mancha la pantalla". */
public record StainPayload(int amount) implements CustomPayload {
    public static final CustomPayload.Id<StainPayload> ID = new CustomPayload.Id<>(QuiuMod.id("stain"));
    public static final PacketCodec<RegistryByteBuf, StainPayload> CODEC =
            PacketCodec.tuple(PacketCodecs.VAR_INT, StainPayload::amount, StainPayload::new);

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
