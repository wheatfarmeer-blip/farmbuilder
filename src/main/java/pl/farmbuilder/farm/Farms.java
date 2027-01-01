package pl.farmbuilder.farm;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Katalog farm. Nowa farma = nowa metoda generująca + wpis na liście ALL. */
public final class Farms {
    private static final String GLASS = "minecraft:glass";
    private static final String STONE = "minecraft:cobblestone";
    private static final String DIRT = "minecraft:dirt";
    private static final String WATER = "minecraft:water";
    private static final String FARMLAND = "minecraft:farmland[moisture=7]";

    public static final List<Farm> ALL = List.of(
        new Farm("wheat", "Pszenica", Category.FOOD, Level.SIMPLE, "Pole 9x9, auto-zbiór do skrzyni", false,
            n -> field(n, "minecraft:wheat")),
        new Farm("carrot", "Marchew", Category.FOOD, Level.SIMPLE, "Pole 9x9, auto-zbiór do skrzyni", false,
            n -> field(n, "minecraft:carrots")),
        new Farm("potato", "Ziemniaki", Category.FOOD, Level.SIMPLE, "Pole 9x9, auto-zbiór do skrzyni", false,
            n -> field(n, "minecraft:potatoes")),
        new Farm("berries_s", "Sweet berries (mała)", Category.FOOD, Level.SIMPLE, "8 krzaków, auto-zbiór do skrzyni", false,
            n -> rows(n, "minecraft:sweet_berry_bush", 8, 1)),
        new Farm("berries_m", "Sweet berries (duża)", Category.FOOD, Level.MEDIUM, "32 krzaki, auto-zbiór do skrzyni", false,
            n -> rows(n, "minecraft:sweet_berry_bush", 8, 4)),
        new Farm("melon_s", "Arbuz (bez redstone)", Category.FOOD, Level.SIMPLE, "8 łodyg, auto-zbiór do skrzyni", false,
            n -> stemsManual(n, "minecraft:melon_stem")),
        new Farm("pumpkin_s", "Dynia (bez redstone)", Category.FOOD, Level.SIMPLE, "8 łodyg, auto-zbiór do skrzyni", false,
            n -> stemsManual(n, "minecraft:pumpkin_stem")),
        new Farm("melon_a", "Arbuz (automat)", Category.FOOD, Level.ADVANCED, "Obserwery, tłoki, lejki, skrzynia", true,
            n -> stemsAuto(n * 6, "minecraft:melon_stem")),
        new Farm("pumpkin_a", "Dynia (automat)", Category.FOOD, Level.ADVANCED, "Obserwery, tłoki, lejki, skrzynia", true,
            n -> stemsAuto(n * 6, "minecraft:pumpkin_stem")),

        new Farm("oak", "Dąb", Category.WOOD, Level.SIMPLE, "4 sadzonki, auto-ścinka do skrzyni", false,
            n -> trees(n * 4, "minecraft:oak_sapling")),
        new Farm("birch", "Brzoza", Category.WOOD, Level.SIMPLE, "4 sadzonki, auto-ścinka do skrzyni", false,
            n -> trees(n * 4, "minecraft:birch_sapling")),
        new Farm("spruce", "Świerk", Category.WOOD, Level.SIMPLE, "4 sadzonki, auto-ścinka do skrzyni", false,
            n -> trees(n * 4, "minecraft:spruce_sapling")),
        new Farm("bamboo", "Bambus (automat)", Category.WOOD, Level.MEDIUM, "Obserwery, tłoki, lejki, skrzynia", true,
            n -> tallAuto(n * 8, "minecraft:bamboo", false)),

        new Farm("cane_s", "Trzcina (bez redstone)", Category.CRAFT, Level.SIMPLE, "8 sztuk przy wodzie, auto-zbiór", false,
            n -> caneManual(n)),
        new Farm("cane_a", "Trzcina (automat)", Category.CRAFT, Level.MEDIUM, "Obserwery, tłoki, lejki, skrzynia", true,
            n -> tallAuto(n * 8, "minecraft:sugar_cane", true)),
        new Farm("cobble", "Generator bruku", Category.STONE, Level.SIMPLE, "Woda + lawa, auto-kopanie do skrzyni", false,
            n -> cobble(n)),

        new Farm("furnace", "Piec z bankiem XP", Category.XP, Level.SIMPLE,
            "XP zbiera się w piecu; wyjmij z niego przedmiot lub go rozbij", false, n -> furnaces(n)),
        new Farm("mobs", "Farma mobów (ciemny pokój)", Category.XP, Level.ADVANCED,
            "Stań przy szczelinie, moby giną same", false, n -> mobs(n)),
        new Farm("gold", "Złoto (dach Netheru)", Category.XP, Level.ADVANCED,
            "Odejdź 24-100 bloków; mod zbiera do skrzyni", false, n -> platforms(n, 15, 1)),
        new Farm("slime", "Slime (slime chunk)", Category.XP, Level.ADVANCED,
            "Odejdź 24-100 bloków; mod zbiera do skrzyni", false, n -> platforms(n, 16, 1)),
        new Farm("enderman", "Endermany (End)", Category.XP, Level.ADVANCED,
            "Odejdź 24-100 bloków; mod zbiera do skrzyni", false, n -> platforms(n, 15, 1)),
        new Farm("dragon", "Smok Kresu (XP)", Category.XP, Level.ADVANCED,
            "Włóż kryształy kresu do skrzyni (4 na smoka)", false, n -> dragon()),
        new Farm("raid", "Rajdy (pillagerzy, totemy)", Category.XP, Level.ADVANCED,
            "Wpuść 1 villagera, włóż złowieszcze butelki do skrzyni", false, n -> raid()),
        new Farm("blaze", "Blaze (twierdza)", Category.XP, Level.ADVANCED,
            "Buduj w twierdzy Netheru, przy spawnerze", false, n -> platforms(1, 9, 1)),
        new Farm("wither_skeleton", "Szkielety witherowe (twierdza)", Category.XP, Level.ADVANCED,
            "Buduj w twierdzy Netheru", false, n -> platforms(1, 15, 1)),
        new Farm("guardian", "Strażnicy (monument)", Category.XP, Level.ADVANCED,
            "Postaw skrzynię w monumencie", false, n -> chestOnly()),
        new Farm("creeper", "Creepery (ciemna platforma)", Category.XP, Level.ADVANCED,
            "Odejdź 24+ bloków; mod zabija i zbiera", false, n -> darkPlatform()),
        new Farm("drowned", "Utopce (woda)", Category.XP, Level.ADVANCED,
            "Postaw przy wodzie z utopcami", false, n -> chestOnly()),
        new Farm("hoglin", "Hogliny (crimson forest)", Category.XP, Level.ADVANCED,
            "Odejdź 24+ bloków; mod zabija i zbiera", false, n -> platforms(1, 15, 1)),
        new Farm("squid", "Kałamarnice (atrament)", Category.XP, Level.ADVANCED,
            "Postaw przy rzece lub oceanie", false, n -> chestOnly()),
        new Farm("obsidian", "Obsydian", Category.STONE, Level.MEDIUM,
            "Lawa z nacieku, mod zamienia ją w obsydian", false, n -> dripLava(n)),
        new Farm("snow", "Śnieg (bałwan)", Category.STONE, Level.MEDIUM,
            "Zbuduj w środku bałwana; nie na pustyni", false, n -> snow()),
        new Farm("kelp", "Wodorosty", Category.CRAFT, Level.SIMPLE, "Auto-zbiór do skrzyni", false,
            n -> kelp(n * 4)),
        new Farm("wool", "Wełna (owce)", Category.ANIMALS, Level.MEDIUM,
            "Wpuść owce; włóż nożyce i pszenicę", false, n -> pens(n)),
        new Farm("cooked_chicken", "Pieczone kurczaki", Category.ANIMALS, Level.MEDIUM,
            "Wpuść kury; włóż nasiona do skrzyni", false, n -> pens(n)),
        new Farm("cactus_xp", "Kaktusy, piece i XP", Category.XP, Level.ADVANCED,
            "Węgiel do dolnej skrzyni; XP odbierasz na górze drabiny", false, n -> cactusXp(n * 2)),
        new Farm("hub", "Magazyn AFK", Category.XP, Level.SIMPLE,
            "Lewa skrzynia: zapasy; pozostałe: łupy z farm", false, n -> hub()),
        new Farm("skeleton", "Szkielety (kości)", Category.XP, Level.ADVANCED,
            "Ciemna platforma; mod zabija i zbiera", false, n -> darkPlatform()),
        new Farm("spider", "Pająki (nić)", Category.XP, Level.ADVANCED,
            "Ciemna platforma; mod zabija i zbiera", false, n -> darkPlatform()),
        new Farm("witch", "Wiedźmy", Category.XP, Level.ADVANCED,
            "Ciemna platforma; najlepiej chata na bagnie", false, n -> darkPlatform()),
        new Farm("magma_cube", "Kostki magmy", Category.XP, Level.ADVANCED,
            "Platforma w Netherze", false, n -> platforms(1, 15, 1)),
        new Farm("ghast", "Ghasty (łzy)", Category.XP, Level.ADVANCED,
            "Skrzynia w otwartej przestrzeni Netheru", false, n -> chestOnly()),
        new Farm("phantom", "Fantomy (błony)", Category.XP, Level.ADVANCED,
            "Nie śpij; nocą pod otwartym niebem", false, n -> chestOnly()),
        new Farm("glow_squid", "Świecące kałamarnice", Category.XP, Level.ADVANCED,
            "Postaw przy ciemnej wodzie", false, n -> chestOnly()),
        new Farm("fish", "Ryby", Category.XP, Level.ADVANCED,
            "Postaw przy wodzie z rybami", false, n -> chestOnly()),
        new Farm("iron", "Żelazo (golemy)", Category.XP, Level.ADVANCED,
            "Wpuść 5 villagerów (przez dach); wolna", false, n -> iron(n)),

        new Farm("beetroot", "Buraki", Category.FOOD, Level.SIMPLE, "Pole 9x9, auto-zbiór do skrzyni", false,
            n -> field(n, "minecraft:beetroots")),
        new Farm("cocoa", "Kakao", Category.FOOD, Level.SIMPLE, "Auto-zbiór do skrzyni", false,
            n -> cocoa(n)),
        new Farm("glow_berries", "Świecące jagody", Category.FOOD, Level.SIMPLE, "Auto-zbiór do skrzyni", false,
            n -> glowBerries(n)),

        new Farm("jungle", "Dżungla", Category.WOOD, Level.SIMPLE, "4 sadzonki, auto-ścinka do skrzyni", false,
            n -> trees(n * 4, "minecraft:jungle_sapling")),
        new Farm("acacia", "Akacja", Category.WOOD, Level.SIMPLE, "4 sadzonki, auto-ścinka do skrzyni", false,
            n -> trees(n * 4, "minecraft:acacia_sapling")),
        new Farm("cherry", "Wiśnia", Category.WOOD, Level.SIMPLE, "4 sadzonki, auto-ścinka do skrzyni", false,
            n -> trees(n * 4, "minecraft:cherry_sapling")),
        new Farm("mangrove", "Namorzyn", Category.WOOD, Level.SIMPLE, "4 pędy, auto-ścinka do skrzyni", false,
            n -> trees(n * 4, "minecraft:mangrove_propagule")),
        new Farm("dark_oak", "Ciemny dąb", Category.WOOD, Level.MEDIUM, "Sadzonki 2x2, auto-ścinka", false,
            n -> bigTrees(n * 2, "minecraft:dark_oak_sapling")),
        new Farm("pale_oak", "Blady dąb", Category.WOOD, Level.MEDIUM, "Sadzonki 2x2, auto-ścinka", false,
            n -> bigTrees(n * 2, "minecraft:pale_oak_sapling")),

        new Farm("cactus", "Kaktus (automat)", Category.CRAFT, Level.MEDIUM, "8 kaktusów, auto-zbiór do skrzyni", false,
            n -> cactus(n)),
        new Farm("nether_wart", "Netherowe brodawki", Category.CRAFT, Level.SIMPLE, "Auto-zbiór do skrzyni", false,
            n -> wart(n)),
        new Farm("basalt", "Generator bazaltu", Category.STONE, Level.MEDIUM, "Auto-kopanie do skrzyni", false,
            n -> basalt(n)),
        new Farm("lava", "Farma lawy (naciek)", Category.STONE, Level.MEDIUM, "Włóż puste wiadra do skrzyni", false,
            n -> dripLava(n)),
        new Farm("bone_meal", "Kompostownik (mączka)", Category.CRAFT, Level.SIMPLE,
            "Wrzuć rośliny do górnej skrzyni", false, n -> composters(n)),

        new Farm("eggs", "Jajka (kurnik)", Category.ANIMALS, Level.MEDIUM, "Wpuść kury, jajka trafią do skrzyni", true,
            n -> eggs(n)),
        new Farm("pen", "Zagroda (krowy, owce, świnie)", Category.ANIMALS, Level.SIMPLE, "Wpuść zwierzęta, włóż karmę do skrzyni", false,
            n -> pens(n)),
        new Farm("honey", "Ul z ogniskiem", Category.ANIMALS, Level.SIMPLE, "Sprowadź pszczoły, włóż nożyce do skrzyni", false,
            n -> hives(n))
    );

