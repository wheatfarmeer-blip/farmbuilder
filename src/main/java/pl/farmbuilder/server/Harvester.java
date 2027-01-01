package pl.farmbuilder.server;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Shearable;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import pl.farmbuilder.farm.Farm;
import pl.farmbuilder.farm.Farms;
import pl.farmbuilder.farm.Materials;
import pl.farmbuilder.farm.Pos;

/** Automatyczne zbieranie w farmach, których nie da się zautomatyzować samym redstone. */
public final class Harvester {
    private static final int INTERVAL = 100; // co 5 sekund
    private static final int PEN_LIMIT = 6;
    private static int ticks;

    private Harvester() {}

    public static void tick(MinecraftServer server) {
        if (++ticks < INTERVAL) return;
        ticks = 0;
        List<Store.Entry> entries = Store.load(server);
        for (ServerLevel level : server.getAllLevels()) {
            String dimension = level.dimension().identifier().toString();
            for (Store.Entry e : entries) {
                Farm farm = Farms.byId(e.farm);
                if (farm != null && e.dimension.equals(dimension)) run(level, farm, e);
            }
        }
    }

    private static BlockPos world(Store.Entry e, Pos p) {
        return new BlockPos(e.x, e.y, e.z)
            .offset(new BlockPos(p.x(), p.y(), p.z()).rotate(Rotation.valueOf(e.rotation)));
    }

