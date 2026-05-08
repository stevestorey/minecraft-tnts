package dev.stevestorey.charlottetnt;

import net.minecraft.client.renderer.entity.TntRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@Mod(value = CharlotteTnt.MODID, dist = Dist.CLIENT)
public class CharlotteTntClient {
    public CharlotteTntClient(IEventBus modEventBus, ModContainer container) {
        modEventBus.addListener(CharlotteTntClient::onRegisterRenderers);
    }

    private static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(CharlotteTnt.PRIMED_MEGA_TNT.get(), TntRenderer::new);
        event.registerEntityRenderer(CharlotteTnt.PRIMED_MANSION_TNT.get(), TntRenderer::new);
    }
}
