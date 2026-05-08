package dev.stevestorey.charlottetnt.block;

import dev.stevestorey.charlottetnt.entity.PrimedMansionTnt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.TntBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gamerules.GameRules;
import org.jspecify.annotations.Nullable;

public class MansionTntBlock extends TntBlock {
    public MansionTntBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    public boolean onCaughtFire(BlockState state, Level level, BlockPos pos, @Nullable Direction face, @Nullable LivingEntity igniter) {
        if (level instanceof ServerLevel server && server.getGameRules().get(GameRules.TNT_EXPLODES)) {
            PrimedMansionTnt entity = PrimedMansionTnt.spawn(level, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, igniter);
            level.addFreshEntity(entity);
            level.playSound(null, entity.getX(), entity.getY(), entity.getZ(),
                    SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 1.0F, 1.0F);
            level.gameEvent(igniter, GameEvent.PRIME_FUSE, pos);
            return true;
        }
        return false;
    }

    @Override
    public void wasExploded(ServerLevel level, BlockPos pos, Explosion explosion) {
        if (level.getGameRules().get(GameRules.TNT_EXPLODES)) {
            PrimedMansionTnt entity = PrimedMansionTnt.spawn(level,
                    pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5,
                    explosion.getIndirectSourceEntity());
            int fuse = entity.getFuse();
            entity.setFuse(level.random.nextInt(fuse / 4) + fuse / 8);
            level.addFreshEntity(entity);
        }
    }
}