    private static void run(ServerLevel level, Farm farm, Store.Entry e) {
        Map<Pos, String> blocks = farm.blocks(e.units);
        Container chest = null;
        for (Map.Entry<Pos, String> cell : blocks.entrySet()) {
            if (!cell.getValue().startsWith("minecraft:chest")) continue;
            BlockPos at = world(e, cell.getKey());
            if (level.isLoaded(at) && level.getBlockEntity(at) instanceof Container c) chest = c;
            break;
        }
        // brak skrzyni = farma rozebrana albo niezaładowana
        if (chest == null) return;

        if (has(chest, Items.LEAD)) gather(level, e, farm.id());

        if (farm.id().equals("pen") || farm.id().equals("wool") || farm.id().equals("cooked_chicken")) {
            pen(level, e, farm.id(), chest);
            return;
        }
        if (farm.id().equals("mobs")) {
            killMobs(level, e);
            return;
        }
        switch (farm.id()) {
            case "skeleton" -> { zone(level, e, chest, "minecraft:skeleton", 7, 7); return; }
            case "spider" -> { zone(level, e, chest, "minecraft:spider", 7, 7); return; }
            case "witch" -> { zone(level, e, chest, "minecraft:witch", 7, 7); return; }
            case "magma_cube" -> { zone(level, e, chest, "minecraft:magma_cube", 7, 7); return; }
            case "ghast" -> { zone(level, e, chest, "minecraft:ghast", 0, 40); return; }
            case "phantom" -> { zone(level, e, chest, "minecraft:phantom", 0, 32); return; }
            case "glow_squid" -> { zone(level, e, chest, "minecraft:glow_squid", 0, 16); return; }
            case "fish" -> { zone(level, e, chest, "minecraft:cod,minecraft:salmon", 0, 8); return; }
            case "hub" -> { hub(level, e, chest); return; }
            case "furnace" -> { furnaceXp(level, e, blocks); return; }
            case "cactus_xp" -> { cactusXp(level, e, chest); return; }
            case "dragon" -> { dragon(level, chest); return; }
            case "raid" -> { raid(level, e, chest); return; }
            case "blaze" -> { zone(level, e, chest, "minecraft:blaze", 4, 4); return; }
            case "wither_skeleton" -> { zone(level, e, chest, "minecraft:wither_skeleton", 7, 7); return; }
            case "creeper" -> { zone(level, e, chest, "minecraft:creeper", 7, 7); return; }
            case "hoglin" -> { zone(level, e, chest, "minecraft:hoglin", 7, 7); return; }
            case "guardian" -> { zone(level, e, chest, "minecraft:guardian", 0, 24); return; }
            case "drowned" -> { zone(level, e, chest, "minecraft:drowned", 0, 16); return; }
            case "squid" -> { zone(level, e, chest, "minecraft:squid", 0, 16); return; }
            case "snow" -> { snow(level, e, chest); return; }
            case "gold" -> { spawnFarm(level, e, chest, "minecraft:zombified_piglin", 15, 15, e.units); return; }
            case "slime" -> { spawnFarm(level, e, chest, "minecraft:slime", 16, 16, e.units); return; }
            case "enderman" -> { spawnFarm(level, e, chest, "minecraft:enderman", 15, 15, e.units); return; }
            case "iron" -> {
                for (int i = 0; i < e.units; i++) {
                    spawnFarm(level, new Offset(e, i * 40).entry, chest, "minecraft:iron_golem", 17, 17, 1);
                }
                return;
            }
            default -> { }
        }
        // te działają na redstone i lejkach
        if (farm.mergeable()) return;
        if (!hasFreeSlot(chest)) return;

        for (Map.Entry<Pos, String> cell : blocks.entrySet()) {
            BlockPos at = world(e, cell.getKey());
            if (!level.isLoaded(at)) continue;
            String expected = cell.getValue().split("\\[")[0];
            BlockState state = level.getBlockState(at);
            switch (expected) {
                case "minecraft:wheat", "minecraft:carrots", "minecraft:potatoes", "minecraft:beetroots" -> {
                    if (state.getBlock() instanceof CropBlock crop && crop.isMaxAge(state)) {
                        replant(level, at, state, crop.defaultBlockState(), expected, chest);
                    }
                    plantIfEmpty(level, at, cell.getValue(), chest);
                }
                case "minecraft:nether_wart" -> {
                    if (state.is(Blocks.NETHER_WART) && state.getValue(BlockStateProperties.AGE_3) == 3) {
                        replant(level, at, state, state.setValue(BlockStateProperties.AGE_3, 0), expected, chest);
                    }
                    plantIfEmpty(level, at, cell.getValue(), chest);
                }
                case "minecraft:cocoa" -> {
                    if (state.is(Blocks.COCOA) && state.getValue(BlockStateProperties.AGE_2) == 2) {
                        replant(level, at, state, state.setValue(BlockStateProperties.AGE_2, 0), expected, chest);
                    }
                }
                case "minecraft:sweet_berry_bush" -> {
                    if (state.is(Blocks.SWEET_BERRY_BUSH) && state.getValue(BlockStateProperties.AGE_3) == 3) {
                        level.setBlock(at, state.setValue(BlockStateProperties.AGE_3, 1), Block.UPDATE_ALL);
                        store(level, at, chest, new ItemStack(Items.SWEET_BERRIES, 2 + level.getRandom().nextInt(2)));
                    }
                }
                case "minecraft:cave_vines" -> {
                    BlockPos vine = at;
                    for (int i = 0; i < 3; i++, vine = vine.below()) {
                        BlockState s = level.getBlockState(vine);
                        if (s.hasProperty(BlockStateProperties.BERRIES) && s.getValue(BlockStateProperties.BERRIES)) {
                            level.setBlock(vine, s.setValue(BlockStateProperties.BERRIES, false), Block.UPDATE_ALL);
                            store(level, at, chest, new ItemStack(Items.GLOW_BERRIES));
                        }
                    }
                }
                case "minecraft:melon_stem", "minecraft:pumpkin_stem" -> {
                    for (BlockPos side : List.of(at.north(), at.south(), at.east(), at.west())) {
                        BlockState s = level.getBlockState(side);
                        if (s.is(Blocks.MELON) || s.is(Blocks.PUMPKIN)) harvest(level, side, s, chest);
                    }
                }
                case "minecraft:sugar_cane" -> {
                    for (int y = 2; y >= 1; y--) {
                        BlockState s = level.getBlockState(at.above(y));
                        if (s.is(Blocks.SUGAR_CANE)) harvest(level, at.above(y), s, chest);
                    }
                }
                case "minecraft:lava" -> {
                    // generatory: blok powstaje obok lawy (bruk z jednej strony, bazalt z drugiej)
                    if (farm.id().equals("cobble") || farm.id().equals("basalt")) {
                        int dx = farm.id().equals("cobble") ? -1 : 1;
                        Pos p = cell.getKey();
                        BlockPos spot = world(e, new Pos(p.x() + dx, p.y(), p.z()));
                        BlockState s = level.getBlockState(spot);
                        if (s.is(Blocks.COBBLESTONE) || s.is(Blocks.BASALT)) harvest(level, spot, s, chest);
                    }
                }
                case "minecraft:kelp" -> {
                    for (int y = 2; y >= 1; y--) {
                        BlockState s = level.getBlockState(at.above(y));
                        if (s.is(Blocks.KELP) || s.is(Blocks.KELP_PLANT)) {
                            level.setBlock(at.above(y), Blocks.WATER.defaultBlockState(), Block.UPDATE_ALL);
                            store(level, at, chest, new ItemStack(Items.KELP));
                        }
                    }
                }
                case "minecraft:cauldron" -> {
                    if (farm.id().equals("obsidian")) {
                        if (state.is(Blocks.LAVA_CAULDRON)) {
                            level.setBlock(at, Blocks.CAULDRON.defaultBlockState(), Block.UPDATE_ALL);
                            store(level, at, chest, new ItemStack(Items.OBSIDIAN));
                        }
                    } else if (state.is(Blocks.LAVA_CAULDRON) && take(chest, Items.BUCKET)) {
                        level.setBlock(at, Blocks.CAULDRON.defaultBlockState(), Block.UPDATE_ALL);
                        store(level, at, chest, new ItemStack(Items.LAVA_BUCKET));
                    }
                }
                case "minecraft:beehive" -> {
                    if (state.is(Blocks.BEEHIVE) && state.getValue(BlockStateProperties.LEVEL_HONEY) >= 5
                            && has(chest, Items.SHEARS)) {
                        level.setBlock(at, state.setValue(BlockStateProperties.LEVEL_HONEY, 0), Block.UPDATE_ALL);
                        store(level, at, chest, new ItemStack(Items.HONEYCOMB, 3));
                    }
                }
                default -> {
                    if (expected.endsWith("_sapling") || expected.endsWith("_propagule")) {
                        if (isTrunk(state)) fell(level, at, chest);
                        plantIfEmpty(level, at, cell.getValue(), chest);
                    }
                }
            }
        }
    }