    private Farms() {}

    public static Farm byId(String id) {
        for (Farm f : ALL) if (f.id().equals(id)) return f;
        return null;
    }

    private static void put(Map<Pos, String> m, int x, int y, int z, String state) {
        m.put(new Pos(x, y, z), state);
    }

    private static Map<Pos, String> field(int n, String crop) {
        Map<Pos, String> m = new LinkedHashMap<>();
        for (int i = 0; i < n; i++) {
            int o = i * 10;
            for (int x = 0; x < 9; x++) {
                for (int z = 0; z < 9; z++) {
                    if (x == 4 && z == 4) {
                        put(m, o + x, 0, z, DIRT);
                        put(m, o + x, 1, z, WATER);
                    } else {
                        put(m, o + x, 1, z, FARMLAND);
                        put(m, o + x, 2, z, crop);
                    }
                }
            }
        }
        return m;
    }

    private static Map<Pos, String> rows(int n, String plant, int length, int count) {
        Map<Pos, String> m = new LinkedHashMap<>();
        for (int i = 0; i < n; i++) {
            for (int row = 0; row < count; row++) {
                for (int x = 0; x < length; x++) {
                    put(m, i * (length + 1) + x, 0, row * 2, DIRT);
                    put(m, i * (length + 1) + x, 1, row * 2, plant);
                }
            }
        }
        return m;
    }

