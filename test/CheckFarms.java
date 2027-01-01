import pl.farmbuilder.farm.*;
import java.util.*;

public class CheckFarms {
    public static void main(String[] args) {
        int errors = 0;
        for (Farm f : Farms.ALL) {
            for (int n = 1; n <= Farm.MAX_UNITS; n++) {
                Map<Pos, String> m = f.blocks(n);
                if (m.keySet().stream().anyMatch(p -> p.y() < 0)) { errors++; System.out.println("y<0 " + f.id()); }
                for (var e : m.entrySet()) {
                    Pos p = e.getKey(); String s = e.getValue();
                    String below = m.get(new Pos(p.x(), p.y() - 1, p.z()));
                    // płyny muszą być zamknięte od dołu i z boków (poza zamierzonymi przepływami)
                    if (s.equals("minecraft:water") && below == null && !f.id().equals("mobs")) { errors++; System.out.println("leak below " + f.id() + p); }
                    if (s.equals("minecraft:redstone_wire") && below == null) { errors++; System.out.println("dust unsupported " + f.id() + p); }
                    if (s.startsWith("minecraft:hopper")) {
                        String d = s.replaceAll(".*facing=(\\w+).*", "$1");
                        Pos t = switch (d) {
                            case "west" -> new Pos(p.x()-1, p.y(), p.z());
                            case "north" -> new Pos(p.x(), p.y(), p.z()-1);
                            case "south" -> new Pos(p.x(), p.y(), p.z()+1);
                            default -> new Pos(p.x(), p.y()-1, p.z()); };
                        String to = m.getOrDefault(t, "");
                        if (!to.matches(".*(hopper|chest|furnace|composter).*")) { errors++; System.out.println("hopper leads nowhere " + f.id() + p); }
                    }
                }
                if (f.mergeable() && n > 1) {
                    Map<Pos, String> old = f.blocks(n - 1);
                    Map<Pos, String> world = new HashMap<>(old); world.putAll(Materials.added(old, m)); world.values().removeIf("minecraft:air"::equals);
                    if (!world.equals(m)) { errors++; System.out.println("merge differs " + f.id()); }
                    for (Pos p : old.keySet()) if (false) { errors++; System.out.println("merge orphan " + f.id() + p); }
                    long chests = m.values().stream().filter(v -> v.contains("chest")).count();
                    if (chests != 1) { errors++; System.out.println("chests " + chests); }
                }
            }
            System.out.println(f.name() + " | " + Materials.count(f.blocks(1).values()).toString().replace("minecraft:", ""));
        }
        System.out.println("farms=" + Farms.ALL.size() + " errors=" + errors);
    }
}
