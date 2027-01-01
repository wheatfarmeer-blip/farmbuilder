package pl.farmbuilder.farm;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.IntFunction;

/**
 * @param mergeable true = kolejne sztuki dokładają kolumny do tej samej linii lejków i skrzyni
 * @param generator liczba sztuk -> bloki (stan bloku w składni komendy /setblock)
 */
public record Farm(String id, String name, Category category, Level level, String note,
                   boolean mergeable, IntFunction<Map<Pos, String>> generator) {
    public static final int MAX_UNITS = 4;

    public Map<Pos, String> blocks(int units) {
        Map<Pos, String> blocks = generator.apply(units);
        if (blocks.values().stream().anyMatch(s -> s.startsWith("minecraft:chest"))) return blocks;
        // farmy bez skrzyni dostają ją z boku, na plony
        Map<Pos, String> out = new LinkedHashMap<>(blocks);
        int minX = blocks.keySet().stream().mapToInt(Pos::x).min().orElse(0);
        int minZ = blocks.keySet().stream().mapToInt(Pos::z).min().orElse(0);
        out.put(new Pos(minX - 2, 0, minZ), "minecraft:chest[facing=north]");
        return out;
    }
}
