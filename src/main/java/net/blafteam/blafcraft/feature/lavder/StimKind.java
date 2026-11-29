package net.blafteam.blafcraft.feature.lavder;

import net.blafteam.blafcraft.item.ModItems;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public enum StimKind {
    SPEED("Скорость", "Таран", MobEffects.MOVEMENT_SPEED, 4),
    STRENGTH("Сила", "Сокрушающий удар", MobEffects.DAMAGE_BOOST, 4),
    JUMP("Прыжок", "Мощный скачок", MobEffects.JUMP, 5),
    REGENERATION("Регенерация", "Запас жизненных сил", MobEffects.REGENERATION, 3),
    RESISTANCE("Защита", "Несокрушимость", MobEffects.DAMAGE_RESISTANCE, 3);

    public final String label;
    public final String activeName;
    public final Holder<MobEffect> effect;
    public final int amplifier;

    StimKind(String label, String activeName, Holder<MobEffect> effect, int amplifier) {
        this.label = label;
        this.activeName = activeName;
        this.effect = effect;
        this.amplifier = amplifier;
    }

    public Item item() {
        return switch (this) {
            case SPEED -> ModItems.STIMULATOR_SPEED.get();
            case STRENGTH -> ModItems.STIMULATOR_STRENGTH.get();
            case JUMP -> ModItems.STIMULATOR_JUMP.get();
            case REGENERATION -> ModItems.STIMULATOR_REGENERATION.get();
            case RESISTANCE -> ModItems.STIMULATOR_RESISTANCE.get();
        };
    }

    public static StimKind fromItem(ItemStack stack) {
        for (var kind : values()) if (stack.is(kind.item())) return kind;
        return null;
    }
}
