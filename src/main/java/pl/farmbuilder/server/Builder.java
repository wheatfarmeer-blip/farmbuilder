package pl.farmbuilder.server;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import pl.farmbuilder.farm.Farm;
import pl.farmbuilder.farm.Farms;
import pl.farmbuilder.farm.Materials;
import pl.farmbuilder.farm.Pos;
import pl.farmbuilder.net.Payloads;

public final class Builder {
    private static final int MERGE_RANGE = 48;

    private Builder() {}

    record Placement(BlockPos pos, String state) {}

    public static void sendNearby(ServerPlayer player) {
        ServerLevel level = (ServerLevel) player.level();
        StringBuilder out = new StringBuilder();
        for (Farm farm : Farms.ALL) {
            if (!farm.mergeable()) continue;
            Store.Entry e = find(player, level, Store.load(level.getServer()), farm);
            if (e != null) out.append(farm.id()).append('=').append(e.units).append(';');
        }
        ServerPlayNetworking.send(player, new Payloads.Nearby(out.toString()));
    }

    public static void sendSite(ServerPlayer player, String farm) {
        if (Farms.byId(farm) == null) return;
        Site.Result site = Site.check(player, farm);
        ServerPlayNetworking.send(player, new Payloads.SiteInfo(farm, site.ok(), site.text()));
    }

    public static void build(ServerPlayer player, Payloads.Build request) {
        Farm farm = Farms.byId(request.farm());
        if (farm == null || request.units() < 1 || request.units() > Farm.MAX_UNITS) return;
        if (!player.getAbilities().mayBuild || !player.isAlive()) {
            say(player, "Nie możesz teraz budować.");
            return;
        }

        Site.Result site = Site.check(player, farm.id());
        if (!site.ok()) {
            say(player, site.text());
            return;
        }

        ServerLevel level = (ServerLevel) player.level();
        List<Store.Entry> saved = Store.load(level.getServer());
        Store.Entry old = farm.mergeable() && request.merge() ? find(player, level, saved, farm) : null;

        BlockPos origin;
        Rotation rotation;
        Map<Pos, String> blocks;
        int total = request.units();

        if (old != null) {
            total += old.units;
            if (total > Farm.MAX_UNITS * 2) {
                say(player, "Połączona farma byłaby za długa (maks. " + Farm.MAX_UNITS * 2 + " sztuk).");
                return;
            }
            origin = new BlockPos(old.x, old.y, old.z);
            rotation = Rotation.valueOf(old.rotation);
            blocks = Materials.added(farm.blocks(old.units), farm.blocks(total));
        } else {
            rotation = rotationFor(player.getDirection());
            blocks = farm.blocks(total);
            int minX = blocks.keySet().stream().mapToInt(Pos::x).min().orElse(0);
            int maxX = blocks.keySet().stream().mapToInt(Pos::x).max().orElse(0);
            int minZ = blocks.keySet().stream().mapToInt(Pos::z).min().orElse(0);
            BlockPos shift = new BlockPos(-(minX + maxX) / 2, 0, 3 - minZ).rotate(rotation);
            origin = player.blockPosition().offset(shift);
            if (farm.id().equals("slime")) {
                // platforma dokładnie w chunku, nad głową gracza
                BlockPos here = player.blockPosition();
                rotation = Rotation.NONE;
                origin = new BlockPos((here.getX() >> 4) * 16, here.getY() + 3, (here.getZ() >> 4) * 16);
            }
        }

        Map<Pos, String> previous = old == null ? Map.of() : farm.blocks(old.units);
        List<Placement> plan = new ArrayList<>();
        for (Map.Entry<Pos, String> cell : blocks.entrySet()) {
            Pos p = cell.getKey();
            BlockPos at = origin.offset(new BlockPos(p.x(), p.y(), p.z()).rotate(rotation));
            if (level.isOutsideBuildHeight(at) || !level.isLoaded(at)) {
                say(player, "Za wysoko albo teren niezaładowany: " + at.toShortString());
                return;
            }
            // przy rozbudowie wolno podmienić tylko bloki należące do starej farmy (ściana końcowa)
            if (!previous.containsKey(p) && !level.getBlockState(at).canBeReplaced()) {
                say(player, "Brak miejsca, przeszkadza blok na " + at.toShortString());
                return;
            }
            if (player.getBoundingBox().intersects(at.getX(), at.getY(), at.getZ(),
                    at.getX() + 1, at.getY() + 1, at.getZ() + 1)) {
                say(player, "Odsuń się od miejsca budowy.");
                return;
            }
            plan.add(new Placement(at, cell.getValue()));
        }

        List<BlockState> states;
        try {
            states = prepare(level, plan, rotation);
        } catch (CommandSyntaxException e) {
            say(player, "Błąd schematu: " + e.getMessage());
            return;
        }

        Map<String, Integer> need = Materials.count(blocks.values());
        boolean creative = player.hasInfiniteMaterials();
        if (!creative) {
            for (Map.Entry<String, Integer> n : need.entrySet()) {
                int have = count(player.getInventory(), item(n.getKey()));
                if (have < n.getValue()) {
                    say(player, "Brakuje: " + new ItemStack(item(n.getKey())).getHoverName().getString()
                        + " x" + (n.getValue() - have));
                    return;
                }
            }
            need.forEach((id, amount) -> consume(player, id, amount));
        }

        place(level, plan, states);

        if (old != null) {
            old.units = total;
        } else {
            BlockPos start = origin;
            String where = level.dimension().identifier().toString();
            saved.removeIf(s -> s.x == start.getX() && s.y == start.getY() && s.z == start.getZ() && s.dimension.equals(where));
            Store.Entry e = new Store.Entry();
            e.farm = farm.id();
            e.dimension = level.dimension().identifier().toString();
            e.rotation = rotation.name();
            e.x = origin.getX();
            e.y = origin.getY();
            e.z = origin.getZ();
            e.units = total;
            saved.add(e);
        }
        Store.save(level.getServer(), saved);
        say(player, (old != null ? "Rozbudowano: " : "Zbudowano: ") + farm.name() + ". " + farm.note());
    }

