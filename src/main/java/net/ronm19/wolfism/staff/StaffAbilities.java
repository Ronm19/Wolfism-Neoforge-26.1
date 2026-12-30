package net.ronm19.wolfism.staff;

import java.util.HashSet;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.ronm19.wolfism.entity.AbstractWolfismWolf;

/** Explicit typed species adapters share their existing cooldowns, resources and AI state. */
public final class StaffAbilities {
    private StaffAbilities() {}

    private static List<StaffAbility> entries(AbstractWolfismWolf wolf) {
        List<StaffAbility> entries = List.copyOf(wolf.wolfStaffAbilities());
        if (entries.size() > 16) throw new IllegalStateException("Too many staff abilities");
        HashSet<String> ids = new HashSet<>();
        for (StaffAbility ability : entries) {
            if (!ids.add(ability.id())) throw new IllegalStateException("Duplicate staff ability id");
        }
        return entries;
    }

    public static List<StaffMenuSnapshot.AbilityRow> describe(ServerPlayer player, AbstractWolfismWolf wolf) {
        if (!eligibleOwner(player, wolf)) return List.of();
        String sharedBlock = wolf.wolfStaffManualAbilityBlockReason();
        return entries(wolf).stream().map(ability -> {
            String reason = reason(ability, sharedBlock);
            boolean enabled = ability.manual() && reason.isEmpty();
            return new StaffMenuSnapshot.AbilityRow(ability.id(), Component.literal(ability.title()),
                    Component.literal(ability.description()), enabled,
                    Component.literal(enabled ? "Ready - automatic AI remains active" : reason), ability.cooldownTicks());
        }).toList();
    }

    public static Component activate(ServerPlayer player, AbstractWolfismWolf wolf, String abilityId) {
        if (!eligibleOwner(player, wolf)) return Component.literal("This wolf is no longer available.");
        // Rebuild from live state here, rather than trusting the last menu snapshot.
        for (StaffAbility ability : entries(wolf)) {
            if (!ability.id().equals(abilityId)) continue;
            String reason = reason(ability, wolf.wolfStaffManualAbilityBlockReason());
            if (!reason.isEmpty()) return Component.literal(reason);
            boolean started = ability.trigger().getAsBoolean();
            return Component.literal(started ? ability.title() + " activated."
                    : ability.title() + " could not start: its current requirements are not met.");
        }
        return Component.literal("That ability is not available for this wolf.");
    }

    private static String reason(StaffAbility ability, String sharedBlock) {
        if (!ability.manual()) return ability.blockedReason();
        if (!sharedBlock.isEmpty()) return sharedBlock;
        if (ability.cooldownTicks() > 0) return "Cooling down: " + ((ability.cooldownTicks() + 19) / 20) + "s remaining.";
        if (!ability.requirements()) return ability.blockedReason().isEmpty()
                ? "The ability's current requirements are not met." : ability.blockedReason();
        return "";
    }

    private static boolean eligibleOwner(ServerPlayer player, AbstractWolfismWolf wolf) {
        return player.isAlive() && !player.isSpectator() && wolf.isAlive() && !wolf.isRemoved()
                && wolf.level() == player.level() && wolf.isTame() && wolf.isOwnedBy(player)
                && player.getBoundingBox().inflate(100).intersects(wolf.getBoundingBox());
    }
}
