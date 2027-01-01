package pl.farmbuilder;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import pl.farmbuilder.net.Payloads;
import pl.farmbuilder.server.Builder;
import pl.farmbuilder.server.Harvester;

public class FarmBuilder implements ModInitializer {
    @Override
    public void onInitialize() {
        Payloads.register();
        // test uruchamiany tylko na serwerze budującym (zmienna FARMBUILDER_SELFTEST)
        if (System.getenv("FARMBUILDER_SELFTEST") != null) pl.farmbuilder.server.SelfTest.register();
        ServerTickEvents.END_SERVER_TICK.register(Harvester::tick);
        ServerPlayNetworking.registerGlobalReceiver(Payloads.Build.TYPE,
            (payload, context) -> Builder.build(context.player(), payload));
        ServerPlayNetworking.registerGlobalReceiver(Payloads.AskNearby.TYPE,
            (payload, context) -> Builder.sendNearby(context.player()));
        ServerPlayNetworking.registerGlobalReceiver(Payloads.AskSite.TYPE,
            (payload, context) -> Builder.sendSite(context.player(), payload.farm()));
    }
}
