package dev.stevestorey.charlottetnt.entity;

import dev.stevestorey.charlottetnt.CharlotteTnt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import org.jspecify.annotations.Nullable;

public class PrimedMegaTnt extends PrimedTnt {
    /** Radius (in blocks) of the spherical chunk we vaporise. */
    public static final int MEGA_RADIUS = 30;
    /** Anything with explosion resistance >= this is left intact (bedrock, barriers, command blocks, etc). */
    private static final float UNBREAKABLE_RESISTANCE = 1200.0F;

    public PrimedMegaTnt(EntityType<? extends PrimedMegaTnt> type, Level level) {
        super(type, level);
    }

    public static PrimedMegaTnt spawn(Level level, double x, double y, double z, @Nullable LivingEntity owner) {
        PrimedMegaTnt e = new PrimedMegaTnt(CharlotteTnt.PRIMED_MEGA_TNT.get(), level);
        e.setPos(x, y, z);
        double angle = level.random.nextDouble() * (Math.PI * 2);
        e.setDeltaMovement(-Math.sin(angle) * 0.02, 0.2F, -Math.cos(angle) * 0.02);
        e.setFuse(80);
        e.xo = x;
        e.yo = y;
        e.zo = z;
        return e;
    }

    @Override
    @SuppressWarnings("deprecation") // Block.getExplosionResistance() — we use it as a coarse "unbreakable?" filter, not for damage-calc.
    protected void explode() {
        if (!(this.level() instanceof ServerLevel server)) return;
        if (!server.getGameRules().get(GameRules.TNT_EXPLODES)) return;

        final double cx = this.getX();
        final double cy = this.getY(0.0625);
        final double cz = this.getZ();
        final int ix = Mth.floor(cx);
        final int iy = Mth.floor(cy);
        final int iz = Mth.floor(cz);
        final int radius = MEGA_RADIUS;
        final long r2 = (long) radius * radius;
        final int minY = server.getMinY();
        final int maxY = server.getMaxY();

        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        BlockState air = Blocks.AIR.defaultBlockState();
        long removed = 0;

        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -radius; dy <= radius; dy++) {
                int y = iy + dy;
                if (y < minY || y > maxY) continue;
                for (int dz = -radius; dz <= radius; dz++) {
                    long d2 = (long) dx * dx + (long) dy * dy + (long) dz * dz;
                    if (d2 > r2) continue;
                    pos.set(ix + dx, y, iz + dz);
                    BlockState state = server.getBlockState(pos);
                    if (state.isAir()) continue;
                    if (state.getBlock().getExplosionResistance() >= UNBREAKABLE_RESISTANCE) continue;
                    // Skip neighbour updates for speed; clients still get the change.
                    server.setBlock(pos, air, Block.UPDATE_CLIENTS);
                    removed++;
                }
            }
        }

        server.sendParticles(ParticleTypes.EXPLOSION_EMITTER, cx, cy, cz, 1, 0.0, 0.0, 0.0, 0.0);
        server.playSound(null, cx, cy, cz, SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS,
                4.0F, (1.0F + (server.random.nextFloat() - server.random.nextFloat()) * 0.2F) * 0.7F);

        CharlotteTnt.LOGGER.info("Mega TNT removed {} blocks at ({}, {}, {})", removed, ix, iy, iz);
    }
}
