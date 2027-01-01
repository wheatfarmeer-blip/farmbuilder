package pl.farmbuilder.farm;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

/** Zamienia bloki schematu na przedmioty, które trzeba mieć w ekwipunku. */
public final class Materials {
    /** 2 wiadra wody wystarczą (nieskończone źródło) i nie są zużywane. */
    public static final String WATER_BUCKET = "minecraft:water_bucket";
    public static final String LAVA_BUCKET = "minecraft:lava_bucket";

    private Materials() {}

    public static String itemFor(String state) {
        int i = state.indexOf('[');
        String block = i < 0 ? state : state.substring(0, i);
        return switch (block) {
            case "minecraft:water" -> WATER_BUCKET;
            case "minecraft:lava" -> LAVA_BUCKET;
            case "minecraft:redstone_wire" -> "minecraft:redstone";
            case "minecraft:farmland" -> "minecraft:dirt";
            case "minecraft:wheat" -> "minecraft:wheat_seeds";
            case "minecraft:carrots" -> "minecraft:carrot";
            case "minecraft:potatoes" -> "minecraft:potato";
            case "minecraft:sweet_berry_bush" -> "minecraft:sweet_berries";
            case "minecraft:melon_stem" -> "minecraft:melon_seeds";
            case "minecraft:pumpkin_stem" -> "minecraft:pumpkin_seeds";
            case "minecraft:beetroots" -> "minecraft:beetroot_seeds";
            case "minecraft:cocoa" -> "minecraft:cocoa_beans";
            case "minecraft:cave_vines" -> "minecraft:glow_berries";
            default -> block;
        };
    }

    public static Map<String, Integer> count(Collection<String> states) {
        Map<String, Integer> out = new LinkedHashMap<>();
        for (String s : states) if (!s.equals("minecraft:air") && !s.contains("part=foot")) out.merge(itemFor(s), 1, Integer::sum);
        out.computeIfPresent(WATER_BUCKET, (k, v) -> 2);
        return out;
    }

    /** Rozbudowa: tylko zmiany; stara ściana końcowa, której już nie ma w schemacie, staje się powietrzem. */
    public static Map<Pos, String> added(Map<Pos, String> old, Map<Pos, String> next) {
        Map<Pos, String> out = new LinkedHashMap<>();
        next.forEach((p, s) -> { if (!s.equals(old.get(p))) out.put(p, s); });
        old.keySet().forEach(p -> { if (!next.containsKey(p)) out.put(p, "minecraft:air"); });
        return out;
    }
}