    private static Map<Pos, String> stemsManual(int n, String stem) {
        Map<Pos, String> m = new LinkedHashMap<>();
        int width = n * 8;
        for (int x = 0; x < width; x++) {
            put(m, x, 1, 0, DIRT);
            put(m, x, 1, 1, FARMLAND);
            put(m, x, 2, 1, stem);
            put(m, x, 0, 2, STONE);
            put(m, x, 1, 2, WATER);
            put(m, x, 1, 3, STONE);
        }
        put(m, -1, 1, 2, STONE);
        put(m, width, 1, 2, STONE);
        return m;
    }

    /** Trzcina / bambus: obserwer widzi 3. blok, tłok ścina 2., lejki pod błotem. */
    private static Map<Pos, String> tallAuto(int width, String plant, boolean water) {
        Map<Pos, String> m = new LinkedHashMap<>();
        for (int x = 0; x < width; x++) {
            put(m, x, 0, 0, STONE);
            put(m, x, 0, 1, "minecraft:hopper[facing=west]");
            put(m, x, 1, 0, water ? WATER : GLASS);
            put(m, x, 1, 1, "minecraft:mud");
            put(m, x, 2, 1, plant);
            for (int y = 2; y <= 4; y++) put(m, x, y, 0, GLASS);
            put(m, x, 3, 2, "minecraft:piston[facing=north]");
            put(m, x, 4, 2, "minecraft:observer[facing=north]");
            put(m, x, 3, 3, STONE);
            put(m, x, 4, 3, "minecraft:redstone_wire");
        }
        for (int x : new int[] {-1, width}) {
            put(m, x, 1, 0, GLASS);
            for (int y = 2; y <= 4; y++) put(m, x, y, 1, GLASS);
        }
        put(m, -1, 0, 1, "minecraft:chest[facing=north]");
        return m;
    }

