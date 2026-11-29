package net.blafteam.blafcraft.feature.lavder;

import net.blafteam.blafcraft.BlafCraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

@EventBusSubscriber(modid = BlafCraft.MODID)
public final class CoatingEffects {
    private static final String WEAPON_READY = "blafcraft_coating_weapon_ready";
    private static final String ARMOR_READY = "blafcraft_coating_armor_ready";
    private static boolean applying;

    private CoatingEffects() {}

    @SubscribeEvent
    public static void onDamage(LivingDamageEvent.Post event) {
        if (applying || event.getNewDamage() <= 0 || event.getEntity().level().isClientSide
                || !(event.getSource().getDirectEntity() instanceof LivingEntity attacker)) return;
        var victim = event.getEntity();
        if (attacker == victim) return;
        long now = victim.level().getServer().overworld().getGameTime();

        ItemStack weapon = attacker.getMainHandItem();
        if (AlchemyRecipes.weapon(weapon) && attacker.getPersistentData().getLong(WEAPON_READY) <= now
                && activate(weapon, attacker, victim, false)) {
            attacker.getPersistentData().putLong(WEAPON_READY, now + LavderBalance.WEAPON_INTERVAL);
        }

        if (victim.getPersistentData().getLong(ARMOR_READY) > now) return;
        for (ItemStack armor : victim.getArmorSlots()) {
            if (activate(armor, victim, attacker, true)) {
                victim.getPersistentData().putLong(ARMOR_READY, now + LavderBalance.ARMOR_INTERVAL);
                break; // Одно срабатывание на весь комплект, а не четыре за удар.
            }
        }
    }

    private static boolean activate(ItemStack stack, LivingEntity owner, LivingEntity enemy, boolean armor) {
        Coating coating = stack.get(Coating.TYPE.get());
        if (coating == null || coating.charges() <= 0) return false;
        var effects = AlchemyRecipes.effects(coating.potion());
        if (effects.isEmpty()) return false;
        applying = true;
        try {
            for (var effect : effects) {
                var type = effect.getEffect();
                LivingEntity target = armor && type.value().isBeneficial() ? owner : enemy;
                int amplifier = Math.min(effect.getAmplifier(), type.value().isInstantenous() ? 0 : 1);
                if (type.value().isInstantenous()) {
                    type.value().applyInstantenousEffect(owner, owner, target, amplifier, 0.25);
                } else {
                    int duration = Math.min(effect.getDuration(), LavderBalance.COATING_TICKS);
                    target.addEffect(new MobEffectInstance(type, duration, amplifier), owner);
                }
            }
        } finally {
            applying = false;
        }
        if (coating.charges() == 1) stack.remove(Coating.TYPE.get());
        else stack.set(Coating.TYPE.get(), new Coating(coating.potion(), coating.charges() - 1));
        return true;
    }

    @SubscribeEvent
    public static void tooltip(ItemTooltipEvent event) {
        var coating = event.getItemStack().get(Coating.TYPE.get());
        if (coating == null) return;
        event.getToolTip().add(Component.literal("Алхимическая пропитка · заряды: " + coating.charges()));
        for (var effect : AlchemyRecipes.effects(coating.potion())) {
            event.getToolTip().add(effect.getEffect().value().getDisplayName().copy());
        }
        event.getToolTip().add(Component.literal(AlchemyRecipes.armor(event.getItemStack())
                ? "Срабатывает при ударе в ближнем бою, раз в 5 с" : "Срабатывает при успешном ударе, раз в 1 с"));
    }
}
