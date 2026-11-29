package net.blafteam.blafcraft.mixin;

import net.blafteam.blafcraft.feature.lavder.LavderClient;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(LocalPlayer.class)
public abstract class LavderMovementMixin {
    // Только проверки движения: питьё продолжает занимать обычное время и завершаться ванильно.
    @Redirect(method = {"aiStep", "canStartSprinting"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;isUsingItem()Z"), require = 3)
    private boolean blafcraft$allowPotionSprint(LocalPlayer player) {
        return player.isUsingItem() && !LavderClient.drinkingOnRun();
    }
}