    private static Item seed(String block) {
        return BuiltInRegistries.ITEM.getValue(Identifier.parse(Materials.itemFor(block)));
    }

    /** Zbiera dojrzałą roślinę; jedno nasiono z dropu idzie na ponowne sadzenie. */
    private static void replant(ServerLevel level, BlockPos at, BlockState ripe, BlockState young,
                                String block, Container chest) {
        List<ItemStack> drops = Block.getDrops(ripe, level, at, null, null, ItemStack.EMPTY);
        Item seed = seed(block);
        for (ItemStack drop : drops) {
            if (drop.is(seed)) {
                drop.shrink(1);
                break;
            }
        }
        level.setBlock(at, young, Block.UPDATE_ALL);
        for (ItemStack drop : drops) store(level, at, chest, drop);
    }

    private static void plantIfEmpty(ServerLevel level, BlockPos at, String expected, Container chest) {
        if (!level.getBlockState(at).isAir()) return;
        String block = expected.split("\\[")[0];
        BlockState plant = BuiltInRegistries.BLOCK.getValue(Identifier.parse(block)).defaultBlockState();
        if (plant.canSurvive(level, at) && take(chest, seed(block))) level.setBlock(at, plant, Block.UPDATE_ALL);
    }

    private static void harvest(ServerLevel level, BlockPos at, BlockState state, Container chest) {
        List<ItemStack> drops = Block.getDrops(state, level, at, null, null, ItemStack.EMPTY);
        // bazalt i bruk bez kilofa nie dają dropu w tabeli łupów
        if (state.is(Blocks.COBBLESTONE) || state.is(Blocks.BASALT)) drops = List.of(new ItemStack(state.getBlock()));
        level.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        for (ItemStack drop : drops) store(level, at, chest, drop);
    }

    private static boolean isTrunk(BlockState state) {
        return state.is(BlockTags.LOGS) || state.is(Blocks.MANGROVE_ROOTS);
    }

