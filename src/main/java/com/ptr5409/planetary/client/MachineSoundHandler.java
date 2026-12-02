package com.ptr5409.planetary.client;

import com.ptr5409.planetary.PlanetaryStray;
import com.ptr5409.planetary.machine.MachineBlockEntity;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

// 只扫描玩家附近已加载区块，为正在工作的机器维持客户端循环声。
@Mod.EventBusSubscriber(modid = PlanetaryStray.MOD_ID, value = Dist.CLIENT)
public final class MachineSoundHandler {
    private static final Map<BlockPos, MachineHumSound> ACTIVE = new HashMap<>();
    private static ClientLevel currentLevel;

    private MachineSoundHandler() {
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level != currentLevel) {
            stopAll(minecraft);
            currentLevel = level;
        }
        if (level == null || minecraft.player == null || minecraft.isPaused() || level.getGameTime() % 10 != 0) return;

        BlockPos center = minecraft.player.blockPosition();
        int centerX = center.getX() >> 4;
        int centerZ = center.getZ() >> 4;
        Set<BlockPos> working = new HashSet<>();
        for (int cx = centerX - 2; cx <= centerX + 2; cx++) {
            for (int cz = centerZ - 2; cz <= centerZ + 2; cz++) {
                var chunk = level.getChunkSource().getChunk(cx, cz, ChunkStatus.FULL, false);
                if (chunk == null) continue;
                for (BlockPos pos : chunk.getBlockEntitiesPos()) {
                    if (level.getBlockEntity(pos) instanceof MachineBlockEntity machine && machine.isWorking()
                            && pos.distSqr(center) <= 24.0 * 24.0) {
                        working.add(pos.immutable());
                    }
                }
            }
        }

        working.forEach(pos -> {
            MachineHumSound sound = ACTIVE.get(pos);
            if (sound == null || !minecraft.getSoundManager().isActive(sound)) {
                sound = new MachineHumSound(level, pos);
                ACTIVE.put(pos, sound);
                minecraft.getSoundManager().play(sound);
            }
        });
        ACTIVE.entrySet().removeIf(entry -> {
            if (working.contains(entry.getKey()) && minecraft.getSoundManager().isActive(entry.getValue())) return false;
            minecraft.getSoundManager().stop(entry.getValue());
            return true;
        });
    }

    private static void stopAll(Minecraft minecraft) {
        ACTIVE.values().forEach(minecraft.getSoundManager()::stop);
        ACTIVE.clear();
    }
}
