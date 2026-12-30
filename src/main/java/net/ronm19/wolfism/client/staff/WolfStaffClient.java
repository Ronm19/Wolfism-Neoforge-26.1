package net.ronm19.wolfism.client.staff;

import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import net.ronm19.wolfism.Wolfism;
import net.ronm19.wolfism.staff.StaffMenuAction;
import net.ronm19.wolfism.staff.StaffMenuSnapshot;

/** Client-only presentation. The server authorizes every snapshot and action. */
@EventBusSubscriber(modid = Wolfism.MOD_ID, value = Dist.CLIENT)
public final class WolfStaffClient {
    private WolfStaffClient() {}

    @SubscribeEvent
    public static void registerPayloadHandlers(RegisterClientPayloadHandlersEvent event) {
        event.register(StaffMenuSnapshot.TYPE, (payload, context) -> receive(payload));
    }

    private static void receive(StaffMenuSnapshot snapshot) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null
                || !minecraft.level.dimension().identifier().equals(snapshot.dimension())) return;
        if (minecraft.screen instanceof WolfStaffScreen screen && screen.session().equals(snapshot.session())) {
            screen.accept(snapshot);
        } else if (snapshot.opening()) {
            // A delayed refresh/result must never reopen a screen the player closed.
            minecraft.setScreen(new WolfStaffScreen(snapshot));
        }
    }

    static void send(StaffMenuAction request) {
        if (Minecraft.getInstance().getConnection() != null) ClientPacketDistributor.sendToServer(request);
    }
}
