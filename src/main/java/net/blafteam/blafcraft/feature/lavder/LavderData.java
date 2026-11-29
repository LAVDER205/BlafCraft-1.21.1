package net.blafteam.blafcraft.feature.lavder;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.effect.MobEffectInstance;
import net.neoforged.neoforge.common.util.INBTSerializable;
import net.neoforged.neoforge.items.ItemStackHandler;

/** Лаборатория и таймеры принадлежат игроку. Открытие экрана не создаёт новую копию вещей. */
public final class LavderData implements INBTSerializable<CompoundTag> {
    public final ItemStackHandler inventory = new ItemStackHandler(8);
    // Ячейки 5–11 сохраняются только для возврата старых запасов. В меню доступны 0–4.
    public final ItemStackHandler supplies = new ItemStackHandler(12);
    public int baseSupplyTicks;
    public int randomSupplyTicks;
    public int brewRemaining;
    public int fuel;
    public StimKind stimulant;
    public MobEffectInstance previousEffect;
    public int elapsed;
    public int stimulantTicks;
    public int sicknessTicks;
    public int cooldown;
    public int activeCooldown;
    public int strikeTicks;
    public int leapTicks;
    public int ramTicks;

    @Override
    public CompoundTag serializeNBT(HolderLookup.Provider registries) {
        var tag = new CompoundTag();
        tag.put("Inventory", inventory.serializeNBT(registries));
        tag.put("Supplies", supplies.serializeNBT(registries));
        tag.putInt("BaseSupplyTicks", baseSupplyTicks);
        tag.putInt("RandomSupplyTicks", randomSupplyTicks);
        tag.putInt("Brew", brewRemaining);
        tag.putInt("Fuel", fuel);
        if (previousEffect != null) tag.put("PreviousEffect", previousEffect.save());
        tag.putInt("Elapsed", elapsed);
        tag.putString("Stimulant", stimulant == null ? "" : stimulant.name());
        tag.putInt("StimulantTicks", stimulantTicks);
        tag.putInt("Sickness", sicknessTicks);
        tag.putInt("Cooldown", cooldown);
        tag.putInt("ActiveCooldown", activeCooldown);
        return tag;
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider registries, CompoundTag tag) {
        inventory.deserializeNBT(registries, tag.getCompound("Inventory"));
        if (tag.contains("Supplies")) supplies.deserializeNBT(registries, tag.getCompound("Supplies"));
        baseSupplyTicks = Math.clamp(tag.getInt("BaseSupplyTicks"), 0, LavderBalance.BASE_SUPPLY_TICKS - 1);
        randomSupplyTicks = Math.clamp(tag.getInt("RandomSupplyTicks"), 0, LavderBalance.RANDOM_SUPPLY_TICKS - 1);
        brewRemaining = Math.clamp(tag.getInt("Brew"), 0, LavderBalance.BREW_TICKS);
        fuel = Math.clamp(tag.getInt("Fuel"), 0, LavderBalance.BREWS_PER_FUEL);
        try {
            stimulant = StimKind.valueOf(tag.getString("Stimulant"));
        } catch (IllegalArgumentException ignored) {
            stimulant = null;
        }
        previousEffect = tag.contains("PreviousEffect") ? MobEffectInstance.load(tag.getCompound("PreviousEffect")) : null;
        elapsed = Math.max(0, tag.getInt("Elapsed"));
        stimulantTicks = Math.clamp(tag.getInt("StimulantTicks"), 0, LavderBalance.STIM_DURATION);
        sicknessTicks = Math.clamp(tag.getInt("Sickness"), 0, LavderBalance.SICKNESS_DURATION);
        cooldown = Math.clamp(tag.getInt("Cooldown"), 0, LavderBalance.STIM_COOLDOWN);
        activeCooldown = Math.clamp(tag.getInt("ActiveCooldown"), 0, LavderBalance.ACTIVE_COOLDOWN);
    }
}
