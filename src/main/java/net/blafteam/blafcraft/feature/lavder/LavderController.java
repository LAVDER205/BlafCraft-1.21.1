package net.blafteam.blafcraft.feature.lavder;

import net.blafteam.blafcraft.BlafCraft;
import net.blafteam.blafcraft.component.ModAttachments;
import net.blafteam.blafcraft.effect.ModEffects;
import net.blafteam.blafcraft.sound.AbilitySounds;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid = BlafCraft.MODID)
public final class LavderController {
    private LavderController() {}

    public static boolean start(ServerPlayer player, StimKind kind) {
        if (!AlchemyLaboratory.isLavder(player) || player.isSpectator()) return false;
        var data = AlchemyLaboratory.data(player);
        if (data.stimulantTicks > 0 || data.sicknessTicks > 0 || data.cooldown > 0) {
            player.displayClientMessage(Component.literal("Стимулятор пока недоступен"), true);
            return false;
        }
        var previous = player.getEffect(kind.effect);
        data.previousEffect = previous == null ? null : new MobEffectInstance(previous);
        data.elapsed = 0;
        data.stimulant = kind;
        data.stimulantTicks = LavderBalance.STIM_DURATION;
        data.cooldown = LavderBalance.STIM_COOLDOWN;
        data.activeCooldown = 0;
        player.addEffect(new MobEffectInstance(kind.effect, data.stimulantTicks, kind.amplifier));
        AbilitySounds.play(player, SoundEvents.BREWING_STAND_BREW, 0.7F, 0.8F);
        sync(player);
        return true;
    }

