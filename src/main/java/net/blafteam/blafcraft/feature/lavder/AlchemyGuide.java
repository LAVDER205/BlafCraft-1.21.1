package net.blafteam.blafcraft.feature.lavder;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.HoverEvent;
import java.util.LinkedHashMap;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class AlchemyGuide {
    public static final String TITLE = "Рецепты алхимика";
    private static final Map<Item, String> NAMES = Map.ofEntries(
            Map.entry(Items.GHAST_TEAR, "слеза гаста"), Map.entry(Items.SLIME_BALL, "слизь"),
            Map.entry(Items.NETHER_WART, "адский нарост"),
            Map.entry(Items.BLAZE_POWDER, "огненный порошок"), Map.entry(Items.GLOWSTONE_DUST, "светопыль"),
            Map.entry(Items.GLOW_BERRIES, "светящиеся ягоды"), Map.entry(Items.REDSTONE, "красная пыль"),
            Map.entry(Items.SUGAR, "сахар"), Map.entry(Items.LAPIS_LAZULI, "лазурит"), Map.entry(Items.AMETHYST_SHARD, "аметистовый осколок"),
            Map.entry(Items.GLASS_BOTTLE, "стеклянная бутылка"), Map.entry(Items.DRAGON_BREATH, "дыхание дракона"),
            Map.entry(Items.BROWN_MUSHROOM, "коричневый гриб"), Map.entry(Items.RED_MUSHROOM, "красный гриб"),
            Map.entry(Items.BEETROOT, "свёкла"), Map.entry(Items.POPPY, "мак"), Map.entry(Items.COAL, "уголь"),
            Map.entry(Items.BONE_MEAL, "костная мука"), Map.entry(Items.WHEAT, "пшеница"), Map.entry(Items.CARROT, "морковь"),
            Map.entry(Items.FEATHER, "перо"), Map.entry(Items.COD, "сырая треска"), Map.entry(Items.GOLD_INGOT, "золотой слиток"),
            Map.entry(Items.STRING, "нить"), Map.entry(Items.SPIDER_EYE, "паучий глаз"), Map.entry(Items.POTATO, "картофель"),
            Map.entry(Items.DANDELION, "одуванчик"), Map.entry(Items.OXEYE_DAISY, "ромашка"),
            Map.entry(Items.WHEAT_SEEDS, "семена пшеницы"), Map.entry(Items.KELP, "ламинария"), Map.entry(Items.SEAGRASS, "морская трава")
    );

    private AlchemyGuide() {}

    public static String name(Item item) { return NAMES.getOrDefault(item, item.getDescriptionId()); }

    public static ItemStack create() {
        var book = new ItemStack(Items.WRITTEN_BOOK);
        book.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(
                Filterable.passThrough(TITLE), "BlafCraft", 0, pages(), true));
        return book;
    }

    public static List<Filterable<Component>> pages() {
        List<Filterable<Component>> pages = new ArrayList<>();
        // Справочник содержит рецепты; способности и тактика не смешиваются с изготовлением.
        chapter(pages, "Эта книга", "Верстак или сетка инвентаря: обычная книга + стеклянная бутылка в любых двух клетках → один справочник рецептов.");
        chapter(pages, "Синтез", "Открой лабораторию через меню персонажа (по умолчанию R), вкладку Синтез. Выбери рецепт нижней кнопкой. Материалы берутся из основного инвентаря и панели быстрого доступа. Освободи выход и нажми «Приготовить». Следующие разделы содержат точные цены.");
        for (var recipe : AlchemySupplies.RECIPES) {
            StringBuilder body = new StringBuilder("Синтез в R. Результат ×").append(recipe.count()).append(".\n\nМатериалы:\n");
            for (var ingredient : recipe.ingredients()) body.append(name(ingredient.item())).append(" ×").append(ingredient.count()).append("\n");
            body.append("\nОсвободи выход. Нажми «Приготовить».");
            chapter(pages, recipe.name(), body.toString());
        }

        chapter(pages, "Нарост без Незера", "Верстак: красный гриб + свёкла + маринованный паучий глаз → два адских нароста. Расположение ингредиентов произвольное.");
        chapter(pages, "Порошок без Незера", "Верстак: уголь + светопыль + красная пыль → два огненных порошка. Нужен именно уголь, а не древесный. Расположение произвольное.");
        chapter(pages, "Светопыль", "Верстак: две светящиеся ягоды + красная пыль → одна светопыль. Этот же состав доступен в Синтезе.");
        chapter(pages, "Обычный крафт", "Три стекла буквой V → три бутылки. Восемь золотых самородков вокруг моркови → золотая морковь. Восемь самородков вокруг ломтика арбуза → сверкающий ломтик. Паучий глаз + сахар + коричневый гриб → маринованный глаз. Эти рецепты работают без лаборатории.");
        chapter(pages, "Варка по шагам", "Наполни бутылки водой обычным ПКМ по источнику. В R → Варка поставь до трёх бутылок слева, один реагент в середине, огненный порошок справа. Проверь образцы и нажми «Приготовить». Одна порция готовится " + LavderBalance.BREW_TICKS / 20 + " с, один порошок даёт " + LavderBalance.BREWS_PER_FUEL + " порций.");
        chapter(pages, "Основа зелий", "Вода + адский нарост → неловкое зелье. Затем добавь ингредиент эффекта. Один реагент обрабатывает до трёх совместимых бутылок. Можно варить одну. На время варки бутылки, реагент и топливо заблокированы.");
        chapter(pages, "Базовые эффекты", "К неловкому зелью: сахар → скорость; кроличья лапка → прыгучесть; сверкающий арбуз → лечение; паучий глаз → яд; слеза гаста → регенерация; огненный порошок → сила.");
        chapter(pages, "Защитные эффекты", "К неловкому зелью: магмовый крем → огнестойкость; иглобрюх → подводное дыхание; золотая морковь → ночное зрение; мембрана фантома → плавное падение; черепаший панцирь → черепашья мощь.");
        chapter(pages, "Превращения", "Маринованный глаз: вода → слабость; ночное зрение → невидимость; скорость или прыгучесть → замедление; лечение или яд → моментальный урон. Для этих превращений используй исходный состав до выбора ветки улучшения.");
        chapter(pages, "Рецепты 1.21", "К неловкому зелью: стержень вихря → ветровой заряд; блок слизи → слизистость; камень → заражение; паутина → плетение. Эти эффекты не усиливаются от уровня, но их можно продлевать.");
        chapter(pages, "Зелья BlafCraft", "К неловкому зелью: слизь → наше зелье слизистости; огненный заряд → огненное касание; железный самородок → сопротивление; заряд ветра → быстрая атака. Слизь и блок слизи дают разные зелья.");
        chapter(pages, "Улучшения I–III", "Светопыль выбирает силу, красная пыль — длительность. Второй такой же реагент поднимает ступень до III. Смена ветки закрыта. Сила сокращает время; длительность сохраняет исходный уровень эффекта. Точные числа всегда видны на образце.");
        chapter(pages, "Пределы улучшений", "Когда есть ванильный вариант II, используется он. III по времени продлевает предыдущий вариант в полтора раза. Огнестойкость, ночное зрение и другие эффекты без усиления имеют только ветку времени. Моментальные лечение и урон имеют только силу.");
        chapter(pages, "Форма зелья", "Порох превращает питьевое зелье в метательное. Дыхание дракона превращает метательное в оседающее. Это сохраняет выбранную ветку улучшения. Вода со светопылью или красной пылью даёт густую или непримечательную основу, а не эффект.");
        chapter(pages, "Все ингредиенты", "Для ванильной варки нужны вода, нарост, порошок, светопыль, красная пыль, порох, дыхание дракона, сахар, лапка, сверкающий арбуз, два вида паучьего глаза, слеза гаста, крем, золотая морковь, иглобрюх, мембрана, панцирь, стержень вихря, блок слизи, камень, паутина. Для рецептов мода — слизь, огненный заряд, железный самородок, заряд ветра.");
        chapter(pages, "Стрелы с эффектом", "Вкладка Стрелы: поставь от одной до восьми обычных стрел и зелье. Поддерживаются положительные, отрицательные и смешанные составы. Одно зелье тратится целиком даже на одну стрелу. Более восьми стрел в стопке обрабатываются партиями. Бутылка возвращается.");
        chapter(pages, "Пропитка оружия", "Лаборатория → Пропитка: один меч или топор + одно зелье с отрицательными эффектами → оружие с покрытием. Состав сохраняет эффекты зелья. Одно зелье расходуется полностью.");
        chapter(pages, "Пропитка брони", "Лаборатория → Пропитка: одна часть брони + одно зелье → броня с покрытием. Подходят положительные, отрицательные и смешанные составы. Одно зелье расходуется полностью.");
        chapter(pages, "Корпус стимулятора", "На верстаке: железный слиток сверху и снизу по центру; в средней строке медь, стеклянная бутылка, медь. Затем R → Усиление: корпус + зелье скорости, силы, прыжка, регенерации или сопротивления. Либо корпус в правой руке и зелье в левой, ПКМ.");
        chapter(pages, "Наполнение корпуса", "Лаборатория → Усиление: один пустой корпус + одно зелье скорости, силы, прыгучести, регенерации или сопротивления → один соответствующий стимулятор. Подходит зелье с одним видом эффекта. Смешанные составы не подходят.");
        return withIndex(pages);
    }

    private static List<Filterable<Component>> withIndex(List<Filterable<Component>> body) {
        Map<String, Integer> starts = new LinkedHashMap<>();
        for (int i = 0; i < body.size(); i++) {
            String text = body.get(i).raw().getString();
            String heading = text.substring(0, text.indexOf("\n\n")).replace('\n', ' ');
            starts.putIfAbsent(heading, i);
        }
        int indexPages = (starts.size() + 9) / 10;
        List<Filterable<Component>> result = new ArrayList<>();
        var entries = new ArrayList<>(starts.entrySet());
        for (int offset = 0; offset < entries.size(); offset += 10) {
            var page = Component.literal("СОДЕРЖАНИЕ\nНажми на раздел\n\n");
            for (int i = offset; i < Math.min(entries.size(), offset + 10); i++) {
                var entry = entries.get(i);
                String title = entry.getKey();
                String label = title.length() > 17 ? title.substring(0, 16) + "…" : title;
                int targetPage = indexPages + entry.getValue() + 1;
                page.append(Component.literal(label + "\n").withStyle(style -> style.withColor(0x244E65)
                        .withClickEvent(new ClickEvent(ClickEvent.Action.CHANGE_PAGE, Integer.toString(targetPage)))
                        .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal(title)))));
            }
            result.add(Filterable.passThrough(page));
        }
        for (var entry : body) {
            result.add(Filterable.passThrough(entry.raw().copy().append(Component.literal("\nК содержанию")
                    .withStyle(style -> style.withColor(0x244E65)
                            .withClickEvent(new ClickEvent(ClickEvent.Action.CHANGE_PAGE, "1"))))));
        }
        return List.copyOf(result);
    }

    private static void chapter(List<Filterable<Component>> pages, String title, String text) {
        List<String> heading = wrap(title, 18);
        List<String> lines = wrap(text, 18);
        int bodyLines = 12 - heading.size() - 1;
        for (int start = 0; start < lines.size(); start += bodyLines) {
            String page = String.join("\n", heading) + "\n\n"
                    + String.join("\n", lines.subList(start, Math.min(lines.size(), start + bodyLines)));
            pages.add(Filterable.passThrough(Component.literal(page)));
        }
    }

    private static List<String> wrap(String text, int width) {
        List<String> result = new ArrayList<>();
        for (String paragraph : text.split("\n", -1)) {
            StringBuilder line = new StringBuilder();
            for (String word : paragraph.split(" ")) {
                if (!line.isEmpty() && line.length() + 1 + word.length() > width) {
                    result.add(line.toString());
                    line.setLength(0);
                }
                if (!line.isEmpty()) line.append(' ');
                line.append(word);
            }
            result.add(line.toString());
        }
        return result;
    }
}
