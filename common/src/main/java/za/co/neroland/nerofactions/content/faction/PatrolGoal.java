package za.co.neroland.nerofactions.content.faction;

import java.util.EnumSet;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;

/** A patrol's round: from one open spot around its post to the next, with a short look around in between. */
final class PatrolGoal extends Goal {

    private static final double SPEED = 0.7D;
    private static final int RANGE = 20;
    private static final int PAUSE = 80;

    private final FactionGuard guard;
    private int rest;

    PatrolGoal(FactionGuard guard) {
        this.guard = guard;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (!guard.isPatrol() || guard.bounds() == null || guard.getTarget() != null) {
            return false;
        }
        return --rest <= 0;
    }

    @Override
    public void start() {
        rest = PAUSE + guard.getRandom().nextInt(PAUSE);
        if (guard.level() instanceof ServerLevel level) {
            BlockPos spot = Patrols.standable(level, guard.bounds(),
                    guard.post().getX() + guard.getRandom().nextInt(2 * RANGE + 1) - RANGE,
                    guard.post().getZ() + guard.getRandom().nextInt(2 * RANGE + 1) - RANGE);
            if (spot != null) {
                guard.getNavigation().moveTo(spot.getX() + 0.5D, spot.getY(), spot.getZ() + 0.5D, SPEED);
            }
        }
    }

    @Override
    public boolean canContinueToUse() {
        return guard.getTarget() == null && !guard.getNavigation().isDone();
    }

    @Override
    public void stop() {
        guard.getNavigation().stop();
    }
}
