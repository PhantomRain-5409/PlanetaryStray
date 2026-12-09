package com.ptr5409.planetary.client;

import com.ptr5409.planetary.PlanetaryStray;
import com.ptr5409.planetary.registry.ModBlocks;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

// 注册半透明云方块的客户端渲染层。
@Mod.EventBusSubscriber(modid = PlanetaryStray.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class PlanetIxClientSetup {
    private PlanetIxClientSetup() { }

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.AMMONIA_ICE_CLOUD.get(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.METHANE_ICE_CLOUD.get(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.HELIUM_ICE_CLOUD.get(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.HYDROGEN_ICE_CLOUD.get(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.BONE_FORM.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.SIEVE_FORM.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.VALVE_FORM.get(), RenderType.cutout());
        });
    }
}
