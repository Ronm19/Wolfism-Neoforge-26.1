package net.ronm19.wolfism.mixin;

import java.util.EnumSet;
import java.util.Map;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Exact 26.1.2 scheduler access for a single registered Staff-requested goal. */
@Mixin(GoalSelector.class)
public interface GoalSelectorAccessor {
    @Accessor("lockedFlags")
    Map<Goal.Flag, WrappedGoal> wolfism$getLockedFlags();

    @Accessor("disabledFlags")
    EnumSet<Goal.Flag> wolfism$getDisabledFlags();

    @Invoker("goalContainsAnyFlags")
    static boolean wolfism$containsDisabledFlag(WrappedGoal goal, EnumSet<Goal.Flag> disabled) {
        throw new AssertionError("Mixin invoker was not applied");
    }

    @Invoker("goalCanBeReplacedForAllFlags")
    static boolean wolfism$canReplaceFlagOwners(WrappedGoal goal, Map<Goal.Flag, WrappedGoal> owners) {
        throw new AssertionError("Mixin invoker was not applied");
    }
}
