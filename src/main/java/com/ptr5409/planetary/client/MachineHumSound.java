package com.ptr5409.planetary.client;

import com.ptr5409.planetary.machine.MachineBlockEntity;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.core.BlockPos;

// 在工作中的机器方块位置循环播放低音量机械声。
public final class MachineHumSound extends AbstractTickableSoundInstance {
    private final ClientLevel level;
    private final BlockPos pos;

    public MachineHumSound(ClientLevel level, BlockPos pos) {
        super(SoundEvents.MINECART_RIDING, SoundSource.BLOCKS, RandomSource.create());
        this.level = level;
        this.pos = pos.immutable();
        this.looping = true;
        this.delay = 0;
        this.volume = 0.16F;
        this.pitch = 1.0F;
        this.attenuation = Attenuation.LINEAR;
        updatePosition();
    }

    private void updatePosition() {
        this.x = pos.getX() + 0.5;
        this.y = pos.getY() + 0.5;
        this.z = pos.getZ() + 0.5;
    }

    @Override
    public void tick() {
        if (level.getBlockEntity(pos) instanceof MachineBlockEntity machine && machine.isWorking()) {
            updatePosition();
        } else {
            stop();
        }
    }
}
