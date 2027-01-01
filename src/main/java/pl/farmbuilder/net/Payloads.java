package pl.farmbuilder.net;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public final class Payloads {
    private Payloads() {}

    private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> type(String path) {
        return new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("farmbuilder", path));
    }

    /** klient -> serwer: zbuduj */
    public record Build(String farm, int units, boolean merge) implements CustomPacketPayload {
        public static final Type<Build> TYPE = Payloads.type("build");
        public static final StreamCodec<RegistryFriendlyByteBuf, Build> CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, Build::farm,
            ByteBufCodecs.VAR_INT, Build::units,
            ByteBufCodecs.BOOL, Build::merge,
            Build::new);

        @Override
        public Type<Build> type() { return TYPE; }
    }

    /** klient -> serwer: jakie farmy stoją obok? */
    public record AskNearby(int dummy) implements CustomPacketPayload {
        public static final Type<AskNearby> TYPE = Payloads.type("ask_nearby");
        public static final StreamCodec<RegistryFriendlyByteBuf, AskNearby> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, AskNearby::dummy, AskNearby::new);

        @Override
        public Type<AskNearby> type() { return TYPE; }
    }

    /** serwer -> klient: "id=sztuki;id=sztuki" */
    public record Nearby(String data) implements CustomPacketPayload {
        public static final Type<Nearby> TYPE = Payloads.type("nearby");
        public static final StreamCodec<RegistryFriendlyByteBuf, Nearby> CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, Nearby::data, Nearby::new);

        @Override
        public Type<Nearby> type() { return TYPE; }
    }

    /** klient -> serwer: czy tu można postawić tę farmę? */
    public record AskSite(String farm) implements CustomPacketPayload {
        public static final Type<AskSite> TYPE = Payloads.type("ask_site");
        public static final StreamCodec<RegistryFriendlyByteBuf, AskSite> CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, AskSite::farm, AskSite::new);

        @Override
        public Type<AskSite> type() { return TYPE; }
    }

    public record SiteInfo(String farm, boolean ok, String text) implements CustomPacketPayload {
        public static final Type<SiteInfo> TYPE = Payloads.type("site_info");
        public static final StreamCodec<RegistryFriendlyByteBuf, SiteInfo> CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, SiteInfo::farm,
            ByteBufCodecs.BOOL, SiteInfo::ok,
            ByteBufCodecs.STRING_UTF8, SiteInfo::text,
            SiteInfo::new);

        @Override
        public Type<SiteInfo> type() { return TYPE; }
    }

    public static void register() {
        PayloadTypeRegistry.serverboundPlay().register(AskSite.TYPE, AskSite.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(SiteInfo.TYPE, SiteInfo.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(Build.TYPE, Build.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(AskNearby.TYPE, AskNearby.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(Nearby.TYPE, Nearby.CODEC);
    }
}
