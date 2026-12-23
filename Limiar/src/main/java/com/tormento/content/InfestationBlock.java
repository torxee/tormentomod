package com.tormento.content;

import com.tormento.Config;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/** Cresce devagar, só sobre rocha e terra, até 7 gerações a partir do núcleo. */
public class InfestationBlock extends Block {
    public static final IntegerProperty IDADE = BlockStateProperties.AGE_7;

    public InfestationBlock(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(IDADE, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(IDADE);
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextInt(12) == 0) {
            level.playSound(null, pos, ModContent.RESPIRACAO.get(), SoundSource.BLOCKS, 0.6f, 0.5f);
        }
        int idade = state.getValue(IDADE);
        if (!Config.INFESTACAO.get() || idade >= 7 || random.nextInt(3) != 0) return;
        BlockPos alvo = pos.relative(Direction.getRandom(random));
        if (!level.isLoaded(alvo)) return;
        BlockState b = level.getBlockState(alvo);
        if (b.is(BlockTags.BASE_STONE_OVERWORLD) || b.is(BlockTags.DIRT)) {
            level.setBlockAndUpdate(alvo, defaultBlockState().setValue(IDADE, idade + 1));
        }
    }
}
