package net.blafteam.blafcraft.feature.lavder;

import net.blafteam.blafcraft.BlafCraft;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record CharacterMenuPayload() implements CustomPacketPayload {
    public static final Type<CharacterMenuPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(BlafCraft.MODID, "character_menu"));
    public static final StreamCodec<RegistryFriendlyByteBuf, CharacterMenuPayload> STREAM_CODEC =
            StreamCodec.unit(new CharacterMenuPayload());

    @Override
    public Type<CharacterMenuPayload> type() { return TYPE; }

    public static void handle(CharacterMenuPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player) || !player.isAlive() || player.isSpectator()
                    || !AlchemyLaboratory.isLavder(player)) return;
            player.openMenu(new SimpleMenuProvider((id, inventory, owner) ->
                    new AlchemyMenu(id, inventory, AlchemyLaboratory.data(player)), Component.literal("Алхимия Лавдера")));
        });
    }
}