    /** Arbuz / dynia: obserwer patrzy w dół na łodygę, pył nad tłokiem, tłok ścina owoc od góry. */
    private static Map<Pos, String> stemsAuto(int width, String stem) {
        Map<Pos, String> m = new LinkedHashMap<>();
        for (int x = 0; x < width; x++) {
            put(m, x, 0, 1, "minecraft:hopper[facing=west]");
            put(m, x, 1, 1, "minecraft:mud");
            put(m, x, 1, 2, FARMLAND);
            put(m, x, 2, 2, stem);
            put(m, x, 0, 3, STONE);
            put(m, x, 1, 3, WATER);
            put(m, x, 1, 4, GLASS);
            put(m, x, 3, 1, "minecraft:piston[facing=down]");
            put(m, x, 3, 2, "minecraft:observer[facing=down]");
            put(m, x, 4, 2, STONE);
            put(m, x, 4, 1, "minecraft:redstone_wire");
            put(m, x, 2, 0, GLASS);
        }
        for (int x : new int[] {-1, width}) {
            put(m, x, 1, 3, GLASS);
            put(m, x, 2, 1, GLASS);
        }
        put(m, -1, 0, 1, "minecraft:chest[facing=north]");
        return m;
    }

    private static Map<Pos, String> trees(int count, String sapling) {
        Map<Pos, String> m = new LinkedHashMap<>();
        for (int i = 0; i < count; i++) {
            int x = i * 5;
            put(m, x, 0, 2, DIRT);
            put(m, x, 1, 2, sapling);
            put(m, x, 0, 0, STONE);
            put(m, x, 1, 0, "minecraft:torch");
        }
        return m;
    }

