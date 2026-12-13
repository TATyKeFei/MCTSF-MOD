package icu.tatyrealms.tatykefei.body;

import icu.tatyrealms.tatykefei.compat.needsofnature.NatureAppearance;
import icu.tatyrealms.tatykefei.compat.needsofnature.NatureTank;
import icu.tatyrealms.tatykefei.compat.needsofnature.NatureLiquidSources;
import icu.tatyrealms.tatykefei.observer.ObserverChat;
import icu.tatyrealms.tatykefei.compat.carbonchat.CarbonChatCompat;
import icu.tatyrealms.tatykefei.observer.ObserverSync;
import icu.tatyrealms.tatykefei.persistence.StatePersistence;
import icu.tatyrealms.tatykefei.persistence.StateExporter;
import icu.tatyrealms.tatykefei.persistence.StateStore;
import icu.tatyrealms.tatykefei.state.EmptyBodyHolder;
import icu.tatyrealms.tatykefei.state.Form;
import icu.tatyrealms.tatykefei.state.FormHolder;
import icu.tatyrealms.tatykefei.state.HypnosisRestrictions;
import icu.tatyrealms.tatykefei.state.PlayerState;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.mojang.authlib.GameProfile;
import com.mojang.serialization.JsonOps;
import icu.tatyrealms.tatykefei.TSF;
import icu.tatyrealms.tatykefei.block.BodyDisplayBlockEntity;
import icu.tatyrealms.tatykefei.config.TSFServerConfig;
import icu.tatyrealms.tatykefei.compat.trinkets.TrinketsCompat;
import icu.tatyrealms.tatykefei.compat.needsofnature.NeedsOfNatureCompat;
import icu.tatyrealms.tatykefei.compat.needsofnature.NeedsOfNatureHypnosis;
import icu.tatyrealms.tatykefei.compat.needsofnature.NeedsOfNatureTanks;
import icu.tatyrealms.tatykefei.compat.needsofnature.NeedsOfNatureBodies;
import icu.tatyrealms.tatykefei.compat.needsofnature.NeedsOfNatureSkins;
import icu.tatyrealms.tatykefei.compat.needsofnature.NeedsOfNatureProtection;
import icu.tatyrealms.tatykefei.item.TSFItems;
import icu.tatyrealms.tatykefei.item.LatexPotions;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import net.minecraft.core.particles.ParticleTypes;
import icu.tatyrealms.tatykefei.item.ProtectionTotems;
import icu.tatyrealms.tatykefei.mixin.entity.MannequinAccessor;
import icu.tatyrealms.tatykefei.network.Action;
import icu.tatyrealms.tatykefei.network.ActionPayload;
import icu.tatyrealms.tatykefei.network.AnimationPayload;
import icu.tatyrealms.tatykefei.network.BodyAnimation;
import icu.tatyrealms.tatykefei.network.StatePayload;
import icu.tatyrealms.tatykefei.network.VisualState;
import icu.tatyrealms.tatykefei.network.ObserverInventory;
import icu.tatyrealms.tatykefei.network.ObserverPayload;
import icu.tatyrealms.tatykefei.network.SkinLayersPayload;
import icu.tatyrealms.tatykefei.network.HypnosisProgressPayload;
import icu.tatyrealms.tatykefei.network.HypnosisSpeechPayload;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.PlayerChatMessage;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundSetHeldSlotPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.CommonColors;
import net.minecraft.util.Prediction;
import net.minecraft.util.StringUtil;
import net.minecraft.util.Util;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class BodyManager {
    private final BodyRigManager bodyRigs = new BodyRigManager(this);
    public static final String BODY_TAG = "tsf_empty_body";
    public static final String SKIN_TAG = "tsf_folded_skin";
    public static final EntityDimensions BODY_DIMENSIONS = EntityDimensions.fixed(1.0F, 0.275F).withEyeHeight(0.1375F);
    public static final EntityDimensions SKIN_DIMENSIONS = EntityDimensions.fixed(1.0F, 0.375F).withEyeHeight(0.1875F);
    public static final EntityDimensions SLIME_DIMENSIONS = EntityDimensions.fixed(0.52F, 0.52F).withEyeHeight(0.36F);
    public static final EntityDimensions CROUCHING_SLIME_DIMENSIONS = EntityDimensions.fixed(0.86F, 0.312F).withEyeHeight(0.215F);
    private static final Gson GSON = new Gson();
    private static BodyManager instance;
    private final MinecraftServer server;
    private final Path path;
    private final StateStore store;
    private final StatePersistence statePersistence;
    private final BodyProfileLookup bodyProfiles;
    private boolean storageTimersReady;
    private final Map<UUID, Body> storageLocalBodies = new HashMap<>();
    /** 已饿死但尚未从共享存储删除的肉体，避免旧同步包把它重新加载回来。 */
    private final Set<UUID> removedBodies = new HashSet<>();
    private final Map<UUID, Long> cooldowns = new HashMap<>();
    private final Map<UUID, HypnosisSession> hypnosisSessions = new HashMap<>();
    private final Map<UUID, ItemEntity> slimeBottleDrops = new HashMap<>();
    private final Map<UUID, List<UUID>> lastSkinLayers = new HashMap<>();
    /**
     * Skin layers are read by several hot paths (display names, observer targeting and
     * visual broadcasts). Keep the decoded view for the current game tick and invalidate
     * it whenever TSF changes the equipment or periodically to notice external changes.
     */
    private final Map<UUID, CachedSkinLayers> skinLayerCache = new HashMap<>();
    private final Map<UUID, UUID> natureBodies = new HashMap<>();
    private final Set<UUID> pendingNatureRestores = new HashSet<>();
    private final NeedsOfNatureSkins natureSkins = new NeedsOfNatureSkins();
    private final Set<UUID> pendingProjections = new HashSet<>();
    private final Map<UUID, ItemEntity> skinDrops = new HashMap<>();
    private final Map<UUID, Entity> bodyEntities = new HashMap<>();
    private final Map<UUID, Integer> lastSkinRecoverySeconds = new HashMap<>();
    private final Map<UUID, ServerPlayer> observerTargets = new HashMap<>();
    private final Map<UUID, ObserverSync> observerSnapshots = new HashMap<>();
    private boolean switchingBodies;
    private boolean visualsDirty;
    private int ticks;

    public BodyManager(MinecraftServer server) {
        this.server = server;
        this.path = server.getWorldPath(LevelResource.ROOT).resolve("tsf/state.json");
        try {
            this.statePersistence = new StatePersistence(TSFServerConfig.get().storage(), path);
            this.store = statePersistence.load();
            store.bodies.forEach((id, body) -> { if (local(body)) storageLocalBodies.put(id, body); });
        } catch (IOException exception) {
            throw new IllegalStateException("TSF 存储初始化失败，请检查服务器存储配置", exception);
        }
        bodyProfiles = new BodyProfileLookup(server.services().profileRepository(), server.services().sessionService());
        instance = this;
    }

    public static BodyManager get() {
        return instance;
    }

    public static void clear() {
        if (instance != null) {
            BodyManager manager = instance;
            try (StatePersistence persistence = manager.statePersistence) {
                manager.save(true);
            } catch (IOException exception) {
                throw new IllegalStateException("Unable to finish saving TSF state: " + manager.path, exception);
            } finally {
                manager.bodyProfiles.close();
                manager.bodyRigs.close();
                instance = null;
            }
        }
    }

    public static Form form(Player player) {
        return ((FormHolder) player).tsf$getForm();
    }

    public static boolean hypnotized(Player player) {
        return ((FormHolder) player).tsf$isHypnotized();
    }

    public static boolean restricted(Player player, int restriction) {
        return hypnotized(player) && (((FormHolder) player).tsf$hypnosisRestrictions() & restriction) != 0;
    }

    public static boolean spiritSpear(ItemStack stack) {
        return stack.is(TSFItems.POSSESSION_SPEAR) || stack.is(TSFItems.SNATCHING_SPEAR);
    }

    public static Player aimedPlayer(Player player, double distance) {
        Vec3 start = player.getEyePosition();
        Vec3 end = player.pick(distance, 1.0F, false).getLocation();
        var hit = ProjectileUtil.getEntityHitResult(player, start, end,
                player.getBoundingBox().expandTowards(end.subtract(start)).inflate(1),
                entity -> entity.isPickable() && !entity.isSpectator(), start.distanceToSqr(end));
        return hit != null && hit.getEntity() instanceof Player target ? target : null;
    }

    public static boolean emptyBody(Entity entity) {
        return entity instanceof EmptyBodyHolder holder && holder.tsf$isEmptyBody();
    }

    public static boolean foldedSkin(Entity entity) {
        return entity instanceof EmptyBodyHolder holder && holder.tsf$isFoldedSkin();
    }

    public static void message(ServerPlayer player, String key, Object... arguments) {
        player.sendSystemMessage(Component.translatable("message.tsf." + key, arguments));
    }

    private PlayerState state(ServerPlayer player) {
        return store.players.computeIfAbsent(player.getUUID(), ignored -> {
            PlayerState state = new PlayerState();
            state.storageServer = statePersistence.serverId();
            state.homeBody = UUID.randomUUID();
            state.body = state.homeBody;
            return state;
        });
    }

    private Body nativeBody(ServerPlayer player) {
        PlayerState state = state(player);
        if (state.homeBody == null) {
            state.homeBody = player.getUUID();
        }
        return store.bodies.computeIfAbsent(state.homeBody, id -> {
            Body body = new Body();
            body.storageServer = statePersistence.serverId();
            body.id = id;
            // 饿死后重新生成的肉体可能沿用 homeBody 的 ID，需要撤销待删除状态
            removedBodies.remove(id);
            storageLocalBodies.put(id, body);
            body.owner = player.getUUID();
            body.name = player.getGameProfile().name();
            body.profile = ResolvableProfile.CODEC.encodeStart(JsonOps.INSTANCE, player.getProfile()).getOrThrow();
            if (state.form == Form.HUMAN && id.equals(state.body)) {
                body.occupant = player.getUUID();
            }
            locate(body, player);
            return body;
        });
    }

    public void joined(ServerPlayer player) {
        ensureStorageTimers();
        receiveStorage();
        PlayerState state = state(player);
        nativeBody(player);
        if (state.slimeBottleToken == null && state.slimeBottleDimension != null) {
            finishSlimeRelease(player);
        }
        boolean unavailableBody = false;
        if (state.form == Form.HUMAN) {
            Body body = store.bodies.get(state.body);
            if (!local(body) || !player.getUUID().equals(body.occupant)) {
                unavailableBody = true;
                state.form = Form.SLIME;
                state.body = null;
                message(player, "body_unavailable");
            }
        }
        if (state.form == Form.HUMAN && state.zipperReturnForm == Form.HUMAN) {
            storeZipperBody(player, state.zipperReturnBody);
        }
        if (player.isAlive()) {
            Body current = store.bodies.get(state.body);
            if (state.form == Form.HUMAN && current != null) {
                if (!current.playerDataInitialized) {
                    // 旧版活跃肉体的数据只存在原版玩家存档中，首次登录时迁移
                    if (current.natureTank != null) {
                        NeedsOfNatureTanks.restore(player, current.natureTank);
                    }
                    BodyDataStorage.capture(current, player);
                    captureTank(current, player);
                }
                BodyDataStorage.restore(current, player);
                NeedsOfNatureTanks.restore(player, current.natureTank);
            } else {
                if (state.detachedData == null) {
                    state.detachedData = BodyData.detached();
                    // 仅迁移原本就处于离体形态的玩家，不能导入失效肉体的旧背包
                    if (!unavailableBody) {
                        BodyDataStorage.capture(state.detachedData, player);
                    }
                }
                BodyDataStorage.restore(state.detachedData, player);
                NeedsOfNatureTanks.restore(player, null);
            }
        }
        clearHypnosis(player);
        cancelHypnosis(player);
        if (state.spiritHost != null) {
            releaseSpiritAttachment(player);
        }
        applyForm(player);
        Body initialAppearance = state.form == Form.HUMAN ? appearance(player) : store.bodies.get(state.observedBody);
        if (initialAppearance != null && initialAppearance.natureAppearance == null
                && (state.form == Form.HUMAN || player.getUUID().equals(initialAppearance.owner))) {
            initialAppearance.natureAppearance = NeedsOfNatureBodies.capture(player);
        }
        updateNatureBody(player);
        natureSkins.capture(nativeBody(player));
        natureSkins.capture(initialAppearance);
        pendingNatureRestores.add(player.getUUID());
        lastSkinLayers.put(player.getUUID(), layers(player).stream().map(layer -> layer.body.id).toList());
        visualsDirty = true;
        save();
        submitSave();
    }

    public void left(ServerPlayer player) {
        PlayerState state = state(player);
        natureSkins.capture(nativeBody(player));
        natureSkins.capture(appearance(player));
        // 保留防护失败冷却，避免通过重新连接立即重试
        cancelHypnosis(player);
        NeedsOfNatureCompat.endSession(player);
        if (state.spiritHost != null) {
            releaseSpiritAttachment(player);
            returnToBody(player);
        }
        placeConsciousSkins(player);
        updateNatureBody(player);
        Body occupied = store.bodies.get(state.body);
        if (player.isAlive() && state.form == Form.HUMAN && occupied != null
                && (!player.getUUID().equals(occupied.owner) || state.zipperReturnForm != null)) {
            if (state.zipperReturnForm != null) {
                leaveZipper(player, false);
            }
            occupied = store.bodies.get(state.body);
            if (occupied != null && !player.getUUID().equals(occupied.owner)) {
                detach(player, Form.SLIME);
                Body home = nativeBody(player);
                if (local(home) && home.occupant == null && home.zipperCarrier == null && !home.skinned && home.packedToken == null) {
                    Vec3 destination = safePosition(level(home.dimension), new Vec3(home.x, home.y, home.z));
                    if (destination != null) {
                        enter(player, home, destination);
                    }
                }
            }
        }
        if (state.body != null && store.bodies.containsKey(state.body)) {
            locate(store.bodies.get(state.body), player);
        }
        clearHypnosis(player);
        for (ServerPlayer other : server.getPlayerList().getPlayers()) {
            if (player.getUUID().equals(state(other).spiritHost)) {
                releaseSpiritAttachment(other);
            }
            if (player.getUUID().equals(state(other).hypnotist)) {
                clearHypnosis(other);
            }
        }
        cooldowns.remove(player.getUUID());
        pendingProjections.remove(player.getUUID());
        lastSkinLayers.remove(player.getUUID());
        skinLayerCache.remove(player.getUUID());
        captureNatureBody(player);
        natureBodies.remove(player.getUUID());
        pendingNatureRestores.remove(player.getUUID());
        natureSkins.forget(player);
        lastSkinRecoverySeconds.remove(player.getUUID());
        observerTargets.remove(player.getUUID());
        for (ServerPlayer other : server.getPlayerList().getPlayers()) {
            if (other != player) {
                updateObserver(other);
            }
        }
        visualsDirty = true;
        save();
        submitSave();
        statePersistence.release(player.getUUID());
    }

    private void placeConsciousSkins(ServerPlayer player) {
        List<SkinLayer> worn = List.copyOf(layers(player));
        Body body = store.bodies.get(state(player).body);
        boolean removed = false;
        for (SkinLayer layer : worn) {
            if (!consciousSkin(layer.body)) {
                continue;
            }
            layer.remove.run();
            Body skin = layer.body;
            if (body != null) {
                body.skinOrder.remove(skin.id);
            }
            skin.skinToken = UUID.randomUUID();
            skin.skinDropEntity = null;
            skin.skinPlaced = true;
            skin.skinRecoveryAt = server.overworld().getGameTime() + 600;
            locate(skin, player);
            spawnBody(skin);
            removed = true;
        }
        if (removed) {
            refreshInventory(player);
        }
    }

    private boolean consciousSkin(Body skin) {
        return store.players.values().stream().anyMatch(state -> state.form == Form.OBSERVER
                && state.spiritHost == null && skin.id.equals(state.observedBody));
    }

    public void openPhone(ServerPlayer player) {
        if (hypnotized(player)) {
            message(player, "hypnotized");
            return;
        }
        if (!hasPhoneAccess(player)) {
            message(player, "need_phone");
            return;
        }
        if (!hasHypnosisTarget(player)) {
            message(player, "no_hypnosis_target");
            return;
        }
        synchronize(player, true);
    }

    private boolean hasHypnosisTarget(ServerPlayer player) {
        for (ServerPlayer other : server.getPlayerList().getPlayers()) {
            if (player.getUUID().equals(state(other).hypnotist) && hasActiveHypnosis(other)) {
                return true;
            }
        }
        return false;
    }

    private boolean hasPhoneAccess(ServerPlayer player) {
        PlayerState state = state(player);
        Body body = store.bodies.get(state.body);
        return state.form != Form.HUMAN || state.zipperReturnForm != null || body != null && !player.getUUID().equals(body.owner)
                || !layers(player).isEmpty()
                || player.getInventory().contains(stack -> stack.is(TSFItems.PHONE));
    }

    public void handle(ServerPlayer player, ActionPayload payload) {
        if (!player.isAlive()) {
            return;
        }
        if (state(player).slimeBottleToken != null) {
            message(player, "slime_bottled");
            return;
        }
        if (payload.action() == Action.OPEN) {
            if (ready(player)) {
                openPhone(player);
            }
            return;
        }
        if (payload.action() == Action.OPEN_SKINS) {
            if (!hypnotized(player) && state(player).form == Form.HUMAN) {
                synchronizeSkins(player);
            }
            return;
        }
        boolean hypnosisControl = switch (payload.action()) {
            case HYPNOSIS_MOVEMENT, HYPNOSIS_INTERACTION, HYPNOSIS_LOOK, HYPNOSIS_SPEECH -> true;
            default -> false;
        };
        if ((!hypnosisControl && !ready(player)) || hypnotized(player)) {
            return;
        }
        if (payload.action() == Action.REPLACE_SKIN) {
            if (state(player).form == Form.HUMAN) {
                replaceOuterSkin(player, payload.target());
                synchronizeSkins(player);
            }
            return;
        }
        if (state(player).form == Form.OBSERVER && payload.action() != Action.RETURN
                && payload.action() != Action.RESTORE_SKIN && payload.action() != Action.EXIT) {
            message(player, "observing");
            return;
        }
        if (!hasPhoneAccess(player)) {
            message(player, "need_phone");
            return;
        }
        ServerPlayer target = target(payload.target());
        switch (payload.action()) {
            case SLIME_COLOR -> colorSlime(player, payload.target());
            case RESTORE_SKIN -> restoreOwnSkin(player);
            case HYPNOTIZE -> message(player, "hold_phone");
            case RELEASE -> release(player, target);
            case HYPNOSIS_MOVEMENT -> toggleHypnosis(player, target, HypnosisRestrictions.MOVEMENT);
            case HYPNOSIS_INTERACTION -> toggleHypnosis(player, target, HypnosisRestrictions.INTERACTION);
            case HYPNOSIS_LOOK -> toggleHypnosis(player, target, HypnosisRestrictions.LOOK);
            case HYPNOSIS_SPEECH -> toggleHypnosis(player, target, HypnosisRestrictions.SPEECH);
            case OBSERVER_CHAT -> {
                if (state(player).form == Form.HUMAN && !controlledObservers(player).isEmpty()) {
                    state(player).observerChatPrivate = !state(player).observerChatPrivate;
                    message(player, state(player).observerChatPrivate ? "observer_chat_private" : "observer_chat_public");
                    for (ServerPlayer observer : controlledObservers(player)) {
                        message(observer, state(player).observerChatPrivate ? "observer_chat_private_received" : "observer_chat_public_received");
                    }
                    changed();
                }
            }
            case PROJECT -> message(player, "use_projection_potion");
            case EXPEL_SELF -> message(player, "use_expulsion_potion");
            case LEAVE_ZIPPER -> {
                if (state(player).form == Form.HUMAN && state(player).zipperReturnForm != null) {
                    depart(player, Form.SLIME);
                }
            }
            case EXPEL_TARGET -> {
                if (near(player, target, 16) && player.getUUID().equals(state(target).hypnotist)
                        && NeedsOfNatureCompat.canChangeBody(target)) {
                    detach(target, Form.SLIME);
                    message(target, "expelled");
                    changed();
                } else {
                    message(player, "hypnotize_first");
                }
            }
            case POSSESS -> possess(player, target);
            case RETURN -> returnToBody(player);
            case UNDRESS -> undress(player);
            case EXIT -> exit(player);
            default -> {
            }
        }
        if (payload.action() == Action.UNDRESS) {
            synchronizeSkins(player);
        }
    }

    private boolean ready(ServerPlayer player) {
        long now = server.overworld().getGameTime();
        Long previous = cooldowns.get(player.getUUID());
        if (previous != null && now - previous < 8) {
            return false;
        }
        cooldowns.put(player.getUUID(), now);
        return true;
    }

    private ServerPlayer target(String uuid) {
        try {
            return uuid.isEmpty() ? null : server.getPlayerList().getPlayer(UUID.fromString(uuid));
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    private boolean near(ServerPlayer actor, ServerPlayer target, double distance) {
        return target != null && actor != target && target.isAlive() && actor.level() == target.level()
                && actor.distanceToSqr(target) <= distance * distance && actor.hasLineOfSight(target);
    }

    public boolean beginHypnosis(ServerPlayer player, InteractionHand hand) {
        Player aimed = aimedPlayer(player, 16);
        if (!(aimed instanceof ServerPlayer target) || state(player).form != Form.HUMAN
                || hypnotized(player) || !player.isAlive() || player.isSpectator()
                || !player.getItemInHand(hand).is(TSFItems.PHONE)) {
            return false;
        }
        if (state(target).form != Form.HUMAN || target.isSpectator()) {
            message(player, "invalid_target");
            return true;
        }
        if (!ProtectionTotems.canAttempt(player, ProtectionTotems.Kind.HYPNOSIS)) {
            return true;
        }
        hypnosisSessions.put(player.getUUID(), new HypnosisSession(target.getUUID(), server.overworld().getGameTime()));
        player.startUsingItem(hand);
        hypnosisProgress(player, target.getDisplayName().getString(), 0, HypnosisProgressPayload.DURATION_TICKS);
        return true;
    }

    public void cancelHypnosis(ServerPlayer player) {
        if (hypnosisSessions.remove(player.getUUID()) != null) {
            hypnosisProgress(player, "", 0, 0);
        }
    }

    private void hypnosisProgress(ServerPlayer player, String name, int elapsed, int duration) {
        if (ServerPlayNetworking.canSend(player, HypnosisProgressPayload.TYPE)) {
            ServerPlayNetworking.send(player, new HypnosisProgressPayload(name, elapsed, duration));
        }
    }

    public void tickHypnosis(ServerPlayer player) {
        HypnosisSession session = hypnosisSessions.get(player.getUUID());
        if (session == null) {
            player.stopUsingItem();
            return;
        }
        ServerPlayer target = server.getPlayerList().getPlayer(session.target());
        if (!player.isUsingItem() || !player.getUseItem().is(TSFItems.PHONE) || hypnotized(player)
                || state(player).form != Form.HUMAN || !player.isAlive() || player.isSpectator()
                || !near(player, target, 16) || state(target).form != Form.HUMAN || target.isSpectator()
                || aimedPlayer(player, 16) != target) {
            cancelHypnosis(player);
            player.stopUsingItem();
            player.sendSystemMessage(Component.translatable("message.tsf.hypnosis_cancelled"), true);
            return;
        }
        long elapsed = server.overworld().getGameTime() - session.started();
        if (elapsed >= HypnosisProgressPayload.DURATION_TICKS) {
            cancelHypnosis(player);
            player.stopUsingItem();
            hypnotize(player, target);
        } else if (elapsed % 2 == 0) {
            hypnosisProgress(player, target.getDisplayName().getString(), (int) elapsed, HypnosisProgressPayload.DURATION_TICKS);
        }
    }

    private record HypnosisSession(UUID target, long started) {
    }

    public boolean hasActiveHypnosis(ServerPlayer player) {
        PlayerState state = state(player);
        return player.isAlive() && !player.isSpectator() && state.form == Form.HUMAN && state.hypnotist != null
                && state.hypnosisUntil > server.overworld().getGameTime()
                && server.getPlayerList().getPlayer(state.hypnotist) != null && hypnotized(player);
    }

    public void speakAsHypnotized(ServerPlayer actor, HypnosisSpeechPayload payload) {
        if (!actor.isAlive() || actor.isSpectator() || hypnotized(actor) || state(actor).form != Form.HUMAN
                || !hasPhoneAccess(actor) || !ready(actor)) {
            return;
        }
        ServerPlayer target = server.getPlayerList().getPlayer(payload.target());
        if (!near(actor, target, 16) || !hasActiveHypnosis(target) || !actor.getUUID().equals(state(target).hypnotist)) {
            message(actor, "hypnotize_first");
            return;
        }
        String text = payload.message().strip();
        if (text.isEmpty() || text.length() > HypnosisSpeechPayload.MAX_LENGTH
                || text.codePoints().anyMatch(character -> !StringUtil.isAllowedChatCharacter(character))) {
            message(actor, "hypnosis_speech_invalid");
            return;
        }
        if (CarbonChatCompat.speakAsHypnotized(actor, target, text)) {
            return;
        }
        Component decorated = server.getChatDecorator().decorate(target, Component.literal(text));
        server.getPlayerList().broadcastChatMessage(PlayerChatMessage.system(text).withUnsignedContent(decorated),
                actor.createCommandSourceStack(), ChatType.bind(ChatType.CHAT, target));
    }

    private void hypnotize(ServerPlayer player, ServerPlayer target) {
        if (state(player).form != Form.HUMAN || !near(player, target, 16) || state(target).form != Form.HUMAN
                || target.isSpectator()) {
            message(player, "invalid_target");
            return;
        }
        PlayerState state = state(target);
        if (state.hypnotist != null && !player.getUUID().equals(state.hypnotist)) {
            message(player, "already_hypnotized");
            return;
        }
        if (ProtectionTotems.blocks(player, target, ProtectionTotems.Kind.HYPNOSIS)) {
            return;
        }
        target.closeContainer();
        target.stopRiding();
        target.stopUsingItem();
        state.hypnotist = player.getUUID();
        state.hypnosisRestrictions = HypnosisRestrictions.ALL;
        state.hypnosisUntil = server.overworld().getGameTime() + 1200;
        state.anchorDimension = target.level().dimension().identifier().toString();
        state.anchorX = target.getX();
        state.anchorY = target.getY();
        state.anchorZ = target.getZ();
        state.anchorYaw = target.getYRot();
        state.anchorPitch = target.getXRot();
        ((FormHolder) target).tsf$setHypnotized(true);
        ((FormHolder) target).tsf$setHypnosisRestrictions(state.hypnosisRestrictions);
        message(player, "hypnosis_success", target.getDisplayName());
        message(target, "hypnosis_received", player.getDisplayName());
        changed();
    }

    private void release(ServerPlayer player, ServerPlayer target) {
        if (target != null && player.getUUID().equals(state(target).hypnotist)) {
            clearHypnosis(target);
            message(target, "hypnosis_released");
            changed();
        } else {
            message(player, "invalid_target");
        }
    }

    private void clearHypnosis(ServerPlayer player) {
        PlayerState state = state(player);
        state.hypnotist = null;
        state.hypnosisUntil = 0;
        ((FormHolder) player).tsf$setHypnotized(false);
        ((FormHolder) player).tsf$setHypnosisRestrictions(0);
    }

    private void toggleHypnosis(ServerPlayer actor, ServerPlayer target, int restriction) {
        if (target == null || !actor.getUUID().equals(state(target).hypnotist)
                || state(target).hypnosisUntil <= server.overworld().getGameTime()
                || !near(actor, target, 16) || state(target).form != Form.HUMAN) {
            message(actor, "hypnotize_first");
            return;
        }
        PlayerState state = state(target);
        state.hypnosisRestrictions ^= restriction;
        if ((state.hypnosisRestrictions & restriction) != 0) {
            if (restriction == HypnosisRestrictions.MOVEMENT) {
                state.anchorDimension = target.level().dimension().identifier().toString();
                state.anchorX = target.getX();
                state.anchorY = target.getY();
                state.anchorZ = target.getZ();
            }
            if (restriction == HypnosisRestrictions.LOOK) {
                state.anchorYaw = target.getYRot();
                state.anchorPitch = target.getXRot();
            }
            if (restriction == HypnosisRestrictions.INTERACTION) {
                target.closeContainer();
                target.stopUsingItem();
            }
        }
        ((FormHolder) target).tsf$setHypnosisRestrictions(state.hypnosisRestrictions);
        message(target, "hypnosis_rules_changed");
        visualsDirty = true;
    }

    public boolean canProject(ServerPlayer player) {
        return canDrinkBodyPotion(player, false);
    }

    public boolean canDrinkBodyPotion(ServerPlayer player, boolean expulsion) {
        if (!player.isAlive() || hypnotized(player) || player.isSpectator() || state(player).form != Form.HUMAN) {
            message(player, expulsion ? "expulsion_human_only" : "projection_human_only");
            return false;
        }
        if (state(player).expulsionAt != 0) {
            message(player, "expulsion_pending");
            return false;
        }
        return NeedsOfNatureCompat.canChangeBody(player);
    }

    public void queueProjection(ServerPlayer player) {
        pendingProjections.add(player.getUUID());
    }

    public void applyBodyPotion(ServerPlayer player, boolean expulsion) {
        if (!player.isAlive() || player.isSpectator() || hypnotized(player) || state(player).form != Form.HUMAN
                || state(player).expulsionAt != 0 || NeedsOfNatureCompat.isAnimating(player)) {
            return;
        }
        if (expulsion) {
            queueExpulsion(player);
        } else {
            queueProjection(player);
        }
    }

    public void queueExpulsion(ServerPlayer player) {
        PlayerState state = state(player);
        state.expulsionAt = server.overworld().getGameTime() + TSFServerConfig.get().expulsionDelaySeconds * 20L;
        state.expulsionBody = state.body;
        message(player, "expulsion_scheduled", TSFServerConfig.get().expulsionDelaySeconds);
        save();
    }

    public void colorSlime(ServerPlayer player, String value) {
        if (state(player).form != Form.SLIME || player.isSpectator() || !player.isAlive() || hypnotized(player)) {
            message(player, "slime_color_only");
            return;
        }
        String hex = value.startsWith("#") ? value.substring(1) : value;
        if (value.equalsIgnoreCase("reset")) {
            state(player).slimeColor = null;
            message(player, "slime_color_reset");
        } else if (hex.matches("[0-9a-fA-F]{6}")) {
            state(player).slimeColor = Integer.parseInt(hex, 16);
            message(player, "slime_colored", "#" + hex.toUpperCase(java.util.Locale.ROOT));
        } else {
            message(player, "slime_color_invalid");
            return;
        }
        changed();
    }

    public boolean dyeSlime(ServerPlayer player, ServerPlayer target, ItemStack stack) {
        DyeColor dye = stack.get(DataComponents.DYE);
        if (dye == null || state(target).form != Form.SLIME) {
            return false;
        }
        if (stack.isEmpty() || player.isSpectator() || state(player).form == Form.SPIRIT
                || state(player).form == Form.OBSERVER || hypnotized(player) || hypnotized(target)
                || !target.isAlive() || player.level() != target.level() || player.distanceToSqr(target) > 25
                || !player.hasLineOfSight(target)) {
            return true;
        }
        int color = CommonColors.TEXTURE_TINT_COLORS.pick(dye) & 0xFFFFFF;
        if (!java.util.Objects.equals(state(target).slimeColor, color)) {
            state(target).slimeColor = color;
            if (!player.hasInfiniteMaterials()) {
                stack.shrink(1);
            }
            player.level().playSound(null, target, SoundEvents.DYE_USE, SoundSource.PLAYERS, 1.0F, 1.0F);
            refreshInventory(player);
            message(target, "slime_colored", String.format(java.util.Locale.ROOT, "#%06X", color));
            changed();
        }
        return true;
    }

    public boolean bottleSlime(ServerPlayer actor, ServerPlayer target, InteractionHand hand) {
        ItemStack empty = actor.getItemInHand(hand);
        if (!empty.is(Items.GLASS_BOTTLE) || actor.isSpectator() || !actor.isAlive() || hypnotized(actor)
                || state(actor).form != Form.HUMAN && state(actor).form != Form.SLIME
                || !near(actor, target, 5) || state(target).form != Form.SLIME || !ready(actor)
                || !NeedsOfNatureCompat.canChangeBody(target)) {
            return false;
        }
        PlayerState captive = state(target);
        captive.slimeBottleToken = UUID.randomUUID();
        locateSlimeBottle(captive, actor);
        ItemStack bottle = new ItemStack(TSFItems.BOTTLED_SLIME);
        CompoundTag data = new CompoundTag();
        data.putString("tsf_slime", target.getUUID().toString());
        data.putString("tsf_slime_token", captive.slimeBottleToken.toString());
        bottle.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
        bottle.set(DataComponents.CUSTOM_NAME, Component.translatable("item.tsf.named_bottled_slime", target.getGameProfile().name()));
        bottle.set(DataComponents.POTION_CONTENTS, new net.minecraft.world.item.alchemy.PotionContents(
                java.util.Optional.empty(), java.util.Optional.of(captive.slimeColor == null ? 0x76C853 : captive.slimeColor),
                List.of(), java.util.Optional.empty()));
        empty.shrink(1);
        if (empty.isEmpty()) {
            actor.setItemInHand(hand, bottle);
        } else if (!actor.getInventory().add(bottle)) {
            actor.drop(bottle, false, Prediction.SERVER_ONLY);
        }
        target.closeContainer();
        target.stopUsingItem();
        target.stopRiding();
        captive.form = Form.OBSERVER;
        captive.observedBody = null;
        captive.observerFallback = null;
        clearHypnosis(target);
        applyForm(target);
        updateSlimeBottleObserver(target);
        refreshInventory(actor);
        message(actor, "slime_captured", target.getGameProfile().name());
        message(target, "slime_bottled");
        changed();
        return true;
    }

    private PlayerState bottledSlime(ItemStack stack) {
        if (!stack.is(TSFItems.BOTTLED_SLIME) || stack.isEmpty()) {
            return null;
        }
        CompoundTag data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        try {
            PlayerState captive = store.players.get(UUID.fromString(data.getStringOr("tsf_slime", "")));
            return captive != null && (!statePersistence.shared() || statePersistence.serverId().equals(captive.storageServer))
                    && captive.slimeBottleToken != null
                    && captive.slimeBottleToken.toString().equals(data.getStringOr("tsf_slime_token", "")) ? captive : null;
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    public boolean releaseSlimeBottle(ServerPlayer actor, InteractionHand hand, Vec3 origin) {
        ItemStack stack = actor.getItemInHand(hand);
        PlayerState captive = bottledSlime(stack);
        if (actor.isSpectator() || !actor.isAlive() || hypnotized(actor) || state(actor).form == Form.SPIRIT
                || captive == null || actor.distanceToSqr(origin) > 36) {
            message(actor, "invalid_slime_bottle");
            return false;
        }
        Vec3 destination = safePosition(actor.level(), origin);
        if (destination == null || !actor.level().mayInteract(actor, BlockPos.containing(destination))) {
            message(actor, "no_space");
            return false;
        }
        releaseSlime(captive, actor.level(), destination);
        stack.shrink(1);
        ItemStack empty = new ItemStack(Items.GLASS_BOTTLE);
        if (stack.isEmpty()) {
            actor.setItemInHand(hand, empty);
        } else if (!actor.getInventory().add(empty)) {
            actor.drop(empty, false, Prediction.SERVER_ONLY);
        }
        refreshInventory(actor);
        changed();
        return true;
    }

    public void breakSlimeBottle(ItemEntity item) {
        PlayerState captive = bottledSlime(item.getItem());
        if (captive != null) {
            Vec3 destination = safePosition((ServerLevel) item.level(), item.position());
            releaseSlime(captive, (ServerLevel) item.level(), destination == null ? item.position() : destination);
            changed();
        }
    }

    private void releaseSlime(PlayerState captive, ServerLevel level, Vec3 destination) {
        slimeBottleDrops.remove(captive.slimeBottleToken);
        captive.slimeBottleToken = null;
        captive.form = Form.SLIME;
        captive.slimeBottleDimension = level.dimension().identifier().toString();
        captive.slimeBottleX = destination.x;
        captive.slimeBottleY = destination.y;
        captive.slimeBottleZ = destination.z;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (state(player) == captive) {
                finishSlimeRelease(player);
                break;
            }
        }
    }

    private void finishSlimeRelease(ServerPlayer player) {
        PlayerState captive = state(player);
        player.setCamera(player);
        player.setGameMode(GameType.byName(captive.savedGameMode, GameType.SURVIVAL));
        restoreAbilities(player, captive);
        captive.form = Form.SLIME;
        applyForm(player);
        player.teleportTo(level(captive.slimeBottleDimension), captive.slimeBottleX, captive.slimeBottleY,
                captive.slimeBottleZ, Set.of(), player.getYRot(), player.getXRot(), false);
        captive.slimeBottleDimension = null;
        message(player, "slime_released");
    }

    private void locateSlimeBottle(PlayerState captive, Entity location) {
        captive.slimeBottleDimension = location.level().dimension().identifier().toString();
        captive.slimeBottleX = location.getX();
        captive.slimeBottleY = location.getY();
        captive.slimeBottleZ = location.getZ();
    }

    private void updateSlimeBottleObserver(ServerPlayer player) {
        PlayerState captive = state(player);
        Entity camera = null;
        for (ServerPlayer carrier : server.getPlayerList().getPlayers()) {
            if (carrier != player && !carrier.isSpectator()
                    && carrier.getInventory().contains(stack -> bottledSlime(stack) == captive)) {
                camera = carrier;
                break;
            }
        }
        ItemEntity drop = slimeBottleDrops.get(captive.slimeBottleToken);
        if (camera == null && drop != null && !drop.isRemoved() && bottledSlime(drop.getItem()) == captive) {
            camera = drop;
        }
        if (camera != null) {
            locateSlimeBottle(captive, camera);
        }
        ServerLevel destination = level(captive.slimeBottleDimension);
        if (player.level() != destination || camera == null
                && player.distanceToSqr(captive.slimeBottleX, captive.slimeBottleY, captive.slimeBottleZ) > 1) {
            player.setCamera(player);
            player.teleportTo(destination, captive.slimeBottleX, captive.slimeBottleY, captive.slimeBottleZ,
                    Set.of(), player.getYRot(), player.getXRot(), false);
        }
        Entity view = camera == null ? player : camera;
        if (player.getCamera() != view) {
            player.setCamera(view);
        }
    }

    public boolean equipZipper(ServerPlayer player, ItemStack stack) {
        if (!stack.is(TSFItems.ZIPPER) || stack.isEmpty() || hypnotized(player)
                || player.isSpectator() || state(player).form != Form.HUMAN) {
            message(player, "zipper_human_only");
            return false;
        }
        if (!NeedsOfNatureCompat.canChangeBody(player)) {
            return false;
        }
        if (!TrinketsCompat.equipNecklace(player, stack)) {
            message(player, "zipper_no_slot");
            return false;
        }
        stack.shrink(1);
        refreshInventory(player);
        message(player, "zipper_equipped");
        changed();
        return true;
    }

    public boolean wearingZipper(ServerPlayer player) {
        return player != null && state(player).form == Form.HUMAN && TrinketsCompat.slots(player).stream()
                .anyMatch(slot -> slot.name().startsWith("chest/necklace/") && slot.stack().is(TSFItems.ZIPPER));
    }

    private boolean wearingZipper(Body body) {
        return body != null && body.accessories.entrySet().stream().anyMatch(entry ->
                entry.getKey().startsWith("chest/necklace/") && decodeItem(entry.getValue()).is(TSFItems.ZIPPER));
    }

    public boolean equipBodyZipper(Entity entity, ItemStack stack) {
        Body body = bodyForEntity(entity);
        if (body == null || !emptyBody(entity) || !stack.is(TSFItems.ZIPPER) || stack.isEmpty()
                || !TrinketsCompat.available() || wearingZipper(body)
                || body.accessories.containsKey("chest/necklace/0")) {
            return false;
        }
        body.accessories.put("chest/necklace/0", encodeItem(stack.copyWithCount(1)));
        stack.shrink(1);
        changed();
        return true;
    }

    private void enterEmptyZipper(ServerPlayer player, Body body, Vec3 destination) {
        changeBodies(List.of(player), body, () -> {
            enterEmptyBodyZipper(player, body, destination);
            return null;
        });
    }

    private void enterEmptyBodyZipper(ServerPlayer player, Body body, Vec3 destination) {
        PlayerState state = state(player);
        UUID returnBody = state.zipperReturnForm == null ? state.body : state.zipperReturnBody;
        Form returnForm = state.zipperReturnForm == null ? state.form : state.zipperReturnForm;
        if (state.form == Form.HUMAN) {
            detach(player, Form.SPIRIT);
        }
        if (returnForm == Form.HUMAN) {
            storeZipperBody(player, returnBody);
        }
        enter(player, body, destination);
        state.zipperReturnBody = returnBody;
        state.zipperReturnForm = returnForm;
        message(player, "zipper_entered", body.name);
        changed();
        playAnimation(player, BodyAnimation.WEAR_SKIN);
    }

    public boolean enterZipper(ServerPlayer player, ServerPlayer target) {
        if (!wearingZipper(target)) {
            return false;
        }
        return changeBodies(List.of(player, target), null, () -> enterBodyZipper(player, target));
    }

    private boolean enterBodyZipper(ServerPlayer player, ServerPlayer target) {
        if (!wearingZipper(target)) {
            return false;
        }
        if (hypnotized(player) || !ready(player) || player.isSpectator() || state(player).form == Form.OBSERVER) {
            return true;
        }
        if (!near(player, target, 5) || target.isSpectator() || state(target).form != Form.HUMAN) {
            message(player, "invalid_target");
            return true;
        }
        if (state(player).form != Form.HUMAN && !ProtectionTotems.canAttempt(player, ProtectionTotems.Kind.POSSESSION)) {
            return true;
        }
        if (state(player).form == Form.SLIME && NeedsOfNatureProtection.protects(target)) {
            NeedsOfNatureProtection.notifyBlocked(player, target.getUUID(), target.getGameProfile().name());
            return true;
        }
        if (!NeedsOfNatureCompat.canChangeBody(player) || !NeedsOfNatureCompat.canChangeBody(target)) {
            return true;
        }
        Body body = store.bodies.get(state(target).body);
        Vec3 destination = body == null ? null : safePosition(target.level(), target.position());
        if (destination == null) {
            message(player, "no_space");
            return true;
        }
        PlayerState state = state(player);
        UUID returnBody = state.zipperReturnForm == null ? state.body : state.zipperReturnBody;
        Form returnForm = state.zipperReturnForm == null ? state.form : state.zipperReturnForm;
        if (state.form == Form.HUMAN) {
            detach(player, Form.SPIRIT);
        }
        if (returnForm == Form.HUMAN) {
            storeZipperBody(player, returnBody);
        }
        transferControl(player, target, body, destination);
        state(player).zipperReturnBody = returnBody;
        state(player).zipperReturnForm = returnForm;
        message(player, "zipper_entered", body.name);
        changed();
        playAnimation(player, BodyAnimation.WEAR_SKIN);
        return true;
    }

    private void leaveZipper(ServerPlayer player) {
        leaveZipper(player, true);
    }

    private void leaveZipper(ServerPlayer player, boolean animate) {
        changeBodies(List.of(player), null, () -> {
            leaveBodyZipper(player, animate);
            return null;
        });
    }

    private void leaveBodyZipper(ServerPlayer player, boolean animate) {
        Vec3 exit = safePosition(player.level(), player.position(), true);
        if (exit == null) {
            message(player, "no_space");
            return;
        }
        UUID returnBody = state(player).zipperReturnBody;
        Form returnForm = state(player).zipperReturnForm;
        detach(player, returnForm == Form.SPIRIT ? Form.SPIRIT : Form.SLIME);
        player.teleportTo(player.level(), exit.x, exit.y, exit.z, Set.of(), player.getYRot(), player.getXRot(), false);
        boolean returned = returnFromZipper(player, returnBody, returnForm);
        changed();
        if (returned && animate) {
            playAnimation(player, BodyAnimation.POSSESS);
        }
    }

    private void storeZipperBody(ServerPlayer player, UUID returnBody) {
        Body previous = store.bodies.get(returnBody);
        if (previous != null && previous.occupant == null && !previous.skinned && previous.packedToken == null
                && (previous.zipperCarrier == null || player.getUUID().equals(previous.zipperCarrier))) {
            removeBodyEntity(previous);
            previous.zipperCarrier = player.getUUID();
        }
    }

    private void releaseZipperBody(ServerPlayer player) {
        Body previous = store.bodies.get(state(player).zipperReturnBody);
        if (previous != null && player.getUUID().equals(previous.zipperCarrier)) {
            previous.zipperCarrier = null;
            locate(previous, player);
            Vec3 destination = safePosition(player.level(), player.position(), true);
            if (destination != null) {
                previous.x = destination.x;
                previous.y = destination.y;
                previous.z = destination.z;
            }
            spawnBody(previous);
        }
    }

    private boolean returnFromZipper(ServerPlayer player, UUID returnBody, Form returnForm) {
        Body previous = store.bodies.get(returnBody);
        Vec3 destination = previous != null && previous.occupant == null && previous.zipperCarrier == null
                && !previous.skinned && previous.packedToken == null
                ? safePosition(level(previous.dimension), new Vec3(previous.x, previous.y, previous.z)) : null;
        if (destination != null) {
            enter(player, previous, destination);
            message(player, "zipper_returned");
        } else {
            message(player, returnForm == Form.SPIRIT ? "projected" : "expelled");
        }
        return destination != null;
    }

    public void depart(ServerPlayer player, Form form) {
        if (hypnotized(player) || state(player).form == Form.OBSERVER || !NeedsOfNatureCompat.canChangeBody(player)) {
            return;
        }
        if (form == Form.SLIME && state(player).form == Form.HUMAN && state(player).zipperReturnForm != null) {
            leaveZipper(player);
            return;
        }
        if (state(player).form == form) {
            message(player, "already_form");
            return;
        }
        if (state(player).form == Form.HUMAN
                && BodyPhysics.findPosition(player.level(), player.position(), BODY_DIMENSIONS) == null) {
            message(player, "no_space");
            return;
        }
        detach(player, form);
        message(player, form == Form.SPIRIT ? "projected" : "expelled");
        changed();
    }

    private void detach(ServerPlayer player, Form form) {
        changeBodies(List.of(player), null, () -> {
            detachBody(player, form);
            return null;
        });
    }

    private void detachBody(ServerPlayer player, Form form) {
        PlayerState state = state(player);
        releaseZipperBody(player);
        state.zipperReturnBody = null;
        state.zipperReturnForm = null;
        state.expulsionAt = 0;
        state.expulsionBody = null;
        player.closeContainer();
        player.stopRiding();
        player.stopUsingItem();
        if (state.form == Form.HUMAN) {
            captureNatureBody(player);
            saveAbilities(player, state);
            Body body = store.bodies.get(state.body);
            if (body == null) {
                body = nativeBody(player);
            }
            body.skinnableHypnotized = hypnotized(player);
            body.skinnableDowned = NeedsOfNatureCompat.isDowned(player);
            layers(player);
            captureBody(body, player);
            body.health = Math.max(1, body.health);
            locate(body, player);
            body.occupant = null;
            if (state.detachedData == null) {
                state.detachedData = BodyData.detached();
            }
            BodyDataStorage.restore(state.detachedData, player);
            NeedsOfNatureTanks.restore(player, null);
            spawnBody(body);
            refreshInventory(player);
        }
        restoreAbilities(player, state);
        state.body = null;
        state.form = form;
        clearLatex(player);
        state.spiritHost = null;
        state.observedBody = null;
        state.observerFallback = null;
        lastSkinLayers.put(player.getUUID(), List.of());
        clearHypnosis(player);
        cancelHypnosis(player);
        applyForm(player);
        updateNatureBody(player);
        player.teleportTo(player.level(), player.getX(), player.getY() + 0.15, player.getZ(), Set.of(),
                player.getYRot(), player.getXRot(), false);
    }

    private void saveAbilities(ServerPlayer player, PlayerState state) {
        state.savedGameMode = player.gameMode().getName();
        Abilities abilities = player.getAbilities();
        state.savedMayFly = abilities.mayfly;
        state.savedFlying = abilities.flying;
        state.savedInvulnerable = abilities.invulnerable;
        state.savedNoGravity = player.isNoGravity();
    }

    private void restoreAbilities(ServerPlayer player, PlayerState state) {
        Abilities abilities = player.getAbilities();
        abilities.mayfly = state.savedMayFly;
        abilities.flying = state.savedFlying;
        abilities.invulnerable = state.savedInvulnerable;
        player.setNoGravity(state.savedNoGravity);
        player.noPhysics = player.isSpectator();
        player.onUpdateAbilities();
    }

    private void applyForm(ServerPlayer player) {
        PlayerState state = state(player);
        ((FormHolder) player).tsf$setForm(state.form);
        if (state.form == Form.OBSERVER && !player.isSpectator()) {
            player.setGameMode(GameType.SPECTATOR);
        }
        if (state.form == Form.SPIRIT) {
            player.getAbilities().mayfly = true;
            player.getAbilities().flying = true;
            player.getAbilities().invulnerable = true;
            player.setNoGravity(true);
            player.noPhysics = false;
            player.onUpdateAbilities();
        }
        updateSpiritSpears(player);
        player.fallDistance = 0;
    }

    private void updateSpiritSpears(ServerPlayer player) {
        boolean spirit = state(player).form == Form.SPIRIT;
        boolean possession = false;
        boolean snatching = false;
        boolean changed = false;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (!spiritSpear(stack)) {
                continue;
            }
            boolean duplicate = stack.is(TSFItems.POSSESSION_SPEAR) ? possession : snatching;
            if (!spirit || duplicate) {
                player.getInventory().setItem(slot, ItemStack.EMPTY);
                changed = true;
            } else {
                possession |= stack.is(TSFItems.POSSESSION_SPEAR);
                snatching |= stack.is(TSFItems.SNATCHING_SPEAR);
                if (stack.getCount() != 1) {
                    stack.setCount(1);
                    changed = true;
                }
            }
        }
        if (spirit && !possession) {
            changed |= player.getInventory().add(new ItemStack(TSFItems.POSSESSION_SPEAR));
        }
        if (spirit && !snatching) {
            changed |= player.getInventory().add(new ItemStack(TSFItems.SNATCHING_SPEAR));
        }
        if (changed) {
            refreshInventory(player);
        }
    }

    public boolean hitSpiritSpear(ServerPlayer player, ServerPlayer target, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!player.isAlive() || player.isSpectator() || hypnotized(player)
                || restricted(player, HypnosisRestrictions.INTERACTION) || state(player).form != Form.SPIRIT
                || !spiritSpear(stack) || !player.isUsingItem() || player.getUsedItemHand() != hand
                || !validPossessionTarget(player, target) || !ready(player)) {
            return false;
        }
        if (stack.is(TSFItems.POSSESSION_SPEAR)) {
            attachSpirit(player, target);
        } else {
            takeOver(player, target, true);
        }
        boolean affected = state(player).form != Form.SPIRIT;
        if (affected) {
            player.stopUsingItem();
        }
        return affected;
    }

    private boolean validPossessionTarget(ServerPlayer player, ServerPlayer target) {
        return target != null && player != target && target.isAlive() && player.level() == target.level()
                && state(target).form == Form.HUMAN && !target.isSpectator();
    }

    private void attachSpirit(ServerPlayer player, ServerPlayer target) {
        if (!ProtectionTotems.canAttempt(player, ProtectionTotems.Kind.POSSESSION)) {
            return;
        }
        if (!NeedsOfNatureCompat.canChangeBody(player) || !NeedsOfNatureCompat.canChangeBody(target)) {
            return;
        }
        if (ProtectionTotems.blocks(player, target, ProtectionTotems.Kind.POSSESSION)) {
            return;
        }
        PlayerState state = state(player);
        state.spiritHost = target.getUUID();
        state.observedBody = state(target).body;
        state.observerFallback = target.getUUID();
        state.form = Form.OBSERVER;
        applyForm(player);
        changed();
    }

    private void releaseSpiritAttachment(ServerPlayer player) {
        PlayerState state = state(player);
        ServerPlayer host = server.getPlayerList().getPlayer(state.spiritHost);
        Entity position = host == null ? player : host;
        Vec3 destination = position.position();
        ServerLevel level = (ServerLevel) position.level();
        player.setCamera(player);
        player.setGameMode(GameType.byName(state.savedGameMode, GameType.SURVIVAL));
        restoreAbilities(player, state);
        state.form = Form.SPIRIT;
        state.spiritHost = null;
        state.observedBody = null;
        state.observerFallback = null;
        applyForm(player);
        player.teleportTo(level, destination.x, destination.y, destination.z, Set.of(),
                player.getYRot(), player.getXRot(), false);
        player.setDeltaMovement(Vec3.ZERO);
        message(player, "spirit_detached");
        visualsDirty = true;
    }

    private void exit(ServerPlayer player) {
        if (state(player).spiritHost != null) {
            releaseSpiritAttachment(player);
            changed();
            return;
        }
        Body body = store.bodies.get(state(player).body);
        if (state(player).form == Form.SPIRIT) {
            return;
        }
        if (state(player).form == Form.HUMAN && state(player).zipperReturnForm == null
                && body != null && !player.getUUID().equals(body.owner)) {
            depart(player, Form.SPIRIT);
        } else if (state(player).form != Form.HUMAN || state(player).zipperReturnForm != null) {
            returnToBody(player);
        } else {
            undress(player);
        }
    }

    public void possess(ServerPlayer player, ServerPlayer target) {
        if (state(player).form == Form.SPIRIT) {
            message(player, "use_spirit_spear");
            return;
        }
        takeOver(player, target, false);
    }

    private void takeOver(ServerPlayer player, ServerPlayer target, boolean spearHit) {
        if ((state(player).form != Form.SPIRIT && state(player).form != Form.SLIME) || player.isSpectator()) {
            message(player, "leave_first");
            return;
        }
        if (!validPossessionTarget(player, target) || !spearHit && !near(player, target, 5)) {
            message(player, "invalid_target");
            return;
        }
        if (!ProtectionTotems.canAttempt(player, ProtectionTotems.Kind.POSSESSION)) {
            return;
        }
        if (!NeedsOfNatureCompat.canChangeBody(player) || !NeedsOfNatureCompat.canChangeBody(target)) {
            return;
        }
        Body body = store.bodies.get(state(target).body);
        Vec3 destination = body == null ? null : safePosition(target.level(), target.position());
        if (destination == null) {
            message(player, "no_space");
            return;
        }
        BodyAnimation animation = BodyAnimation.TAKEOVER;
        if (state(player).form == Form.SLIME && NeedsOfNatureProtection.protects(target)) {
            NeedsOfNatureProtection.notifyBlocked(player, target.getUUID(), target.getGameProfile().name());
            return;
        }
        if (ProtectionTotems.blocks(player, target, ProtectionTotems.Kind.POSSESSION)) {
            return;
        }
        transferControl(player, target, body, destination);
        changed();
        playAnimation(player, animation);
    }

    private void transferControl(ServerPlayer player, ServerPlayer target, Body body, Vec3 destination) {
        changeBodies(List.of(player, target), body, () -> {
            transferBodyControl(player, target, body, destination);
            return null;
        });
    }

    private void transferBodyControl(ServerPlayer player, ServerPlayer target, Body body, Vec3 destination) {
        UUID returnBody = state(target).zipperReturnBody;
        Form returnForm = state(target).zipperReturnForm;
        detach(target, returnForm == null ? Form.OBSERVER : returnForm == Form.SPIRIT ? Form.SPIRIT : Form.SLIME);
        enter(player, body, destination);
        if (returnForm == null) {
            state(target).observedBody = body.id;
            state(target).observerFallback = player.getUUID();
        } else {
            returnFromZipper(target, returnBody, returnForm);
        }
    }

    boolean interactDisplayedBody(ServerPlayer player, Body body) {
        boolean equip = player.getMainHandItem().is(TSFItems.ZIPPER);
        boolean enter = !player.isShiftKeyDown() && (state(player).form != Form.HUMAN
                || player.getMainHandItem().isEmpty() && wearingZipper(body));
        if (!equip && !enter) {
            return false;
        }
        Entity entity = body.entityId == null ? null : player.level().getEntity(body.entityId);
        if (entity != null) {
            interactBody(player, entity);
        }
        return true;
    }

    public boolean interactBody(ServerPlayer player, Entity entity) {
        if (!emptyBody(entity)) {
            return false;
        }
        Body mounted = bodyForEntity(entity);
        if (mounted != null && mounted.displayMounted && player.isShiftKeyDown()) {
            bodyRigs.openSettings(player, BlockPos.of(mounted.displayPosition), localBodies().values());
            return true;
        }
        if (hypnotized(player) || state(player).form == Form.OBSERVER || !ready(player)
                || !NeedsOfNatureCompat.canChangeBody(player)) {
            return true;
        }
        Body body = foldedSkin(entity) ? placedSkinForEntity(entity) : bodyForEntity(entity);
        BodyRigPose pickingPose = BodyPicking.serverPose(entity);
        if (body == null || entity.level() != player.level()
                || (pickingPose != null ? !BodyPicking.canInteract(player, entity, pickingPose)
                    : player.distanceToSqr(entity) > 25 || !canSeeEmptyBody(player, body, entity))) {
            return true;
        }
        if (body.skinPlaced) {
            if (player.getMainHandItem().is(TSFItems.SKIN_KNIFE)) {
                restorePlacedSkin(player, body);
            } else if (state(player).form == Form.HUMAN || state(player).form == Form.SLIME) {
                removeBodyEntity(body);
                body.skinPlaced = false;
                body.skinRecoveryAt = 0;
                giveSkin(player, body);
                changed();
            }
        } else if (player.getMainHandItem().is(TSFItems.ZIPPER)) {
            if (equipBodyZipper(entity, player.getMainHandItem())) {
                refreshInventory(player);
                message(player, "zipper_equipped");
            } else {
                message(player, "zipper_no_slot");
            }
        } else if (!player.isShiftKeyDown() && state(player).form == Form.HUMAN
                && player.getMainHandItem().isEmpty() && wearingZipper(body)) {
            Vec3 destination = emptyBodyEntryPosition(player, body, entity);
            if (destination == null) {
                message(player, "no_space");
            } else {
                enterEmptyZipper(player, body, destination);
            }
        } else if (player.isShiftKeyDown()) {
            pickUpBody(player, body);
        } else if (player.getMainHandItem().is(TSFItems.SKIN_KNIFE)) {
            skinBody(player, body);
        } else if (state(player).form == Form.HUMAN) {
            message(player, "leave_first");
        } else {
            Vec3 destination = emptyBodyEntryPosition(player, body, entity);
            if (destination == null) {
                message(player, "no_space");
            } else if (!protectBody(player, body, ProtectionTotems.Kind.POSSESSION)) {
                BodyAnimation animation = state(player).form == Form.SLIME ? BodyAnimation.ENTER_BODY : BodyAnimation.POSSESS;
                enter(player, body, destination);
                message(player, "entered", body.name);
                changed();
                playAnimation(player, animation);
            }
        }
        return true;
    }

    boolean canSeeEmptyBody(ServerPlayer player, Body body, Entity entity) {
        if (player.hasLineOfSight(entity)) {
            return true;
        }
        if (!body.displayMounted) {
            return false;
        }
        var hit = player.level().clip(new ClipContext(player.getEyePosition(), entity.getBoundingBox().getCenter(),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        return hit.getType() == HitResult.Type.MISS
                || hit.getBlockPos().asLong() == body.displayPosition;
    }

    private Vec3 emptyBodyEntryPosition(ServerPlayer player, Body body, Entity entity) {
        Vec3 origin = body.displayMounted
                ? new Vec3(entity.getX(), entity.getBoundingBox().minY, entity.getZ()) : entity.position();
        return safePosition(player.level(), origin);
    }

    public Body bodyForEntity(Entity entity) {
        for (Body body : store.bodies.values()) {
            if (local(body) && entity.getUUID().equals(body.entityId) && body.occupant == null && !body.skinned
                    && body.packedToken == null && body.zipperCarrier == null) {
                return body;
            }
        }
        return null;
    }

    private Body placedSkinForEntity(Entity entity) {
        return store.bodies.values().stream().filter(body -> local(body) && body.skinPlaced && body.skinned
                && entity.getUUID().equals(body.entityId)).findFirst().orElse(null);
    }

    public boolean placeSkin(ServerPlayer player, UseOnContext context) {
        if (hypnotized(player) || player.isSpectator() || state(player).form != Form.HUMAN || !ready(player)
                || !NeedsOfNatureCompat.canChangeBody(player)) {
            return false;
        }
        Body body = skinBody(context.getItemInHand());
        if (body == null || !body.skinned || controller(body, new HashSet<>()) != player
                || layers(player).stream().anyMatch(layer -> layer.body == body)) {
            message(player, "invalid_skin");
            return false;
        }
        BlockPos position = new BlockPlaceContext(context).getClickedPos();
        Vec3 destination = Vec3.atBottomCenterOf(position);
        AABB bounds = SKIN_DIMENSIONS.makeBoundingBox(destination);
        if (player.distanceToSqr(destination) > 36 || !player.level().mayInteract(player, position)
                || !player.mayUseItemAt(position, context.getClickedFace(), context.getItemInHand())
                || !player.level().isInWorldBounds(position) || !player.level().getWorldBorder().isWithinBounds(bounds)
                || !player.level().noBlockCollision(null, bounds)) {
            message(player, "no_space");
            return false;
        }
        locate(body, player);
        body.x = destination.x;
        body.y = destination.y;
        body.z = destination.z;
        body.skinPlaced = true;
        body.skinDropEntity = null;
        body.skinRecoveryAt = server.overworld().getGameTime() + 600;
        consumePlacedItem(player, context);
        spawnBody(body);
        refreshInventory(player);
        message(player, "skin_placed", body.name);
        changed();
        return true;
    }

    private void restorePlacedSkin(ServerPlayer player, Body body) {
        if (state(player).form != Form.HUMAN) {
            return;
        }
        Vec3 destination = safePosition(level(body.dimension), new Vec3(body.x, body.y, body.z));
        if (destination == null) {
            message(player, "no_space");
            return;
        }
        removeBodyEntity(body);
        body.skinPlaced = false;
        body.skinned = false;
        body.skinRecoveryAt = 0;
        body.x = destination.x;
        body.y = destination.y;
        body.z = destination.z;
        spawnBody(body);
        player.getMainHandItem().hurtAndBreak(2, player, InteractionHand.MAIN_HAND.asEquipmentSlot());
        changed();
    }

    public boolean hitSkin(ServerPlayer player, Entity entity) {
        if (!foldedSkin(entity)) {
            return false;
        }
        if (hypnotized(player) || player.isSpectator() || state(player).form == Form.SPIRIT || !ready(player)
                || player.distanceToSqr(entity) > 25 || !player.hasLineOfSight(entity)
                || !NeedsOfNatureCompat.canChangeBody(player)) {
            return true;
        }
        Body body = placedSkinForEntity(entity);
        if (body != null) {
            removeBodyEntity(body);
            body.skinPlaced = false;
            ItemEntity drop = new ItemEntity(level(body.dimension), body.x, body.y + 0.1, body.z, createSkin(body));
            drop.setDefaultPickUpDelay();
            level(body.dimension).addFreshEntity(drop);
            changed();
        }
        return true;
    }

    private int skinRecoverySeconds(ServerPlayer player) {
        PlayerState state = state(player);
        Body body = state.form == Form.OBSERVER ? store.bodies.get(state.observedBody) : null;
        if (body == null || !body.skinned || body.skinRecoveryAt == 0
                || !body.skinPlaced && body.skinDropEntity == null || controller(body, new HashSet<>()) != null) {
            return -1;
        }
        return (int) Math.max(0, (body.skinRecoveryAt - server.overworld().getGameTime() + 19) / 20);
    }

    private void restoreOwnSkin(ServerPlayer player) {
        if (skinRecoverySeconds(player) != 0) {
            message(player, "skin_recovery_unavailable");
            return;
        }
        Body body = store.bodies.get(state(player).observedBody);
        Vec3 destination = safePosition(level(body.dimension), new Vec3(body.x, body.y, body.z));
        if (destination == null) {
            message(player, "no_space");
            return;
        }
        removeBodyEntity(body);
        if (body.skinDropEntity != null) {
            Entity drop = level(body.dimension).getEntity(body.skinDropEntity);
            if (drop instanceof ItemEntity item && skinBody(item.getItem()) == body) {
                drop.discard();
            }
        }
        skinDrops.remove(body.id);
        body.skinDropEntity = null;
        body.skinRecoveryAt = 0;
        body.skinPlaced = false;
        body.skinned = false;
        body.skinToken = UUID.randomUUID();
        body.x = destination.x;
        body.y = destination.y;
        body.z = destination.z;
        spawnBody(body);
        changed();
    }

    public void giveBody(ServerPlayer player, ServerPlayer recipient) {
        giveBody(player.getUUID(), player.getGameProfile().name(), player.getProfile(), freshNatureBody(player), recipient);
    }

    public CompletableFuture<Optional<GameProfile>> resolveBodyProfile(String name, UUID id) {
        return bodyProfiles.resolve(name, id);
    }

    public ResolvableProfile latexProfile(NatureLiquidSources.Source source) {
        ServerPlayer online = server.getPlayerList().getPlayer(source.uuid());
        if (online != null) {
            return online.getProfile();
        }
        Body body = store.bodies.get(source.uuid());
        if (body != null && source.uuid().equals(body.owner) && body.profile != null) {
            return profile(body);
        }
        return source.uuid().version() == 4 ? ResolvableProfile.createUnresolved(source.uuid())
                : ResolvableProfile.createUnresolved(source.name());
    }

    public void applyLatexPotion(ServerPlayer player, UUID source, ResolvableProfile profile, int level) {
        applyLatexEffect(player, source, profile, LatexPotions.effect(level));
    }

    public boolean applyLatexEffect(LivingEntity target, UUID source, ResolvableProfile profile,
            MobEffectInstance effect) {
        if (!effect.getEffect().equals(LatexPotions.EFFECT) || effect.getDuration() <= 0) {
            return false;
        }
        if (target instanceof ServerPlayer player) {
            PlayerState state = state(player);
            if (!player.isAlive() || player.isSpectator() || state.form == Form.SPIRIT || state.form == Form.OBSERVER) {
                return false;
            }
            player.forceAddEffect(new MobEffectInstance(LatexPotions.EFFECT,
                    effect.getDuration(), effect.getAmplifier(), false, false, true), null);
            state.latexSource = source;
            state.latexProfile = ResolvableProfile.CODEC.encodeStart(JsonOps.INSTANCE, profile).getOrThrow();
            if (state.form == Form.HUMAN) {
                Body body = store.bodies.get(state.body);
                if (body != null) {
                    captureLatex(body, player);
                }
            }
        } else {
            Body body = bodyForEntity(target);
            if (body == null) {
                return false;
            }
            body.latexSource = source;
            body.latexProfile = ResolvableProfile.CODEC.encodeStart(JsonOps.INSTANCE, profile).getOrThrow();
            body.latexLevel = effect.getAmplifier() + 1;
            body.latexExpiresAt = server.overworld().getGameTime() + effect.getDuration();
            if (target instanceof Mannequin mannequin) {
                ((MannequinAccessor) mannequin).tsf$setProfile(appearanceProfile(body, storedAppearance(body)));
            }
        }
        visualsDirty = true;
        save();
        return true;
    }

    private void captureLatex(Body body, ServerPlayer player) {
        var effect = player.getEffect(LatexPotions.EFFECT);
        PlayerState state = state(player);
        if (effect == null || state.latexSource == null || state.latexProfile == null) {
            clearLatex(body);
            return;
        }
        body.latexSource = state.latexSource;
        body.latexProfile = state.latexProfile.deepCopy();
        body.latexLevel = effect.getAmplifier() + 1;
        body.latexExpiresAt = server.overworld().getGameTime() + effect.getDuration();
    }

    private void clearLatex(ServerPlayer player) {
        player.removeEffect(LatexPotions.EFFECT);
        PlayerState state = state(player);
        state.latexSource = null;
        state.latexProfile = null;
        visualsDirty = true;
    }

    private static void clearLatex(Body body) {
        body.latexSource = null;
        body.latexProfile = null;
        body.latexLevel = 0;
        body.latexExpiresAt = 0;
    }

    private boolean hasLatex(Body body) {
        return body != null && body.latexSource != null && body.latexProfile != null
                && body.latexExpiresAt > server.overworld().getGameTime();
    }

    private void restoreLatex(ServerPlayer player, Body body) {
        clearLatex(player);
        if (hasLatex(body)) {
            player.forceAddEffect(new MobEffectInstance(LatexPotions.EFFECT,
                    (int) Math.min(Integer.MAX_VALUE, body.latexExpiresAt - server.overworld().getGameTime()),
                    Math.clamp(body.latexLevel, 1, LatexPotions.MAX_LEVEL) - 1, false, false, true), null);
            PlayerState state = state(player);
            state.latexSource = body.latexSource;
            state.latexProfile = body.latexProfile.deepCopy();
        } else {
            clearLatex(body);
        }
    }

    private ResolvableProfile appearanceProfile(Body body, Body appearance) {
        if (hasLatex(body)) {
            return ResolvableProfile.CODEC.parse(JsonOps.INSTANCE, body.latexProfile).getOrThrow();
        }
        if (hasLatex(appearance)) {
            return ResolvableProfile.CODEC.parse(JsonOps.INSTANCE, appearance.latexProfile).getOrThrow();
        }
        return profile(appearance);
    }

    public void giveBody(GameProfile profile, ServerPlayer recipient) {
        giveBody(profile.id(), profile.name(), ResolvableProfile.createResolved(profile),
                NeedsOfNatureBodies.available() ? new NatureAppearance() : null, recipient);
    }

    private void giveBody(UUID owner, String name, ResolvableProfile profile, NatureAppearance appearance, ServerPlayer recipient) {
        Body body = new Body();
        body.id = UUID.randomUUID();
        body.owner = owner;
        body.name = name;
        body.profile = ResolvableProfile.CODEC.encodeStart(JsonOps.INSTANCE, profile).getOrThrow();
        body.natureAppearance = appearance;
        locate(body, recipient);
        ItemStack stack = packBody(body);
        registerBody(body);
        recipient.getInventory().placeItemBackInInventory(stack, Prediction.SERVER_ONLY);
        refreshInventory(recipient);
        save();
    }

    void pickUpBody(ServerPlayer player, Body body) {
        if ((state(player).form != Form.HUMAN && state(player).form != Form.SLIME) || player.isSpectator()) {
            message(player, "cannot_carry_body");
            return;
        }
        ItemStack stack = packBody(body);
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false, Prediction.SERVER_ONLY);
        }
        refreshInventory(player);
        changed();
    }

    void dropDisplayBody(ServerLevel level, Body body) {
        ItemStack stack = packBody(body);
        ItemEntity item = new ItemEntity(level, body.x, body.y, body.z, stack);
        item.setDefaultPickUpDelay();
        level.addFreshEntity(item);
        save();
    }

    private ItemStack packBody(Body body) {
        removeBodyEntity(body);
        body.packedToken = UUID.randomUUID();
        ItemStack stack = new ItemStack(TSFItems.EMPTY_BODY);
        CompoundTag data = new CompoundTag();
        data.putString("tsf_body", body.id.toString());
        data.putString("tsf_body_token", body.packedToken.toString());
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
        Body appearance = storedAppearance(body);
        stack.set(DataComponents.PROFILE, appearanceProfile(body, appearance));
        stack.set(DataComponents.CUSTOM_NAME, Component.translatable("item.tsf.named_body", appearance.name));
        return stack;
    }

    public boolean placeBody(ServerPlayer player, UseOnContext context) {
        if (hypnotized(player) || player.isSpectator() || state(player).form == Form.SPIRIT || !ready(player)) {
            return false;
        }
        ItemStack stack = context.getItemInHand();
        Body body = linkedBody(stack);
        String token = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getStringOr("tsf_body_token", "");
        if (!stack.is(TSFItems.EMPTY_BODY) || body == null || body.packedToken == null || body.skinned
                || body.occupant != null || !body.packedToken.toString().equals(token)) {
            message(player, "invalid_body_item");
            return false;
        }
        BlockPos position = new BlockPlaceContext(context).getClickedPos();
        Vec3 destination = Vec3.atBottomCenterOf(position);
        double radius = BODY_DIMENSIONS.width() / 2.0;
        AABB bounds = new AABB(destination.x - radius, destination.y, destination.z - radius,
                destination.x + radius, destination.y + BODY_DIMENSIONS.height(), destination.z + radius);
        if (player.distanceToSqr(destination) > 36 || !player.level().mayInteract(player, position)
                || !player.mayUseItemAt(position, context.getClickedFace(), stack)
                || !player.level().isInWorldBounds(position) || !player.level().getWorldBorder().isWithinBounds(bounds)
                || !player.level().noBlockCollision(null, bounds)) {
            message(player, "no_space");
            return false;
        }
        locate(body, player);
        body.x = destination.x;
        body.y = destination.y;
        body.z = destination.z;
        body.packedToken = null;
        spawnBody(body);
        consumePlacedItem(player, context);
        refreshInventory(player);
        changed();
        return true;
    }

    public Body packedBody(ItemStack stack) {
        Body body = linkedBody(stack);
        String token = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getStringOr("tsf_body_token", "");
        return stack.is(TSFItems.EMPTY_BODY) && body != null && body.packedToken != null && !body.skinned
                && body.occupant == null && body.packedToken.toString().equals(token) ? body : null;
    }

    public void interactDisplay(ServerPlayer player, BlockPos pos, InteractionHand hand) {
        bodyRigs.interactDisplay(player, pos, hand, localBodies().values());
    }

    public boolean pickUpDisplayedBody(ServerPlayer player, Entity entity) {
        return bodyRigs.pickUpDisplayed(player, entity);
    }

    public void pickUpDisplayedBody(ServerPlayer player, BlockPos pos) {
        bodyRigs.pickUpDisplayed(player, pos, localBodies().values());
    }

    public void configureDisplay(ServerPlayer player, icu.tatyrealms.tatykefei.network.BodyDisplayPayload payload) {
        bodyRigs.configure(player, payload, localBodies());
    }

    public void removeDisplay(ServerLevel level, BlockPos pos) {
        bodyRigs.removeDisplay(level, pos, localBodies().values());
    }

    public void bodyBlockChanged(ServerLevel level, BlockPos pos) {
        bodyRigs.blockChanged(level, pos);
    }

    public void dragBody(ServerPlayer player, icu.tatyrealms.tatykefei.network.BodyDragPayload payload) {
        bodyRigs.drag(player, payload);
    }

    void rigChanged() {
        save();
    }

    boolean isAvailableBody(Body body) {
        return local(body) && store.bodies.get(body.id) == body;
    }

    void bodyInventoryChanged(Body body) {
        Entity entity = body.entityId == null ? null : level(body.dimension).getEntity(body.entityId);
        if (entity instanceof Mannequin mannequin && body.occupant == null && !body.skinPlaced) {
            applyBodyInventory(body, mannequin);
        }
        save();
    }

    private void applyBodyInventory(Body body, Mannequin mannequin) {
        if (!body.skinPlaced) {
            for (var entry : Inventory.EQUIPMENT_SLOT_MAPPING.int2ObjectEntrySet()) {
                int slot = entry.getIntKey();
                mannequin.setItemSlot(entry.getValue(), slot < body.inventory.size()
                        ? decodeItem(body.inventory.get(slot)) : ItemStack.EMPTY);
            }
            mannequin.setItemSlot(EquipmentSlot.MAINHAND, body.selectedSlot >= 0 && body.selectedSlot < body.inventory.size()
                    ? decodeItem(body.inventory.get(body.selectedSlot)) : ItemStack.EMPTY);
        }
        refreshEquipmentProfiles(mannequin);
    }

    private void consumePlacedItem(ServerPlayer player, UseOnContext context) {
        ItemStack stack = context.getItemInHand();
        stack.shrink(1);
        player.setItemInHand(context.getHand(), stack.copy());
    }

    public void regenerateBody(ServerPlayer player, ItemStack totem) {
        regenerateBody(player, player, totem);
    }

    public void regenerateBody(ServerPlayer actor, ServerPlayer player, ItemStack totem) {
        if (actor != player && (!near(actor, player, 5) || !actor.isAlive() || actor.isSpectator()
                || hypnotized(actor) || state(actor).form == Form.SPIRIT || state(actor).form == Form.OBSERVER)) {
            return;
        }
        if (!NeedsOfNatureCompat.canChangeBody(player)) {
            return;
        }
        if (!totem.is(TSFItems.BODY_REGENERATION_TOTEM) || totem.isEmpty() || !player.isAlive()
                || hypnotized(player) || player.isSpectator() || state(player).form != Form.SLIME) {
            message(actor, "regeneration_slime_only");
            return;
        }
        if (!ready(actor)) {
            return;
        }
        Vec3 destination = safePosition(player.level(), player.position());
        if (destination == null) {
            message(actor, "no_space");
            return;
        }
        Body body = new Body();
        body.id = UUID.randomUUID();
        body.owner = player.getUUID();
        body.name = player.getGameProfile().name();
        body.profile = ResolvableProfile.CODEC.encodeStart(JsonOps.INSTANCE, player.getProfile()).getOrThrow();
        body.natureAppearance = freshNatureBody(player);
        locate(body, player);
        registerBody(body);
        state(player).homeBody = body.id;
        totem.shrink(1);
        enter(player, body, destination);
        message(player, "body_regenerated");
        if (actor != player) {
            refreshInventory(actor);
            message(actor, "body_regenerated_other", player.getDisplayName());
        }
        changed();
    }

    private void enter(ServerPlayer player, Body body, Vec3 destination) {
        changeBodies(List.of(player), body, () -> {
            enterBody(player, body, destination);
            return null;
        });
    }

    private void enterBody(ServerPlayer player, Body body, Vec3 destination) {
        if (!local(body) || body.occupant != null && !player.getUUID().equals(body.occupant)) {
            throw new IllegalStateException("Cannot enter unavailable body: " + body.id);
        }
        BodyDataStorage.Prepared prepared = BodyDataStorage.prepare(body, player);
        PlayerState state = state(player);
        if (state.form == Form.HUMAN) {
            throw new IllegalStateException("Current body must be detached before switching");
        }
        player.closeContainer();
        if (state.detachedData == null) {
            state.detachedData = BodyData.detached();
        }
        BodyDataStorage.capture(state.detachedData, player);
        removeBodyEntity(body);
        if (state.form == Form.OBSERVER) {
            player.setCamera(player);
            player.setGameMode(GameType.byName(state.savedGameMode, GameType.SURVIVAL));
        }
        restoreAbilities(player, state);
        state.form = Form.HUMAN;
        state.body = body.id;
        state.observedBody = null;
        state.observerFallback = null;
        state.spiritHost = null;
        state.zipperReturnBody = null;
        state.zipperReturnForm = null;
        body.zipperCarrier = null;
        body.occupant = player.getUUID();
        invalidateSkinLayers(player);
        applyForm(player);
        player.teleportTo(level(body.dimension), destination.x, destination.y, destination.z, Set.of(), body.yaw, 0, false);
        prepared.apply(player);
        restoreLatex(player, body);
        NeedsOfNatureTanks.restore(player, body.natureTank);
        updateNatureBody(player);
        refreshInventory(player);
        lastSkinLayers.put(player.getUUID(), layers(player).stream().map(layer -> layer.body.id).toList());
        captureBody(body, player);
    }

    public void returnToBody(ServerPlayer player) {
        changeBodies(List.of(player), null, () -> {
            returnToHomeBody(player);
            return null;
        });
    }

    private void returnToHomeBody(ServerPlayer player) {
        if (state(player).slimeBottleToken != null || hypnotized(player) || !NeedsOfNatureCompat.canChangeBody(player)) {
            return;
        }
        if (state(player).spiritHost != null) {
            releaseSpiritAttachment(player);
        }
        if (state(player).form == Form.HUMAN && state(player).zipperReturnForm != null) {
            leaveZipper(player);
            return;
        }
        Body body = nativeBody(player);
        if (!local(body)) {
            message(player, "body_unavailable");
            return;
        }
        if (player.getUUID().equals(body.occupant)) {
            message(player, "already_home");
            return;
        }
        if (body.occupant != null || body.zipperCarrier != null || body.skinned) {
            message(player, body.skinned ? "body_is_skin" : "body_occupied");
            return;
        }
        if (body.packedToken != null) {
            message(player, "body_packed");
            return;
        }
        Vec3 destination = safePosition(level(body.dimension), new Vec3(body.x, body.y, body.z));
        if (destination == null) {
            message(player, "no_space");
            return;
        }
        BodyAnimation animation = state(player).form == Form.SLIME ? BodyAnimation.ENTER_BODY : BodyAnimation.POSSESS;
        if (state(player).form == Form.HUMAN) {
            detach(player, Form.SLIME);
        }
        enter(player, body, destination);
        message(player, "returned");
        changed();
        playAnimation(player, animation);
    }

    public void skinPlayer(ServerPlayer player, ServerPlayer target) {
        if (hypnotized(player) || !ready(player)) {
            return;
        }
        if (state(player).form != Form.HUMAN || !player.getMainHandItem().is(TSFItems.SKIN_KNIFE)
                || !near(player, target, 3) || state(target).form != Form.HUMAN || target.isSpectator()) {
            message(player, "invalid_target");
            return;
        }
        boolean downed = NeedsOfNatureCompat.isDowned(target);
        Body body = store.bodies.get(state(target).body);
        if (body == null || !skinRules(player, hypnotized(target), downed)
                || !NeedsOfNatureCompat.canChangeBody(player)
                || !downed && !NeedsOfNatureCompat.canChangeBody(target)) {
            return;
        }
        if (ProtectionTotems.blocks(player, target, ProtectionTotems.Kind.SKIN)) {
            return;
        }
        if (!NeedsOfNatureCompat.finishDowned(target)) {
            return;
        }
        detach(target, Form.OBSERVER);
        body.skinnableDowned = downed;
        state(target).observedBody = body.id;
        state(target).observerFallback = player.getUUID();
        skinBody(player, body);
        message(target, "skinned");
    }

    private void skinBody(ServerPlayer player, Body body) {
        if (body == null || body.occupant != null || body.skinned || state(player).form != Form.HUMAN) {
            return;
        }
        if (!skinKnifeEnabled(player)) {
            return;
        }
        if (protectBody(player, body, ProtectionTotems.Kind.SKIN)) {
            return;
        }
        removeBodyEntity(body);
        body.skinned = true;
        body.skinToken = UUID.randomUUID();
        body.skinPlaced = true;
        body.skinDropEntity = null;
        body.skinRecoveryAt = server.overworld().getGameTime() + 600;
        spawnBody(body);
        player.getMainHandItem().hurtAndBreak(2, player, InteractionHand.MAIN_HAND.asEquipmentSlot());
        changed();
    }

    private boolean protectBody(ServerPlayer actor, Body body, ProtectionTotems.Kind kind) {
        if (actor.getUUID().equals(body.owner)) {
            return false;
        }
        if (!ProtectionTotems.canAttempt(actor, kind)) {
            return true;
        }
        if (kind == ProtectionTotems.Kind.POSSESSION && state(actor).form == Form.SLIME) {
            for (var entry : body.accessories.entrySet()) {
                if (NeedsOfNatureProtection.protects(entry.getKey(), decodeItem(entry.getValue()))) {
                    NeedsOfNatureProtection.notifyBlocked(actor, body.owner, body.name);
                    return true;
                }
            }
        }
        for (var item : ProtectionTotems.items(kind)) {
            for (int slot = 0; slot < body.inventory.size(); slot++) {
                ItemStack stack = decodeItem(body.inventory.get(slot));
                if (stack.is(item)) {
                    ProtectionTotems.consume(actor, body.owner, body.name, stack, kind);
                    body.inventory.set(slot, encodeItem(stack));
                    save();
                    return true;
                }
            }
            for (var entry : body.accessories.entrySet()) {
                ItemStack stack = decodeItem(entry.getValue());
                if (stack.is(item)) {
                    ProtectionTotems.consume(actor, body.owner, body.name, stack, kind);
                    entry.setValue(encodeItem(stack));
                    save();
                    return true;
                }
            }
        }
        return false;
    }

    private ItemStack createSkin(Body body) {
        body.skinToken = UUID.randomUUID();
        ItemStack skin = new ItemStack(TSFItems.SKIN_SUIT);
        CompoundTag data = new CompoundTag();
        data.putString("tsf_body", body.id.toString());
        data.putString("tsf_skin_token", body.skinToken.toString());
        skin.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
        skin.set(DataComponents.PROFILE, appearanceProfile(body, body));
        skin.set(DataComponents.CUSTOM_NAME, Component.translatable("item.tsf.named_skin", body.name));
        return skin;
    }

    private void giveSkin(ServerPlayer player, Body body) {
        ItemStack skin = createSkin(body);
        if (!player.getInventory().add(skin)) {
            player.drop(skin, false, Prediction.SERVER_ONLY);
        }
        refreshInventory(player);
    }

    private boolean skinRules(ServerPlayer player, boolean hypnotized, boolean downed) {
        TSFServerConfig config = TSFServerConfig.get();
        if (!skinKnifeEnabled(player)) {
            return false;
        }
        if (config.skinKnifeRequiresHypnosis && !hypnotized) {
            message(player, "skin_requires_hypnosis");
        } else if (config.skinKnifeRequiresDowned && !NeedsOfNatureCompat.supportsDowned()) {
            message(player, "skin_requires_non");
        } else if (config.skinKnifeRequiresDowned && !downed) {
            message(player, "skin_requires_downed");
        } else {
            return true;
        }
        return false;
    }

    private boolean skinKnifeEnabled(ServerPlayer player) {
        if (!TSFServerConfig.get().skinKnifeEnabled) {
            message(player, "skin_knife_disabled");
            return false;
        }
        return true;
    }

    private Body skinBody(ItemStack stack) {
        if (!stack.is(TSFItems.SKIN_SUIT)) {
            return null;
        }
        Body body = linkedBody(stack);
        String token = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getStringOr("tsf_skin_token", "");
        return body != null && !body.skinPlaced && (body.skinToken == null || body.skinToken.toString().equals(token)) ? body : null;
    }

    private Body linkedBody(ItemStack stack) {
        String id = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getStringOr("tsf_body", "");
        try {
            Body body = store.bodies.get(UUID.fromString(id));
            return local(body) ? body : null;
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    public boolean canWearSkin(ServerPlayer player, ItemStack stack) {
        return canWearSkin(player, stack, false);
    }

    private boolean canWearSkin(ServerPlayer player, ItemStack stack, boolean replacing) {
        if (!NeedsOfNatureCompat.canChangeBody(player)) {
            return false;
        }
        Body body = skinBody(stack);
        if (hypnotized(player) || player.isSpectator() || state(player).form != Form.HUMAN || body == null || !body.skinned
                || layers(player).stream().anyMatch(layer -> layer.body.id.equals(body.id))) {
            message(player, "invalid_skin");
            return false;
        }
        if (layers(player).size() - (replacing ? 1 : 0) >= TSFServerConfig.get().maxSkinLayers) {
            message(player, "skin_layer_limit", TSFServerConfig.get().maxSkinLayers);
            return false;
        }
        return true;
    }

    public void synchronizeSkins(ServerPlayer player) {
        if (!ServerPlayNetworking.canSend(player, SkinLayersPayload.TYPE)) {
            return;
        }
        List<SkinLayer> worn = layers(player);
        List<SkinLayersPayload.Entry> current = worn.stream()
                .map(layer -> new SkinLayersPayload.Entry(layer.body.id, layer.body.name, -1)).toList();
        List<SkinLayersPayload.Entry> available = new ArrayList<>();
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            Body skin = skinBody(player.getInventory().getItem(slot));
            if (skin != null && skin.skinned && worn.stream().noneMatch(layer -> layer.body == skin)) {
                available.add(new SkinLayersPayload.Entry(skin.id, skin.name, slot));
            }
        }
        ServerPlayNetworking.send(player, new SkinLayersPayload(GSON.toJson(
                new SkinLayersPayload.Snapshot(current, available, TSFServerConfig.get().maxSkinLayers))));
    }

    private void replaceOuterSkin(ServerPlayer player, String requestedBody) {
        UUID requested;
        try {
            requested = UUID.fromString(requestedBody);
        } catch (IllegalArgumentException exception) {
            return;
        }
        int slot = -1;
        for (int index = 0; index < player.getInventory().getContainerSize(); index++) {
            Body candidate = skinBody(player.getInventory().getItem(index));
            if (candidate != null && requested.equals(candidate.id)) {
                slot = index;
                break;
            }
        }
        if (slot < 0) {
            return;
        }
        List<SkinLayer> worn = layers(player);
        ItemStack replacement = player.getInventory().getItem(slot);
        if (worn.isEmpty() || !canWearSkin(player, replacement, true)) {
            return;
        }
        SkinLayer outer = worn.getFirst();
        ItemStack removed = outer.stack.copy();
        ItemStack incoming = replacement.copyWithCount(1);
        outer.remove.run();
        replacement.shrink(1);
        Body body = store.bodies.get(state(player).body);
        body.skinOrder.remove(outer.body.id);
        if (!TrinketsCompat.equipSkin(player, incoming)) {
            body.skinLayers.add(encodeItem(incoming));
        }
        if (!player.getInventory().add(removed)) {
            player.drop(removed, false, Prediction.SERVER_ONLY);
        }
        refreshInventory(player);
        message(player, "skin_replaced", outer.body.name, skinBody(incoming).name);
        changed();
    }

    public boolean wearSkin(ServerPlayer player, ItemStack stack) {
        if (!ready(player) || !canWearSkin(player, stack)) {
            return false;
        }
        Body body = store.bodies.get(state(player).body);
        if (body == null) {
            return false;
        }
        if (!TrinketsCompat.equipSkin(player, stack)) {
            body.skinLayers.add(encodeItem(stack.copyWithCount(1)));
        }
        stack.shrink(1);
        refreshInventory(player);
        message(player, "skin_worn");
        changed();
        return true;
    }

    public void unfoldSkin(ServerPlayer player, ItemStack stack) {
        if (hypnotized(player) || state(player).form != Form.HUMAN || !ready(player)
                || !NeedsOfNatureCompat.canChangeBody(player)) {
            return;
        }
        Body body = skinBody(stack);
        Vec3 destination = safePosition(player.level(), player.position().add(player.getLookAngle().multiply(2, 0, 2)));
        if (body == null || !body.skinned || destination == null) {
            message(player, "invalid_skin");
            return;
        }
        locate(body, player);
        body.x = destination.x;
        body.y = destination.y;
        body.z = destination.z;
        body.skinned = false;
        spawnBody(body);
        stack.shrink(1);
        refreshInventory(player);
        changed();
    }

    private void undress(ServerPlayer player) {
        if (!NeedsOfNatureCompat.canChangeBody(player)) {
            return;
        }
        List<SkinLayer> layers = layers(player);
        if (!layers.isEmpty() && !hypnotized(player)) {
            SkinLayer outermost = layers.getFirst();
            outermost.remove.run();
            if (!player.getInventory().add(outermost.stack)) {
                player.drop(outermost.stack, false, Prediction.SERVER_ONLY);
            }
            refreshInventory(player);
            message(player, "skin_removed", outermost.body.name);
            changed();
        } else {
            message(player, "no_skin_worn");
        }
    }

    private List<SkinLayer> layers(ServerPlayer player) {
        PlayerState playerState = state(player);
        Body body = playerState.form == Form.HUMAN ? store.bodies.get(playerState.body) : null;
        if (body == null) {
            skinLayerCache.remove(player.getUUID());
            return List.of();
        }
        CachedSkinLayers cached = skinLayerCache.get(player.getUUID());
        if (cached != null && cached.tick() == ticks && cached.body().id.equals(body.id)) {
            return cached.layers();
        }
        List<SkinLayer> result = new ArrayList<>();
        boolean migrated = false;
        var iterator = body.skinLayers.iterator();
        while (iterator.hasNext()) {
            ItemStack stack = decodeItem(iterator.next());
            Body skin = skinBody(stack);
            if (skin != null && skin.skinned && TrinketsCompat.equipSkin(player, stack)) {
                iterator.remove();
                migrated = true;
                visualsDirty = true;
            }
        }
        for (JsonElement json : body.skinLayers) {
            addLayer(result, decodeItem(json), () -> body.skinLayers.remove(json));
        }
        addLayer(result, player.getItemBySlot(EquipmentSlot.CHEST),
                () -> player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY));
        for (TrinketsCompat.Slot slot : TrinketsCompat.slots(player)) {
            addLayer(result, slot.stack(), slot::clear);
        }
        Set<UUID> present = new HashSet<>();
        result.removeIf(layer -> !present.add(layer.body.id));
        body.skinOrder.removeIf(owner -> !present.contains(owner));
        List<UUID> discovered = result.stream().map(layer -> layer.body.id)
                .filter(id -> !body.skinOrder.contains(id)).toList();
        body.skinOrder.addAll(migrated ? 0 : body.skinOrder.size(), discovered);
        result.sort(java.util.Comparator.comparingInt(layer -> body.skinOrder.indexOf(layer.body.id)));
        skinLayerCache.put(player.getUUID(), new CachedSkinLayers(ticks, body, List.copyOf(result)));
        return result;
    }

    private void invalidateSkinLayers(ServerPlayer player) {
        skinLayerCache.remove(player.getUUID());
    }

    private void invalidateSkinLayers() {
        skinLayerCache.clear();
    }

    private void addLayer(List<SkinLayer> layers, ItemStack stack, Runnable remove) {
        Body body = skinBody(stack);
        if (body != null && body.skinned) {
            layers.add(new SkinLayer(body, stack, remove));
        }
    }

    private record SkinLayer(Body body, ItemStack stack, Runnable remove) {
    }

    private record CachedSkinLayers(int tick, Body body, List<SkinLayer> layers) {
    }

    public Body appearance(ServerPlayer player) {
        if (state(player).form != Form.HUMAN) {
            return null;
        }
        List<SkinLayer> layers = layers(player);
        return layers.isEmpty() ? store.bodies.get(state(player).body) : layers.getFirst().body;
    }

    private Body storedAppearance(Body body) {
        for (int index = 0; index < body.skinOrder.size(); index++) {
            Body skin = store.bodies.get(body.skinOrder.get(index));
            if (skin != null && skin.skinned) {
                return skin;
            }
        }
        return body;
    }

    public Component assumedName(ServerPlayer player) {
        Body appearance = appearance(player);
        return appearance == null || appearance.owner.equals(player.getUUID()) ? null : Component.literal(appearance.name);
    }

    private ServerPlayer controller(Body body, Set<UUID> visited) {
        if (!local(body) || !visited.add(body.id)) {
            return null;
        }
        if (body.occupant != null) {
            ServerPlayer occupant = server.getPlayerList().getPlayer(body.occupant);
            return occupant != null && state(occupant).form == Form.HUMAN ? occupant : null;
        }
        if (body.zipperCarrier != null) {
            ServerPlayer carrier = server.getPlayerList().getPlayer(body.zipperCarrier);
            return carrier != null && state(carrier).form == Form.HUMAN ? carrier : null;
        }
        for (ServerPlayer candidate : server.getPlayerList().getPlayers()) {
            if (layers(candidate).stream().anyMatch(layer -> layer.body == body)) {
                return candidate;
            }
        }
        for (Body parent : localBodies().values()) {
            // 活跃肉体的背包快照只用于存档，实时归属必须查询当前实体
            if (parent.occupant != null && server.getPlayerList().getPlayer(parent.occupant) != null) {
                continue;
            }
            if (parent.skinLayers.stream().anyMatch(json -> skinBody(decodeItem(json)) == body)
                    || parent.inventory.stream().anyMatch(json -> skinBody(decodeItem(json)) == body)
                    || parent.accessories.values().stream().anyMatch(json -> skinBody(decodeItem(json)) == body)) {
                ServerPlayer wearer = controller(parent, visited);
                if (wearer != null) {
                    return wearer;
                }
            }
        }
        for (ServerPlayer candidate : server.getPlayerList().getPlayers()) {
            if (state(candidate).form == Form.HUMAN
                    && candidate.getInventory().contains(stack -> skinBody(stack) == body)) {
                return candidate;
            }
        }
        return null;
    }

    private boolean updateObserver(ServerPlayer player) {
        PlayerState state = state(player);
        if (state.form != Form.OBSERVER) {
            return false;
        }
        if (state.slimeBottleToken != null) {
            updateSlimeBottleObserver(player);
            return false;
        }
        Body body = store.bodies.get(state.observedBody);
        if (!local(body)) body = null;
        if (state.spiritHost == null && body != null && !body.skinned && body.packedToken == null && body.occupant == null
                && body.zipperCarrier == null) {
            Vec3 destination = safePosition(level(body.dimension), new Vec3(body.x, body.y, body.z));
            if (destination != null) {
                enter(player, body, destination);
                message(player, "spectating_ended");
                return true;
            }
        }
        ServerPlayer target = state.spiritHost == null ? controller(body, new HashSet<>())
                : server.getPlayerList().getPlayer(state.spiritHost);
        if (state.spiritHost != null && (target == null || !target.isAlive() || state(target).form != Form.HUMAN)) {
            releaseSpiritAttachment(player);
            return true;
        }
        if (form(player) != state.form || !player.isSpectator()) {
            applyForm(player);
        }
        if (target != null && !target.getUUID().equals(state.observerFallback)) {
            state.observerFallback = target.getUUID();
            visualsDirty = true;
        }
        if (target == null && body != null && body.skinned && !body.skinPlaced && body.skinDropEntity == null) {
            target = server.getPlayerList().getPlayer(state.observerFallback);
        }
        if (target == player || target != null && (!target.isAlive() || state(target).form != Form.HUMAN)) {
            target = null;
        }
        Entity camera = target == null ? player : target;
        if (state.spiritHost == null && body != null
                && (body.skinPlaced && body.entityId != null || body.skinDropEntity != null)) {
            Entity skin = level(body.dimension).getEntity(body.skinPlaced ? body.entityId : body.skinDropEntity);
            if (skin != null) {
                camera = skin;
            }
        }
        if (camera.level() != player.level()) {
            player.teleportTo((ServerLevel) camera.level(), camera.getX(), camera.getY(), camera.getZ(),
                    Set.of(), camera.getYRot(), camera.getXRot(), false);
            player.setCamera(player);
            return false;
        }
        if (player.getCamera() != camera) {
            player.setCamera(camera);
        }
        return false;
    }

    private ServerPlayer speechController(ServerPlayer observer) {
        PlayerState state = state(observer);
        if (state.form != Form.OBSERVER || state.spiritHost != null || state.observedBody == null) {
            return null;
        }
        ServerPlayer controller = controller(store.bodies.get(state.observedBody), new HashSet<>());
        return controller == observer ? null : controller;
    }

    private List<ServerPlayer> controlledObservers(ServerPlayer player) {
        return server.getPlayerList().getPlayers().stream().filter(observer -> speechController(observer) == player).toList();
    }

    public boolean allowChat(ServerPlayer player, PlayerChatMessage message) {
        ServerPlayer controller = speechController(player);
        return ObserverChat.allowChat(player, message, controller,
                controller != null && state(controller).observerChatPrivate,
                message.signedContent().startsWith("@!") ? controlledObservers(player) : List.of());
    }

    public boolean allowObserverCommand(ServerPlayer player, String command) {
        ServerPlayer controller = speechController(player);
        return ObserverChat.allowCommand(player, command, controller,
                controller != null && state(controller).observerChatPrivate);
    }

    public boolean allowPrivateMessage(ServerPlayer player, UUID recipient) {
        if (restricted(player, HypnosisRestrictions.SPEECH)) {
            return false;
        }
        ServerPlayer controller = speechController(player);
        if (controller != null && state(controller).observerChatPrivate && !controller.getUUID().equals(recipient)) {
            message(player, "observer_chat_private_only");
            return false;
        }
        return true;
    }

    public boolean allowCommandMessage(ServerPlayer player) {
        ServerPlayer controller = speechController(player);
        if (controller != null && state(controller).observerChatPrivate) {
            message(player, "observer_chat_private_only");
            return false;
        }
        return true;
    }

    JsonElement encodeItem(ItemStack stack) {
        return ItemStack.OPTIONAL_CODEC.encodeStart(server.registryAccess().createSerializationContext(JsonOps.INSTANCE), stack).getOrThrow();
    }

    private void captureBody(Body body, ServerPlayer player) {
        BodyDataStorage.capture(body, player);
        captureTank(body, player);
        captureLatex(body, player);
        locate(body, player);
    }

    /** 同一游戏线程内完成切换，所有参与者与肉体一起提交，失败时恢复切换前状态。 */
    private <T> T changeBodies(List<ServerPlayer> participants, Body extra, java.util.function.Supplier<T> operation) {
        if (switchingBodies) {
            return operation.get();
        }
        List<PlayerSwitchSnapshot> players = new ArrayList<>();
        Map<UUID, Body> bodies = new HashMap<>();
        if (extra != null) {
            snapshotBody(bodies, extra.id);
        }
        for (ServerPlayer player : participants) {
            PlayerState state = state(player);
            Body appearance = appearance(player);
            snapshotBody(bodies, state.body);
            snapshotBody(bodies, state.homeBody);
            snapshotBody(bodies, state.zipperReturnBody);
            snapshotBody(bodies, state.observedBody);
            snapshotBody(bodies, appearance == null ? null : appearance.id);
            BodyData data = new BodyData();
            BodyDataStorage.capture(data, player);
            data.natureTank = NeedsOfNatureTanks.capture(player);
            players.add(new PlayerSwitchSnapshot(player, GSON.fromJson(GSON.toJsonTree(state), PlayerState.class),
                    data, player.level(), player.position(), player.getYRot(), player.getXRot(),
                    player.gameMode.getGameModeForPlayer(), player.getCamera(), player.getAbilities().mayfly,
                    player.getAbilities().flying, player.getAbilities().invulnerable, player.isNoGravity()));
        }
        switchingBodies = true;
        try {
            T result = operation.get();
            submitSave();
            return result;
        } catch (RuntimeException exception) {
            try {
                for (UUID id : bodies.keySet()) {
                    Body current = store.bodies.get(id);
                    if (current != null) {
                        removeBodyEntity(current);
                    }
                }
                bodies.forEach((id, body) -> {
                    body.entityId = null;
                    store.bodies.put(id, body);
                    if (local(body)) {
                        storageLocalBodies.put(id, body);
                    }
                });
                players.forEach(snapshot -> store.players.put(snapshot.player().getUUID(), snapshot.state()));
                invalidateSkinLayers();
                for (PlayerSwitchSnapshot snapshot : players) {
                    ServerPlayer player = snapshot.player();
                    player.setGameMode(snapshot.gameMode());
                    applyForm(player);
                    player.teleportTo(snapshot.level(), snapshot.position().x, snapshot.position().y, snapshot.position().z,
                            Set.of(), snapshot.yaw(), snapshot.pitch(), false);
                    BodyDataStorage.restore(snapshot.data(), player);
                    NeedsOfNatureTanks.restore(player, snapshot.data().natureTank);
                    natureBodies.remove(player.getUUID());
                    updateNatureBody(player);
                    player.getAbilities().mayfly = snapshot.mayFly();
                    player.getAbilities().flying = snapshot.flying();
                    player.getAbilities().invulnerable = snapshot.invulnerable();
                    player.setNoGravity(snapshot.noGravity());
                    player.onUpdateAbilities();
                    player.setCamera(snapshot.camera());
                    updateSpiritSpears(player);
                    lastSkinLayers.remove(player.getUUID());
                    refreshInventory(player);
                }
                bodies.values().forEach(this::spawnBody);
                visualsDirty = true;
            } catch (RuntimeException rollback) {
                exception.addSuppressed(rollback);
            }
            throw exception;
        } finally {
            switchingBodies = false;
        }
    }

    private void snapshotBody(Map<UUID, Body> snapshots, UUID id) {
        Body body = store.bodies.get(id);
        if (body != null && !snapshots.containsKey(id)) {
            snapshots.put(id, GSON.fromJson(GSON.toJsonTree(body), Body.class));
        }
    }

    private record PlayerSwitchSnapshot(ServerPlayer player, PlayerState state, BodyData data, ServerLevel level,
                                        Vec3 position, float yaw, float pitch, GameType gameMode, Entity camera,
                                        boolean mayFly, boolean flying, boolean invulnerable, boolean noGravity) {
    }

    ItemStack decodeItem(JsonElement json) {
        return ItemStack.OPTIONAL_CODEC.parse(server.registryAccess().createSerializationContext(JsonOps.INSTANCE), json).getOrThrow();
    }

    private ResolvableProfile profile(Body body) {
        ResolvableProfile stored = ResolvableProfile.CODEC.parse(JsonOps.INSTANCE, body.profile).getOrThrow();
        if (!TSFServerConfig.get().clientSkinLookup) {
            return stored;
        }
        GameProfile partial = stored.partialProfile();
        UUID id = partial.id();
        // Mojang 正版 UUID 为 v4；离线 UUID 为 v3，改按名字查询
        if (id != null && id.version() == 4) {
            return ResolvableProfile.createUnresolved(id);
        }
        if (partial.name() != null && !partial.name().isBlank()) {
            return ResolvableProfile.createUnresolved(partial.name());
        }
        return id == null || id.equals(Util.NIL_UUID) ? stored : ResolvableProfile.createUnresolved(id);
    }

    public void refreshSkinProfiles() {
        for (var entry : List.copyOf(bodyEntities.entrySet())) {
            Body body = store.bodies.get(entry.getKey());
            Entity entity = entry.getValue();
            if (body == null || entity.isRemoved()) {
                continue;
            }
            if (entity instanceof Mannequin mannequin) {
                Body appearance = body.skinPlaced ? body : storedAppearance(body);
                ((MannequinAccessor) mannequin).tsf$setProfile(appearanceProfile(body, appearance));
                refreshEquipmentProfiles(mannequin);
            }
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            Inventory inventory = player.getInventory();
            boolean changed = false;
            for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
                changed |= refreshSkinItemProfile(inventory.getItem(slot));
            }
            if (changed) {
                refreshInventory(player);
            }
        }
        for (ItemEntity item : List.copyOf(skinDrops.values())) {
            if (!item.isRemoved()) {
                ItemStack stack = item.getItem().copy();
                if (refreshSkinItemProfile(stack)) {
                    item.setItem(stack);
                }
            }
        }
        for (ServerLevel level : server.getAllLevels()) {
            for (Entity entity : level.getAllEntities()) {
                if (entity instanceof ItemEntity item && item.getItem().is(TSFItems.EMPTY_BODY)) {
                    ItemStack stack = item.getItem().copy();
                    if (refreshSkinItemProfile(stack)) {
                        item.setItem(stack);
                    }
                }
            }
        }
        broadcast(true);
    }

    private void refreshEquipmentProfiles(Mannequin mannequin) {
        for (var entry : Inventory.EQUIPMENT_SLOT_MAPPING.int2ObjectEntrySet()) {
            ItemStack stack = mannequin.getItemBySlot(entry.getValue()).copy();
            if (refreshSkinItemProfile(stack)) {
                mannequin.setItemSlot(entry.getValue(), stack);
            }
        }
    }

    private boolean refreshSkinItemProfile(ItemStack stack) {
        if (stack.isEmpty() || (!stack.is(TSFItems.EMPTY_BODY) && !stack.is(TSFItems.SKIN_SUIT))) {
            return false;
        }
        Body body = linkedBody(stack);
        if (body == null) {
            return false;
        }
        Body appearance = stack.is(TSFItems.SKIN_SUIT) ? body : storedAppearance(body);
        ResolvableProfile updated = appearanceProfile(body, appearance);
        if (updated.equals(stack.get(DataComponents.PROFILE))) {
            return false;
        }
        stack.set(DataComponents.PROFILE, updated);
        return true;
    }

    private void locate(Body body, Entity entity) {
        body.dimension = entity.level().dimension().identifier().toString();
        body.x = entity.getX();
        body.y = entity.getY();
        body.z = entity.getZ();
        body.yaw = entity.getYRot();
    }

    private ServerLevel level(String dimension) {
        ServerLevel level = server.getLevel(ResourceKey.create(Registries.DIMENSION, Identifier.parse(dimension)));
        if (level == null) {
            throw new IllegalStateException("TSF body dimension is missing: " + dimension);
        }
        return level;
    }

    private Vec3 safePosition(ServerLevel level, Vec3 origin) {
        return safePosition(level, origin, false);
    }

    private Vec3 safePosition(ServerLevel level, Vec3 origin, boolean beside) {
        level.getChunk(BlockPos.containing(origin));
        int[] offsets = {0, 1, -1};
        for (int rise = 0; rise <= 2; rise++) {
            for (int offsetX : offsets) {
                for (int offsetZ : offsets) {
                    if (beside && offsetX == 0 && offsetZ == 0) {
                        continue;
                    }
                    Vec3 candidate = origin.add(offsetX, rise, offsetZ);
                    AABB bounds = new AABB(candidate.x - 0.3, candidate.y, candidate.z - 0.3,
                            candidate.x + 0.3, candidate.y + 1.8, candidate.z + 0.3);
                    if (level.getWorldBorder().isWithinBounds(BlockPos.containing(candidate))
                            && level.noBlockCollision(null, bounds)) {
                        return candidate;
                    }
                }
            }
        }
        return null;
    }

    void spawnBody(Body body) {
        if (!local(body)) return;
        if (body.packedToken != null || body.zipperCarrier != null || body.skinned && !body.skinPlaced || body.occupant != null) {
            return;
        }
        ServerLevel level = level(body.dimension);
        level.getChunk(BlockPos.containing(body.x, body.y, body.z));
        if (body.entityId != null && level.getEntity(body.entityId) != null) {
            return;
        }
        Vec3 destination = body.displayMounted ? new Vec3(body.x, body.y, body.z)
                : BodyPhysics.findPosition(level, new Vec3(body.x, body.y, body.z), body.skinPlaced ? SKIN_DIMENSIONS : BODY_DIMENSIONS);
        if (destination == null) {
            return;
        }
        Mannequin mannequin = EntityTypes.MANNEQUIN.create(level, EntitySpawnReason.TRIGGERED);
        if (mannequin == null) {
            throw new IllegalStateException("Unable to create TSF body");
        }
        mannequin.setPos(body.x, body.y, body.z);
        mannequin.setYRot(body.yaw);
        mannequin.setYBodyRot(body.yaw);
        mannequin.setYHeadRot(body.yaw);
        mannequin.setPose(Pose.SLEEPING);
        mannequin.setNoGravity(body.displayMounted);
        mannequin.setPermanentlyInvulnerable(true);
        Body appearance = body.skinPlaced ? body : storedAppearance(body);
        mannequin.setCustomName(Component.translatable(body.skinPlaced ? "item.tsf.named_skin" : "entity.tsf.empty_body", appearance.name));
        mannequin.setCustomNameVisible(false);
        mannequin.addTag(BODY_TAG);
        ((EmptyBodyHolder) mannequin).tsf$setEmptyBody(true);
        if (body.skinPlaced) {
            mannequin.addTag(SKIN_TAG);
            ((EmptyBodyHolder) mannequin).tsf$setFoldedSkin(true);
        }
        MannequinAccessor accessor = (MannequinAccessor) mannequin;
        accessor.tsf$setProfile(appearanceProfile(body, appearance));
        accessor.tsf$setImmovable(body.displayMounted);
        accessor.tsf$setHideDescription(true);
        mannequin.noPhysics = false;
        mannequin.setPos(destination);
        locate(body, mannequin);
        applyBodyInventory(body, mannequin);
        body.entityId = mannequin.getUUID();
        bodyRigs.prepare(body, mannequin);
        if (!level.addFreshEntity(mannequin)) {
            body.entityId = null;
        }
    }

    private void removeBodyEntity(Body body) {
        if (!local(body)) return;
        bodyRigs.forget(body, level(body.dimension));
        Entity loaded = bodyEntities.remove(body.id);
        if (loaded != null && !loaded.isRemoved()) {
            locate(body, loaded);
        }
        if (body.entityId != null) {
            ServerLevel level = level(body.dimension);
            level.getChunk(BlockPos.containing(body.x, body.y, body.z));
            Entity entity = level.getEntity(body.entityId);
            if (entity != null) {
                if (entity instanceof net.minecraft.world.entity.Leashable leashable && leashable.isLeashed()) {
                    leashable.dropLeash();
                }
                entity.discard();
            }
            body.entityId = null;
        }
    }

    public void entityLoaded(Entity entity) {
        if (entity instanceof ItemEntity item) {
            PlayerState captive = bottledSlime(item.getItem());
            if (captive != null) {
                item.setUnlimitedLifetime();
                slimeBottleDrops.put(captive.slimeBottleToken, item);
            }
            if (item.getItem().is(TSFItems.SKIN_SUIT) || item.getItem().is(TSFItems.EMPTY_BODY)) {
                ItemStack stack = item.getItem().copy();
                if (refreshSkinItemProfile(stack)) {
                    item.setItem(stack);
                }
                item.setCustomName(item.getItem().get(DataComponents.CUSTOM_NAME));
                item.setCustomNameVisible(false);
            }
            Body skin = skinBody(item.getItem());
            if (skin != null && skin.skinned) {
                skinDrops.put(skin.id, item);
                skin.skinDropEntity = item.getUUID();
                if (skin.skinRecoveryAt == 0) {
                    skin.skinRecoveryAt = server.overworld().getGameTime() + 600;
                }
                visualsDirty = true;
            }
        }
        if (entity.entityTags().contains(BODY_TAG)) {
            Body body = bodyForEntity(entity);
            if (body == null) {
                body = placedSkinForEntity(entity);
            }
            if (body == null) {
                entity.discard();
            } else if (entity instanceof EmptyBodyHolder holder) {
                holder.tsf$setEmptyBody(true);
                holder.tsf$setFoldedSkin(body.skinPlaced);
                Body appearance = body.skinPlaced ? body : storedAppearance(body);
                ((MannequinAccessor) entity).tsf$setProfile(appearanceProfile(body, appearance));
                if (entity instanceof Mannequin mannequin) {
                    refreshEquipmentProfiles(mannequin);
                }
                entity.setCustomName(Component.translatable(body.skinPlaced ? "item.tsf.named_skin" : "entity.tsf.empty_body", appearance.name));
                entity.setCustomNameVisible(false);
                entity.setNoGravity(body.displayMounted);
                ((MannequinAccessor) entity).tsf$setImmovable(body.displayMounted);
                bodyRigs.prepare(body, entity);
                bodyEntities.put(body.id, entity);
                locate(body, entity);
            }
        }
    }

    public void beforeDeath(ServerPlayer player) {
        captureNatureBody(player);
        Body body = store.bodies.get(state(player).body);
        if (state(player).form == Form.HUMAN && local(body) && player.getUUID().equals(body.occupant)) {
            captureBody(body, player);
        }
    }

    public void died(ServerPlayer player) {
        PlayerState state = state(player);
        Body latexBody = store.bodies.get(state.body);
        if (latexBody != null && state.form == Form.HUMAN) {
            clearLatex(latexBody);
        }
        state.latexSource = null;
        state.latexProfile = null;
        natureBodies.remove(player.getUUID());
        pendingNatureRestores.remove(player.getUUID());
        releaseZipperBody(player);
        state.zipperReturnBody = null;
        state.zipperReturnForm = null;
        state.expulsionAt = 0;
        state.expulsionBody = null;
        clearHypnosis(player);
        if (state.form == Form.OBSERVER) {
            changed();
            return;
        }
        state.normalRespawn = !TSFServerConfig.get().deathLeavesBody;
        state.restoreDetachedOnRespawn = !state.normalRespawn && state.form == Form.HUMAN;
        if (state.form == Form.HUMAN) {
            saveAbilities(player, state);
            Body body = store.bodies.get(state.body);
            if (body != null) {
                captureTank(body, player);
                for (JsonElement skin : body.skinLayers) {
                    ItemStack stack = decodeItem(skin);
                    if (!player.level().getGameRules().get(GameRules.KEEP_INVENTORY) || !player.getInventory().add(stack)) {
                        player.drop(stack, false, Prediction.SERVER_ONLY);
                    }
                }
                body.skinLayers.clear();
                body.skinOrder.clear();
                // 原版已经按 keepInventory 处理掉落，尸体只保留处理后剩下的物品
                captureBody(body, player);
                clearLatex(body);
                locate(body, player);
                body.occupant = state.normalRespawn ? player.getUUID() : null;
                body.health = 20;
                body.food = 20;
                body.saturation = 5;
                body.foodExhaustion = 0;
                body.foodTickTimer = 0;
                body.foodData = null;
                body.effects = null;
                body.absorption = 0;
                body.air = 300;
                body.fireTicks = 0;
                body.frozenTicks = 0;
                body.hurtTime = 0;
                body.damageCooldownTime = 0;
                body.takeXpDelay = 0;
                body.fallDistance = 0;
                body.itemCooldowns.clear();
                if (!player.level().getGameRules().get(GameRules.KEEP_INVENTORY)) {
                    body.experienceProgress = 0;
                    body.experienceLevel = 0;
                    body.totalExperience = 0;
                }
                if (!state.normalRespawn) {
                    spawnBody(body);
                }
            }
        }
        if (!state.normalRespawn) {
            state.form = Form.SLIME;
            state.body = null;
        }
        changed();
        submitSave();
    }

    public void respawned(ServerPlayer player) {
        PlayerState state = state(player);
        if (state.restoreDetachedOnRespawn) {
            state.restoreDetachedOnRespawn = false;
            if (state.detachedData == null) {
                state.detachedData = BodyData.detached();
            }
            BodyDataStorage.restore(state.detachedData, player);
            NeedsOfNatureTanks.restore(player, null);
        }
        if (state.normalRespawn) {
            state.normalRespawn = false;
            Body body = state.form == Form.HUMAN ? store.bodies.get(state.body) : null;
            if (body == null) {
                body = new Body();
                body.id = UUID.randomUUID();
                body.owner = player.getUUID();
                body.name = player.getGameProfile().name();
                body.profile = ResolvableProfile.CODEC.encodeStart(JsonOps.INSTANCE, player.getProfile()).getOrThrow();
                registerBody(body);
                state.homeBody = body.id;
            }
            state.body = body.id;
            state.form = Form.HUMAN;
            state.observedBody = null;
            state.observerFallback = null;
            body.occupant = player.getUUID();
            restoreAbilities(player, state);
            locate(body, player);
            captureBody(body, player);
        }
        if (state(player).form != Form.HUMAN && state(player).form != Form.OBSERVER) {
            restoreAbilities(player, state(player));
        }
        applyForm(player);
        if (state(player).form == Form.SLIME) {
            message(player, "respawned");
        }
        changed();
        pendingNatureRestores.add(player.getUUID());
        submitSave();
    }

    public void recover(ServerPlayer player) {
        PlayerState captive = state(player);
        if (captive.slimeBottleToken != null) {
            releaseSlime(captive, player.level(), player.position());
        }
        clearHypnosis(player);
        Body body = nativeBody(player);
        if (!local(body)) {
            message(player, "body_unavailable");
            return;
        }
        UUID controller = body.occupant == null ? body.zipperCarrier : body.occupant;
        if (controller != null && !controller.equals(player.getUUID())) {
            ServerPlayer occupant = server.getPlayerList().getPlayer(controller);
            if (occupant == null) {
                message(player, "occupant_offline");
                return;
            }
            detach(occupant, Form.SLIME);
        }
        if (body.skinned) {
            ServerPlayer wearer = controller(body, new HashSet<>());
            if (wearer != null) {
                captureNatureBody(wearer);
            }
            removeBodyEntity(body);
            body.skinPlaced = false;
            body.skinned = false;
            locate(body, player);
            spawnBody(body);
        }
        if (body.packedToken != null) {
            body.packedToken = null;
            locate(body, player);
            spawnBody(body);
        }
        returnToBody(player);
    }

    public void tick() {
        ensureStorageTimers();
        if (!statePersistence.healthy()) {
            throw new IllegalStateException("TSF 共享存储租约无法续期，停止服务器以避免跨服数据冲突");
        }
        receiveStorage();
        ticks++;
        boolean recoveryChanged = false;
        bodyRigs.tick(server, localBodies(), bodyEntities);
        updateBodyPositions();
        tickEmptyBodyHunger();
        updateSkinDrops();
        for (UUID id : List.copyOf(pendingProjections)) {
            pendingProjections.remove(id);
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            if (player != null && canProject(player)) {
                depart(player, Form.SPIRIT);
            }
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            PlayerState state = state(player);
            if (state.latexProfile != null && (!player.hasEffect(LatexPotions.EFFECT)
                    || state.form == Form.SPIRIT || state.form == Form.OBSERVER)) {
                clearLatex(player);
                Body body = store.bodies.get(state.body);
                if (state.form == Form.HUMAN && body != null) {
                    clearLatex(body);
                }
            }
            if (pendingNatureRestores.remove(player.getUUID())) {
                natureBodies.remove(player.getUUID());
                updateNatureBody(player);
            }
            if (!player.isUsingItem() || !player.getUseItem().is(TSFItems.PHONE)) {
                cancelHypnosis(player);
            }
            updateSpiritSpears(player);
            if (state.expulsionAt != 0 && server.overworld().getGameTime() >= state.expulsionAt) {
                if (!player.isAlive() || state.form != Form.HUMAN || !java.util.Objects.equals(state.body, state.expulsionBody)) {
                    state.expulsionAt = 0;
                    state.expulsionBody = null;
                    visualsDirty = true;
                } else if (!NeedsOfNatureCompat.isAnimating(player)) {
                    depart(player, Form.SLIME);
                }
            }
            if (state.hypnotist != null) {
                boolean animating = NeedsOfNatureCompat.isAnimating(player);
                if (animating) {
                    state.anchorDimension = player.level().dimension().identifier().toString();
                    state.anchorX = player.getX();
                    state.anchorY = player.getY();
                    state.anchorZ = player.getZ();
                    state.anchorYaw = player.getYRot();
                    state.anchorPitch = player.getXRot();
                }
                if (server.overworld().getGameTime() >= state.hypnosisUntil
                        || server.getPlayerList().getPlayer(state.hypnotist) == null || !player.isAlive()) {
                    clearHypnosis(player);
                    message(player, "hypnosis_released");
                    visualsDirty = true;
                } else if (!animating && restricted(player, HypnosisRestrictions.MOVEMENT)
                        && (player.distanceToSqr(state.anchorX, state.anchorY, state.anchorZ) > 0.01
                        || !player.level().dimension().identifier().toString().equals(state.anchorDimension))) {
                    player.teleportTo(level(state.anchorDimension), state.anchorX, state.anchorY, state.anchorZ,
                            Set.of(), player.getYRot(), player.getXRot(), false);
                    player.setDeltaMovement(Vec3.ZERO);
                }
                if (!animating && restricted(player, HypnosisRestrictions.LOOK)
                        && (Math.abs(net.minecraft.util.Mth.wrapDegrees(player.getYRot() - state.anchorYaw)) > 0.01F
                        || Math.abs(player.getXRot() - state.anchorPitch) > 0.01F)) {
                    player.teleportTo(player.level(), player.getX(), player.getY(), player.getZ(), Set.of(),
                            state.anchorYaw, state.anchorPitch, false);
                }
                NeedsOfNatureHypnosis.acceptPending(player);
                if (ticks % 40 == 0 && hasActiveHypnosis(player)) {
                    player.level().sendParticles(ParticleTypes.HEART, player.getX(), player.getY() + player.getBbHeight() + 0.2,
                            player.getZ(), 3, 0.2, 0.15, 0.2, 0.02);
                }
            }
            if (state.form == Form.SPIRIT) {
                player.noPhysics = false;
                player.fallDistance = 0;
                if (!player.getAbilities().flying || !player.getAbilities().mayfly) {
                    applyForm(player);
                }
            }
            if (ticks % 10 == 0) {
                if (updateSkinLayers(player)) {
                    visualsDirty = true;
                }
                updateNatureBody(player);
                if (natureSkins.capture(nativeBody(player)) | natureSkins.capture(appearance(player))) {
                    visualsDirty = true;
                }
            }
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (updateObserver(player)) {
                visualsDirty = true;
            }
            int remaining = skinRecoverySeconds(player);
            Integer previous = lastSkinRecoverySeconds.put(player.getUUID(), remaining);
            if (previous == null || previous != remaining) {
                recoveryChanged = true;
                if (remaining == 0) {
                    message(player, "skin_recovery_ready");
                }
            }
        }
        if (ticks % 5 == 0) {
            synchronizeObservers();
        }
        boolean latexExpired = false;
        for (Body body : localBodies().values()) {
            if (body.occupant == null && body.latexProfile != null && !hasLatex(body)) {
                clearLatex(body);
                latexExpired = true;
            }
        }
        if (latexExpired) {
            refreshSkinProfiles();
            visualsDirty = true;
        }
        if (visualsDirty || recoveryChanged) {
            boolean updateDisplayNames = visualsDirty;
            if (updateDisplayNames) {
                save();
            }
            visualsDirty = false;
            broadcast(updateDisplayNames);
        }
        if (ticks % 200 == 0) {
            for (Body body : store.bodies.values()) {
                if (local(body) && body.occupant == null && body.zipperCarrier == null && (!body.skinned || body.skinPlaced)
                        && body.packedToken == null) {
                    ServerLevel level = level(body.dimension);
                    if (level.hasChunkAt(BlockPos.containing(body.x, body.y, body.z))) {
                        spawnBody(body);
                    }
                }
            }
        }
        if (ticks % statePersistence.flushIntervalTicks() == 0) {
            submitSave();
        }
    }

    private List<VisualState> visuals() {
        List<VisualState> visuals = new ArrayList<>();
        Set<UUID> controllers = new HashSet<>();
        for (ServerPlayer observer : server.getPlayerList().getPlayers()) {
            ServerPlayer controller = speechController(observer);
            if (controller != null) {
                controllers.add(controller.getUUID());
            }
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            PlayerState state = state(player);
            List<SkinLayer> skins = layers(player);
            boolean wearing = !skins.isEmpty();
            Body appearance = appearance(player);
            visuals.add(new VisualState(player.getUUID(), state.form, state.body,
                    appearance == null ? player.getGameProfile().name() : appearance.name,
                    appearance == null ? null : ResolvableProfile.CODEC.encodeStart(JsonOps.INSTANCE, profile(appearance)).getOrThrow(),
                    state.hypnotist != null, wearing, skins.size(),
                    state.zipperReturnForm != null, skinRecoverySeconds(player), state.slimeColor,
                    state.hypnotist, state.hypnotist == null ? 0 : state.hypnosisRestrictions,
                    appearance == null ? null : appearance.owner,
                    appearance == null || appearance.natureSkin == null ? null : appearance.natureSkin.id,
                    state.observerChatPrivate, controllers.contains(player.getUUID()),
                    state.latexSource, state.latexProfile));
        }
        return visuals;
    }

    public void synchronize(ServerPlayer player, boolean openPhone) {
        if (ServerPlayNetworking.canSend(player, StatePayload.TYPE)) {
            synchronizeNatureSkins(player, natureAppearances());
            ServerPlayNetworking.send(player, new StatePayload(GSON.toJson(visuals()), openPhone));
        }
    }

    private void broadcast(boolean updateDisplayNames) {
        List<VisualState> snapshot = visuals();
        if (updateDisplayNames) {
            CarbonChatCompat.updateIdentities(snapshot);
            if (!server.getPlayerList().getPlayers().isEmpty()) {
                server.getPlayerList().broadcastAll(new ClientboundPlayerInfoUpdatePacket(
                        EnumSet.of(ClientboundPlayerInfoUpdatePacket.Action.UPDATE_DISPLAY_NAME), server.getPlayerList().getPlayers()));
            }
        }
        String json = GSON.toJson(snapshot);
        List<Body> appearances = natureAppearances();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (ServerPlayNetworking.canSend(player, StatePayload.TYPE)) {
                synchronizeNatureSkins(player, appearances);
                ServerPlayNetworking.send(player, new StatePayload(json, false));
            }
        }
    }

    private List<Body> natureAppearances() {
        return server.getPlayerList().getPlayers().stream().map(this::appearance)
                .filter(java.util.Objects::nonNull).toList();
    }

    private void synchronizeNatureSkins(ServerPlayer viewer, List<Body> appearances) {
        for (Body body : appearances) {
            natureSkins.synchronize(viewer, body);
        }
    }

    private void refreshInventory(ServerPlayer player) {
        player.getInventory().setChanged();
        player.inventoryMenu.sendAllDataToRemote();
        player.connection.send(new ClientboundSetHeldSlotPacket(player.getInventory().getSelectedSlot()));
    }

    private void synchronizeObservers() {
        Set<UUID> updated = new HashSet<>();
        var operations = server.registryAccess().createSerializationContext(JsonOps.INSTANCE);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (!ServerPlayNetworking.canSend(player, ObserverPayload.TYPE)) {
                observerTargets.remove(player.getUUID());
                continue;
            }
            ServerPlayer target = state(player).form == Form.OBSERVER && player.getCamera() instanceof ServerPlayer camera
                    && camera != player && state(camera).form == Form.HUMAN ? camera : null;
            if (target == null) {
                if (observerTargets.remove(player.getUUID()) != null) {
                    ServerPlayNetworking.send(player, new ObserverPayload("null"));
                }
                continue;
            }
            ObserverSync sync = observerSnapshots.computeIfAbsent(target.getUUID(), ObserverSync::new);
            if (updated.add(target.getUUID())) {
                ObserverInventory.Status status = new ObserverInventory.Status(target.getInventory().getSelectedSlot(),
                        target.getHealth(), target.getAbsorptionAmount(), target.getFoodData().getFoodLevel(),
                        target.getFoodData().getSaturationLevel(), target.experienceProgress, target.experienceLevel,
                        target.totalExperience, target.isUsingItem() ? target.getUsedItemHand() : null,
                        target.getUseItemRemainingTicks());
                sync.update(target.getInventory(), slot -> target.inventoryMenu.getSlot(slot).getItem(), status,
                        stack -> ItemStack.OPTIONAL_CODEC.encodeStart(operations, stack).getOrThrow());
            }
            String json = observerTargets.get(player.getUUID()) == target ? sync.deltaJson() : sync.fullJson();
            if (json != null) {
                ServerPlayNetworking.send(player, new ObserverPayload(json));
            }
            observerTargets.put(player.getUUID(), target);
        }
        observerSnapshots.keySet().retainAll(updated);
    }

    private void updateSkinDrops() {
        for (var entry : List.copyOf(skinDrops.entrySet())) {
            Body body = store.bodies.get(entry.getKey());
            ItemEntity item = entry.getValue();
            if (body == null || !body.skinned || skinBody(item.getItem()) != body || body.skinPlaced) {
                skinDrops.remove(entry.getKey());
                if (body != null && !body.skinPlaced && item.getUUID().equals(body.skinDropEntity)) {
                    body.skinDropEntity = null;
                    body.skinRecoveryAt = 0;
                    visualsDirty = true;
                }
            } else if (item.isRemoved()) {
                skinDrops.remove(entry.getKey());
                if (item.getRemovalReason() != Entity.RemovalReason.UNLOADED_TO_CHUNK) {
                    body.skinDropEntity = null;
                    body.skinRecoveryAt = 0;
                    visualsDirty = true;
                }
            } else {
                body.dimension = item.level().dimension().identifier().toString();
                body.x = item.getX();
                body.y = item.getY();
                body.z = item.getZ();
            }
        }
        for (Body body : store.bodies.values()) {
            if (!local(body)) continue;
            if (body.skinned && body.skinPlaced && body.skinRecoveryAt == 0) {
                body.skinRecoveryAt = server.overworld().getGameTime() + 600;
                visualsDirty = true;
            }
            if (body.skinned && !body.skinPlaced && body.skinRecoveryAt != 0 && controller(body, new HashSet<>()) != null) {
                skinDrops.remove(body.id);
                body.skinDropEntity = null;
                body.skinRecoveryAt = 0;
                visualsDirty = true;
            }
        }
    }

    private void changed() {
        invalidateSkinLayers();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            updateSkinLayers(player);
            updateNatureBody(player);
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            updateObserver(player);
        }
        visualsDirty = true;
        save();
    }

    private boolean updateSkinLayers(ServerPlayer player) {
        // Inventory and Trinkets can also be changed by other mods. Refresh this view
        // periodically instead of retaining a stale cache indefinitely.
        invalidateSkinLayers(player);
        List<SkinLayer> worn = layers(player);
        int limit = TSFServerConfig.get().maxSkinLayers;
        if (worn.size() > limit) {
            for (int index = worn.size() - 1; index >= limit; index--) {
                SkinLayer excess = worn.get(index);
                ItemStack removed = excess.stack.copy();
                excess.remove.run();
                if (!player.getInventory().add(removed)) {
                    player.drop(removed, false, Prediction.SERVER_ONLY);
                }
            }
            refreshInventory(player);
            message(player, "skin_layer_limit", limit);
            invalidateSkinLayers(player);
        }
        List<UUID> skins = layers(player).stream().map(layer -> layer.body.id).toList();
        List<UUID> previous = lastSkinLayers.put(player.getUUID(), skins);
        if (skins.equals(previous)) {
            return false;
        }
        if (previous != null && !skins.isEmpty() && skins.size() >= previous.size()) {
            playAnimation(player, BodyAnimation.WEAR_SKIN);
        }
        return true;
    }

    private void playAnimation(ServerPlayer player, BodyAnimation animation) {
        NeedsOfNatureCompat.play(player, animation);
        AnimationPayload payload = new AnimationPayload(player.getUUID(), animation);
        for (ServerPlayer viewer : server.getPlayerList().getPlayers()) {
            if (viewer.level() == player.level() && ServerPlayNetworking.canSend(viewer, AnimationPayload.TYPE)) {
                ServerPlayNetworking.send(viewer, payload);
            }
        }
    }

    private void captureTank(Body body, ServerPlayer player) {
        if (!local(body)) return;
        NatureTank tank = NeedsOfNatureTanks.capture(player);
        if (tank != null) {
            body.natureTank = tank;
        }
    }

    private NatureAppearance freshNatureBody(ServerPlayer player) {
        if (!NeedsOfNatureBodies.available()) {
            return null;
        }
        Body home = nativeBody(player);
        NatureAppearance fresh = new NatureAppearance();
        if (home.natureAppearance != null) {
            fresh.gender = home.natureAppearance.gender;
        }
        return fresh;
    }

    private void captureNatureBody(ServerPlayer player) {
        Body body = store.bodies.get(natureBodies.get(player.getUUID()));
        if (local(body)) {
            if (natureSkins.capture(body)) {
                visualsDirty = true;
            }
            NatureAppearance appearance = NeedsOfNatureBodies.capture(player);
            if (appearance != null) {
                body.natureAppearance = appearance;
            }
        }
    }

    private void updateNatureBody(ServerPlayer player) {
        if (!NeedsOfNatureBodies.available() || !player.isAlive()) {
            return;
        }
        Body body = appearance(player);
        UUID next = body == null ? null : body.id;
        UUID previous = natureBodies.get(player.getUUID());
        if (natureBodies.containsKey(player.getUUID()) && java.util.Objects.equals(previous, next)) {
            return;
        }
        captureNatureBody(player);
        if (body != null && body.natureAppearance == null) {
            body.natureAppearance = new NatureAppearance();
            PlayerState owner = store.players.get(body.owner);
            Body original = store.bodies.get(owner == null || owner.homeBody == null ? body.owner : owner.homeBody);
            if (original != null && original.natureAppearance != null) {
                body.natureAppearance.gender = original.natureAppearance.gender;
            }
        }
        NeedsOfNatureBodies.restore(player, body == null ? null : body.natureAppearance);
        if (natureSkins.capture(body)) {
            visualsDirty = true;
        }
        natureBodies.put(player.getUUID(), next);
    }

    private void tickEmptyBodyHunger() {
        int seconds = TSFServerConfig.get().emptyBodyHungerSeconds;
        boolean feedingTick = ticks % 20 == 0;
        for (var entry : List.copyOf(bodyEntities.entrySet())) {
            Body body = store.bodies.get(entry.getKey());
            Entity entity = entry.getValue();
            if (body == null || !local(body) || body.occupant != null || body.skinPlaced || entity.isRemoved()
                    || !(entity.level() instanceof ServerLevel level)) {
                continue;
            }
            if (body.displayMounted && feedingTick) {
                migrateDisplayFood(body, level);
                if (seconds > 0) {
                    feedDisplayedBody(body);
                }
            }
            if (seconds > 0) {
                tickBodyHunger(body, level, seconds);
                if (body.health <= 0) {
                    starveBody(body, level);
                }
            }
        }
    }

    void migrateDisplayFood(Body body, ServerLevel level) {
        BlockPos pos = BlockPos.of(body.displayPosition);
        if (!(level.getBlockEntity(pos) instanceof BodyDisplayBlockEntity display) || display.food().isEmpty()) {
            return;
        }
        SimpleContainer inventory = new SimpleContainer(Inventory.INVENTORY_SIZE);
        for (int slot = 0; slot < Math.min(body.inventory.size(), Inventory.INVENTORY_SIZE); slot++) {
            inventory.setItem(slot, decodeItem(body.inventory.get(slot)));
        }
        ItemStack remainder = inventory.addItem(display.food());
        List<JsonElement> items = new ArrayList<>(body.inventory);
        for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
            JsonElement encoded = encodeItem(inventory.getItem(slot));
            if (slot < items.size()) {
                items.set(slot, encoded);
            } else {
                items.add(encoded);
            }
        }
        body.inventory = items;
        display.takeFood(Integer.MAX_VALUE);
        if (!remainder.isEmpty()) {
            Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, remainder);
        }
        bodyInventoryChanged(body);
    }

    private void feedDisplayedBody(Body body) {
        if (body.food >= 18) {
            return;
        }
        for (int slot = 0; slot < body.inventory.size(); slot++) {
            ItemStack stack = decodeItem(body.inventory.get(slot));
            FoodProperties food = stack.get(DataComponents.FOOD);
            if (stack.isEmpty() || food == null) {
                continue;
            }
            stack.shrink(1);
            JsonElement encoded = encodeItem(stack);
            body.food = Math.min(20, body.food + food.nutrition());
            body.saturation = Math.min(body.food, body.saturation + food.saturation());
            body.inventory.set(slot, encoded);
            bodyInventoryChanged(body);
            return;
        }
    }

    private void tickBodyHunger(Body body, ServerLevel level, int seconds) {
        // 按正常活动玩家的平均消耗折算，默认 40 秒消耗 1 点饥饿值
        body.foodExhaustion = Math.min(body.foodExhaustion + 4.0F / (seconds * 20.0F), 40.0F);
        if (body.foodExhaustion > 4.0F) {
            body.foodExhaustion -= 4.0F;
            if (body.saturation > 0) {
                body.saturation = Math.max(body.saturation - 1.0F, 0.0F);
            } else if (level.getDifficulty() != Difficulty.PEACEFUL) {
                body.food = Math.max(body.food - 1, 0);
            }
        }
        float maxHealth = 20.0F;
        boolean naturalRegen = level.getGameRules().get(GameRules.NATURAL_HEALTH_REGENERATION);
        if (naturalRegen && body.saturation > 0 && body.health < maxHealth && body.food >= 20) {
            body.foodTickTimer++;
            if (body.foodTickTimer >= 10) {
                float saturationSpent = Math.min(body.saturation, 6.0F);
                body.health = Math.min(maxHealth, body.health + saturationSpent / 6.0F);
                body.foodExhaustion = Math.min(body.foodExhaustion + saturationSpent, 40.0F);
                body.foodTickTimer = 0;
            }
        } else if (naturalRegen && body.food >= 18 && body.health < maxHealth) {
            body.foodTickTimer++;
            if (body.foodTickTimer >= 80) {
                body.health = Math.min(maxHealth, body.health + 1.0F);
                body.foodExhaustion = Math.min(body.foodExhaustion + 6.0F, 40.0F);
                body.foodTickTimer = 0;
            }
        } else if (body.food <= 0) {
            body.foodTickTimer++;
            if (body.foodTickTimer >= 80) {
                Difficulty difficulty = level.getDifficulty();
                if (body.health > 10.0F || difficulty == Difficulty.HARD
                        || body.health > 1.0F && difficulty == Difficulty.NORMAL) {
                    body.health = Math.max(body.health - 1.0F, 0.0F);
                }
                body.foodTickTimer = 0;
            }
        } else {
            body.foodTickTimer = 0;
        }
    }

    /** 饿死后肉体消失，背包、饰品、皮物层和经验掉落在原地。 */
    private void starveBody(Body body, ServerLevel level) {
        Vec3 position = new Vec3(body.x, body.y, body.z);
        for (JsonElement json : body.inventory) {
            dropStarvedItem(level, position, json);
        }
        for (JsonElement json : body.accessories.values()) {
            dropStarvedItem(level, position, json);
        }
        for (JsonElement json : body.skinLayers) {
            dropStarvedItem(level, position, json);
        }
        if (body.totalExperience > 0) {
            ExperienceOrb.award(level, position, body.totalExperience);
        }
        ServerPlayer owner = body.owner == null ? null : server.getPlayerList().getPlayer(body.owner);
        removeBodyEntity(body);
        store.bodies.remove(body.id);
        storageLocalBodies.remove(body.id);
        // 只有共享存储的旧同步帧需要屏蔽，文件和内存模式在本地直接生效
        if (statePersistence.shared()) {
            removedBodies.add(body.id);
        }
        if (owner != null) {
            message(owner, "body_starved");
        }
        changed();
        submitSave();
    }

    private void dropStarvedItem(ServerLevel level, Vec3 position, JsonElement json) {
        ItemStack stack = decodeItem(json);
        if (!stack.isEmpty()) {
            Containers.dropItemStack(level, position.x, position.y + 0.5, position.z, stack);
        }
    }

    private void updateBodyPositions() {
        for (var entry : List.copyOf(bodyEntities.entrySet())) {
            Body body = store.bodies.get(entry.getKey());
            Entity entity = entry.getValue();
            if (body == null || !entity.getUUID().equals(body.entityId)) {
                bodyEntities.remove(entry.getKey());
            } else {
                locate(body, entity);
                if (entity.isRemoved()) {
                    bodyEntities.remove(entry.getKey());
                }
            }
        }
    }

    public void save() {
        // 周期性提交，避免同一刻的多次玩法修改重复序列化整个存档。
    }

    public void save(boolean flush) {
        submitSave();
        if (flush) {
            try {
                statePersistence.flush();
            } catch (IOException exception) {
                throw new IllegalStateException("Unable to save TSF state: " + path, exception);
            }
        }
    }

    public boolean sharedStorage() {
        return statePersistence.shared();
    }

    public CompletableFuture<StateExporter.Result> exportStorage(boolean all) {
        submitSave();
        return statePersistence.export(TSFServerConfig.directory().resolve("exports"), all,
                server.overworld().getGameTime(), System.currentTimeMillis());
    }

    private void submitSave() {
        if (statePersistence.ephemeral()) return;
        ensureStorageTimers();
        updateBodyPositions();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            captureNatureBody(player);
            PlayerState state = state(player);
            Body body = store.bodies.get(state.body);
            // 死亡后到重生前的旧实体不能覆盖已重置的肉体档案
            if (!player.isAlive() || state.normalRespawn) {
                continue;
            }
            if (state.form == Form.HUMAN && local(body) && player.getUUID().equals(body.occupant)) {
                captureBody(body, player);
            } else if (state.form != Form.HUMAN) {
                if (state.detachedData == null) {
                    state.detachedData = BodyData.detached();
                }
                BodyDataStorage.capture(state.detachedData, player);
            }
        }
        Map<UUID, UUID> carriers = storageCarriers();
        if (statePersistence.shared()) store.bodies.values().stream().filter(this::local)
                .forEach(body -> body.storageCarrier = carriers.get(body.id));
        store.bodies.values().stream().filter(body -> body.storageServer == null)
                .forEach(body -> body.storageServer = statePersistence.serverId());
        Map<String, JsonElement> records = store.records(statePersistence.shared() ? statePersistence.serverId() : null);
        if (statePersistence.shared()) {
            long time = server.overworld().getGameTime();
            long now = System.currentTimeMillis();
            records.forEach((key, data) -> {
                var object = data.getAsJsonObject();
                if (key.startsWith("b:")) {
                    storageTimer(object, "skinRecoveryAt", time, now);
                    storageTimer(object, "latexExpiresAt", time, now);
                }
                else {
                    storageTimer(object, "expulsionAt", time, now);
                    storageTimer(object, "hypnosisUntil", time, now);
                }
            });
        }
        Set<String> removals = new HashSet<>();
        removedBodies.forEach(id -> removals.add("b:" + id));
        statePersistence.submit(records, carriers, removals);
    }

    public CompletableFuture<Void> prepareLogin(UUID player) { return statePersistence.claim(player); }

    public void cancelLogin(UUID player) { statePersistence.release(player); }

    private boolean local(Body body) {
        return body != null && (!statePersistence.shared() || body.storageServer == null
                || statePersistence.serverId().equals(body.storageServer));
    }

    private Map<UUID, Body> localBodies() {
        return statePersistence.shared() ? storageLocalBodies : store.bodies;
    }

    private void registerBody(Body body) {
        body.storageServer = statePersistence.serverId();
        store.bodies.put(body.id, body);
        removedBodies.remove(body.id);
        storageLocalBodies.put(body.id, body);
    }

    private void receiveStorage() {
        StatePersistence.Update update = statePersistence.poll();
        if (update == null) return;
        StateStore incoming = StateStore.fromRecords(update.records());
        normalizeStorageTimers(incoming);
        incoming.players.forEach((id, state) -> {
            PlayerState previous = store.players.get(id);
            boolean wasLocal = previous != null && statePersistence.serverId().equals(previous.storageServer);
            if (update.acquired().contains("p:" + id) || !wasLocal || !statePersistence.serverId().equals(state.storageServer)) store.players.put(id, state);
        });
        incoming.bodies.forEach((id, body) -> {
            if (removedBodies.contains(id)) {
                return;
            }
            Body previous = store.bodies.get(id);
            if (previous != null && local(previous) && !local(body)) {
                Entity entity = bodyEntities.remove(id);
                if (entity != null) entity.discard();
                skinDrops.remove(id);
            }
            if (update.acquired().contains("b:" + id) || previous == null || !local(previous) || !local(body)) {
                store.bodies.put(id, body);
                if (local(body)) storageLocalBodies.put(id, body);
                else storageLocalBodies.remove(id);
            }
        });
        // 后端记录已经消失说明删除完成，后续同步包不会再带回这些肉体
        removedBodies.removeIf(id -> !update.records().containsKey("b:" + id));
        invalidateSkinLayers();
    }

    private Map<UUID, UUID> storageCarriers() {
        Map<UUID, UUID> result = new HashMap<>();
        if (!statePersistence.shared()) return result;
        store.bodies.values().stream().filter(this::local).filter(body -> body.storageCarrier != null)
                .forEach(body -> result.put(body.id, body.storageCarrier));
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            result.values().removeIf(player.getUUID()::equals);
            PlayerState state = state(player);
            if (state.form == Form.HUMAN && local(store.bodies.get(state.body))) result.put(state.body, player.getUUID());
            if (local(store.bodies.get(state.zipperReturnBody))) result.put(state.zipperReturnBody, player.getUUID());
            for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
                Body body = carriedBody(player.getInventory().getItem(slot));
                if (body != null) result.put(body.id, player.getUUID());
            }
            for (TrinketsCompat.Slot slot : TrinketsCompat.slots(player)) {
                Body body = carriedBody(slot.stack());
                if (body != null) result.put(body.id, player.getUUID());
            }
            // 灵魂的独立背包在附身期间不在实体上，其中携带的肉体仍随账号迁移
            if (state.detachedData != null) {
                List<JsonElement> detachedItems = new ArrayList<>(state.detachedData.inventory);
                detachedItems.addAll(state.detachedData.accessories.values());
                for (JsonElement item : detachedItems) {
                    Body body = carriedBody(decodeItem(item));
                    if (body != null) result.put(body.id, player.getUUID());
                }
            }
        }
        // 嵌套皮物及肉体中的打包物品随外层一起转移，队列避免环形引用。
        var queue = new java.util.ArrayDeque<>(result.keySet());
        while (!queue.isEmpty()) {
            Body body = store.bodies.get(queue.removeFirst());
            if (!local(body)) continue;
            UUID carrier = result.get(body.id);
            List<UUID> nested = new ArrayList<>(body.skinOrder);
            List<JsonElement> items = new ArrayList<>(body.inventory);
            items.addAll(body.skinLayers);
            items.addAll(body.accessories.values());
            for (JsonElement item : items) {
                Body child = carriedBody(decodeItem(item));
                if (child != null) nested.add(child.id);
            }
            for (UUID child : nested) {
                if (local(store.bodies.get(child)) && result.putIfAbsent(child, carrier) == null) queue.add(child);
            }
        }
        return result;
    }

    private Body carriedBody(ItemStack stack) {
        Body skin = skinBody(stack);
        return skin != null ? skin : packedBody(stack);
    }

    private void normalizeStorageTimers(StateStore state) {
        if (!statePersistence.shared()) return;
        long time = server.overworld() == null ? 0 : server.overworld().getGameTime();
        long now = System.currentTimeMillis();
        state.bodies.values().forEach(body -> {
            if (body.skinRecoveryAt != 0) body.skinRecoveryAt = Math.max(1, time + Math.max(0, body.skinRecoveryAt - now) / 50);
            if (body.latexExpiresAt != 0) body.latexExpiresAt = Math.max(1, time + Math.max(0, body.latexExpiresAt - now) / 50);
        });
        state.players.values().forEach(player -> {
            if (player.expulsionAt != 0) player.expulsionAt = Math.max(1, time + Math.max(0, player.expulsionAt - now) / 50);
            if (player.hypnosisUntil != 0) player.hypnosisUntil = Math.max(1, time + Math.max(0, player.hypnosisUntil - now) / 50);
        });
    }

    private void ensureStorageTimers() {
        if (!storageTimersReady && server.overworld() != null) {
            normalizeStorageTimers(store);
            storageTimersReady = true;
        }
    }

    private static void storageTimer(com.google.gson.JsonObject object, String key, long time, long now) {
        if (object.has(key) && object.get(key).getAsLong() != 0) {
            object.addProperty(key, now + Math.max(0, object.get(key).getAsLong() - time) * 50);
        }
    }
}
