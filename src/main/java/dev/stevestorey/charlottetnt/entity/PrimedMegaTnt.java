package dev.stevestorey.charlottetnt.entity;

import dev.stevestorey.charlottetnt.CharlotteTnt;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gamerules.GameRules;
import org.jspecify.annotations.Nullable;

public class PrimedMegaTnt extends PrimedTnt {
    public static final float MEGA_EXPLOSION_POWER = 12.0F;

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
    protected void explode() {
        if (this.level() instanceof ServerLevel server && server.getGameRules().get(GameRules.TNT_EXPLODES)) {
            this.level().explode(
                    this,
                    Explosion.getDefaultDamageSource(this.level(), this),
                    null,
                    this.getX(),
                    this.getY(0.0625),
                    this.getZ(),
                    MEGA_EXPLOSION_POWER,
                    false,
                    Level.ExplosionInteraction.TNT
            );
        }
    }
}