    /** Sama skrzynia: przywoływaniem i zabijaniem zajmuje się mod. */
    private static Map<Pos, String> dragon() {
        Map<Pos, String> m = new LinkedHashMap<>();
        put(m, 0, 0, 0, "minecraft:chest[facing=north]");
        return m;
    }

    /** Zamknięta komórka z łóżkiem dla villagera (to tworzy "wioskę") i skrzynia. */
    private static Map<Pos, String> raid() {
        Map<Pos, String> m = new LinkedHashMap<>();
        for (int x = 0; x < 5; x++) {
            for (int z = 0; z < 5; z++) {
                put(m, x, 0, z, STONE);
                put(m, x, 3, z, GLASS);
                if (x == 0 || x == 4 || z == 0 || z == 4) {
                    put(m, x, 1, z, GLASS);
                    put(m, x, 2, z, GLASS);
                }
            }
        }
        put(m, 2, 1, 1, "minecraft:white_bed[facing=south,part=foot]");
        put(m, 2, 1, 2, "minecraft:white_bed[facing=south,part=head]");
        put(m, -2, 0, 0, "minecraft:chest[facing=north]");
        return m;
    }

    private static Map<Pos, String> chestOnly() {
        Map<Pos, String> m = new LinkedHashMap<>();
        put(m, 0, 0, 0, "minecraft:chest[facing=north]");
        return m;
    }

    private static Map<Pos, String> darkPlatform() {
        Map<Pos, String> m = platforms(1, 15, 2);
        for (int x = 0; x < 15; x++) {
            for (int z = 0; z < 15; z++) put(m, x, 3, z, "minecraft:cobblestone_slab[type=bottom]");
        }
        return m;
    }

    private static Map<Pos, String> snow() {
        Map<Pos, String> m = new LinkedHashMap<>();
        for (int x = 0; x < 5; x++) {
            for (int z = 0; z < 5; z++) {
                put(m, x, 0, z, STONE);
                put(m, x, 3, z, GLASS);
                if (x == 0 || x == 4 || z == 0 || z == 4) {
                    put(m, x, 1, z, GLASS);
                    put(m, x, 2, z, GLASS);
                }
            }
        }
        return m;
    }

    private static Map<Pos, String> kelp(int width) {
        Map<Pos, String> m = new LinkedHashMap<>();
        for (int x = 0; x < width; x++) {
            put(m, x, 0, 0, DIRT);
            put(m, x, 1, 0, "minecraft:kelp");
            put(m, x, 2, 0, WATER);
            put(m, x, 3, 0, WATER);
            for (int y = 1; y <= 3; y++) {
                put(m, x, y, -1, GLASS);
                put(m, x, y, 1, GLASS);
            }
        }
        for (int y = 1; y <= 3; y++) {
            put(m, -1, y, 0, GLASS);
            put(m, width, y, 0, GLASS);
        }
        return m;
    }

