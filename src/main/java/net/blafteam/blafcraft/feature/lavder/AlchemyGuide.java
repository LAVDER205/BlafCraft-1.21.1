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
    public static final String TITLE = "Полевой справочник алхимика";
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
            Map.entry(Items.WHEAT_SEEDS, "семена пшеницы"), Map.entry(Items.KELP, "ламинария"), Map.entry(Items.SEAGRASS, "морская трава"),
            Map.entry(GardenRegistry.ALCHEMICAL_SLIME.get(), "алхимическая слизь"), Map.entry(GardenRegistry.VENOM_EXTRACT.get(), "ядовитый экстракт"),
            Map.entry(GardenRegistry.VITAL_SAP.get(), "живительный сок"), Map.entry(GardenRegistry.FIBER.get(), "волокно"),
            Map.entry(GardenRegistry.AQUATIC_EXTRACT.get(), "водный экстракт")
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
        chapter(pages, "Начало", "Это справочник Лавдера. R открывает лабораторию. Кнопка переназначается в управлении как «Character menu». Z — активное действие стимулятора. У Фригби та же R открывает набор конструкций.");
        chapter(pages, "Оглавление", "Сначала идут быстрый старт, сад и шесть культур. Затем — все рецепты синтеза и семян, источники сырья, основы варки и рецепты зелий. Последние разделы — улучшения, стрелы, пропитка, стимуляторы, сохранение и частые ошибки. Листай стрелками книги.");
        chapter(pages, "Быстрый старт", "Сделай книгу из обычной книги и стеклянной бутылки: положи их в любые две клетки сетки крафта. Поставь рядом воду, сделай мотыгу, грядки и костную муку. Собери материалы для первых семян. Семена создаёт Лавдер через R → Синтез.");
        chapter(pages, "Лаборатория", "Пять вкладок: Варка, Стрелы, Пропитка, Усиление, Синтез. Зелёные ячейки — образцы будущего результата: взять их нельзя. Наведи на образец, чтобы увидеть эффекты. Настоящий результат мастерской лежит в ячейке «Выход».");
        chapter(pages, "Синтез", "Материалы берутся из основного инвентаря и панели быстрого доступа. Во вкладке Синтез переключай рецепт нижней кнопкой; наведи на неё, чтобы увидеть цену. Освободи выход, собери материалы и нажми «Приготовить». Создавать составы и семена может только Лавдер.");
        chapter(pages, "Снабжение", "Бесплатное накопление отключено. Сырьё приходит из сада, добычи, рыбалки и синтеза. Старые запасы прошлой версии остаются доступными во вкладке Синтез. При ручном сборе есть шанс 10% получить бонус: сахар, красную пыль, светопыль или паучий глаз.");
        chapter(pages, "Правила сада", "Посадить семя может Лавдер. Нужна грядка под растением и свет не ниже 9. Росток растёт " + LavderBalance.GARDEN_FIRST_TICKS / 1200 + " мин. Затем бутон ждёт ухода без ограничения времени. После ухода растение созревает ещё " + LavderBalance.GARDEN_SECOND_TICKS / 1200 + " мин. Время считается при загруженной грядке.");
        chapter(pages, "Уход и сбор", "Бутон: ПКМ костной мукой; водная культура требует ведро воды, пустое ведро возвращается. На зрелом растении нажми ПКМ. Получишь " + LavderBalance.GARDEN_YIELD + " единицы сырья, растение исчезнет и оставит одно семя. Разрушение вместо ПКМ даёт только семя. Костная мука не пропускает стадии.");
        chapter(pages, "Совместный сад", "Лавдер владеет посаженным растением. Он и текущие члены его фракции могут ухаживать и собирать. Дружба без общей фракции этого права не даёт. Уход не требует, чтобы владелец был онлайн. Водная культура растёт при воде в пределах одного блока рядом с грядкой.");
        for (GardenCrop crop : GardenCrop.values()) {
            String harvest = name(crop.primaryHarvest()) + " ×" + LavderBalance.GARDEN_YIELD;
            if (crop == GardenCrop.SILVER) harvest += " и волокно ×2";
            chapter(pages, crop.label, "Семя создаётся через Синтез. Урожай: " + harvest + ". Уход: " + crop.careLabel() + ". Семя возвращается после сбора; дополнительную посадку начни из нового синтезированного семени.");
        }

        for (var recipe : AlchemySupplies.RECIPES) {
            StringBuilder body = new StringBuilder("Синтез в R. Результат ×").append(recipe.count()).append(".\n\nМатериалы:\n");
            for (var ingredient : recipe.ingredients()) body.append(name(ingredient.item())).append(" ×").append(ingredient.count()).append("\n");
            body.append("\nОсвободи выход. Нажми «Приготовить».");
            chapter(pages, recipe.name(), body.toString());
        }

        chapter(pages, "Природное сырьё", "Тростник → сахар. Морковь, картофель, свёкла, пшеница, арбузы → обычные грядки. Грибы → сбор и грибная ферма. Мак, одуванчик и ромашка → луга и костная мука. Светящиеся ягоды → пышные пещеры и выращивание лоз.");
        chapter(pages, "Вода и животные", "Ламинария → океан. Морская трава добывается ножницами. Рыба → рыбалка. Перья → куры. Костная мука → кости или компостер. Паучьи глаза и нити → пауки. Слизь → слаймы. Кроличья лапка, мембрана фантома и иглобрюх имеют альтернативу в Синтезе.");
        chapter(pages, "Минералы", "Красная пыль, лазурит, железо, золото и медь → добыча руды или торговля. Аметистовые осколки → жеоды. Уголь → руда. Песок обожги в стекло. Камень обожги из булыжника. Для синтеза, где указан уголь, нужен именно уголь.");
        chapter(pages, "Обычный крафт", "Три стекла буквой V → три бутылки. Восемь золотых самородков вокруг моркови → золотая морковь. Восемь самородков вокруг ломтика арбуза → сверкающий ломтик. Паучий глаз + сахар + коричневый гриб → маринованный глаз. Эти рецепты работают без лаборатории.");
        chapter(pages, "Составные реагенты", "Огненный порошок + слизь → магмовый крем. Девять единиц слизи → блок слизи. Огненный порошок + порох + уголь → огненные заряды. Стержень вихря → заряды ветра. Панцирь также можно сделать из пяти черепашьих щитков, получаемых при взрослении черепах.");
        chapter(pages, "Запасные рецепты", "Верстак: два светящихся плода + красная пыль → светопыль. Уголь + светопыль + красная пыль → два огненных порошка. Красный гриб + свёкла + маринованный глаз → два нароста. Формы нет: размести ингредиенты в любых клетках.");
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
        chapter(pages, "Пропитка оружия", "Вкладка Пропитка: меч или топор и зелье с отрицательными эффектами. Посмотри образец и приготовь. Покрытие имеет " + LavderBalance.WEAPON_CHARGES + " зарядов. Успешный удар тратит один, не чаще раза в секунду. Готовое оружие может использовать любой игрок.");
        chapter(pages, "Пропитка брони", "Часть брони + зелье → " + LavderBalance.ARMOR_CHARGES + " зарядов. При успешном входящем ударе в ближнем бою положительный эффект получает владелец, отрицательный — нападавший. Каждый уникальный эффект имеет общий КД " + LavderBalance.ARMOR_INTERVAL / 20 + " с на владельце.");
        chapter(pages, "Сочетания брони", "Четыре одинаковых эффекта тратят заряд одной части. Разные эффекты срабатывают вместе. При дубликатах выбирается сильнейший, при равенстве — с меньшим остатком зарядов. Смешанное покрытие тратит один заряд, даже если с него сработало несколько эффектов. Переодевание не сбрасывает КД.");
        chapter(pages, "Сила покрытий", "Длительность ограничена " + LavderBalance.COATING_TICKS / 20 + " с, обычные эффекты — уровнем II. Мгновенные эффекты ослаблены до четверти силы I. Непрошедший урон не расходует заряд. Цвет названия эффекта и счётчика соответствует составу; разные эффекты показаны разными цветами.");
        chapter(pages, "Корпус стимулятора", "На верстаке: железный слиток сверху и снизу по центру; в средней строке медь, стеклянная бутылка, медь. Затем R → Усиление: корпус + зелье скорости, силы, прыжка, регенерации или сопротивления. Либо корпус в правой руке и зелье в левой, ПКМ.");
        chapter(pages, "Стимуляторы", "ПКМ заряженным стимулятором: " + LavderBalance.STIM_DURATION / 20 + " с усиления. Корпус возвращается. Только Лавдер может применять. Активное действие на Z тратит " + LavderBalance.ACTIVE_COST / 20 + " с остатка и имеет КД " + LavderBalance.ACTIVE_COOLDOWN / 20 + " с. Повторная инъекция имеет общий КД " + LavderBalance.STIM_COOLDOWN / 20 + " с.");
        for (StimKind kind : StimKind.values()) {
            String action = switch (kind) {
                case SPEED -> "Горизонтальный рывок, первый противник получает удар и отбрасывание.";
                case STRENGTH -> "Следующий успешный ближний удар за четыре секунды получает дополнительный урон и секунду стана.";
                case JUMP -> "Высокий прыжок с небольшим движением вперёд. Защита от падения относится только к этому скачку.";
                case REGENERATION -> "Четыре временных сердца поглощения на десять секунд. Повторное действие обновляет запас.";
                case RESISTANCE -> "Одна секунда неуязвимости поверх усиления сопротивления.";
            };
            chapter(pages, kind.label + ": " + kind.activeName, "Уровень стимулятора: " + (kind.amplifier + 1) + ". " + action);
        }
        chapter(pages, "Уязвимость", "После усиления действует болезнь " + LavderBalance.SICKNESS_DURATION / 20 + " с: урон повышается на 20%, скорость снижается на 10%. Молоко не отменяет болезнь. Обычные зелья пить можно. Лавдер пьёт зелья обычное время без замедления и может продолжать спринт.");
        chapter(pages, "Сохранение", "Закрытие R сохраняет лабораторию и варку. Офлайн варка останавливается. При смерти содержимое выпадает, если keepInventory выключен. Семена и растения — обычные объекты мира. Отключение чанка сохраняет рост. Сломанная грядка оставит только семя.");
        chapter(pages, "Если не работает", "Красный текст в лаборатории объясняет отказ. Проверь набор персонажа lavder, свободный выход, реагент и топливо. У бутона проверь костную муку или ведро, свет, грядку и фракцию владельца. Для водной культуры нужна вода рядом. Незрелое растение урожай не выдаёт.");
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
