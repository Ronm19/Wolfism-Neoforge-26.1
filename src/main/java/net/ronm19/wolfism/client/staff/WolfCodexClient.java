package net.ronm19.wolfism.client.staff;

import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.ronm19.wolfism.Wolfism;
import net.ronm19.wolfism.entity.AbstractWolfismWolf;
import net.ronm19.wolfism.registry.ModItems;

/** Local reference book; no companion commands or network actions are sent. */
@EventBusSubscriber(modid = Wolfism.MOD_ID, value = Dist.CLIENT)
public final class WolfCodexClient {
    private WolfCodexClient() {}
    @SubscribeEvent public static void useBook(PlayerInteractEvent.RightClickItem event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getEntity() != mc.player || !event.getItemStack().is(ModItems.WOLF_CODEX.get())) return;
        if (!(mc.screen instanceof WolfCodexScreen)) mc.setScreen(new WolfCodexScreen());
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
    }
    @SubscribeEvent public static void interactWolf(PlayerInteractEvent.EntityInteract event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getEntity() != mc.player || !(event.getTarget() instanceof AbstractWolfismWolf)
                || !event.getItemStack().is(ModItems.WOLF_CODEX.get())) return;
        if (!(mc.screen instanceof WolfCodexScreen)) mc.setScreen(new WolfCodexScreen());
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
    }
}