    /** Piętra po 10 kaktusów (zbiera mod), 4 piece i kolumna bąbelkowa z miejscem na odbiór XP. */
    private static Map<Pos, String> cactusXp(int layers) {
        Map<Pos, String> m = new LinkedHashMap<>();
        put(m, -1, 0, 1, "minecraft:chest[facing=north]"); // kaktusy i węgiel
        for (int i = 0; i < layers; i++) cactusRow(m, 10, i * 4);
        for (int x = 0; x < 4; x++) {
            put(m, x, 0, 6, STONE);
            put(m, x, 1, 6, "minecraft:furnace[facing=north]");
        }
        put(m, -1, 1, 6, "minecraft:chest[facing=north]"); // gotowy barwnik
        // kolumna bąbelkowa
        put(m, -4, 0, 6, "minecraft:soul_sand");
        for (int y = 1; y <= 6; y++) {
            put(m, -4, y, 6, WATER);
            put(m, -5, y, 6, GLASS);
            put(m, -3, y, 6, GLASS);
            put(m, -4, y, 7, GLASS);
            if (y < 6) put(m, -4, y, 5, GLASS);
        }
        // drabina i miejsce odbioru
        for (int y = 0; y <= 6; y++) put(m, -4, y, 4, STONE);
        for (int y = 0; y <= 6; y++) put(m, -4, y, 3, "minecraft:ladder[facing=north]");
        put(m, -4, 6, 5, STONE);
        return m;
    }

    private static Map<Pos, String> hub() {
        Map<Pos, String> m = new LinkedHashMap<>();
        for (int x = 0; x <= 6; x += 2) put(m, x, 0, 0, "minecraft:chest[facing=north]");
        return m;
    }

    /** Platformy do spawnu, jedna nad drugą co 4 bloki, z niskim murkiem. */
    private static Map<Pos, String> platforms(int layers, int size, int wall) {
        Map<Pos, String> m = new LinkedHashMap<>();
        for (int i = 0; i < layers; i++) {
            for (int x = 0; x < size; x++) {
                for (int z = 0; z < size; z++) {
                    put(m, x, i * 4, z, STONE);
                    boolean edge = x == 0 || z == 0 || x == size - 1 || z == size - 1;
                    if (edge) for (int y = 1; y <= wall; y++) put(m, x, i * 4 + y, z, STONE);
                }
            }
        }
        return m;
    }

    private static Map<Pos, String> iron(int n) {
        Map<Pos, String> m = new LinkedHashMap<>();
        for (int i = 0; i < n; i++) {
            int o = i * 40;
            for (int x = 0; x < 17; x++) {
                for (int z = 0; z < 17; z++) {
                    put(m, o + x, 0, z, STONE);
                    if (x % 8 == 0 && z % 8 == 0) put(m, o + x, 1, z, "minecraft:torch");
                }
            }
            for (int x = 5; x <= 11; x++) {
                for (int z = 6; z <= 11; z++) {
                    put(m, o + x, 3, z, GLASS);
                    if (x == 5 || x == 11 || z == 6 || z == 11) {
                        put(m, o + x, 1, z, GLASS);
                        put(m, o + x, 2, z, GLASS);
                    }
                }
            }
            for (int x = 6; x <= 10; x++) {
                put(m, o + x, 1, 7, "minecraft:white_bed[facing=south,part=foot]");
                put(m, o + x, 1, 8, "minecraft:white_bed[facing=south,part=head]");
            }
        }
        return m;
    }

    private static Map<Pos, String> cocoa(int n) {
        Map<Pos, String> m = new LinkedHashMap<>();
        for (int x = 0; x < n * 4; x++) {
            for (int y = 1; y <= 2; y++) {
                put(m, x, y, 1, "minecraft:jungle_log");
                put(m, x, y, 0, "minecraft:cocoa[facing=south]");
                put(m, x, y, 2, "minecraft:cocoa[facing=north]");
            }
        }
        return m;
    }

    private static Map<Pos, String> glowBerries(int n) {
        Map<Pos, String> m = new LinkedHashMap<>();
        for (int x = 0; x < n * 8; x++) {
            put(m, x, 4, 0, STONE);
            put(m, x, 3, 0, "minecraft:cave_vines");
        }
        return m;
    }

    private static Map<Pos, String> bigTrees(int count, String sapling) {
        Map<Pos, String> m = new LinkedHashMap<>();
        for (int i = 0; i < count; i++) {
            for (int dx = 0; dx < 2; dx++) {
                for (int dz = 0; dz < 2; dz++) {
                    put(m, i * 7 + dx, 0, 2 + dz, DIRT);
                    put(m, i * 7 + dx, 1, 2 + dz, sapling);
                }
            }
            put(m, i * 7, 0, 0, STONE);
            put(m, i * 7, 1, 0, "minecraft:torch");
        }
        return m;
    }

