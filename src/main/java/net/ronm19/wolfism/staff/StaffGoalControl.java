package net.ronm19.wolfism.staff;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.ronm19.wolfism.Wolfism;
import net.ronm19.wolfism.entity.AbstractWolfismWolf;
import net.ronm19.wolfism.mixin.GoalSelectorAccessor;
import org.jspecify.annotations.Nullable;

/** Admit one existing, multi-tick cast through the actual 26.1.2 goal flag scheduler. */
@EventBusSubscriber(modid = Wolfism.MOD_ID)
public final class StaffGoalControl {
    private static final int MAX_MANUAL_GOALS = 4096;
    // Neither a weak key nor its value retains a wolf, selector or level after unloading.
    private static final Map<WrappedGoal, Tracked> MANUAL = new WeakHashMap<>();
    private StaffGoalControl() {}

    /** Pure availability: goal.canUse is intentionally excluded because it may capture a target. */
    public static boolean canAdmit(AbstractWolfismWolf wolf, GoalSelector selector, Class<? extends Goal> type) {
        if (!onEligibleServerThread(wolf)) return false;
        WrappedGoal goal = registered(selector, type);
        if (goal == null || goal.isRunning()) return false;
        GoalSelectorAccessor access = (GoalSelectorAccessor) selector;
        Map<Goal.Flag, WrappedGoal> liveOwners = new EnumMap<>(Goal.Flag.class);
        access.wolfism$getLockedFlags().forEach((flag, owner) -> {
            if (owner.isRunning()) liveOwners.put(flag, owner);
        });
        return !GoalSelectorAccessor.wolfism$containsDisabledFlag(goal, access.wolfism$getDisabledFlags())
                && GoalSelectorAccessor.wolfism$canReplaceFlagOwners(goal, liveOwners);
    }

    public static boolean start(AbstractWolfismWolf wolf, GoalSelector selector, Class<? extends Goal> type) {
        if (!canAdmit(wolf, selector, type)) return false;
        MANUAL.entrySet().removeIf(entry -> !entry.getKey().isRunning() || entry.getValue().wolf().get() == null);
        if (MANUAL.size() >= MAX_MANUAL_GOALS) return false;
        WrappedGoal goal = registered(selector, type);
        if (goal == null) return false;
        GoalSelectorAccessor access = (GoalSelectorAccessor) selector;
        Map<Goal.Flag, WrappedGoal> owners = access.wolfism$getLockedFlags();
        // Same stale-owner cleanup and admission predicates used by GoalSelector.tick.
        owners.entrySet().removeIf(entry -> !entry.getValue().isRunning());
        if (goal.isRunning()
                || GoalSelectorAccessor.wolfism$containsDisabledFlag(goal, access.wolfism$getDisabledFlags())
                || !GoalSelectorAccessor.wolfism$canReplaceFlagOwners(goal, owners)
                || !goal.canUse()) return false;
        for (Goal.Flag flag : goal.getFlags()) {
            WrappedGoal current = owners.get(flag);
            if (current != null) current.stop();
            owners.put(flag, goal);
        }
        goal.start();
        // These adapters are only for persistent cast goals: confirm start established that state.
        if (!goal.isRunning() || !goal.canContinueToUse()) {
            stopAndRelease(goal, selector);
            return false;
        }
        MANUAL.put(goal, new Tracked(new WeakReference<>(wolf), new WeakReference<>(selector),
                new WeakReference<>((ServerLevel) wolf.level())));
        return true;
    }

    /** Explicit Staff orders cancel only a cast manually admitted by this helper. */
    public static void cancel(AbstractWolfismWolf wolf, GoalSelector selector) {
        if (!(wolf.level() instanceof ServerLevel level) || !level.getServer().isSameThread()) return;
        for (WrappedGoal goal : new ArrayList<>(MANUAL.keySet())) {
            Tracked tracked = MANUAL.get(goal);
            if (tracked != null && tracked.wolf().get() == wolf && tracked.selector().get() == selector) {
                MANUAL.remove(goal);
                stopAndRelease(goal, selector);
            }
        }
    }

    @SubscribeEvent
    public static void tick(ServerTickEvent.Pre event) {
        for (WrappedGoal goal : new ArrayList<>(MANUAL.keySet())) {
            Tracked tracked = MANUAL.get(goal);
            if (tracked == null) continue;
            AbstractWolfismWolf wolf = tracked.wolf().get();
            GoalSelector selector = tracked.selector().get();
            ServerLevel originalLevel = tracked.level().get();
            if (originalLevel != null && originalLevel.getServer() != event.getServer()) continue;
            if (wolf == null || selector == null || originalLevel == null || !goal.isRunning()
                    || wolf.level() != originalLevel || !wolf.wolfStaffManualAbilityBlockReason().isEmpty()) {
                MANUAL.remove(goal);
                if (selector != null) stopAndRelease(goal, selector);
            }
        }
    }

    @SubscribeEvent
    public static void stopping(ServerStoppingEvent event) {
        for (WrappedGoal goal : new ArrayList<>(MANUAL.keySet())) {
            Tracked tracked = MANUAL.get(goal);
            if (tracked == null) continue;
            ServerLevel level = tracked.level().get();
            if (level != null && level.getServer() != event.getServer()) continue;
            MANUAL.remove(goal);
            GoalSelector selector = tracked.selector().get();
            if (selector != null) stopAndRelease(goal, selector);
        }
    }

    private static boolean onEligibleServerThread(AbstractWolfismWolf wolf) {
        return wolf.level() instanceof ServerLevel level && level.getServer().isSameThread()
                && wolf.wolfStaffManualAbilityBlockReason().isEmpty();
    }

    private static @Nullable WrappedGoal registered(GoalSelector selector, Class<? extends Goal> type) {
        WrappedGoal result = null;
        for (WrappedGoal goal : selector.getAvailableGoals()) {
            if (goal.getGoal().getClass() != type) continue;
            if (result != null) return null; // Ambiguous registration is not an instruction to pick arbitrarily.
            result = goal;
        }
        return result;
    }

    private static void stopAndRelease(WrappedGoal goal, GoalSelector selector) {
        goal.stop();
        ((GoalSelectorAccessor) selector).wolfism$getLockedFlags().entrySet()
                .removeIf(entry -> entry.getValue() == goal);
    }

    private record Tracked(WeakReference<AbstractWolfismWolf> wolf, WeakReference<GoalSelector> selector,
                           WeakReference<ServerLevel> level) {}
}
