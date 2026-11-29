package net.blafteam.blafcraft.feature.lavder;

import net.blafteam.blafcraft.item.ModItems;
import net.blafteam.blafcraft.effect.ModEffects;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public final class AlchemyRecipes {
    private static final String BRANCH = "blafcraft_alchemy_stage";
    private static final String TIER = "blafcraft_alchemy_tier";
    private static final String NAME = "blafcraft_alchemy_name";
    // Только эффекты, у которых ванильный код действительно использует amplifier.
    private static final Set<Holder<MobEffect>> SCALABLE = Set.of(MobEffects.MOVEMENT_SPEED, MobEffects.MOVEMENT_SLOWDOWN,
            MobEffects.DIG_SPEED, MobEffects.DIG_SLOWDOWN, MobEffects.DAMAGE_BOOST, MobEffects.HEAL, MobEffects.HARM,
            MobEffects.JUMP, MobEffects.REGENERATION, MobEffects.DAMAGE_RESISTANCE, MobEffects.POISON,
            MobEffects.WEAKNESS, MobEffects.WITHER, MobEffects.HEALTH_BOOST, MobEffects.ABSORPTION,
            MobEffects.SATURATION, MobEffects.HUNGER, MobEffects.LEVITATION, MobEffects.LUCK, MobEffects.UNLUCK,
            ModEffects.FIERY_TOUCH_EFFECT, ModEffects.QUICK_ATTACK_EFFECT);

    private AlchemyRecipes() {}

    public static boolean isPotion(ItemStack stack) {
        return stack.is(Items.POTION) || stack.is(Items.SPLASH_POTION) || stack.is(Items.LINGERING_POTION);
    }

    public static ItemStack brew(Level level, ItemStack bottle, ItemStack ingredient) {
        if (!isPotion(bottle) || ingredient.isEmpty()) return ItemStack.EMPTY;
        PotionContents contents = bottle.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
        List<MobEffectInstance> effects = effects(contents);
        int branch = branch(bottle);
        if (!effects.isEmpty() && (ingredient.is(Items.GLOWSTONE_DUST) || ingredient.is(Items.REDSTONE))) {
            int requested = ingredient.is(Items.GLOWSTONE_DUST) ? 1 : 2;
            if (branch != 0 && branch != requested) return ItemStack.EMPTY;
            int tier = tier(bottle);
            if (tier >= 3) return ItemStack.EMPTY;

            List<MobEffectInstance> upgraded = new ArrayList<>();
            boolean changed = false;
            for (var original : effects) {
                int duration = original.getDuration();
                int amplifier = original.getAmplifier();
                if (requested == 1 && SCALABLE.contains(original.getEffect()) && amplifier < 2) {
                    amplifier++;
                    if (!original.getEffect().value().isInstantenous()) duration = Math.max(20, duration / 2);
                    changed = true;
                } else if (requested == 2 && !original.getEffect().value().isInstantenous() && !original.isInfiniteDuration()) {
                    duration = Math.min(LavderBalance.MAX_POTION_TICKS, duration + duration / 2);
                    changed |= duration != original.getDuration();
                }
                upgraded.add(new MobEffectInstance(original.getEffect(), duration, amplifier,
                        original.isAmbient(), original.isVisible(), original.showIcon()));
            }
            if (!changed) return ItemStack.EMPTY;

            // Для II ступени используем точный ванильный рецепт и его длительность, если он существует.
            ItemStack vanilla = vanillaBrew(level, bottle, ingredient);
            if (tier == 1 && !vanilla.isEmpty()) {
                mark(vanilla, requested, 2, baseName(bottle));
                cleanLegacyName(vanilla);
                return vanilla;
            }
            return upgradedPotion(bottle, upgraded, requested, tier + 1);
        }

        if (ingredient.is(Items.GUNPOWDER) && bottle.is(Items.POTION)) return changeBottle(bottle, Items.SPLASH_POTION);
        if (ingredient.is(Items.DRAGON_BREATH) && bottle.is(Items.SPLASH_POTION)) return changeBottle(bottle, Items.LINGERING_POTION);
        if (branch != 0) return ItemStack.EMPTY;
        return vanillaBrew(level, bottle, ingredient);
    }

    private static ItemStack vanillaBrew(Level level, ItemStack bottle, ItemStack ingredient) {
        var brewing = level.potionBrewing();
        return brewing.hasMix(bottle, ingredient) ? brewing.mix(ingredient, bottle.copyWithCount(1)) : ItemStack.EMPTY;
    }

    public static int branch(ItemStack bottle) {
        var tag = bottle.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        if (tag.contains(BRANCH)) return tag.getInt(BRANCH);
        String path = bottle.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).potion()
                .flatMap(Holder::unwrapKey).map(key -> key.location().getPath()).orElse("");
        if (path.startsWith("long_")) return 2;
        if (path.startsWith("strong_")) return 1;
        return 0;
    }

    public static int tier(ItemStack bottle) {
        var tag = bottle.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        if (tag.contains(TIER)) return Math.clamp(tag.getInt(TIER), 1, 3);
        var effects = effects(bottle.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY));
        if (branch(bottle) == 1) return effects.stream().mapToInt(effect -> effect.getAmplifier() + 1).max().orElse(2);
        return branch(bottle) == 2 ? 2 : 1;
    }

    private static ItemStack upgradedPotion(ItemStack original, List<MobEffectInstance> effects, int branch, int tier) {
        ItemStack result = original.copyWithCount(1);
        Optional<Holder<Potion>> existing = BuiltInRegistries.POTION.holders()
                .filter(holder -> holder.value().getEffects().equals(effects)).map(holder -> (Holder<Potion>) holder).findFirst();
        result.set(DataComponents.POTION_CONTENTS, existing.isPresent()
                ? new PotionContents(existing.get()) : new PotionContents(Optional.empty(), Optional.empty(), effects));
        cleanLegacyName(result);
        String name = baseName(original);
        if (existing.isEmpty()) result.set(DataComponents.CUSTOM_NAME, Component.translatable(original.getItem().getDescriptionId() + ".effect." + name));
        mark(result, branch, tier, name);
        return result;
    }

    private static void mark(ItemStack result, int branch, int tier, String name) {
        CompoundTag tag = result.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        tag.putInt(BRANCH, branch);
        tag.putInt(TIER, tier);
        tag.putString(NAME, name);
        result.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    private static String baseName(ItemStack stack) {
        var tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        if (tag.contains(NAME)) return tag.getString(NAME);
        var contents = stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
        if (contents.potion().isPresent()) return Potion.getName(contents.potion(), "");
        // Совместимость с составами из первой версии лаборатории, у которых не было базового Potion.
        var types = effects(contents).stream().map(MobEffectInstance::getEffect).toList();
        return BuiltInRegistries.POTION.holders().filter(holder -> !holder.value().getEffects().isEmpty()
                && holder.value().getEffects().stream().map(MobEffectInstance::getEffect).toList().equals(types))
                .map(holder -> Potion.getName(Optional.of(holder), "")).findFirst().orElse("empty");
    }

    private static void cleanLegacyName(ItemStack stack) {
        var name = stack.get(DataComponents.CUSTOM_NAME);
        if (name != null && name.getString().startsWith("Алхимическое зелье:")) stack.remove(DataComponents.CUSTOM_NAME);
    }

    private static ItemStack changeBottle(ItemStack original, Item item) {
        ItemStack result = new ItemStack(item.builtInRegistryHolder(), 1, original.getComponentsPatch());
        if (result.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().contains(NAME)) {
            result.set(DataComponents.CUSTOM_NAME, Component.translatable(item.getDescriptionId() + ".effect." + baseName(original)));
        }
        return result;
    }

    public static List<MobEffectInstance> effects(PotionContents contents) {
        List<MobEffectInstance> effects = new ArrayList<>();
        contents.getAllEffects().forEach(effect -> effects.add(new MobEffectInstance(effect)));
        return effects;
    }

    public static boolean weapon(ItemStack stack) { return stack.is(ItemTags.SWORDS) || stack.is(ItemTags.AXES); }
    public static boolean armor(ItemStack stack) { return stack.getItem() instanceof ArmorItem; }

    /** Предпросмотр ничего не расходует. Мастерская платит ровно за показанный результат. */
    public static ItemStack workshop(int tab, ItemStack target, ItemStack potion) {
        if (!isPotion(potion)) return ItemStack.EMPTY;
        var contents = potion.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
        List<MobEffectInstance> effects = effects(contents);
        if (effects.isEmpty()) return ItemStack.EMPTY;
        if (tab == 1 && target.is(Items.ARROW) && !target.isEmpty()) {
            ItemStack arrows = new ItemStack(Items.TIPPED_ARROW, Math.min(8, target.getCount()));
            arrows.set(DataComponents.POTION_CONTENTS, contents);
            if (contents.potion().isEmpty()) {
                arrows.set(DataComponents.CUSTOM_NAME, Component.translatable(Items.TIPPED_ARROW.getDescriptionId() + ".effect." + baseName(potion)));
            }
            return arrows;
        }
        if (tab == 2 && target.getCount() == 1 && (weapon(target) || armor(target))) {
            if (weapon(target) && effects.stream().anyMatch(effect -> effect.getEffect().value().isBeneficial())) return ItemStack.EMPTY;
            ItemStack coated = target.copy();
            int charges = armor(target) ? LavderBalance.ARMOR_CHARGES : LavderBalance.WEAPON_CHARGES;
            coated.set(Coating.TYPE.get(), new Coating(contents, charges));
            return coated;
        }
        if (tab == 3 && target.is(ModItems.STIMULATOR.get()) && effects.size() == 1) {
            for (var kind : StimKind.values()) {
                if (kind.effect.equals(effects.getFirst().getEffect())) return new ItemStack(kind.item());
            }
        }
        return ItemStack.EMPTY;
    }
}
