package net.blafteam.blafcraft.event;

import net.blafteam.blafcraft.BlafCraft;
import net.blafteam.blafcraft.effect.ModEffects;
import net.blafteam.blafcraft.highlight.HighlightManager;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

import java.util.List;

/** Клиентское событие звука не должно загружаться на выделенном сервере. */
@EventBusSubscriber(modid = BlafCraft.MODID, value = Dist.CLIENT)
public final class ClientSculkSounds {
    @SubscribeEvent
    public static void onSoundPlayed(PlaySoundEvent event) {
        if (event.getSound() != null) {
            if (event.getSound().getSource() != SoundSource.HOSTILE
                    && event.getSound().getSource() != SoundSource.NEUTRAL
                    && event.getSound().getSource() != SoundSource.PLAYERS) {
                return;
            }

            Entity source = findEntityAtSoundPosition(event.getSound());
            if (!(source instanceof LivingEntity living)) return;

            ServerLevel level = (ServerLevel) living.level();
            double radius = 50.0;
            Vec3 pos = living.position();
            AABB area = new AABB(pos.subtract(radius, radius, radius), pos.add(radius, radius, radius));

            List<ServerPlayer> affectedPlayers = level.getEntitiesOfClass(ServerPlayer.class, area,
                    p -> p.hasEffect(ModEffects.SCULK_INFECTION_EFFECT) && !p.equals(living));

            for (ServerPlayer player : affectedPlayers) {
                if (!HighlightManager.isHighlighted(player, living)) {
                    HighlightManager.highlight(player, living, 1.0f, 1.0f, 1.0f);
                    HighlightManager.scheduleUnhighlightWithUpdate(player, living, 20);
                }
            }
        }
    }

    private static Entity findEntityAtSoundPosition(SoundInstance sound) {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) return null;

        double x = sound.getX();
        double y = sound.getY();
        double z = sound.getZ();

        // Ищем во всех загруженных мирах
        for (ServerLevel level : server.getAllLevels()) {
            // Получаем всех сущностей в маленьком кубике вокруг звука
            List<Entity> candidates = level.getEntitiesOfClass(Entity.class,
                    new AABB(x - 0.5, y - 0.5, z - 0.5, x + 0.5, y + 0.5, z + 0.5));
            for (Entity e : candidates) {
                // Точная проверка (расстояние меньше 0.1 блока)
                if (e.position().distanceToSqr(x, y, z) < 0.01) {
                    return e;
                }
            }
        }
        return null;
    }
}
