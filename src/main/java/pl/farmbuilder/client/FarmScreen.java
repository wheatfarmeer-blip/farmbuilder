package pl.farmbuilder.client;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import pl.farmbuilder.farm.Category;
import pl.farmbuilder.farm.Farm;
import pl.farmbuilder.farm.Farms;
import pl.farmbuilder.farm.Level;
import pl.farmbuilder.farm.Materials;
import pl.farmbuilder.net.Payloads;

public class FarmScreen extends Screen {
    static final Map<String, Integer> nearby = new HashMap<>();
    private static FarmScreen open;
    private Payloads.SiteInfo site;

    // static: filtry zostają po zamknięciu okna
    private static int group; // 0 = wszystkie, potem kategorie
    private static Level filter;
    private static boolean onlyReady;
    private static String query = "";

    private Farm selected;
    private int units = 1;
    private boolean merge = true;
    private int page;
    private boolean typing;

    public FarmScreen() {
        super(Component.literal("Farm Builder"));
    }

    static void receiveSite(Payloads.SiteInfo info) {
        if (open == null) return;
        open.site = info;
        open.rebuildWidgets();
    }

    static void receiveNearby(String data) {
        nearby.clear();
        for (String part : data.split(";")) {
            String[] kv = part.split("=");
            if (kv.length == 2) nearby.put(kv[0], Integer.parseInt(kv[1]));
        }
        if (open != null) open.rebuildWidgets();
    }

    @Override
    protected void init() {
        open = this;
        int left = width / 2 - 8;
        List<String> groups = new ArrayList<>();
        groups.add("Wszystkie");
        for (Category c : Category.values()) groups.add(c.label);
        group = Math.min(group, groups.size() - 1);

        button("<", 5, 4, 20, () -> { group = (group + groups.size() - 1) % groups.size(); page = 0; });
        button(groups.get(group), 27, 4, left - 44, () -> { group = (group + 1) % groups.size(); page = 0; });
        button(">", left - 15, 4, 20, () -> { group = (group + 1) % groups.size(); page = 0; });

        EditBox search = new EditBox(font, 5, 26, left, 20, Component.literal("Szukaj"));
        search.setMaxLength(30);
        search.setValue(query);
        search.setHint(Component.literal("Szukaj..."));
        search.setResponder(value -> {
            if (value.equals(query)) return;
            query = value;
            page = 0;
            typing = true;
            rebuildWidgets();
        });
        addRenderableWidget(search);
        if (typing) {
            setFocused(search);
            typing = false;
        }

        int third = left / 3;
        button(filter == null ? "Poziom" : filter.label, 5, 48, third - 1, () -> {
            filter = filter == null ? Level.SIMPLE
                : filter == Level.ADVANCED ? null : Level.values()[filter.ordinal() + 1];
            page = 0;
        });
        button(onlyReady ? "[x] Mam" : "[ ] Mam", 5 + third, 48, left - third, () -> { onlyReady = !onlyReady; page = 0; });

        String needle = query.toLowerCase(Locale.ROOT).trim();
        List<Farm> list = Farms.ALL.stream()
            .filter(f -> group == 0 || f.category() == Category.values()[group - 1])
            .filter(f -> filter == null || f.level() == filter)
            .filter(f -> needle.isEmpty() || f.name().toLowerCase(Locale.ROOT).contains(needle))
            .filter(f -> !onlyReady || canBuild(f))
            .sorted(Comparator.comparing(Farm::category).thenComparing(Farm::level))
            .toList();

        int perPage = Math.max(1, (height - 96) / 22);
        int pages = Math.max(1, (list.size() + perPage - 1) / perPage);
        page = Math.min(page, pages - 1);
        for (int i = 0; i < perPage && page * perPage + i < list.size(); i++) {
            Farm f = list.get(page * perPage + i);
            button((f == selected ? "> " : "") + f.name(), 5, 72 + i * 22, left, () -> {
                selected = f;
                units = 1;
                merge = true;
                site = null;
                if (ClientPlayNetworking.canSend(Payloads.AskSite.TYPE)) {
                    ClientPlayNetworking.send(new Payloads.AskSite(f.id()));
                }
            });
        }
        if (list.isEmpty()) text(Component.literal("Brak farm dla tych filtrów"), 5, 76, left);
        if (pages > 1) {
            button("Strona " + (page + 1) + "/" + pages, 5, height - 22, left, () -> page = (page + 1) % pages);
        }

        if (selected != null) details(width / 2 + 3, left);
    }

