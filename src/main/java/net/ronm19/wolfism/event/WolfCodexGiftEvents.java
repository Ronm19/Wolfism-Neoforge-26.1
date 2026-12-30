package net.ronm19.wolfism.event;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.ronm19.wolfism.Wolfism;
import net.ronm19.wolfism.registry.ModItems;

/** Gives each player one guide in this world, without replacing lost copies. */
@EventBusSubscriber(modid = Wolfism.MOD_ID)
public final class WolfCodexGiftEvents {
    private static final String RECEIVED = "wolfism:codex_received";
    private static final Set<UUID> WAITING_FOR_SPACE = new HashSet<>();
    private static final List<ResourceKey<Recipe<?>>> RECIPES = List.of(
            ResourceKey.create(Registries.RECIPE, Identifier.fromNamespaceAndPath(Wolfism.MOD_ID, "wolf_codex")),
            ResourceKey.create(Registries.RECIPE, Identifier.fromNamespaceAndPath(Wolfism.MOD_ID, "wolf_staff")));

    private WolfCodexGiftEvents() { }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        player.awardRecipesByKey(RECIPES);
        if (receiveIfNeeded(player)) return;
        WAITING_FOR_SPACE.add(player.getUUID());
        player.sendOverlayMessage(Component.translatable("message.wolfism.codex.make_room"));
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.tickCount % 20 == 0
                && WAITING_FOR_SPACE.contains(player.getUUID())) receiveIfNeeded(player);
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        if (!(event.getOriginal() instanceof ServerPlayer original)
                || !(event.getEntity() instanceof ServerPlayer replacement)) return;
        // Death and the return from the End both replace the player entity.
        // Copy only this receipt; other mods' data is never copied or cleared here.
        if (received(original)) {
            replacement.getPersistentData().putBoolean(RECEIVED, true);
            WAITING_FOR_SPACE.remove(replacement.getUUID());
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        WAITING_FOR_SPACE.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        WAITING_FOR_SPACE.clear();
    }

    private static boolean received(ServerPlayer player) {
        return player.getPersistentData().getBooleanOr(RECEIVED, false);
    }

    private static boolean receiveIfNeeded(ServerPlayer player) {
        if (received(player)) {
            WAITING_FOR_SPACE.remove(player.getUUID());
            return true;
        }
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            if (player.getInventory().getItem(slot).is(ModItems.WOLF_CODEX.get())) {
                rememberReceived(player);
                return true;
            }
        }
        if (!player.isAlive() || player.isRemoved()) return false;
        int slot = player.getInventory().getFreeSlot();
        if (slot < 0) return false;
        // Do not use Inventory.add here: a full creative inventory may consume
        // the input stack without putting a real copy into an inventory slot.
        player.getInventory().setItem(slot, new ItemStack(ModItems.WOLF_CODEX.get()));
        player.getInventory().setChanged();
        player.inventoryMenu.broadcastChanges();
        rememberReceived(player);
        return true;
    }

    private static void rememberReceived(ServerPlayer player) {
        player.getPersistentData().putBoolean(RECEIVED, true);
        WAITING_FOR_SPACE.remove(player.getUUID());
    }
}