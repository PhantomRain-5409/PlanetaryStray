package com.ptr5409.planetary.config;

import net.minecraftforge.common.ForgeConfigSpec;
import com.ptr5409.planetary.PlanetaryStray;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.server.ServerLifecycleHooks;

// 月球空间参数随存档保存，并由 Forge 同步给客户端；修改后重启世界。
@Mod.EventBusSubscriber(modid = PlanetaryStray.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class MoonConfig {
    private static volatile Settings active = new Settings(1000, 6, 0, 1000, 200);
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.IntValue STRIPE_LENGTH;
    public static final ForgeConfigSpec.IntValue TRANSITION_WIDTH;
    public static final ForgeConfigSpec.IntValue POLE_X;
    public static final ForgeConfigSpec.IntValue POLE_Z;
    public static final ForgeConfigSpec.IntValue POLE_RADIUS;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        builder.push("moon");
        STRIPE_LENGTH = builder.comment("Width of each alternating day/night stripe in blocks. Restart the world after changes.")
                .defineInRange("stripeLength", 1000, 1, 30000000);
        TRANSITION_WIDTH = builder.comment("Total width of the smooth lighting transition centered on each stripe boundary. Capped at stripeLength; 0 disables blending. Restart the world after changes.")
                .defineInRange("transitionWidth", 6, 0, 30000000);
        builder.push("pole");
        POLE_X = builder.comment("X coordinate of the single polar ice cap center.")
                .defineInRange("x", 0, -29000000, 29000000);
        POLE_Z = builder.comment("Z coordinate of the single polar ice cap center.")
                .defineInRange("z", 1000, -29000000, 29000000);
        POLE_RADIUS = builder.comment("Polar biome radius in blocks; the surrounding terrain blends over up to 32 blocks.")
                .defineInRange("radius", 200, 16, 1000000);
        builder.pop(2);
        SPEC = builder.build();
    }

    private MoonConfig() {
    }

    public record Settings(int stripeLength, int transitionWidth, int poleX, int poleZ, int poleRadius) {
    }

    @SubscribeEvent
    public static void onLoad(ModConfigEvent.Loading event) {
        if (event.getConfig().getSpec() == SPEC) {
            readSettings();
        }
    }

    @SubscribeEvent
    public static void onSync(ModConfigEvent.Reloading event) {
        if (event.getConfig().getSpec() == SPEC && ServerLifecycleHooks.getCurrentServer() == null) {
            readSettings();
        }
    }

    @SubscribeEvent
    public static void onUnload(ModConfigEvent.Unloading event) {
        if (event.getConfig().getSpec() == SPEC) {
            active = new Settings(1000, 6, 0, 1000, 200);
        }
    }

    private static void readSettings() {
        active = new Settings(STRIPE_LENGTH.get(), TRANSITION_WIDTH.get(), POLE_X.get(), POLE_Z.get(), POLE_RADIUS.get());
    }

    public static int stripeLength() {
        return active.stripeLength();
    }

    public static int transitionWidth() {
        return Math.min(active.transitionWidth(), active.stripeLength());
    }

    public static int poleX() {
        return active.poleX();
    }

    public static int poleZ() {
        return active.poleZ();
    }

    public static int poleRadius() {
        return active.poleRadius();
    }
}
