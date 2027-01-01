package pl.farmbuilder.server;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.phys.AABB;

/** Sprawdza, czy miejsce, w którym stoi gracz, nadaje się na daną farmę. */
final class Site {
    record Result(boolean ok, String text) {}

    private Site() {}

    static Result check(ServerPlayer player, String farm) {
        ServerLevel level = (ServerLevel) player.level();
        BlockPos pos = player.blockPosition();
        boolean peaceful = level.getDifficulty() == Difficulty.PEACEFUL;
        if (peaceful && (farm.equals("gold") || farm.equals("slime") || farm.equals("enderman") || farm.equals("mobs")
                || farm.equals("blaze") || farm.equals("wither_skeleton") || farm.equals("creeper")
                || farm.equals("guardian") || farm.equals("drowned") || farm.equals("hoglin")
                || farm.equals("skeleton") || farm.equals("spider") || farm.equals("witch")
                || farm.equals("magma_cube") || farm.equals("ghast") || farm.equals("phantom"))) {
            return no("Poziom trudności Pokojowy: moby się nie pojawią.");
        }
        return switch (farm) {
            case "gold" -> {
                if (level.dimension() != Level.NETHER) yield no("Musisz być w Netherze.");
                if (pos.getY() < 128) yield no("Wejdź na dach Netheru (Y 128+), masz Y " + pos.getY() + ".");
                var biome = level.getBiome(pos);
                if (biome.is(Biomes.NETHER_WASTES)) yield yes("Dobre miejsce: dach, nether wastes.");
                if (biome.is(Biomes.CRIMSON_FOREST)) yield yes("Zadziała, ale słabiej (crimson forest).");
                yield no("Zły biom. Znajdź nether wastes i sprawdź ponownie.");
            }
            case "enderman" -> {
                if (level.dimension() != Level.END) yield no("Musisz być w Endzie.");
                double distance = Math.sqrt((double) pos.getX() * pos.getX() + (double) pos.getZ() * pos.getZ());
                if (distance < 200) yield no("Za blisko wyspy smoka: odejdź 200+ bloków od 0 0 (masz " + (int) distance + ").");
                yield yes("Dobre miejsce (" + (int) distance + " bloków od 0 0).");
            }
            case "dragon" -> {
                if (level.dimension() != Level.END) yield no("Musisz być w Endzie.");
                if (pos.getX() * (long) pos.getX() + pos.getZ() * (long) pos.getZ() > 100 * 100) {
                    yield no("Stań na głównej wyspie, do 100 bloków od 0 0.");
                }
                var fight = level.getDragonFight();
                if (fight == null || !fight.hasPreviouslyKilledDragon()) {
                    yield no("Najpierw sam pokonaj pierwszego smoka.");
                }
                yield yes("Dobre miejsce. Kolejne smoki dają po 500 XP.");
            }
            case "raid" -> {
                if (level.dimension() != Level.OVERWORLD) yield no("Tylko Overworld.");
                if (peaceful) yield no("Poziom trudności Pokojowy: rajdów nie będzie.");
                yield yes("Można budować. Najlepiej daleko od swojej bazy i innych wiosek.");
            }
            case "blaze", "wither_skeleton" -> level.dimension() == Level.NETHER
                ? yes("Nether OK. Sam sprawdź, czy to twierdza: tylko tam się pojawiają.")
                : no("Musisz być w Netherze, w twierdzy.");
            case "hoglin" -> level.dimension() == Level.NETHER && level.getBiome(pos).is(Biomes.CRIMSON_FOREST)
                ? yes("Crimson forest, dobre miejsce.") : no("Potrzebny crimson forest w Netherze.");
            case "guardian", "drowned", "squid", "creeper" -> level.dimension() != Level.OVERWORLD
                ? no("Tylko Overworld.")
                : yes(farm.equals("guardian") ? "Sam sprawdź, czy stoisz w monumencie." : "Można budować.");
            case "magma_cube", "ghast" -> level.dimension() == Level.NETHER
                ? yes("Nether OK.") : no("Tylko Nether.");
            case "skeleton", "spider", "witch", "phantom", "glow_squid", "fish" -> level.dimension() == Level.OVERWORLD
                ? yes("Można budować.") : no("Tylko Overworld.");
            case "slime" -> {
                if (level.dimension() != Level.OVERWORLD) yield no("Tylko Overworld.");
                int cx = pos.getX() >> 4;
                int cz = pos.getZ() >> 4;
                if (!slimeChunk(level, cx, cz)) yield no("To nie jest slime chunk. " + nearestSlime(level, cx, cz));
                if (pos.getY() + 3 + 12 >= 40) yield no("Slime chunk, ale za wysoko. Zejdź do Y 24 lub niżej.");
                yield yes("Slime chunk. Potrzebna wykopana przestrzeń nad tobą.");
            }
            case "iron" -> {
                if (level.dimension() != Level.OVERWORLD) yield no("Tylko Overworld (łóżka).");
                long villagers = level.getEntitiesOfClass(Mob.class, new AABB(pos).inflate(48)).stream()
                    .filter(m -> BuiltInRegistries.ENTITY_TYPE.getKey(m.getType()).toString().equals("minecraft:villager"))
                    .count();
                yield villagers == 0 ? yes("Dobre miejsce, w pobliżu brak villagerów.")
                    : yes("Uwaga: " + villagers + " villagerów w pobliżu może zakłócać farmę.");
            }
            default -> yes("");
        };
    }

    private static boolean slimeChunk(ServerLevel level, int x, int z) {
        return WorldgenRandom.seedSlimeChunk(x, z, level.getSeed(), 987234911L).nextInt(10) == 0;
    }

    private static String nearestSlime(ServerLevel level, int cx, int cz) {
        int bestX = 0, bestZ = 0, best = Integer.MAX_VALUE;
        for (int x = cx - 16; x <= cx + 16; x++) {
            for (int z = cz - 16; z <= cz + 16; z++) {
                int distance = (x - cx) * (x - cx) + (z - cz) * (z - cz);
                if (distance < best && slimeChunk(level, x, z)) {
                    best = distance;
                    bestX = x;
                    bestZ = z;
                }
            }
        }
        return best == Integer.MAX_VALUE ? "" : "Najbliższy: X " + (bestX * 16 + 8) + " Z " + (bestZ * 16 + 8) + ".";
    }

    private static Result yes(String text) { return new Result(true, text); }

    private static Result no(String text) { return new Result(false, text); }
}
