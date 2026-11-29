package net.blafteam.blafcraft.feature.lavder;

import net.blafteam.blafcraft.BlafCraft;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

@EventBusSubscriber(modid = BlafCraft.MODID)
public final class CoatingEffects {
    private static final String WEAPON_READY = "blafcraft_coating_weapon_ready";
    private static final String ARMOR_READY = "blafcraft_coating_armor_effects";
    private static boolean applying;

    private record Candidate(ItemStack item, MobEffectInstance effect, int charges) {}

    private CoatingEffects() {}

    @SubscribeEvent
    public static void onDamage(LivingDamageEvent.Post event) {
        if (applying || event.getNewDamage() <= 0 || event.getEntity().level().isClientSide
                || !(event.getSource().getDirectEntity() instanceof LivingEntity attacker)) return;
        var victim = event.getEntity();
        if (attacker == victim) return;
        long now = victim.level().getServer().overworld().getGameTime();

        ItemStack weapon = attacker.getMainHandItem();
        Coating weaponCoating = weapon.get(Coating.TYPE.get());
        if (AlchemyRecipes.weapon(weapon) && weaponCoating != null && weaponCoating.charges() > 0
                && attacker.getPersistentData().getLong(WEAPON_READY) <= now) {
            for (var effect : AlchemyRecipes.effects(weaponCoating.potion())) apply(effect, attacker, victim, false);
            spendCharge(weapon);
            attacker.getPersistentData().putLong(WEAPON_READY, now + LavderBalance.WEAPON_INTERVAL);
        }

        // Выбираем одну часть на каждый эффект. Разные эффекты могут ответить на один удар.
        Map<Holder<MobEffect>, Candidate> selected = new LinkedHashMap<>();
        for (ItemStack armor : victim.getArmorSlots()) {
            Coating coating = armor.get(Coating.TYPE.get());
            if (coating == null || coating.charges() <= 0) continue;
            for (var effect : AlchemyRecipes.effects(coating.potion())) {
                Candidate previous = selected.get(effect.getEffect());
                if (previous == null || effect.getAmplifier() > previous.effect().getAmplifier()
                        || effect.getAmplifier() == previous.effect().getAmplifier() && coating.charges() < previous.charges()) {
                    selected.put(effect.getEffect(), new Candidate(armor, effect, coating.charges()));
                }
            }
        }

        var cooldowns = victim.getPersistentData().getCompound(ARMOR_READY);
        Set<ItemStack> used = Collections.newSetFromMap(new IdentityHashMap<>());
        selected.forEach((type, candidate) -> {
            String id = BuiltInRegistries.MOB_EFFECT.getKey(type.value()).toString();
            if (cooldowns.getLong(id) > now) return;
            apply(candidate.effect(), victim, attacker, true);
            cooldowns.putLong(id, now + LavderBalance.ARMOR_INTERVAL);
            used.add(candidate.item());
        });
        victim.getPersistentData().put(ARMOR_READY, cooldowns);
        // Смешанный состав на одной вещи тоже расходует один заряд за удар.
        used.forEach(CoatingEffects::spendCharge);
    }

    private static void apply(MobEffectInstance effect, LivingEntity owner, LivingEntity enemy, boolean armor) {
        applying = true;
        try {
            var type = effect.getEffect();
            LivingEntity target = armor && type.value().isBeneficial() ? owner : enemy;
            int amplifier = Math.min(effect.getAmplifier(), type.value().isInstantenous() ? 0 : 1);
            if (type.value().isInstantenous()) type.value().applyInstantenousEffect(owner, owner, target, amplifier, 0.25);
            else target.addEffect(new MobEffectInstance(type, Math.min(effect.getDuration(), LavderBalance.COATING_TICKS), amplifier), owner);
        } finally {
            applying = false;
        }
    }

    private static void spendCharge(ItemStack stack) {
        var coating = stack.get(Coating.TYPE.get());
        if (coating == null) return;
        if (coating.charges() <= 1) stack.remove(Coating.TYPE.get());
        else stack.set(Coating.TYPE.get(), new Coating(coating.potion(), coating.charges() - 1));
    }

    @SubscribeEvent
    public static void tooltip(ItemTooltipEvent event) {
        var coating = event.getItemStack().get(Coating.TYPE.get());
        if (coating == null) return;
        var effects = AlchemyRecipes.effects(coating.potion());
        int color = effects.size() == 1 ? effects.getFirst().getEffect().value().getColor() : 0xD3C5E8;
        int muted = ((color & 0xFEFEFE) >> 1) + 0x505050;
        event.getToolTip().add(Component.literal("Алхимическая пропитка · заряды: " + coating.charges())
                .withStyle(style -> style.withColor(muted)));
        for (var effect : effects) {
            event.getToolTip().add(effect.getEffect().value().getDisplayName().copy()
                    .withStyle(style -> style.withColor(effect.getEffect().value().getColor())));
        }
        event.getToolTip().add(Component.literal(AlchemyRecipes.armor(event.getItemStack())
                ? "Каждый эффект отвечает раз в 5 с" : "Успешный удар, раз в 1 с").withStyle(style -> style.withColor(0xB3B8C1)));
    }
}