    /** Sortuje plan (konstrukcja, płyny, redstone, rośliny) i zamienia napisy na stany bloków. */
    static List<BlockState> prepare(ServerLevel level, List<Placement> plan, Rotation rotation)
            throws CommandSyntaxException {
        plan.sort(Comparator.comparingInt(pl -> stage(pl.state())));
        List<BlockState> states = new ArrayList<>(plan.size());
        for (Placement pl : plan) {
            states.add(BlockStateParser
                .parseForBlock(level.registryAccess().lookupOrThrow(Registries.BLOCK), pl.state(), false)
                .blockState()
                .rotate(rotation));
        }
        return states;
    }

    static void place(ServerLevel level, List<Placement> plan, List<BlockState> states) {
        for (int i = 0; i < plan.size(); i++) {
            BlockPos at = plan.get(i).pos();
            BlockState state = Block.updateFromNeighbourShapes(states.get(i), level, at);
            // płyny i pył po aktualizacji kształtu zostają bez zmian; rośliny bez podłoża byłyby powietrzem
            if (state.isAir()) state = states.get(i);
            level.setBlock(at, state, Block.UPDATE_ALL);
        }
    }

    /** Najbliższa istniejąca farma tego typu, której skrzynia nadal stoi. */
    private static Store.Entry find(ServerPlayer player, ServerLevel level, List<Store.Entry> list, Farm farm) {
        String dimension = level.dimension().identifier().toString();
        BlockPos here = player.blockPosition();
        Store.Entry best = null;
        double bestDistance = (double) MERGE_RANGE * MERGE_RANGE;
        for (Store.Entry e : list) {
            if (!e.farm.equals(farm.id()) || !e.dimension.equals(dimension)) continue;
            BlockPos origin = new BlockPos(e.x, e.y, e.z);
            double distance = origin.distSqr(here);
            if (distance > bestDistance) continue;
            if (!chestStillThere(level, farm, e, origin)) continue;
            best = e;
            bestDistance = distance;
        }
        return best;
    }

    private static boolean chestStillThere(ServerLevel level, Farm farm, Store.Entry e, BlockPos origin) {
        Rotation rotation = Rotation.valueOf(e.rotation);
        for (Map.Entry<Pos, String> cell : farm.blocks(e.units).entrySet()) {
            if (!cell.getValue().startsWith("minecraft:chest")) continue;
            Pos p = cell.getKey();
            BlockPos at = origin.offset(new BlockPos(p.x(), p.y(), p.z()).rotate(rotation));
            return level.isLoaded(at) && level.getBlockState(at).is(net.minecraft.world.level.block.Blocks.CHEST);
        }
        return false;
    }

    private static int stage(String state) {
        if (state.startsWith("minecraft:water")) return 1;
        if (state.startsWith("minecraft:lava")) return 2;
        if (state.startsWith("minecraft:piston") || state.startsWith("minecraft:observer")) return 3;
        if (state.startsWith("minecraft:redstone")) return 4;
        int bracket = state.indexOf('[');
        String block = bracket < 0 ? state : state.substring(0, bracket);
        return switch (block.substring("minecraft:".length())) {
            case "melon_stem", "pumpkin_stem", "torch", "sugar_cane", "bamboo", "wheat", "carrots",
                 "potatoes", "beetroots", "sweet_berry_bush", "cocoa", "cave_vines", "nether_wart",
                 "cactus", "poppy", "ladder", "kelp", "pointed_dripstone", "mangrove_propagule" -> 5;
            default -> block.endsWith("_sapling") ? 5 : 0;
        };
    }

    private static Rotation rotationFor(Direction facing) {
        return switch (facing) {
            case WEST -> Rotation.CLOCKWISE_90;
            case NORTH -> Rotation.CLOCKWISE_180;
            case EAST -> Rotation.COUNTERCLOCKWISE_90;
            default -> Rotation.NONE;
        };
    }

    private static Item item(String id) {
        return BuiltInRegistries.ITEM.getValue(Identifier.parse(id));
    }

    private static int count(Inventory inventory, Item item) {
        int total = 0;
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.is(item)) total += stack.getCount();
        }
        return total;
    }

    private static void consume(ServerPlayer player, String id, int amount) {
        if (id.equals(Materials.WATER_BUCKET)) return;
        Item item = item(id);
        Inventory inventory = player.getInventory();
        int left = amount;
        for (int i = 0; i < inventory.getContainerSize() && left > 0; i++) {
            ItemStack stack = inventory.getItem(i);
            if (!stack.is(item)) continue;
            int take = Math.min(left, stack.getCount());
            stack.shrink(take);
            left -= take;
        }
        if (id.equals(Materials.LAVA_BUCKET)) {
            for (int i = 0; i < amount; i++) {
                ItemStack bucket = new ItemStack(Items.BUCKET);
                if (!inventory.add(bucket)) Block.popResource(level(player), player.blockPosition(), bucket);
            }
        }
    }

    private static ServerLevel level(ServerPlayer player) {
        return (ServerLevel) player.level();
    }

    private static void say(ServerPlayer player, String text) {
        player.sendSystemMessage(Component.literal("[Farm Builder] " + text));
    }
}
