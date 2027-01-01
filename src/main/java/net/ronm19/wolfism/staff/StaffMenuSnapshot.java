package net.ronm19.wolfism.staff;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

/** Bounded server-owned view; a missing tracked client entity does not invalidate a row. */
public record StaffMenuSnapshot(boolean opening, UUID session, Identifier dimension, int revision,
        int acknowledgedRequest, int page, int totalWolves, @Nullable UUID selectedWolf,
        List<WolfRow> wolves, @Nullable WolfRow selectedDetails, List<AbilityRow> abilities,
        int homeReadyCount, boolean focusAvailable, Component aimedTargetName, Component feedback) implements CustomPacketPayload {
    public static final int PAGE_SIZE = 64;
    public static final int MAX_ABILITIES = 16;
    public static final Type<StaffMenuSnapshot> TYPE = new Type<>(Identifier.fromNamespaceAndPath("wolfism", "staff_snapshot"));
    public static final StreamCodec<RegistryFriendlyByteBuf, StaffMenuSnapshot> STREAM_CODEC =
            StreamCodec.ofMember(StaffMenuSnapshot::write, StaffMenuSnapshot::read);

    public record WolfRow(UUID uuid, Identifier species, Component name, float health, float maxHealth,
            float distance, String order, boolean sitting, boolean baby, boolean recalling, boolean homeHere) {
        public WolfRow {
            if (uuid == null || species == null || !finite(health) || !finite(maxHealth) || !finite(distance)
                    || order == null || !List.of("automatic", "follow", "sit", "guard", "attack", "return_home", "wander", "patrol").contains(order)) {
                throw new IllegalArgumentException("Invalid Staff wolf row");
            }
            text(name, 256);
        }
    }
    public record AbilityRow(String id, Component title, Component description, boolean enabled,
            Component reason, int cooldownTicks) {
        public AbilityRow {
            if (id == null || !id.matches("[a-z0-9_./:-]{1,64}") || cooldownTicks < 0) {
                throw new IllegalArgumentException("Invalid Staff ability row");
            }
            text(title, 256); text(description, 1024); text(reason, 512);
        }
    }
    public StaffMenuSnapshot {
        if (session == null || dimension == null || revision < 0 || acknowledgedRequest < 0
                || page < 0 || totalWolves < 0 || homeReadyCount < 0 || homeReadyCount > totalWolves || wolves == null || wolves.size() > PAGE_SIZE
                || abilities == null || abilities.size() > MAX_ABILITIES
                || selectedDetails != null && !selectedDetails.uuid().equals(selectedWolf)) {
            throw new IllegalArgumentException("Invalid Staff snapshot");
        }
        wolves = List.copyOf(wolves); abilities = List.copyOf(abilities);
        text(aimedTargetName, 256); text(feedback, 512);
    }
    private static boolean finite(float value) { return Float.isFinite(value) && value >= 0; }
    private static void text(Component text, int max) {
        if (text == null || text.getString().length() > max) throw new IllegalArgumentException("Oversized Staff text");
    }
    private static void component(RegistryFriendlyByteBuf b, Component c) { ComponentSerialization.STREAM_CODEC.encode(b, c); }
    private static Component component(RegistryFriendlyByteBuf b) { return ComponentSerialization.STREAM_CODEC.decode(b); }
    private static void uuid(RegistryFriendlyByteBuf b, @Nullable UUID id) { b.writeBoolean(id != null); if (id != null) b.writeUUID(id); }
    private static @Nullable UUID uuid(RegistryFriendlyByteBuf b) { return b.readBoolean() ? b.readUUID() : null; }
    private static void row(RegistryFriendlyByteBuf b, WolfRow r) {
        b.writeUUID(r.uuid()); b.writeIdentifier(r.species()); component(b, r.name());
        b.writeFloat(r.health()); b.writeFloat(r.maxHealth()); b.writeFloat(r.distance()); b.writeUtf(r.order(), 16);
        b.writeBoolean(r.sitting()); b.writeBoolean(r.baby()); b.writeBoolean(r.recalling()); b.writeBoolean(r.homeHere());
    }
    private static WolfRow row(RegistryFriendlyByteBuf b) {
        return new WolfRow(b.readUUID(), b.readIdentifier(), component(b), b.readFloat(), b.readFloat(), b.readFloat(),
                b.readUtf(16), b.readBoolean(), b.readBoolean(), b.readBoolean(), b.readBoolean());
    }
    private void write(RegistryFriendlyByteBuf b) {
        b.writeBoolean(opening); b.writeUUID(session); b.writeIdentifier(dimension); b.writeVarInt(revision);
        b.writeVarInt(acknowledgedRequest); b.writeVarInt(page); b.writeVarInt(totalWolves); uuid(b, selectedWolf);
        b.writeVarInt(wolves.size()); for (WolfRow r : wolves) row(b, r);
        b.writeBoolean(selectedDetails != null); if (selectedDetails != null) row(b, selectedDetails);
        b.writeVarInt(abilities.size());
        for (AbilityRow a : abilities) {
            b.writeUtf(a.id(), 64); component(b, a.title()); component(b, a.description()); b.writeBoolean(a.enabled());
            component(b, a.reason()); b.writeVarInt(a.cooldownTicks());
        }
        b.writeVarInt(homeReadyCount); b.writeBoolean(focusAvailable); component(b, aimedTargetName); component(b, feedback);
    }
    private static StaffMenuSnapshot read(RegistryFriendlyByteBuf b) {
        boolean opening = b.readBoolean(); UUID session = b.readUUID(); Identifier dimension = b.readIdentifier();
        int revision = b.readVarInt(), ack = b.readVarInt(), page = b.readVarInt(), total = b.readVarInt();
        UUID selected = uuid(b); int count = b.readVarInt();
        if (count < 0 || count > PAGE_SIZE) throw new IllegalArgumentException("Excessive Staff roster page");
        List<WolfRow> wolves = new ArrayList<>(count); for (int i = 0; i < count; i++) wolves.add(row(b));
        WolfRow details = b.readBoolean() ? row(b) : null; count = b.readVarInt();
        if (count < 0 || count > MAX_ABILITIES) throw new IllegalArgumentException("Excessive Staff ability list");
        List<AbilityRow> abilities = new ArrayList<>(count);
        for (int i = 0; i < count; i++) abilities.add(new AbilityRow(b.readUtf(64), component(b), component(b),
                b.readBoolean(), component(b), b.readVarInt()));
        return new StaffMenuSnapshot(opening, session, dimension, revision, ack, page, total, selected,
                wolves, details, abilities, b.readVarInt(), b.readBoolean(), component(b), component(b));
    }
    @Override public Type<StaffMenuSnapshot> type() { return TYPE; }
}
