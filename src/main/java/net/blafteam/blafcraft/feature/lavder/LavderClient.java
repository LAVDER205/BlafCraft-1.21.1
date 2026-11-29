package net.blafteam.blafcraft.feature.lavder;

import net.blafteam.blafcraft.BlafCraft;
import net.blafteam.blafcraft.hud.AbilityHud;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.Items;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

@EventBusSubscriber(modid = BlafCraft.MODID, value = Dist.CLIENT)
public final class LavderClient {
    private static LavderHudPayload state;

    private LavderClient() {}

    public static boolean drinkingOnRun() {
        var player = Minecraft.getInstance().player;
        return AbilityHud.isLavder() && player != null && player.getUseItem().is(Items.POTION);
    }

    public static void handle(LavderHudPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> state = payload.enabled() ? payload : null);
    }

    public static String activeStatus() {
        if (state == null) return "…";
        if (state.sickness() > 0) return "болезнь " + AbilityHud.seconds(state.sickness());
        if (!state.stimulant().isEmpty()) {
            StimKind kind = StimKind.valueOf(state.stimulant());
            return kind.activeName + " · " + AbilityHud.seconds(state.remaining())
                    + (state.activeCooldown() > 0 ? " / КД " + AbilityHud.seconds(state.activeCooldown()) : "");
        }
        return state.cooldown() > 0 ? "стимулятор через " + AbilityHud.seconds(state.cooldown()) : "нужен стимулятор";
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) { state = null; }
}