    private boolean canBuild(Farm f) {
        if (minecraft.player.hasInfiniteMaterials()) return true;
        return Materials.count(f.blocks(1).values()).entrySet().stream().allMatch(n ->
            count(BuiltInRegistries.ITEM.getValue(Identifier.parse(n.getKey()))) >= n.getValue());
    }

    private void details(int x, int w) {
        Farm f = selected;
        text(Component.literal(f.level().label).withStyle(ChatFormatting.YELLOW), x, 27, w);
        text(Component.literal(f.note()).withStyle(ChatFormatting.GRAY), x, 39, w);

        Integer existing = nearby.get(f.id());
        boolean merging = existing != null && merge;
        Map<String, Integer> need = Materials.count((merging
            ? Materials.added(f.blocks(existing), f.blocks(existing + units))
            : f.blocks(units)).values());

        boolean creative = minecraft.player.hasInfiniteMaterials();
        boolean enough = true;
        int y = 51;
        for (Map.Entry<String, Integer> n : need.entrySet()) {
            Item item = BuiltInRegistries.ITEM.getValue(Identifier.parse(n.getKey()));
            int have = count(item);
            boolean ok = creative || have >= n.getValue();
            enough &= ok;
            text(Component.literal(new ItemStack(item).getHoverName().getString() + ": " + have + "/" + n.getValue())
                .withStyle(ok ? ChatFormatting.GREEN : ChatFormatting.RED), x, y, w);
            y += 10;
        }

        boolean siteOk = true;
        if (site != null && site.farm().equals(f.id()) && !site.text().isEmpty()) {
            siteOk = site.ok();
            // łamanie dłuższego komunikatu na linie
            StringBuilder line = new StringBuilder();
            for (String word : site.text().split(" ")) {
                if (line.length() > 0 && font.width(line + " " + word) > w) {
                    text(Component.literal(line.toString()).withStyle(siteOk ? ChatFormatting.GREEN : ChatFormatting.RED), x, y, w);
                    y += 10;
                    line.setLength(0);
                }
                if (line.length() > 0) line.append(' ');
                line.append(word);
            }
            text(Component.literal(line.toString()).withStyle(siteOk ? ChatFormatting.GREEN : ChatFormatting.RED), x, y, w);
        }

        button("Sztuki: " + units, x, height - 68, w, () -> units = units % Farm.MAX_UNITS + 1);
        if (existing != null) {
            text(Component.literal("Obok stoi taka farma!").withStyle(ChatFormatting.AQUA), x, height - 80, w);
            button(merge ? "Połącz z nią: TAK" : "Połącz z nią: NIE", x, height - 46, w, () -> merge = !merge);
        }

        boolean server = ClientPlayNetworking.canSend(Payloads.Build.TYPE);
        Button build = Button.builder(
                Component.literal(!server ? "Serwer nie ma moda" : !siteOk ? "Złe miejsce" : enough ? "ZBUDUJ" : "Brakuje przedmiotów"),
                b -> {
                    ClientPlayNetworking.send(new Payloads.Build(f.id(), units, merging));
                    onClose();
                })
            .bounds(x, height - 24, w, 20).build();
        build.active = server && enough && siteOk;
        addRenderableWidget(build);
    }

    private void button(String label, int x, int y, int w, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(label), b -> {
            action.run();
            if (open == this) rebuildWidgets();
        }).bounds(x, y, w, 20).build());
    }

    private void text(Component component, int x, int y, int w) {
        addRenderableWidget(new StringWidget(x, y, w, 10, component, font));
    }

    private int count(Item item) {
        Inventory inventory = minecraft.player.getInventory();
        int total = 0;
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.is(item)) total += stack.getCount();
        }
        return total;
    }

    @Override
    public void removed() {
        open = null;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
