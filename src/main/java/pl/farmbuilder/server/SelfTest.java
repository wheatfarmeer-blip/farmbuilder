package pl.farmbuilder.server;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import pl.farmbuilder.farm.Farm;
import pl.farmbuilder.farm.Farms;
import pl.farmbuilder.farm.Materials;
import pl.farmbuilder.farm.Pos;

/** Stawia wszystkie farmy na serwerze testowym, sprawdza bloki i czy plony trafiają do skrzyni. */
public final class SelfTest {
    private record Placed(Farm farm, Store.Entry entry) {}

    private static final List<Placed> placed = new ArrayList<>();
    private static int ticks;
    private static int failures;
    private static Store.Entry hub;

    private SelfTest() {}

    public static void register() {
        ServerLifecycleEvents.SERVER_STARTED.register(SelfTest::build);
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (placed.isEmpty()) return;
            ticks++;
            if (ticks == 200) {
                placed.forEach(p -> structure(server.overworld(), p));
                placed.forEach(p -> stimulate(server.overworld(), p));
            }
            if (ticks == 900) {
                placed.forEach(p -> production(server.overworld(), p));
                List<Store.Entry> entries = Store.load(server);
                entries.add(hub);
                Store.save(server, entries);
            }
            if (ticks == 1150) {
                Container storage = chest(server.overworld(), at(hub, 2, 0, 0));
                if (storage == null || storage.isEmpty()) fail("hub nic nie zniósł");
                else log("OK hub");
                log("DONE farms=" + placed.size() + " failures=" + failures);
                server.halt(false);
            }
        });
    }

    private static void log(String text) {
        System.out.println("SELFTEST " + text);
    }

    private static void fail(String text) {
        failures++;
        log("FAIL " + text);
    }

    private static BlockPos at(Store.Entry e, int x, int y, int z) {
        return new BlockPos(e.x, e.y, e.z).offset(new BlockPos(x, y, z).rotate(Rotation.valueOf(e.rotation)));
    }

    private static BlockPos at(Store.Entry e, Pos p) {
        return at(e, p.x(), p.y(), p.z());
    }

    private static void build(MinecraftServer server) {
        ServerLevel level = server.overworld();
        List<Store.Entry> entries = new ArrayList<>();
        int index = 0;
        for (Farm farm : Farms.ALL) {
            Store.Entry e = new Store.Entry();
            e.farm = farm.id();
            e.dimension = level.dimension().identifier().toString();
            e.rotation = Rotation.values()[index % 4].name();
            e.x = (index % 8) * 160;
            e.y = 120;
            e.z = (index / 8) * 160;
            e.units = 1;
            index++;
            try {
                for (String item : Materials.count(farm.blocks(1).values()).keySet()) {
                    if (BuiltInRegistries.ITEM.getValue(Identifier.parse(item)) == Items.AIR) fail(farm.id() + " brak przedmiotu " + item);
                }
                place(level, e, farm.blocks(1), true);
                if (farm.mergeable()) {
                    e.units = 2;
                    place(level, e, Materials.added(farm.blocks(1), farm.blocks(2)), false);
                }
                // magazyn sprawdzany osobno, bo zabiera plony z innych skrzyń
                if (farm.id().equals("hub")) hub = e;
                else entries.add(e);
                placed.add(new Placed(farm, e));
            } catch (Exception ex) {
                fail(farm.id() + " nie dał się postawić: " + ex);
            }
        }
        Store.save(server, entries);
        log("placed " + placed.size());
    }

    private static void place(ServerLevel level, Store.Entry e, Map<Pos, String> blocks, boolean load) throws Exception {
        List<Builder.Placement> plan = new ArrayList<>();
        for (Map.Entry<Pos, String> cell : blocks.entrySet()) {
            BlockPos pos = at(e, cell.getKey());
            if (load) {
                level.setChunkForced(pos.getX() >> 4, pos.getZ() >> 4, true);
                level.getChunk(pos.getX() >> 4, pos.getZ() >> 4);
            }
            plan.add(new Builder.Placement(pos, cell.getValue()));
        }
        Builder.place(level, plan, Builder.prepare(level, plan, Rotation.valueOf(e.rotation)));
    }

    private static void structure(ServerLevel level, Placed p) {
        int wrong = 0;
        String example = "";
        for (Map.Entry<Pos, String> cell : p.farm().blocks(p.entry().units).entrySet()) {
            String expected = cell.getValue().split("\\[")[0];
            BlockPos pos = at(p.entry(), cell.getKey());
            String actual = BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock()).toString();
            boolean ok = actual.equals(expected)
                || expected.equals("minecraft:cauldron") && actual.equals("minecraft:lava_cauldron")
                || expected.equals("minecraft:cave_vines") && actual.equals("minecraft:cave_vines_plant")
                || expected.equals("minecraft:kelp") && actual.equals("minecraft:kelp_plant")
                || expected.equals("minecraft:water") && actual.equals("minecraft:bubble_column");
            if (!ok) {
                wrong++;
                example = cell.getKey() + " miało być " + expected + ", jest " + actual;
            }
        }
        if (wrong > 0) fail(p.farm().id() + " konstrukcja: " + wrong + " złych bloków, np. " + example);
    }

    private static void set(ServerLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state, Block.UPDATE_ALL);
    }

    private static Container chest(ServerLevel level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof Container c ? c : null;
    }

    private static Container firstChest(ServerLevel level, Placed p) {
        for (Map.Entry<Pos, String> cell : p.farm().blocks(p.entry().units).entrySet()) {
            if (cell.getValue().startsWith("minecraft:chest")) return chest(level, at(p.entry(), cell.getKey()));
        }
        return null;
    }

    private static void put(Container chest, int slot, Item item, int count) {
        if (chest == null) return;
        chest.setItem(slot, new ItemStack(item, count));
        chest.setChanged();
    }

    /** Udaje, że rośliny urosły, i wkłada wsad do maszyn. */
    private static void stimulate(ServerLevel level, Placed p) {
        Store.Entry e = p.entry();
        String id = p.farm().id();
        switch (id) {
            case "cane_a", "bamboo" -> {
                BlockState plant = (id.equals("bamboo") ? Blocks.BAMBOO : Blocks.SUGAR_CANE).defaultBlockState();
                for (int x = 0; x < e.units * 8; x++) {
                    set(level, at(e, x, 3, 1), plant);
                    set(level, at(e, x, 4, 1), plant);
                }
            }
            case "melon_a", "pumpkin_a" -> {
                Block fruit = id.equals("melon_a") ? Blocks.MELON : Blocks.PUMPKIN;
                for (int x = 0; x < e.units * 6; x++) {
                    set(level, at(e, x, 2, 1), fruit.defaultBlockState());
                    BlockState stem = level.getBlockState(at(e, x, 2, 2));
                    if (stem.hasProperty(BlockStateProperties.AGE_7)) {
                        set(level, at(e, x, 2, 2), stem.setValue(BlockStateProperties.AGE_7, 7));
                    }
                }
            }
            case "cactus_xp" -> {
                put(firstChest(level, p), 0, Items.COAL, 4);
                for (Map.Entry<Pos, String> cell : p.farm().blocks(e.units).entrySet()) {
                    grow(level, at(e, cell.getKey()), cell.getValue(), e);
                }
            }
            case "furnace" -> {
                put(chest(level, at(e, 0, 3, 0)), 0, Items.CACTUS, 2);
                put(chest(level, at(e, 1, 2, 0)), 0, Items.COAL, 2);
            }
            case "bone_meal" -> put(chest(level, at(e, 0, 3, 0)), 0, Items.MELON_SEEDS, 64);
            case "lava" -> {
                put(firstChest(level, p), 0, Items.BUCKET, 1);
                set(level, at(e, 0, 0, 0), Blocks.LAVA_CAULDRON.defaultBlockState());
            }
            case "obsidian" -> set(level, at(e, 0, 0, 0), Blocks.LAVA_CAULDRON.defaultBlockState());
            case "honey" -> {
                put(firstChest(level, p), 0, Items.SHEARS, 1);
                BlockState hive = level.getBlockState(at(e, 0, 1, 2));
                if (hive.is(Blocks.BEEHIVE)) set(level, at(e, 0, 1, 2), hive.setValue(BlockStateProperties.LEVEL_HONEY, 5));
            }
            case "snow" -> set(level, at(e, 2, 1, 2), Blocks.SNOW.defaultBlockState());
            default -> {
                for (Map.Entry<Pos, String> cell : p.farm().blocks(e.units).entrySet()) {
                    grow(level, at(e, cell.getKey()), cell.getValue().split("\\[")[0], e);
                }
            }
        }
    }

    private static void grow(ServerLevel level, BlockPos pos, String expected, Store.Entry e) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof CropBlock crop) {
            set(level, pos, crop.getStateForAge(crop.getMaxAge()));
        } else if (expected.equals("minecraft:nether_wart") && state.is(Blocks.NETHER_WART)) {
            set(level, pos, state.setValue(BlockStateProperties.AGE_3, 3));
        } else if (expected.equals("minecraft:sweet_berry_bush") && state.is(Blocks.SWEET_BERRY_BUSH)) {
            set(level, pos, state.setValue(BlockStateProperties.AGE_3, 3));
        } else if (expected.equals("minecraft:cocoa") && state.is(Blocks.COCOA)) {
            set(level, pos, state.setValue(BlockStateProperties.AGE_2, 2));
        } else if (expected.equals("minecraft:cave_vines") && state.hasProperty(BlockStateProperties.BERRIES)) {
            set(level, pos, state.setValue(BlockStateProperties.BERRIES, true));
        } else if (expected.equals("minecraft:melon_stem") || expected.equals("minecraft:pumpkin_stem")) {
            Block fruit = expected.equals("minecraft:melon_stem") ? Blocks.MELON : Blocks.PUMPKIN;
            BlockPos spot = pos.offset(new BlockPos(0, 0, -1).rotate(Rotation.valueOf(e.rotation)));
            set(level, spot, fruit.defaultBlockState());
        } else if (expected.equals("minecraft:sugar_cane") || expected.equals("minecraft:kelp")) {
            set(level, pos.above(), (expected.endsWith("kelp") ? Blocks.KELP : Blocks.SUGAR_CANE).defaultBlockState());
        } else if (expected.equals("minecraft:cactus")) {
            set(level, pos.above(), Blocks.CACTUS.defaultBlockState());
        } else if (expected.endsWith("_sapling") || expected.endsWith("_propagule")) {
            set(level, pos, Blocks.OAK_LOG.defaultBlockState());
            set(level, pos.above(), Blocks.OAK_LOG.defaultBlockState());
            set(level, pos.above(2), Blocks.OAK_LEAVES.defaultBlockState());
        }
    }

    private static void production(ServerLevel level, Placed p) {
        Item wanted = switch (p.farm().id()) {
            case "wheat" -> Items.WHEAT;
            case "carrot" -> Items.CARROT;
            case "potato" -> Items.POTATO;
            case "beetroot" -> Items.BEETROOT;
            case "berries_s", "berries_m" -> Items.SWEET_BERRIES;
            case "glow_berries" -> Items.GLOW_BERRIES;
            case "cocoa" -> Items.COCOA_BEANS;
            case "melon_s", "melon_a" -> Items.MELON_SLICE;
            case "pumpkin_s", "pumpkin_a" -> Items.PUMPKIN;
            case "cane_s", "cane_a" -> Items.SUGAR_CANE;
            case "bamboo" -> Items.BAMBOO;
            case "cactus" -> Items.CACTUS;
            case "cactus_xp" -> BuiltInRegistries.ITEM.getValue(Identifier.parse("minecraft:green_dye"));
            case "nether_wart" -> Items.NETHER_WART;
            case "cobble" -> Items.COBBLESTONE;
            case "basalt" -> Items.BASALT;
            case "kelp" -> Items.KELP;
            case "oak", "birch", "spruce", "jungle", "acacia", "cherry", "mangrove", "dark_oak", "pale_oak" -> Items.OAK_LOG;
            case "lava" -> Items.LAVA_BUCKET;
            case "obsidian" -> Items.OBSIDIAN;
            case "honey" -> Items.HONEYCOMB;
            case "snow" -> Items.SNOWBALL;
            case "furnace" -> BuiltInRegistries.ITEM.getValue(Identifier.parse("minecraft:green_dye"));
            case "bone_meal" -> Items.BONE_MEAL;
            default -> null;
        };
        if (wanted == null) return;
        Container chest = p.farm().id().equals("cactus_xp")
            ? chest(level, at(p.entry(), -1, 1, 6)) : firstChest(level, p);
        int count = 0;
        if (chest != null) {
            for (int i = 0; i < chest.getContainerSize(); i++) {
                if (chest.getItem(i).is(wanted)) count += chest.getItem(i).getCount();
            }
        }
        if (count == 0) {
            StringBuilder info = new StringBuilder(chest == null ? " brak skrzyni;" : " skrzynia:");
            if (chest != null) {
                for (int i = 0; i < chest.getContainerSize(); i++) {
                    if (!chest.getItem(i).isEmpty()) info.append(' ').append(chest.getItem(i));
                }
            }
            java.util.Set<String> seen = new java.util.HashSet<>();
            for (Map.Entry<Pos, String> cell : p.farm().blocks(p.entry().units).entrySet()) {
                BlockState state = level.getBlockState(at(p.entry(), cell.getKey()));
                if (seen.add(cell.getValue())) info.append(" | ").append(cell.getKey().x()).append(',')
                    .append(cell.getKey().y()).append(',').append(cell.getKey().z()).append('=').append(state);
            }
            fail(p.farm().id() + " nic nie zebrała;" + info);
        }
        else log("OK " + p.farm().id() + " zebrano " + count);
    }
}
