package com.ptr5409.planetary.registry;

import com.ptr5409.planetary.PlanetaryStray;
import com.ptr5409.planetary.machine.AnalyzerMenu;
import com.ptr5409.planetary.machine.MachineMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

// 注册供所有工业机器共享的简易菜单类型。
public final class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(ForgeRegistries.MENU_TYPES, PlanetaryStray.MOD_ID);
    public static final RegistryObject<MenuType<MachineMenu>> MACHINE = MENUS.register("machine",
            () -> IForgeMenuType.create(MachineMenu::new));
    public static final RegistryObject<MenuType<AnalyzerMenu>> ANALYZER = MENUS.register("analyzer",
            () -> IForgeMenuType.create(AnalyzerMenu::new));

    private ModMenus() {
    }
}