    /** Podłoga 3 x width z lejków, wszystko spływa do skrzyni po lewej; szklane ściany. */
    private static void hopperFloor(Map<Pos, String> m, int width, int wallHeight) {
        put(m, -1, 0, 1, "minecraft:chest[facing=north]");
        for (int x = 0; x < width; x++) {
            put(m, x, 0, 1, "minecraft:hopper[facing=west]");
            put(m, x, 0, 0, "minecraft:hopper[facing=south]");
            put(m, x, 0, 2, "minecraft:hopper[facing=north]");
            for (int y = 1; y <= wallHeight; y++) {
                put(m, x, y, -1, GLASS);
                put(m, x, y, 3, GLASS);
            }
        }
        for (int y = 1; y <= wallHeight; y++) {
            for (int z = 0; z <= 2; z++) {
                put(m, -1, y, z, GLASS);
                put(m, width, y, z, GLASS);
            }
        }
    }

    /** Rząd kaktusów co 2 bloki; ścina je mod, bo spadające kaktusy niszczyłyby się o roślinę. */
    private static void cactusRow(Map<Pos, String> m, int count, int y) {
        for (int i = 0; i < count; i++) {
            put(m, i * 2, y, 1, STONE);
            put(m, i * 2, y + 1, 1, "minecraft:sand");
            put(m, i * 2, y + 2, 1, "minecraft:cactus");
        }
    }

    private static Map<Pos, String> cactus(int n) {
        Map<Pos, String> m = new LinkedHashMap<>();
        cactusRow(m, n * 8, 0);
        return m;
    }

    private static Map<Pos, String> eggs(int n) {
        Map<Pos, String> m = new LinkedHashMap<>();
        hopperFloor(m, n * 3, 2);
        return m;
    }

    private static Map<Pos, String> wart(int n) {
        Map<Pos, String> m = new LinkedHashMap<>();
        for (int i = 0; i < n; i++) {
            for (int x = 0; x < 9; x++) {
                for (int z = 0; z < 9; z++) {
                    put(m, i * 10 + x, 0, z, "minecraft:soul_sand");
                    put(m, i * 10 + x, 1, z, "minecraft:nether_wart");
                }
            }
        }
        return m;
    }

    private static Map<Pos, String> basalt(int n) {
        Map<Pos, String> m = new LinkedHashMap<>();
        for (int i = 0; i < n; i++) {
            int z = i * 3;
            for (int x = -1; x <= 2; x++) {
                for (int dz = -1; dz <= 1; dz++) {
                    put(m, x, 0, z + dz, x == 1 && dz == 0 ? "minecraft:soul_soil" : STONE);
                    if (dz != 0 || x == -1) put(m, x, 1, z + dz, STONE);
                }
            }
            put(m, 2, 1, z, "minecraft:blue_ice");
            put(m, 0, 1, z, "minecraft:lava");
        }
        return m;
    }

    private static Map<Pos, String> dripLava(int n) {
        Map<Pos, String> m = new LinkedHashMap<>();
        for (int i = 0; i < n; i++) {
            int x = i * 4;
            put(m, x, 0, 0, "minecraft:cauldron");
            put(m, x, 3, 0, STONE);
            put(m, x, 2, 0, "minecraft:pointed_dripstone[vertical_direction=down]");
            put(m, x - 1, 4, 0, STONE);
            put(m, x + 1, 4, 0, STONE);
            put(m, x, 4, -1, STONE);
            put(m, x, 4, 1, STONE);
            put(m, x, 4, 0, "minecraft:lava");
        }
        return m;
    }

    private static Map<Pos, String> composters(int n) {
        Map<Pos, String> m = new LinkedHashMap<>();
        for (int i = 0; i < n; i++) {
            int x = i * 3;
            put(m, x - 1, 0, 0, "minecraft:chest[facing=north]");
            put(m, x, 0, 0, "minecraft:hopper[facing=west]");
            put(m, x, 1, 0, "minecraft:composter");
            put(m, x, 2, 0, "minecraft:hopper[facing=down]");
            put(m, x, 3, 0, "minecraft:chest[facing=north]");
        }
        return m;
    }

    private static Map<Pos, String> pens(int n) {
        Map<Pos, String> m = new LinkedHashMap<>();
        for (int i = 0; i < n; i++) {
            int o = i * 8;
            for (int x = 0; x < 7; x++) {
                for (int z = 0; z < 7; z++) {
                    if (x == 0 || x == 6 || z == 0 || z == 6) {
                        put(m, o + x, 0, z, x == 3 && z == 0
                            ? "minecraft:oak_fence_gate[facing=south]" : "minecraft:oak_fence");
                    }
                }
            }
        }
        return m;
    }

