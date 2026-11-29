package net.blafteam.blafcraft.feature.lavder;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** Каталог культур. Урожай и цены семян используются и в синтезе, и в книге. */
public enum GardenCrop {
    CRIMSON("Багряный гриб", "crimson", 0xBB3956),
    EMBER("Жароцвет", "ember", 0xF29B35),
    SLIME("Слизистый гриб", "slime", 0x78BD63),
    VENOM("Ядовитый паслён", "venom", 0x9267BA),
    SILVER("Серебролист", "silver", 0xA8DCD0),
    AQUATIC("Водная культура", "aquatic", 0x4AA7D0);

    public final String label;
    public final String id;
    public final int color;

    GardenCrop(String label, String id, int color) { this.label = label; this.id = id; this.color = color; }

    public Item seed() { return GardenRegistry.SEEDS.get(this).get(); }

    public Item primaryHarvest() {
        return switch (this) {
            case CRIMSON -> Items.NETHER_WART;
            case EMBER -> Items.BLAZE_POWDER;
            case SLIME -> GardenRegistry.ALCHEMICAL_SLIME.get();
            case VENOM -> GardenRegistry.VENOM_EXTRACT.get();
            case SILVER -> GardenRegistry.VITAL_SAP.get();
            case AQUATIC -> GardenRegistry.AQUATIC_EXTRACT.get();
        };
    }

    public String careLabel() {
        return this == AQUATIC ? "ПКМ ведром воды (ведро возвращается)" : "ПКМ костной мукой";
    }
}
