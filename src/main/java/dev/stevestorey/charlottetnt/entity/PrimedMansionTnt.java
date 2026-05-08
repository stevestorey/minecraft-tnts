package dev.stevestorey.charlottetnt.entity;

import dev.stevestorey.charlottetnt.CharlotteTnt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import org.jspecify.annotations.Nullable;

public class PrimedMansionTnt extends PrimedTnt {
    public PrimedMansionTnt(EntityType<? extends PrimedMansionTnt> type, Level level) {
        super(type, level);
    }

    public static PrimedMansionTnt spawn(Level level, double x, double y, double z, @Nullable LivingEntity owner) {
        PrimedMansionTnt e = new PrimedMansionTnt(CharlotteTnt.PRIMED_MANSION_TNT.get(), level);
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
    protected void explode() {
        if (!(this.level() instanceof ServerLevel server)) return;
        if (!server.getGameRules().get(GameRules.TNT_EXPLODES)) return;

        BlockPos origin = this.blockPosition();

        Holder.Reference<Structure> structureHolder = server.registryAccess()
                .lookupOrThrow(Registries.STRUCTURE)
                .getOrThrow(BuiltinStructures.WOODLAND_MANSION);
        Structure structure = structureHolder.value();
        ChunkGenerator generator = server.getChunkSource().getGenerator();

        StructureStart start = structure.generate(
                structureHolder,
                server.dimension(),
                server.registryAccess(),
                generator,
                generator.getBiomeSource(),
                server.getChunkSource().randomState(),
                server.getStructureManager(),
                server.getSeed(),
                new ChunkPos(origin),
                0,
                server,
                biome -> true
        );

        if (!start.isValid()) {
            CharlotteTnt.LOGGER.warn("Mansion TNT could not generate a valid mansion at {}", origin);
            server.playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS, 4.0F, 1.0F);
            return;
        }

        BoundingBox box = start.getBoundingBox();
        ChunkPos minChunk = new ChunkPos(SectionPos.blockToSectionCoord(box.minX()), SectionPos.blockToSectionCoord(box.minZ()));
        ChunkPos maxChunk = new ChunkPos(SectionPos.blockToSectionCoord(box.maxX()), SectionPos.blockToSectionCoord(box.maxZ()));

        ChunkPos.rangeClosed(minChunk, maxChunk).forEach(cp ->
                start.placeInChunk(
                        server,
                        server.structureManager(),
                        generator,
                        server.getRandom(),
                        new BoundingBox(
                                cp.getMinBlockX(), server.getMinY(), cp.getMinBlockZ(),
                                cp.getMaxBlockX(), server.getMaxY() + 1, cp.getMaxBlockZ()
                        ),
                        cp
                )
        );

        server.sendParticles(ParticleTypes.EXPLOSION_EMITTER,
                this.getX(), this.getY(0.0625), this.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
        server.playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS,
                4.0F, (1.0F + (server.random.nextFloat() - server.random.nextFloat()) * 0.2F) * 0.7F);

        CharlotteTnt.LOGGER.info("Mansion TNT placed mansion bbox {} (origin {})", box, origin);
    }
}