    public static void cast(ServerPlayer player) {
        if (!AlchemyLaboratory.isLavder(player) || !player.isAlive() || player.isSpectator()
                || player.isSleeping() || player.hasEffect(ModEffects.STUN_EFFECT)) return;
        var data = AlchemyLaboratory.data(player);
        if (data.stimulant == null || data.stimulantTicks <= LavderBalance.ACTIVE_COST || data.activeCooldown > 0) return;
        boolean performed = switch (data.stimulant) {
            case SPEED -> {
                Vec3 dash = player.getLookAngle().multiply(1, 0, 1).normalize().scale(1.6);
                if (dash.lengthSqr() < 0.01) yield false;
                player.setDeltaMovement(dash.x, player.getDeltaMovement().y, dash.z);
                data.ramTicks = 10;
                motion(player);
                yield true;
            }
            case STRENGTH -> {
                data.strikeTicks = LavderBalance.STRIKE_WINDOW;
                yield true;
            }
            case JUMP -> {
                if (!player.onGround()) yield false;
                Vec3 forward = player.getLookAngle().multiply(1, 0, 1).normalize().scale(0.45);
                player.setDeltaMovement(forward.x, 1.1, forward.z);
                data.leapTicks = 10 * 20;
                motion(player);
                yield true;
            }
            case REGENERATION -> {
                // Повторное применение обновляет запас до четырёх сердец.
                player.removeEffect(MobEffects.ABSORPTION);
                yield player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 10 * 20, 1));
            }
            case RESISTANCE -> player.addEffect(new MobEffectInstance(ModEffects.IMMORTAL_EFFECT, 20));
            // Односекундная защита усиливает сопротивление IV, уже действующее от стимулятора.
        };
        if (!performed) return;
        data.stimulantTicks -= LavderBalance.ACTIVE_COST;
        data.activeCooldown = LavderBalance.ACTIVE_COOLDOWN;
        if (data.stimulant != StimKind.RESISTANCE) {
            player.removeEffect(data.stimulant.effect);
            player.addEffect(new MobEffectInstance(data.stimulant.effect, data.stimulantTicks, data.stimulant.amplifier));
        }
        AbilitySounds.play(player, SoundEvents.PLAYER_BREATH, 0.8F, 1.1F);
        sync(player);
    }

    private static void motion(ServerPlayer player) {
        player.connection.send(new ClientboundSetEntityMotionPacket(player));
    }

    @SubscribeEvent
    public static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.isAlive()) return;
        if (!player.hasData(ModAttachments.LAVDER.get()) && !AlchemyLaboratory.isLavder(player)) return;
        var data = AlchemyLaboratory.data(player);
        if (data.cooldown > 0) data.cooldown--;
        if (data.activeCooldown > 0) data.activeCooldown--;
        if (data.strikeTicks > 0) data.strikeTicks--;
        if (data.leapTicks > 0) {
            data.leapTicks--;
            if (player.onGround() && player.getDeltaMovement().y <= 0) data.leapTicks = 0;
        }
        if (data.ramTicks > 0) {
            data.ramTicks--;
            if (player.horizontalCollision) data.ramTicks = 0;
            else {
                var victims = player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(0.35),
                        target -> target != player && target.isAlive());
                if (!victims.isEmpty()) {
                    var victim = victims.getFirst();
                    if (victim.hurt(player.damageSources().playerAttack(player), 3)) {
                        victim.knockback(0.8, player.getX() - victim.getX(), player.getZ() - victim.getZ());
                    }
                    data.ramTicks = 0;
                }
            }
        }
        if (data.stimulantTicks > 0 && data.stimulant != null) {
            data.elapsed++;
            if (!AlchemyLaboratory.isLavder(player) || !player.hasEffect(data.stimulant.effect)) data.stimulantTicks = 1;
            if (--data.stimulantTicks == 0) finishStimulant(player, data);
        } else if (data.sicknessTicks > 0) {
            data.sicknessTicks--;
            if (data.sicknessTicks > 0 && !player.hasEffect(ModEffects.POTION_SICKNESS_EFFECT)) {
                player.addEffect(new MobEffectInstance(ModEffects.POTION_SICKNESS_EFFECT, data.sicknessTicks));
            }
        }
        if (player.tickCount % 5 == 0) sync(player);
    }

    private static void finishStimulant(ServerPlayer player, LavderData data) {
        if (data.stimulant != null) {
            var effect = player.getEffect(data.stimulant.effect);
            if (effect != null && effect.getAmplifier() >= data.stimulant.amplifier) player.removeEffect(data.stimulant.effect);
        }
        var previous = data.previousEffect;
        if (previous != null && (previous.isInfiniteDuration() || previous.getDuration() > data.elapsed)) {
            int duration = previous.isInfiniteDuration() ? -1 : previous.getDuration() - data.elapsed;
            player.addEffect(new MobEffectInstance(previous.getEffect(), duration, previous.getAmplifier()));
        }
        data.previousEffect = null;
        data.stimulant = null;
        data.sicknessTicks = LavderBalance.SICKNESS_DURATION;
        player.addEffect(new MobEffectInstance(ModEffects.POTION_SICKNESS_EFFECT, data.sicknessTicks));
    }

    @SubscribeEvent
    public static void sicknessDamage(LivingDamageEvent.Pre event) {
        if (event.getEntity().hasEffect(ModEffects.POTION_SICKNESS_EFFECT)) {
            event.setNewDamage(event.getNewDamage() * LavderBalance.SICKNESS_DAMAGE);
        }
    }

    @SubscribeEvent
    public static void onMelee(LivingDamageEvent.Pre event) {
        if (!(event.getSource().getDirectEntity() instanceof ServerPlayer player)
                || !player.hasData(ModAttachments.LAVDER.get()) || event.getNewDamage() <= 0) return;
        var state = AlchemyLaboratory.data(player);
        if (state.strikeTicks <= 0) return;
        event.setNewDamage(event.getNewDamage() + LavderBalance.STRIKE_BONUS);
    }

    @SubscribeEvent
    public static void finishStrike(LivingDamageEvent.Post event) {
        if (!(event.getSource().getDirectEntity() instanceof ServerPlayer player) || event.getNewDamage() <= 0
                || !player.hasData(ModAttachments.LAVDER.get())) return;
        var state = AlchemyLaboratory.data(player);
        if (state.strikeTicks <= 0) return;
        state.strikeTicks = 0;
        event.getEntity().addEffect(new MobEffectInstance(ModEffects.STUN_EFFECT, LavderBalance.STUN_TICKS), player);
        AbilitySounds.play(player, SoundEvents.PLAYER_ATTACK_STRONG, 0.8F, 0.8F);
    }

    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && player.hasData(ModAttachments.LAVDER.get())) {
            var state = AlchemyLaboratory.data(player);
            if (state.leapTicks > 0) {
                event.setCanceled(true);
                state.leapTicks = 0;
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void protectSickness(MobEffectEvent.Remove event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getEffect().equals(ModEffects.POTION_SICKNESS_EFFECT)
                && player.hasData(ModAttachments.LAVDER.get()) && AlchemyLaboratory.data(player).sicknessTicks > 0) {
            event.setCanceled(true);
        }
    }

    public static void sync(ServerPlayer player) {
        var state = AlchemyLaboratory.data(player);
        PacketDistributor.sendToPlayer(player, new LavderHudPayload(AlchemyLaboratory.isLavder(player),
                state.stimulant == null ? "" : state.stimulant.name(), state.stimulantTicks, state.sicknessTicks,
                state.cooldown, state.activeCooldown));
    }
}