    private static Map<Pos, String> hives(int n) {
        Map<Pos, String> m = new LinkedHashMap<>();
        for (int i = 0; i < n; i++) {
            int x = i * 3;
            put(m, x, 0, 2, "minecraft:campfire");
            put(m, x, 1, 2, "minecraft:beehive[facing=north]");
            put(m, x, 0, 0, DIRT);
            put(m, x, 1, 0, "minecraft:poppy");
        }
        return m;
    }

    private static Map<Pos, String> caneManual(int n) {
        Map<Pos, String> m = new LinkedHashMap<>();
        int width = n * 8;
        for (int x = 0; x < width; x++) {
            put(m, x, 0, 0, STONE);
            put(m, x, 1, 0, WATER);
            put(m, x, 1, 1, DIRT);
            put(m, x, 2, 1, "minecraft:sugar_cane");
            put(m, x, 1, -1, STONE);
        }
        put(m, -1, 1, 0, STONE);
        put(m, width, 1, 0, STONE);
        return m;
    }

    /** Woda | dołek | miejsce na bruk | lawa. */
    private static Map<Pos, String> cobble(int n) {
        Map<Pos, String> m = new LinkedHashMap<>();
        for (int i = 0; i < n; i++) {
            int z = i * 3;
            for (int x = -1; x <= 4; x++) {
                for (int dz = -1; dz <= 1; dz++) {
                    put(m, x, 0, z + dz, STONE);
                    if (!(x == 1 && dz == 0)) put(m, x, 1, z + dz, STONE);
                    if (dz != 0 || x == -1 || x == 4) put(m, x, 2, z + dz, STONE);
                }
            }
            put(m, 0, 2, z, WATER);
            put(m, 3, 2, z, "minecraft:lava");
        }
        return m;
    }

    /** Skrzynia na wsad na górze, skrzynia na paliwo z boku, gotowe do skrzyni na dole. */
    private static Map<Pos, String> furnaces(int n) {
        Map<Pos, String> m = new LinkedHashMap<>();
        for (int i = 0; i < n; i++) {
            int x = i * 4;
            put(m, x, 0, 0, "minecraft:hopper[facing=west]");
            put(m, x - 1, 0, 0, "minecraft:chest[facing=north]");
            put(m, x, 1, 0, "minecraft:furnace[facing=north]");
            put(m, x, 2, 0, "minecraft:hopper[facing=down]");
            put(m, x, 3, 0, "minecraft:chest[facing=north]");
            put(m, x + 1, 1, 0, "minecraft:hopper[facing=west]");
            put(m, x + 1, 2, 0, "minecraft:chest[facing=north]");
        }
        return m;
    }

    /** Platforma 15x15 na wysokości 23, kanały wodne do szybu, moby spadają 22 bloki. */
    private static Map<Pos, String> mobs(int n) {
        Map<Pos, String> m = new LinkedHashMap<>();
        for (int i = 0; i < n; i++) {
            int o = i * 19;
            for (int x = -1; x <= 15; x++) {
                for (int z = -1; z <= 15; z++) {
                    boolean edge = x == -1 || x == 15 || z == -1 || z == 15;
                    if (edge) {
                        for (int y = 23; y <= 25; y++) put(m, o + x, y, z, STONE);
                    } else if (z != 7) {
                        put(m, o + x, 23, z, STONE);
                    }
                    put(m, o + x, 26, z, "minecraft:cobblestone_slab[type=bottom]");
                }
            }
            for (int x = -1; x <= 15; x++) if (x != 7) put(m, o + x, 22, 7, STONE);
            put(m, o, 23, 7, WATER);
            put(m, o + 14, 23, 7, WATER);
            for (int y = 1; y <= 22; y++) {
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if (dx != 0 || dz != 0) put(m, o + 7 + dx, y, 7 + dz, STONE);
                    }
                }
            }
            put(m, o + 7, 1, 6, "minecraft:cobblestone_slab[type=top]");
            put(m, o + 7, 0, 7, "minecraft:hopper[facing=north]");
            put(m, o + 7, 0, 6, "minecraft:chest[facing=north]");
        }
        return m;
    }
}
