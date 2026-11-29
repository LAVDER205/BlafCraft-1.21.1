package net.blafteam.blafcraft.feature.lavder;

import net.blafteam.blafcraft.BlafCraft;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record LavderHudPayload(boolean enabled, String stimulant, int remaining, int sickness, int cooldown, int activeCooldown)
        implements CustomPacketPayload {
    public static final Type<LavderHudPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(BlafCraft.MODID, "lavder_hud"));
    public static final StreamCodec<RegistryFriendlyByteBuf, LavderHudPayload> STREAM_CODEC = StreamCodec.of(
            (buf, value) -> {
                buf.writeBoolean(value.enabled());
                buf.writeUtf(value.stimulant(), 32);
                buf.writeVarInt(value.remaining());
                buf.writeVarInt(value.sickness());
                buf.writeVarInt(value.cooldown());
                buf.writeVarInt(value.activeCooldown());
            },
            buf -> new LavderHudPayload(buf.readBoolean(), buf.readUtf(32), buf.readVarInt(), buf.readVarInt(),
                    buf.readVarInt(), buf.readVarInt()));

    public Type<LavderHudPayload> type() { return TYPE; }
}
