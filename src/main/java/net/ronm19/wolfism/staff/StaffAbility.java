package net.ronm19.wolfism.staff;

import java.util.Objects;
import java.util.function.BooleanSupplier;

/** A fresh, server-only view of an existing species action. Never serialized as executable data. */
public record StaffAbility(String id, String title, String description, int cooldownTicks,
        boolean requirements, String blockedReason, boolean manual, BooleanSupplier trigger) {
    public StaffAbility {
        Objects.requireNonNull(id);
        Objects.requireNonNull(title);
        Objects.requireNonNull(description);
        Objects.requireNonNull(blockedReason);
        Objects.requireNonNull(trigger);
        if (!id.matches("[a-z0-9_./:-]{1,64}") || title.length() > 256
                || description.length() > 1024 || blockedReason.length() > 512) {
            throw new IllegalArgumentException("Invalid staff ability description");
        }
        cooldownTicks = Math.max(0, cooldownTicks);
    }

    public static StaffAbility action(String id, String title, String description,
            int cooldownTicks, boolean requirements, String blockedReason, Runnable trigger) {
        return attempted(id, title, description, cooldownTicks, requirements, blockedReason,
                () -> { trigger.run(); return true; });
    }

    public static StaffAbility attempted(String id, String title, String description,
            int cooldownTicks, boolean requirements, String blockedReason, BooleanSupplier trigger) {
        return new StaffAbility(id, title, description, cooldownTicks, requirements,
                blockedReason, true, trigger);
    }

    public static StaffAbility passive(String id, String title, String description) {
        return new StaffAbility(id, title, description, 0, false,
                "Automatic: this continues through the wolf's existing AI or reactions.", false, () -> false);
    }
}
