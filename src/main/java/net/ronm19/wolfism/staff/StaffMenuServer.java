package net.ronm19.wolfism.staff;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.EventHooks;
import net.ronm19.wolfism.entity.custom.CreatorWolf;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.ronm19.wolfism.Wolfism;
import net.ronm19.wolfism.entity.AbstractWolfismWolf;
import net.ronm19.wolfism.registry.ModItems;
import net.ronm19.wolfism.registry.custom.item.WolfStaffItem;
import org.jspecify.annotations.Nullable;

/** Server-owned menu sessions. Client packets never supply targets, ownership, costs or cooldowns. */
@EventBusSubscriber(modid = Wolfism.MOD_ID)
public final class StaffMenuServer {
    private static final int SESSION_IDLE_TICKS = 20 * 120;
    private static final Set<String> COMMANDS = Set.of("follow", "sit", "guard", "attack", "recall", "focus", "set_home", "return_home", "wander", "patrol");
    private static final Map<UUID, Session> SESSIONS = new HashMap<>();
    private StaffMenuServer() {}

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        // PayloadRegistrar uses MAIN handlers by default. Client handlers remain in client/staff.
        event.registrar("staff2")
                .playToServer(StaffMenuAction.TYPE, StaffMenuAction.STREAM_CODEC, StaffMenuServer::handle)
                .playToClient(StaffMenuSnapshot.TYPE, StaffMenuSnapshot.STREAM_CODEC);
    }

    @SubscribeEvent
    public static void interactWolf(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof AbstractWolfismWolf wolf)
                || !event.getItemStack().is(ModItems.WOLF_STAFF.get())) return;
        // Consume on both sides before mobInteract can toggle the wolf's sitting order.
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (!(event.getEntity() instanceof ServerPlayer player)
                || !player.isAlive() || player.isSpectator() || !wolf.isAlive()) return;

        if (!wolf.isTame()) {
            // Staff is an instant-tame convenience in Creative, not a way to
            // skip holiday currency/rituals or Creator's survival progression.
            if (!player.isCreative() || wolf instanceof CreatorWolf) {
                player.sendOverlayMessage(Component.literal("Use this wolf's usual taming method first."));
                return;
            }
            if (EventHooks.onAnimalTame(wolf, player)) {
                player.sendOverlayMessage(Component.literal("Taming was prevented."));
                return;
            }
            wolf.tame(player);
            wolf.stopBeingAngry();
            wolf.applyWolfStaffCommand(net.ronm19.wolfism.entity.WolfStaffCommandMode.SIT);
            return;
        }

        if (!wolf.isOwnedBy(player)) {
            player.sendOverlayMessage(Component.literal("This wolf belongs to another player."));
            return;
        }
        open(player, event.getHand(), wolf.getUUID());
    }

    public static void open(ServerPlayer player, InteractionHand hand) {
        open(player, hand, null);
    }

    public static void open(ServerPlayer player, InteractionHand hand, @Nullable UUID selectedWolf) {
        if (!player.isAlive() || player.isRemoved() || player.isSpectator()
                || !player.getItemInHand(hand).is(ModItems.WOLF_STAFF.get())) return;
        long now = player.level().getGameTime();
        Session prior = SESSIONS.get(player.getUUID());
        if (prior != null && valid(player, prior) && now - prior.openedTick < 5) return;
        Session session = new Session(player, hand, now);
        if (selectedWolf != null && find(WolfStaffItem.availableMenuWolves((ServerLevel) player.level(), player), selectedWolf) != null)
            session.selected = selectedWolf;
        SESSIONS.put(player.getUUID(), session);
        send(player, session, true, 0, Component.empty());
    }

    private static void handle(StaffMenuAction request, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) return;
        Session session = SESSIONS.get(player.getUUID());
        if (session == null || !session.token.equals(request.session())) return;
        if (!valid(player, session)) {
            SESSIONS.remove(player.getUUID());
            player.sendOverlayMessage(Component.literal("Staff menu expired. Use the Staff again."));
            return;
        }
        if (request.action() == StaffMenuAction.Action.CLOSE) {
            SESSIONS.remove(player.getUUID());
            return;
        }
        long now = player.level().getGameTime();
        if (request.requestId() <= session.lastRequest) return;
        if (session.requestTick != now) { session.requestTick = now; session.requestsThisTick = 0; }
        // Flooded requests receive no response, preventing response amplification and repeated scans.
        if (++session.requestsThisTick > 4) return;
        session.lastRequest = request.requestId();
        session.expiresTick = now + SESSION_IDLE_TICKS;
        if (request.revision() != session.revision) {
            send(player, session, false, request.requestId(), Component.literal("The pack changed. Review the refreshed state and try again."));
            return;
        }
        if (request.action() == StaffMenuAction.Action.REFRESH && request.page() == session.page
                && now - session.lastRefreshTick < 10 && session.lastSnapshot != null) {
            // Acknowledge early polling from the cached view without rescanning the pack.
            StaffMenuSnapshot old = session.lastSnapshot;
            StaffMenuSnapshot cached = new StaffMenuSnapshot(false, session.token, session.dimension,
                    ++session.revision, request.requestId(), old.page(), old.totalWolves(), old.selectedWolf(),
                    old.wolves(), old.selectedDetails(), old.abilities(), old.homeReadyCount(), old.focusAvailable(), old.aimedTargetName(), Component.empty());
            session.lastSnapshot = cached;
            PacketDistributor.sendToPlayer(player, cached);
            return;
        }
        if ((request.action() == StaffMenuAction.Action.COMMAND || request.action() == StaffMenuAction.Action.ABILITY)
                && now < session.nextMutationTick) {
            send(player, session, false, request.requestId(), Component.literal("Wait a moment before the next order."));
            return;
        }
        ServerLevel level = (ServerLevel) player.level();
        List<AbstractWolfismWolf> wolves = WolfStaffItem.availableMenuWolves(level, player);
        Component feedback = Component.empty();
        if (request.action() == StaffMenuAction.Action.SELECT) {
            if (request.wolfId() != null && find(wolves, request.wolfId()) == null) {
                feedback = Component.literal("That owned wolf is no longer available in this dimension and range.");
            } else {
                session.selected = request.wolfId();
                session.page = request.page();
            }
        } else if (request.action() == StaffMenuAction.Action.REFRESH) {
            session.page = request.page();
        } else {
            if (!Objects.equals(request.wolfId(), session.selected)) {
                send(player, session, false, request.requestId(), Component.literal("Selection changed. Select the wolf again before ordering."));
                return;
            }
            AbstractWolfismWolf wolf = session.selected == null ? null : find(wolves, session.selected);
            if (session.selected != null && wolf == null) {
                // Never turn a stale individual request into a pack-wide command.
                send(player, session, false, request.requestId(), Component.literal("The selected wolf is no longer available. No order was issued."));
                return;
            }
            session.nextMutationTick = now + 4;
            if (request.action() == StaffMenuAction.Action.COMMAND) {
                if (!COMMANDS.contains(request.actionId())) {
                    feedback = Component.literal("Unknown Staff command.");
                } else {
                    feedback = WolfStaffItem.issueMenuCommand(level, player, session.stack,
                            request.actionId(), session.selected).feedback();
                }
            } else if (request.action() == StaffMenuAction.Action.ABILITY) {
                if (wolf == null) {
                    feedback = Component.literal("Select one wolf to use its abilities.");
                } else {
                    StaffMenuSnapshot.AbilityRow ability = StaffAbilities.describe(player, wolf).stream()
                            .filter(row -> row.id().equals(request.actionId())).findFirst().orElse(null);
                    if (ability == null) feedback = Component.literal("This wolf does not offer that ability.");
                    else if (!ability.enabled()) feedback = ability.reason();
                    else feedback = StaffAbilities.activate(player, wolf, ability.id());
                }
            }
        }
        send(player, session, false, request.requestId(), feedback);
    }

    private static boolean valid(ServerPlayer player, Session session) {
        return player.isAlive() && !player.isRemoved() && !player.isSpectator()
                && player.level().dimension().identifier().equals(session.dimension)
                && player.level().getGameTime() <= session.expiresTick
                && player.getItemInHand(session.hand) == session.stack
                && session.stack.is(ModItems.WOLF_STAFF.get())
                && (session.hand != InteractionHand.MAIN_HAND || player.getInventory().getSelectedSlot() == session.slot);
    }

    private static @Nullable AbstractWolfismWolf find(List<AbstractWolfismWolf> wolves, @Nullable UUID id) {
        if (id == null) return null;
        for (AbstractWolfismWolf wolf : wolves) if (wolf.getUUID().equals(id)) return wolf;
        return null;
    }

    private static void send(ServerPlayer player, Session session, boolean opening, int request, Component feedback) {
        if (!valid(player, session)) { SESSIONS.remove(player.getUUID()); return; }
        ServerLevel level = (ServerLevel) player.level();
        List<AbstractWolfismWolf> wolves = new ArrayList<>(WolfStaffItem.availableMenuWolves(level, player));
        // Stable identity order prevents moving wolves from jumping between roster pages.
        wolves.sort(Comparator.comparing(AbstractWolfismWolf::getUUID));
        AbstractWolfismWolf selected = find(wolves, session.selected);
        if (session.selected != null && selected == null) {
            feedback = Component.literal("The selected wolf is unavailable. Select another wolf or explicitly choose All.");
        }
        session.page = Math.min(session.page, Math.max(0, (wolves.size() - 1) / StaffMenuSnapshot.PAGE_SIZE));
        int start = session.page * StaffMenuSnapshot.PAGE_SIZE;
        List<StaffMenuSnapshot.WolfRow> rows = wolves.subList(start, Math.min(wolves.size(), start + StaffMenuSnapshot.PAGE_SIZE))
                .stream().map(wolf -> row(player, wolf)).toList();
        List<StaffMenuSnapshot.AbilityRow> abilities = selected == null ? List.of() : StaffAbilities.describe(player, selected);
        if (abilities.size() > StaffMenuSnapshot.MAX_ABILITIES) throw new IllegalStateException("Staff ability adapter exceeds its bounded contract");
        LivingEntity aimed = WolfStaffItem.menuAimedTarget(level, player);
        boolean focus = aimed != null && (session.selected == null
                ? wolves.stream().anyMatch(wolf -> WolfStaffItem.canMenuFocus(player, wolf, aimed))
                : selected != null && WolfStaffItem.canMenuFocus(player, selected, aimed));
        session.lastRefreshTick = level.getGameTime();
        StaffMenuSnapshot snapshot = new StaffMenuSnapshot(opening, session.token, session.dimension,
                ++session.revision, request, session.page, wolves.size(), session.selected, rows,
                selected == null ? null : row(player, selected), abilities, (int) wolves.stream().filter(wolf -> wolf.hasStaffHomeHere() && !wolf.isNoAi()).count(), focus,
                aimed == null ? Component.empty() : boundedName(aimed.getDisplayName()), feedback);
        session.lastSnapshot = snapshot;
        PacketDistributor.sendToPlayer(player, snapshot);
    }

    private static StaffMenuSnapshot.WolfRow row(ServerPlayer player, AbstractWolfismWolf wolf) {
        return new StaffMenuSnapshot.WolfRow(wolf.getUUID(), BuiltInRegistries.ENTITY_TYPE.getKey(wolf.getType()),
                boundedName(wolf.getDisplayName()), Math.max(0, wolf.getHealth()), Math.max(0, wolf.getMaxHealth()),
                player.distanceTo(wolf), wolf.hasWolfStaffCommand() ? wolf.getWolfStaffCommandMode().serializedName() : "automatic",
                wolf.isOrderedToSit() || wolf.isInSittingPose(), wolf.isBaby(), wolf.isWolfStaffRecallActive(), wolf.hasStaffHomeHere() && !wolf.isNoAi());
    }

    private static Component boundedName(Component name) {
        String value = name.getString();
        if (value.length() <= 200) return Component.literal(value);
        int end = Character.isHighSurrogate(value.charAt(199)) ? 199 : 200;
        return Component.literal(value.substring(0, end) + "...");
    }

    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent event) { SESSIONS.remove(event.getEntity().getUUID()); }
    @SubscribeEvent public static void dimension(PlayerEvent.PlayerChangedDimensionEvent event) { SESSIONS.remove(event.getEntity().getUUID()); }
    @SubscribeEvent public static void respawn(PlayerEvent.PlayerRespawnEvent event) { SESSIONS.remove(event.getEntity().getUUID()); }
    @SubscribeEvent public static void stopped(ServerStoppedEvent event) { SESSIONS.clear(); }
    @SubscribeEvent public static void tick(ServerTickEvent.Post event) {
        if (event.getServer().getTickCount() % 20 != 0) return;
        SESSIONS.entrySet().removeIf(entry -> {
            ServerPlayer player = event.getServer().getPlayerList().getPlayer(entry.getKey());
            return player == null || !valid(player, entry.getValue());
        });
    }

    private static final class Session {
        final UUID token = UUID.randomUUID();
        final Identifier dimension;
        final InteractionHand hand;
        final ItemStack stack;
        final int slot;
        final long openedTick;
        long expiresTick, requestTick = Long.MIN_VALUE, nextMutationTick, lastRefreshTick = Long.MIN_VALUE;
        int revision, lastRequest, requestsThisTick, page;
        @Nullable UUID selected;
        @Nullable StaffMenuSnapshot lastSnapshot;
        Session(ServerPlayer player, InteractionHand hand, long now) {
            this.dimension = player.level().dimension().identifier(); this.hand = hand;
            this.stack = player.getItemInHand(hand); this.slot = player.getInventory().getSelectedSlot();
            this.openedTick = now; this.expiresTick = now + SESSION_IDLE_TICKS;
        }
    }
}
