package com.ptr5409.planetary.registry;

import com.ptr5409.planetary.PlanetaryStray;
import net.minecraft.world.item.BlockItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

// 创造模式物品栏按方块、材料占位物品集中展示。
public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, PlanetaryStray.MOD_ID);

    public static final RegistryObject<CreativeModeTab> MAIN = TABS.register("main", () ->
            CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.planetary_stray"))
                    .icon(() -> new ItemStack(ModBlocks.MOON_REGOLITH.get()))
                    .displayItems((parameters, output) -> {
                        ModBlocks.BLOCKS.getEntries().forEach(block -> output.accept(block.get()));
                        ModItems.ITEMS.getEntries().stream()
                                .filter(item -> !(item.get() instanceof BlockItem))
                                .forEach(item -> output.accept(item.get()));
                    })
                    .build());

    private ModCreativeTabs() {
    }
}
