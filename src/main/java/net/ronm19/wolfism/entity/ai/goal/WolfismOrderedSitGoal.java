package net.ronm19.wolfism.entity.ai.goal;

import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.ronm19.wolfism.entity.AbstractWolfismWolf;

/** Owner sitting does not depend on an old damage record on the owner. */
public final class WolfismOrderedSitGoal extends SitWhenOrderedToGoal {
    private final AbstractWolfismWolf wolf;

    public WolfismOrderedSitGoal(AbstractWolfismWolf wolf) {
        super(wolf);
        this.wolf = wolf;
    }

    @Override
    public boolean canUse() {
        return wolf.isTame() && wolf.isOrderedToSit() && wolf.onGround() && !wolf.isInWater();
    }

    @Override
    public boolean canContinueToUse() {
        return canUse();
    }
}
