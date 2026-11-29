package net.blafteam.blafcraft.feature.lavder;

import net.blafteam.blafcraft.item.ModItems;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.tags.ItemTags;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class AlchemyRecipes {
    // Предельные усиления обычных зелий. Стимуляторы всегда сильнее соответствующего состава.
    private static final List<Holder<MobEffect>> SUPPORTED = List.of(MobEffects.MOVEMENT_SPEED, MobEffects.DAMAGE_BOOST,
            MobEffects.JUMP, MobEffects.REGENERATION, MobEffects.DAMAGE_RESISTANCE,
            MobEffects.POISON, MobEffects.WEAKNESS, MobEffects.MOVEMENT_SLOWDOWN, MobEffects.HARM);

    private AlchemyRecipes() {}

    public static boolean isPotion(ItemStack stack) {
        return stack.is(Items.POTION) || stack.is(Items.SPLASH_POTION) || stack.is(Items.LINGERING_POTION);
    }

    public static ItemStack brew(Level level, ItemStack bottle, ItemStack ingredient) {
        if (!isPotion(bottle) || ingredient.isEmpty()) return ItemStack.EMPTY;
        var contents = bottle.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
        var tag = bottle.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        int stage = tag.getInt("blafcraft_alchemy_stage");
        List<MobEffectInstance> effects = effects(contents);
        if (ingredient.is(Items.GLOWSTONE_DUST) && stage != 2 && effects.size() == 1) {
            var original = effects.getFirst();
            int cap = maxAmplifier(original.getEffect());
            if (cap >= 0 && original.getAmplifier() < cap) {
                int duration = original.getEffect().value().isInstantenous() ? 1 : Math.max(20, original.getDuration() / 2);
                var upgraded = new MobEffectInstance(original.getEffect(), duration, original.getAmplifier() + 1);
                return customPotion(bottle, upgraded, 1);
            }
        }
        if (stage == 1 && ingredient.is(Items.REDSTONE)) return ItemStack.EMPTY;
        if (stage > 0) {
            if (ingredient.is(Items.GUNPOWDER) && bottle.is(Items.POTION)) return changeBottle(bottle, Items.SPLASH_POTION);
            if (ingredient.is(Items.DRAGON_BREATH) && bottle.is(Items.SPLASH_POTION)) return changeBottle(bottle, Items.LINGERING_POTION);
            return ItemStack.EMPTY;
        }

        // Используем реальные рецепты мира, включая ваниль и добавленные другими модами.
        var brewing = level.potionBrewing();
        if (!brewing.hasMix(bottle, ingredient)) return ItemStack.EMPTY;
        ItemStack result = brewing.mix(ingredient, bottle.copyWithCount(1));
        if (ingredient.is(Items.REDSTONE)) {
            var mark = result.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
            mark.putInt("blafcraft_alchemy_stage", 2);
            result.set(DataComponents.CUSTOM_DATA, CustomData.of(mark));
        }
        return result;
    }

    private static int maxAmplifier(Holder<MobEffect> effect) {
        if (!SUPPORTED.contains(effect)) return -1;
        if (effect.equals(MobEffects.JUMP)) return 3;
        if (effect.equals(MobEffects.MOVEMENT_SPEED) || effect.equals(MobEffects.DAMAGE_BOOST)
                || effect.equals(MobEffects.MOVEMENT_SLOWDOWN)) return 2;
        return 1;
    }

    private static ItemStack customPotion(ItemStack original, MobEffectInstance effect, int stage) {
        ItemStack result = original.copyWithCount(1);
        result.set(DataComponents.POTION_CONTENTS, new PotionContents(Optional.empty(), Optional.empty(), List.of(effect)));
        result.set(DataComponents.CUSTOM_NAME, Component.literal("Алхимическое зелье: ")
                .append(effect.getEffect().value().getDisplayName()).append(" " + (effect.getAmplifier() + 1)));
        CompoundTag tag = result.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        tag.putInt("blafcraft_alchemy_stage", stage);
        result.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        return result;
    }

    private static ItemStack changeBottle(ItemStack original, Item item) {
        return new ItemStack(item.builtInRegistryHolder(), 1, original.getComponentsPatch());
    }

    public static List<MobEffectInstance> effects(PotionContents contents) {
        List<MobEffectInstance> effects = new ArrayList<>();
        contents.getAllEffects().forEach(effect -> effects.add(new MobEffectInstance(effect)));
        return effects;
    }

    public static boolean weapon(ItemStack stack) {
        return stack.is(ItemTags.SWORDS) || stack.is(ItemTags.AXES);
    }

    public static boolean armor(ItemStack stack) {
        return stack.getItem() instanceof ArmorItem;
    }

    /** Вкладки 1 — стрелы, 2 — пропитка, 3 — стимулятор. Никакие предметы здесь не расходуются. */
    public static ItemStack workshop(int tab, ItemStack target, ItemStack potion) {
        if (!isPotion(potion)) return ItemStack.EMPTY;
        var contents = potion.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
        List<MobEffectInstance> effects = effects(contents);
        if (effects.size() != 1 || !SUPPORTED.contains(effects.getFirst().getEffect())) return ItemStack.EMPTY;
        if (tab == 1 && target.is(Items.ARROW) && target.getCount() >= 8) {
            ItemStack arrows = new ItemStack(Items.TIPPED_ARROW, 8);
            arrows.set(DataComponents.POTION_CONTENTS, contents);
            return arrows;
        }
        if (tab == 2 && target.getCount() == 1 && (weapon(target) || armor(target))) {
            if (weapon(target) && effects.getFirst().getEffect().value().isBeneficial()) return ItemStack.EMPTY;
            ItemStack coated = target.copy();
            int charges = armor(target) ? LavderBalance.ARMOR_CHARGES : LavderBalance.WEAPON_CHARGES;
            coated.set(Coating.TYPE.get(), new Coating(contents, charges));
            return coated;
        }
        if (tab == 3 && target.is(ModItems.STIMULATOR.get())) {
            for (var kind : StimKind.values()) {
                if (kind.effect.equals(effects.getFirst().getEffect())) return new ItemStack(kind.item());
            }
        }
        return ItemStack.EMPTY;
    }
}
