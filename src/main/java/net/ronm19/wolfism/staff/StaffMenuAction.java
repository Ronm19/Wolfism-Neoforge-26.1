package net.ronm19.wolfism.staff;

import java.util.UUID;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

/** Requests carry intent only; ownership, targets, readiness and costs stay server-side. */
public record StaffMenuAction(UUID session, int revision, int requestId, Action action,
        @Nullable UUID wolfId, String actionId, int page) implements CustomPacketPayload {
    public enum Action { REFRESH, SELECT, COMMAND, ABILITY, CLOSE }
    public static final Type<StaffMenuAction> TYPE = new Type<>(Identifier.fromNamespaceAndPath("wolfism", "staff_action"));
    public static final StreamCodec<RegistryFriendlyByteBuf, StaffMenuAction> STREAM_CODEC =
            StreamCodec.ofMember(StaffMenuAction::write, StaffMenuAction::read);

    public StaffMenuAction {
        if (session == null || action == null || revision < 0 || requestId < 1 || page < 0 || page > 1_000_000
                || actionId == null || !actionId.matches("[a-z0-9_./:-]{0,64}")) {
            throw new IllegalArgumentException("Invalid Staff request");
        }
    }
    private void write(RegistryFriendlyByteBuf b) {
        b.writeUUID(session); b.writeVarInt(revision); b.writeVarInt(requestId); b.writeByte(action.ordinal());
        b.writeBoolean(wolfId != null); if (wolfId != null) b.writeUUID(wolfId);
        b.writeUtf(actionId, 64); b.writeVarInt(page);
    }
    private static StaffMenuAction read(RegistryFriendlyByteBuf b) {
        UUID session = b.readUUID(); int revision = b.readVarInt(), request = b.readVarInt(), action = b.readUnsignedByte();
        if (action >= Action.values().length) throw new IllegalArgumentException("Unknown Staff action");
        UUID wolf = b.readBoolean() ? b.readUUID() : null;
        return new StaffMenuAction(session, revision, request, Action.values()[action], wolf, b.readUtf(64), b.readVarInt());
    }
    @Override public Type<StaffMenuAction> type() { return TYPE; }
}
