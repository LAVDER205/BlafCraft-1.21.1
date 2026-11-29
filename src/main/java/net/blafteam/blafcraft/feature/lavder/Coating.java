package net.blafteam.blafcraft.feature.lavder;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.blafteam.blafcraft.BlafCraft;
import net.blafteam.blafcraft.component.ModDataComponents;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.alchemy.PotionContents;
import net.neoforged.neoforge.registries.DeferredHolder;

public record Coating(PotionContents potion, int charges) {
    public static final Codec<Coating> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            PotionContents.CODEC.fieldOf("potion").forGetter(Coating::potion),
            Codec.intRange(0, 64).fieldOf("charges").forGetter(Coating::charges)
    ).apply(instance, Coating::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, Coating> STREAM_CODEC = StreamCodec.composite(
            PotionContents.STREAM_CODEC, Coating::potion, ByteBufCodecs.VAR_INT, Coating::charges, Coating::new);
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Coating>> TYPE =
            ModDataComponents.DATA_COMPONENT_TYPES.register("alchemy_coating", () -> DataComponentType.<Coating>builder()
                    .persistent(CODEC).networkSynchronized(STREAM_CODEC).build());

    public static void register() {
        // Вызов до регистрации компонентов инициализирует поле TYPE.
    }
}