    /** Ścina drzewo. Rusza tylko pnie z naturalnymi liśćmi, żeby nie rozebrać budynku. */
    private static void fell(ServerLevel level, BlockPos start, Container chest) {
        Deque<BlockPos> queue = new ArrayDeque<>(List.of(start));
        Set<BlockPos> seen = new HashSet<>(queue);
        List<BlockPos> tree = new ArrayList<>();
        boolean natural = false;
        while (!queue.isEmpty() && tree.size() < 600) {
            BlockPos at = queue.poll();
            BlockState state = level.getBlockState(at);
            boolean leaf = state.is(BlockTags.LEAVES) && state.hasProperty(BlockStateProperties.PERSISTENT)
                && !state.getValue(BlockStateProperties.PERSISTENT);
            if (!leaf && !isTrunk(state)) continue;
            natural |= leaf;
            tree.add(at);
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        BlockPos next = at.offset(dx, dy, dz);
                        if (next.getY() < start.getY() || Math.abs(next.getX() - start.getX()) > 5
                            || Math.abs(next.getZ() - start.getZ()) > 5) continue;
                        if (seen.add(next)) queue.add(next);
                    }
                }
            }
        }
        if (!natural) return;
        for (BlockPos at : tree) harvest(level, at, level.getBlockState(at), chest);
    }

    private static void pen(ServerLevel level, Store.Entry e, String id, Container chest) {
        for (int i = 0; i < e.units; i++) {
            BlockPos a = world(e, new Pos(i * 8 + 1, 0, 1));
            BlockPos b = world(e, new Pos(i * 8 + 5, 0, 5));
            if (!level.isLoaded(a) || !level.isLoaded(b)) continue;
            AABB box = new AABB(a).minmax(new AABB(b)).expandTowards(0, 2, 0);

            for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, box)) {
                ItemStack rest = insert(chest, item.getItem().copy());
                if (rest.isEmpty()) item.discard();
                else item.setItem(rest);
            }

            List<Animal> animals = level.getEntitiesOfClass(Animal.class, box);
            if (id.equals("wool") && has(chest, Items.SHEARS)) {
                for (Animal animal : animals) {
                    if (animal instanceof Shearable sheep && sheep.readyForShearing()) {
                        sheep.shear(level, SoundSource.BLOCKS, new ItemStack(Items.SHEARS));
                    }
                }
            }
            List<Animal> adults = animals.stream().filter(x -> !x.isBaby()).toList();
            if (adults.size() > PEN_LIMIT) {
                for (Animal animal : adults.subList(PEN_LIMIT, adults.size())) {
                    if (id.equals("cooked_chicken")) animal.igniteForSeconds(5.0F); // płonąca kura upuszcza pieczone mięso
                    animal.hurtServer(level, level.damageSources().genericKill(), 1000.0F);
                }
            } else if (animals.size() <= PEN_LIMIT) {
                for (Animal animal : adults) {
                    if (animal.getAge() != 0 || !animal.canFallInLove()) continue;
                    for (int slot = 0; slot < chest.getContainerSize(); slot++) {
                        ItemStack food = chest.getItem(slot);
                        if (food.isEmpty() || !animal.isFood(food)) continue;
                        food.shrink(1);
                        chest.setChanged();
                        animal.setInLove(null);
                        break;
                    }
                }
            }
        }
    }

    /** Przywołuje smoka z kryształów ze skrzyni, zabija go i oddaje XP graczowi. */
    private static void dragon(ServerLevel level, Container chest) {
        var fight = level.getDragonFight();
        if (fight == null || !fight.hasPreviouslyKilledDragon()) return;
        ServerPlayer owner = null;
        for (ServerPlayer player : level.players()) {
            BlockPos p = player.blockPosition();
            if (!player.isSpectator() && p.getX() * (long) p.getX() + p.getZ() * (long) p.getZ() <= 150 * 150) {
                owner = player;
                break;
            }
        }
        if (owner == null) return;

        AABB island = new AABB(-150, 0, -150, 150, 200, 150);
        for (ExperienceOrb orb : level.getEntitiesOfClass(ExperienceOrb.class, island)) {
            owner.giveExperiencePoints(orb.getValue());
            orb.discard();
        }

        var dragons = level.getDragons();
        if (!dragons.isEmpty()) {
            // zwykła śmierć (z animacją), dzięki czemu gra wypuszcza XP
            for (var dragon : dragons) if (dragon.getHealth() > 0) dragon.setHealth(0);
            return;
        }

        // cztery krawędzie bedrockowej ramy portalu wyjściowego
        int[][] sides = {{3, 0}, {-3, 0}, {0, 3}, {0, -3}};
        List<BlockPos> spots = new ArrayList<>();
        for (int[] side : sides) {
            for (int y = 120; y > 30; y--) {
                BlockPos at = new BlockPos(side[0], y, side[1]);
                if (level.getBlockState(at).is(Blocks.BEDROCK)) {
                    spots.add(at.above());
                    break;
                }
            }
        }
        if (spots.size() != 4) return;
        // kryształy już stoją: trwa przywoływanie
        if (spots.stream().anyMatch(s -> !level.getEntitiesOfClass(EndCrystal.class, new AABB(s)).isEmpty())) return;

        int crystals = 0;
        for (int i = 0; i < chest.getContainerSize(); i++) {
            if (chest.getItem(i).is(Items.END_CRYSTAL)) crystals += chest.getItem(i).getCount();
        }
        if (crystals < 4) return;
        for (BlockPos spot : spots) {
            take(chest, Items.END_CRYSTAL);
            EndCrystal crystal = new EndCrystal(level, spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5);
            crystal.setShowBottom(false);
            level.addFreshEntity(crystal);
        }
        fight.tryRespawn();
    }

    private static final Set<String> RAIDERS = Set.of("minecraft:pillager", "minecraft:vindicator",
        "minecraft:evoker", "minecraft:ravager", "minecraft:witch", "minecraft:vex", "minecraft:illusioner");

    private static final Set<Item> RAID_LOOT = Set.of(Items.TOTEM_OF_UNDYING, Items.EMERALD, Items.ARROW,
        Items.CROSSBOW, Items.OMINOUS_BOTTLE, Items.SADDLE, Items.REDSTONE, Items.GLOWSTONE_DUST,
        Items.GUNPOWDER, Items.SUGAR, Items.GLASS_BOTTLE, Items.STICK, Items.SPIDER_EYE);

    /** Zaczyna rajd butelką ze skrzyni, zabija najeźdźców i zbiera łupy. */
    private static void raid(ServerLevel level, Store.Entry e, Container chest) {
        BlockPos center = world(e, new Pos(2, 1, 2));
        ServerPlayer owner = null;
        for (ServerPlayer player : level.players()) {
            if (!player.isSpectator() && player.blockPosition().distSqr(center) <= 48 * 48) {
                owner = player;
                break;
            }
        }
        if (owner == null || !hasFreeSlot(chest)) return;

        AABB area = new AABB(center).inflate(112, 64, 112);
        boolean fighting = false;
        for (Mob mob : level.getEntitiesOfClass(Mob.class, area)) {
            if (RAIDERS.contains(BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).toString())) {
                mob.hurtServer(level, level.damageSources().playerAttack(owner), 10000.0F);
                fighting = true;
            }
        }
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, area)) {
            if (!RAID_LOOT.contains(item.getItem().getItem())) continue;
            ItemStack rest = insert(chest, item.getItem().copy());
            if (rest.isEmpty()) item.discard();
            else item.setItem(rest);
        }
        for (ExperienceOrb orb : level.getEntitiesOfClass(ExperienceOrb.class, area)) {
            owner.giveExperiencePoints(orb.getValue());
            orb.discard();
        }

        if (!fighting && level.getRaidAt(center) == null
                && !owner.hasEffect(MobEffects.BAD_OMEN) && !owner.hasEffect(MobEffects.RAID_OMEN)
                && take(chest, Items.OMINOUS_BOTTLE)) {
            owner.addEffect(new MobEffectInstance(MobEffects.BAD_OMEN, 120000));
        }
    }

    /** Zabija dany rodzaj mobów w obszarze wokół punktu (offset, offset) farmy i zbiera łupy. */
    private static void zone(ServerLevel level, Store.Entry e, Container chest, String type,
                             int offset, int radius) {
        BlockPos center = world(e, new Pos(offset, 1, offset));
        if (!level.isLoaded(center) || !hasFreeSlot(chest)) return;
        ServerPlayer owner = null;
        for (ServerPlayer player : level.players()) {
            if (!player.isSpectator() && player.blockPosition().distSqr(center) <= 128 * 128) {
                owner = player;
                break;
            }
        }
        if (owner == null) return;

        AABB box = new AABB(center).inflate(radius, radius == 4 || radius == 7 ? 3 : radius, radius);
        for (Mob mob : level.getEntitiesOfClass(Mob.class, box)) {
            if (Set.of(type.split(",")).contains(BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).toString())) {
                mob.hurtServer(level, level.damageSources().playerAttack(owner), 10000.0F);
            }
        }
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, box)) {
            ItemStack rest = insert(chest, item.getItem().copy());
            if (rest.isEmpty()) item.discard();
            else item.setItem(rest);
        }
        for (ExperienceOrb orb : level.getEntitiesOfClass(ExperienceOrb.class, box)) {
            owner.giveExperiencePoints(orb.getValue());
            orb.discard();
        }
    }

    private static void snow(ServerLevel level, Store.Entry e, Container chest) {
        for (int x = 1; x <= 3; x++) {
            for (int z = 1; z <= 3; z++) {
                BlockPos at = world(e, new Pos(x, 1, z));
                if (!level.isLoaded(at) || !level.getBlockState(at).is(Blocks.SNOW) || !hasFreeSlot(chest)) continue;
                level.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                store(level, at, chest, new ItemStack(Items.SNOWBALL));
            }
        }
    }

    /** Kaktusy ze skrzyń pięter do piecy, barwnik do skrzyni, XP do kolumny przy graczu. */
    private static void cactusXp(ServerLevel level, Store.Entry e, Container fuelChest) {
        Container output = container(level, world(e, new Pos(-1, 1, 6)));
        if (output == null) return;
        BlockPos spot = world(e, new Pos(-4, 7, 5));
        BlockPos bottom = world(e, new Pos(-4, 1, 6));
        ServerPlayer collector = null;
        for (ServerPlayer player : level.players()) {
            if (!player.isSpectator() && player.blockPosition().distSqr(spot) <= 4) {
                collector = player;
                break;
            }
        }

        for (int x = 0; x < 4; x++) {
            BlockPos at = world(e, new Pos(x, 1, 6));
            if (!level.isLoaded(at)
                    || !(level.getBlockEntity(at) instanceof AbstractFurnaceBlockEntity furnace)) continue;

            ItemStack done = furnace.getItem(2);
            if (!done.isEmpty()) furnace.setItem(2, insert(output, done.copy()));

            // paliwo: po jednej sztuce, gdy slot pusty
            if (furnace.getItem(1).isEmpty()) {
                if (take(fuelChest, Items.COAL)) furnace.setItem(1, new ItemStack(Items.COAL));
                else if (take(fuelChest, Items.CHARCOAL)) furnace.setItem(1, new ItemStack(Items.CHARCOAL));
            }

            if (furnace.getItem(0).getCount() < 8) {
                for (int layer = 0; layer < e.units * 2; layer++) {
                    Container source = container(level, world(e, new Pos(-1, layer * 4, 1)));
                    if (source == null || !take(source, Items.CACTUS)) continue;
                    ItemStack input = furnace.getItem(0);
                    if (input.isEmpty()) furnace.setItem(0, new ItemStack(Items.CACTUS));
                    else input.grow(1);
                    break;
                }
            }
            furnace.setChanged();

            if (collector != null) furnace.awardUsedRecipesAndPopExperience(collector);
        }

        if (collector != null) {
            // kule XP pojawiają się przy graczu: przenosimy je na dno kolumny, żeby wypłynęły
            for (ExperienceOrb orb : level.getEntitiesOfClass(ExperienceOrb.class,
                    collector.getBoundingBox().inflate(1.5))) {
                orb.setPos(bottom.getX() + 0.5, bottom.getY() + 0.2, bottom.getZ() + 0.5);
            }
        }
    }

    private static Container container(ServerLevel level, BlockPos at) {
        return level.isLoaded(at) && level.getBlockEntity(at) instanceof Container c ? c : null;
    }

    private static void furnaceXp(ServerLevel level, Store.Entry e, Map<Pos, String> blocks) {
        for (Map.Entry<Pos, String> cell : blocks.entrySet()) {
            if (!cell.getValue().startsWith("minecraft:furnace")) continue;
            BlockPos at = world(e, cell.getKey());
            if (!level.isLoaded(at) || !(level.getBlockEntity(at) instanceof AbstractFurnaceBlockEntity furnace)) continue;
            for (ServerPlayer player : level.players()) {
                if (player.isSpectator() || player.blockPosition().distSqr(at) > 32 * 32) continue;
                furnace.awardUsedRecipesAndPopExperience(player);
                break;
            }
        }
    }

    /** Rzeczy, które farma zużywa i które magazyn ma jej dostarczać. */
    private static List<Item> supplies(String farm) {
        return switch (farm) {
            case "pen" -> List.of(Items.WHEAT, Items.CARROT, Items.LEAD);
            case "wool" -> List.of(Items.SHEARS, Items.WHEAT, Items.LEAD);
            case "cooked_chicken" -> List.of(Items.WHEAT_SEEDS, Items.LEAD);
            case "eggs", "iron" -> List.of(Items.LEAD);
            case "honey" -> List.of(Items.SHEARS, Items.LEAD);
            case "lava" -> List.of(Items.BUCKET);
            case "dragon" -> List.of(Items.END_CRYSTAL);
            case "raid" -> List.of(Items.OMINOUS_BOTTLE, Items.LEAD);
            case "cactus_xp" -> List.of(Items.COAL, Items.CHARCOAL);
            default -> List.of();
        };
    }

    /** Znosi łupy z załadowanych farm do skrzyń magazynu i uzupełnia ich zapasy. */
    private static void hub(ServerLevel level, Store.Entry hub, Container stock) {
        List<Container> storage = new ArrayList<>();
        for (int x = 2; x <= 6; x += 2) {
            Container c = container(level, world(hub, new Pos(x, 0, 0)));
            if (c != null) storage.add(c);
        }
        String dimension = level.dimension().identifier().toString();
        for (Store.Entry e : Store.load(level.getServer())) {
            Farm farm = Farms.byId(e.farm);
            if (farm == null || farm.id().equals("hub") || !e.dimension.equals(dimension)) continue;
            Map<Pos, String> blocks = farm.blocks(e.units);
            Container source = null;
            for (Map.Entry<Pos, String> cell : blocks.entrySet()) {
                if (!cell.getValue().startsWith("minecraft:chest")) continue;
                source = container(level, world(e, cell.getKey()));
                break;
            }
            if (source == null) continue;

            for (Item item : supplies(farm.id())) {
                int wanted = item == Items.END_CRYSTAL ? 4 : 1;
                for (int i = 0; i < wanted && !has(source, item) && take(stock, item); i++) {
                    insert(source, new ItemStack(item));
                }
            }

            // w skrzyni farmy zostaje to, czego sama potrzebuje (do 64 sztuk każdego)
            Set<Item> keep = new HashSet<>(supplies(farm.id()));
            for (String state : blocks.values()) keep.add(seed(state.split("\\[")[0]));
            if (farm.id().equals("cactus_xp")) {
                source = container(level, world(e, new Pos(-1, 1, 6))); // skrzynia z barwnikiem
                if (source == null) continue;
            }
            Map<Item, Integer> kept = new java.util.HashMap<>();
            for (int slot = 0; slot < source.getContainerSize(); slot++) {
                ItemStack stack = source.getItem(slot);
                if (stack.isEmpty()) continue;
                if (keep.contains(stack.getItem())) {
                    int already = kept.merge(stack.getItem(), stack.getCount(), Integer::sum) - stack.getCount();
                    if (already < 64) continue;
                }
                ItemStack rest = stack.copy();
                for (Container target : storage) {
                    if (rest.isEmpty()) break;
                    rest = insert(target, rest);
                }
                source.setItem(slot, rest);
                source.setChanged();
            }
        }
    }

    /** Ze smyczą w skrzyni: przenosi do farmy brakujące zwierzę lub villagera z okolicy (po jednym na cykl). */
    private static void gather(ServerLevel level, Store.Entry e, String farm) {
        Pos inside;
        String types;
        int wanted;
        switch (farm) {
            case "pen" -> { inside = new Pos(3, 0, 3); types = "minecraft:cow,minecraft:sheep,minecraft:pig"; wanted = 4; }
            case "wool" -> { inside = new Pos(3, 0, 3); types = "minecraft:sheep"; wanted = 4; }
            case "cooked_chicken" -> { inside = new Pos(3, 0, 3); types = "minecraft:chicken"; wanted = 4; }
            case "eggs" -> { inside = new Pos(1, 1, 1); types = "minecraft:chicken"; wanted = 6; }
            case "honey" -> { inside = new Pos(0, 2, 1); types = "minecraft:bee"; wanted = 2; }
            case "iron" -> { inside = new Pos(8, 1, 9); types = "minecraft:villager"; wanted = 5; }
            case "raid" -> { inside = new Pos(2, 1, 3); types = "minecraft:villager"; wanted = 1; }
            default -> { return; }
        }
        BlockPos target = world(e, inside);
        if (!level.isLoaded(target)) return;
        Set<String> wantedTypes = Set.of(types.split(","));
        List<Mob> around = level.getEntitiesOfClass(Mob.class, new AABB(target).inflate(48, 16, 48)).stream()
            .filter(m -> wantedTypes.contains(BuiltInRegistries.ENTITY_TYPE.getKey(m.getType()).toString()))
            .toList();
        if (around.stream().filter(m -> m.blockPosition().distSqr(target) <= 9).count() >= wanted) return;

        List<Store.Entry> farms = Store.load(level.getServer());
        String dimension = level.dimension().identifier().toString();
        for (Mob mob : around) {
            // nie ruszamy nazwanych, na smyczy ani stojących już przy którejś farmie
            boolean taken = mob.hasCustomName() || mob.isLeashed() || farms.stream().anyMatch(o ->
                o.dimension.equals(dimension) && mob.blockPosition().distSqr(new BlockPos(o.x, o.y, o.z)) <= 100);
            if (taken) continue;
            mob.teleportTo(target.getX() + 0.5, target.getY(), target.getZ() + 0.5);
            return;
        }
    }

    /** Kopia wpisu przesunięta o dx w układzie farmy. */
    private static final class Offset {
        final Store.Entry entry = new Store.Entry();

        Offset(Store.Entry e, int dx) {
            BlockPos at = world(e, new Pos(dx, 0, 0));
            entry.x = at.getX();
            entry.y = at.getY();
            entry.z = at.getZ();
            entry.rotation = e.rotation;
            entry.units = 1;
        }
    }

    /** Zabija wskazane moby na platformach, łupy daje do skrzyni, a XP graczowi w pobliżu. */
    private static void spawnFarm(ServerLevel level, Store.Entry e, Container chest, String type,
                                  int sizeX, int sizeZ, int layers) {
        BlockPos a = world(e, new Pos(0, 0, 0));
        BlockPos b = world(e, new Pos(sizeX - 1, (layers - 1) * 4 + 3, sizeZ - 1));
        if (!level.isLoaded(a) || !level.isLoaded(b)) return;
        AABB box = new AABB(a).minmax(new AABB(b));
        ServerPlayer owner = null;
        for (ServerPlayer player : level.players()) {
            if (!player.isSpectator() && player.blockPosition().distSqr(a) <= 128 * 128) {
                owner = player;
                break;
            }
        }
        if (owner == null || !hasFreeSlot(chest)) return;

        for (Mob mob : level.getEntitiesOfClass(Mob.class, box)) {
            if (BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).toString().equals(type)) {
                mob.hurtServer(level, level.damageSources().playerAttack(owner), 10000.0F);
            }
        }
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, box)) {
            ItemStack rest = insert(chest, item.getItem().copy());
            if (rest.isEmpty()) item.discard();
            else item.setItem(rest);
        }
        for (ExperienceOrb orb : level.getEntitiesOfClass(ExperienceOrb.class, box)) {
            owner.giveExperiencePoints(orb.getValue());
            orb.discard();
        }
    }

    /** Dobija moby w szybie, gdy gracz stoi przy farmie, więc XP trafia do niego. */
    private static void killMobs(ServerLevel level, Store.Entry e) {
        for (int i = 0; i < e.units; i++) {
            BlockPos bottom = world(e, new Pos(i * 19 + 7, 1, 7));
            if (!level.isLoaded(bottom)) continue;
            for (ServerPlayer player : level.players()) {
                if (player.isSpectator() || player.blockPosition().distSqr(bottom) > 128 * 128) continue;
                for (Monster monster : level.getEntitiesOfClass(Monster.class, new AABB(bottom).inflate(0, 1, 0))) {
                    monster.hurtServer(level, level.damageSources().playerAttack(player), 1000.0F);
                }
                break;
            }
        }
    }

    private static boolean hasFreeSlot(Container chest) {
        for (int i = 0; i < chest.getContainerSize(); i++) if (chest.getItem(i).isEmpty()) return true;
        return false;
    }

    private static boolean has(Container chest, Item item) {
        for (int i = 0; i < chest.getContainerSize(); i++) if (chest.getItem(i).is(item)) return true;
        return false;
    }

    private static boolean take(Container chest, Item item) {
        for (int i = 0; i < chest.getContainerSize(); i++) {
            ItemStack stack = chest.getItem(i);
            if (stack.is(item)) {
                stack.shrink(1);
                chest.setChanged();
                return true;
            }
        }
        return false;
    }

    private static ItemStack insert(Container chest, ItemStack stack) {
        for (int i = 0; i < chest.getContainerSize() && !stack.isEmpty(); i++) {
            ItemStack slot = chest.getItem(i);
            if (slot.isEmpty()) {
                chest.setItem(i, stack.copy());
                stack.setCount(0);
            } else if (ItemStack.isSameItemSameComponents(slot, stack)) {
                int moved = Math.min(stack.getCount(), slot.getMaxStackSize() - slot.getCount());
                slot.grow(moved);
                stack.shrink(moved);
            }
        }
        chest.setChanged();
        return stack;
    }

    /** Do skrzyni, a nadmiar na ziemię. */
    private static void store(ServerLevel level, BlockPos at, Container chest, ItemStack stack) {
        if (stack.isEmpty()) return;
        ItemStack rest = insert(chest, stack);
        if (!rest.isEmpty()) Block.popResource(level, at, rest);
    }
}
