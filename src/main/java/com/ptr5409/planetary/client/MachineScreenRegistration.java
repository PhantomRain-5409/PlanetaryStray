package com.ptr5409.planetary.client;

import com.ptr5409.planetary.PlanetaryStray;
import com.ptr5409.planetary.registry.ModMenus;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

// 客户端为共享工业菜单注册静态简易 GUI。
@Mod.EventBusSubscriber(modid = PlanetaryStray.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class MachineScreenRegistration {
    private MachineScreenRegistration() {
    }

    @SubscribeEvent
    public static void register(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(ModMenus.MACHINE.get(), MachineScreen::new);
            MenuScreens.register(ModMenus.ANALYZER.get(), AnalyzerScreen::new);
        });
    }
}
