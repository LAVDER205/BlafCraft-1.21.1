package net.blafteam.blafcraft.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/** Замедление задаётся в ModEffects, урон — в общем событии повреждения. */
public class PotionSicknessEffect extends MobEffect {
    protected PotionSicknessEffect(MobEffectCategory category, int color) { super(category, color); }
}
