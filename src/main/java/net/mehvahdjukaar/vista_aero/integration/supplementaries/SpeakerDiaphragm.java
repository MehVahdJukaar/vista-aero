package net.mehvahdjukaar.vista_aero.integration.supplementaries;

import net.mehvahdjukaar.supplementaries.common.block.tiles.SpeakerBlockTile;
import net.mehvahdjukaar.vista.api.client.IVideoSource;
import net.mehvahdjukaar.vista.common.tv.TVBlock;
import net.mehvahdjukaar.vista.common.tv.TVBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class SpeakerDiaphragm {

    private float strength = 0;
    private float prevStrength = 0;
    private int speakingTicks = 0;
    private int age = 0;

    public void speak() {
        speakingTicks = 20;
    }


    public static void tick(Level level, BlockPos pos, BlockState state, SpeakerBlockTile tile) {
        ((ISpeakerWithDiaphragm) tile).vista_aero$getDiaphragm().tick(level, pos);
    }

    private void tick(Level level, BlockPos pos) {
        age++;
        prevStrength = strength;

        float target = getLoudestTv(level, pos);
        if (speakingTicks > 0) {
            speakingTicks--;
            target = Math.max(target, 0.6f);
        }
        strength = Math.max(target, Mth.lerp(0.3f, strength, target));
    }


    private static float getLoudestTv(Level level, BlockPos pos) {
        float max = 0;
        for (Direction d : Direction.values()) {
            BlockPos p = pos.relative(d);
            BlockState s = level.getBlockState(p);
            BlockEntity be = s.getBlock() instanceof TVBlock b ? b.findMasterBlockEntity(level, p, s) : level.getBlockEntity(p);
            if (be instanceof TVBlockEntity tv && tv.isPlaying()) {
                IVideoSource source = tv.getVideoSource();
                float loudness = source.getLoudness(tv);
                //move a bit always
                if (source.isPlayingMusic(tv)) {
                    loudness = 0.3f + 0.7f * loudness;
                }
                max = Math.max(max, loudness);
            }
        }
        return max;
    }


    public float getPush(float partialTicks) {
        float wave = 0.5f + 0.5f * Mth.sin((age + partialTicks) * 2);
        return wave * Mth.lerp(partialTicks, prevStrength, strength);
    }
}
