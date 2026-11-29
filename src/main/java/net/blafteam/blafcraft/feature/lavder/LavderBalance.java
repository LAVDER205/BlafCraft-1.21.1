package net.blafteam.blafcraft.feature.lavder;

/** Время в тиках (20 = секунда), здоровье в очках (2 = сердце). */
public final class LavderBalance {
    public static final int BREW_TICKS = 20 * 20;
    public static final int BREWS_PER_FUEL = 20;
    public static final int STIM_DURATION = 90 * 20;
    public static final int STIM_COOLDOWN = 180 * 20;
    public static final int SICKNESS_DURATION = 25 * 20;
    public static final float SICKNESS_DAMAGE = 1.2F;
    public static final int ACTIVE_COST = 5 * 20;
    public static final int ACTIVE_COOLDOWN = 8 * 20;
    public static final int STRIKE_WINDOW = 4 * 20;
    public static final float STRIKE_BONUS = 4;
    public static final int STUN_TICKS = 20;
    public static final int WEAPON_CHARGES = 8;
    public static final int ARMOR_CHARGES = 5;
    public static final int WEAPON_INTERVAL = 20;
    public static final int ARMOR_INTERVAL = 5 * 20;
    public static final int COATING_TICKS = 3 * 20;

    public static final int MAX_POTION_TICKS = 20 * 60 * 60;
    public static final int BASE_SUPPLY_TICKS = 30 * 20;
    public static final int BASE_SUPPLY_CAPACITY = 8;
    public static final int RANDOM_SUPPLY_TICKS = 60 * 20;
    public static final int RANDOM_SUPPLY_CAPACITY = 12;

    private LavderBalance() {}
}
