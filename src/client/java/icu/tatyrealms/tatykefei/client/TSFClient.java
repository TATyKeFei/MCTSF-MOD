package icu.tatyrealms.tatykefei.client;

import icu.tatyrealms.tatykefei.client.compat.needsofnature.NeedsOfNatureClientCompat;
import icu.tatyrealms.tatykefei.client.compat.punchy.PunchyClientCompat;
import icu.tatyrealms.tatykefei.client.compat.punchymoves.PunchyMovesClientCompat;
import icu.tatyrealms.tatykefei.client.hud.HypnosisProgress;
import icu.tatyrealms.tatykefei.client.input.BodyDragging;
import icu.tatyrealms.tatykefei.client.input.BodyPosePicking;
import icu.tatyrealms.tatykefei.client.input.BodyExitInput;
import icu.tatyrealms.tatykefei.client.observer.ObserverView;
import icu.tatyrealms.tatykefei.client.render.BodyAnimations;
import icu.tatyrealms.tatykefei.client.screen.PhoneScreen;
import icu.tatyrealms.tatykefei.client.screen.SkinLayersScreen;
import icu.tatyrealms.tatykefei.client.screen.TSFSettingsScreen;
import icu.tatyrealms.tatykefei.client.screen.BodyDisplayScreen;
import icu.tatyrealms.tatykefei.body.BodyInventoryMenu;
import icu.tatyrealms.tatykefei.client.screen.BodyInventoryScreen;
import icu.tatyrealms.tatykefei.network.BodyDisplayPayload;
import com.google.gson.Gson;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.serialization.JsonOps;
import icu.tatyrealms.tatykefei.TSF;
import icu.tatyrealms.tatykefei.client.render.SkinSuitRenderer;
import icu.tatyrealms.tatykefei.network.Action;
import icu.tatyrealms.tatykefei.network.ActionPayload;
import icu.tatyrealms.tatykefei.network.AnimationPayload;
import icu.tatyrealms.tatykefei.network.StatePayload;
import icu.tatyrealms.tatykefei.network.VisualState;
import icu.tatyrealms.tatykefei.network.ObserverPayload;
import icu.tatyrealms.tatykefei.network.SettingsPayload;
import icu.tatyrealms.tatykefei.network.BodyPickingPayload;
import icu.tatyrealms.tatykefei.network.SkinLayersPayload;
import icu.tatyrealms.tatykefei.network.HypnosisProgressPayload;
import icu.tatyrealms.tatykefei.network.HypnosisSpeechPayload;
import icu.tatyrealms.tatykefei.body.BodyManager;
import icu.tatyrealms.tatykefei.state.Form;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.cubemob.Slime;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.item.component.ResolvableProfile;

public final class TSFClient implements ClientModInitializer {
    private static final Gson GSON = new Gson();
    private static final Map<UUID, VisualState> VISUALS = new HashMap<>();
    private static final Map<UUID, ResolvableProfile> PROFILES = new HashMap<>();
    private static final Map<UUID, Slime> SLIMES = new HashMap<>();

    @Override
    public void onInitializeClient() {
        MenuScreens.ScreenConstructor<BodyInventoryMenu, BodyInventoryScreen> bodyInventoryScreen = BodyInventoryScreen::new;
        Registry.register(BuiltInClientRegistries.MENU_SCREEN, BuiltInRegistries.MENU.getKey(BodyInventoryMenu.TYPE),
                bodyInventoryScreen);
        NeedsOfNatureClientCompat.initialize();
        PunchyClientCompat.initialize();
        PunchyMovesClientCompat.initialize();
        Registry.register(BuiltInClientRegistries.SPECIAL_MODEL_RENDERER_TYPE, TSF.id("skin_suit"),
                SkinSuitRenderer.Unbaked.CODEC);
        ClientPlayNetworking.registerGlobalReceiver(AnimationPayload.TYPE, (payload, context) -> BodyAnimations.receive(payload));
        ClientPlayNetworking.registerGlobalReceiver(HypnosisProgressPayload.TYPE,
                (payload, context) -> HypnosisProgress.receive(payload));
        ClientPlayNetworking.registerGlobalReceiver(ObserverPayload.TYPE, (payload, context) -> ObserverView.receive(payload.json()));
        ClientPlayNetworking.registerGlobalReceiver(SettingsPayload.TYPE, (payload, context) -> {
            if (context.client().gui.screen() instanceof TSFSettingsScreen screen) {
                screen.receive(payload);
            }
        });
        ClientPlayNetworking.registerGlobalReceiver(BodyPickingPayload.TYPE,
                (payload, context) -> BodyPosePicking.configure(payload.enabled()));
        ClientPlayNetworking.registerGlobalReceiver(BodyDisplayPayload.TYPE, (payload, context) -> {
            if (payload.operation() == BodyDisplayPayload.BEGIN_EDIT) {
                context.client().gui.setScreen(null);
                BodyDragging.edit(context.client(), payload);
            } else if (payload.operation() == BodyDisplayPayload.END_EDIT) {
                BodyDragging.clear();
            } else if (payload.operation() == BodyDisplayPayload.SNAPSHOT) {
                if (context.client().gui.screen() instanceof BodyDisplayScreen screen) {
                    screen.receive(payload);
                }
            } else if (payload.operation() == BodyDisplayPayload.OPEN) {
                context.client().gui.setScreen(new BodyDisplayScreen(payload));
            }
        });
        ClientPlayNetworking.registerGlobalReceiver(SkinLayersPayload.TYPE, (payload, context) -> {
            if (context.client().gui.screen() instanceof SkinLayersScreen screen) {
                screen.receive(GSON.fromJson(payload.json(), SkinLayersPayload.Snapshot.class));
            }
        });
        KeyMapping.Category controls = KeyMapping.Category.register(TSF.id("controls"));
        KeyMapping undress = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.tsf.undress", InputConstants.Type.KEYBOARD,
                InputConstants.KEY_U, controls));
        ClientPlayNetworking.registerGlobalReceiver(StatePayload.TYPE, (payload, context) -> {
            VISUALS.clear();
            PROFILES.clear();
            for (VisualState visual : GSON.fromJson(payload.json(), VisualState[].class)) {
                VISUALS.put(visual.player(), visual);
                var profileData = visual.latexProfile() == null ? visual.profile() : visual.latexProfile();
                if (profileData != null) {
                    ResolvableProfile.CODEC.parse(JsonOps.INSTANCE, profileData).result()
                            .ifPresent(profile -> PROFILES.put(visual.player(), profile));
                }
            }
            SLIMES.keySet().removeIf(player -> !VISUALS.containsKey(player) || VISUALS.get(player).form() != Form.SLIME);
            if (payload.openPhone()) {
                context.client().gui.setScreen(new PhoneScreen());
            } else if (context.client().gui.screen() instanceof PhoneScreen screen) {
                screen.refresh();
            }
        });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            BodyDragging.tick(client);
            BodyAnimations.tick(client);
            HypnosisProgress.tick(client);
            ObserverView.tick();
            if (client.level != null) {
                for (var player : client.level.players()) {
                    if (BodyManager.form(player) == Form.SLIME) {
                        Slime slime = slime(player);
                        slime.oSquish = slime.squish;
                        float target = player.isShiftKeyDown() || player.isCrouching() ? -0.6F : 0.0F;
                        slime.squish += (target - slime.squish) * 0.35F;
                    }
                }
            }
            BodyExitInput.tick(client, undress);
            if (client.player != null && BodyManager.form(client.player) == Form.SPIRIT) {
                client.player.noPhysics = false;
            }
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            VISUALS.clear();
            PROFILES.clear();
            SLIMES.clear();
            BodyDragging.clear();
            BodyPosePicking.configure(false);
            BodyAnimations.clear();
            HypnosisProgress.clear();
            ObserverView.clear();
            BodyExitInput.clear();
        });
    }

    public static void send(Action action, UUID target) {
        if (ClientPlayNetworking.canSend(ActionPayload.TYPE)) {
            ClientPlayNetworking.send(new ActionPayload(action, target == null ? "" : target.toString()));
        }
    }

    public static void sendColor(String hex) {
        if (ClientPlayNetworking.canSend(ActionPayload.TYPE)) {
            ClientPlayNetworking.send(new ActionPayload(Action.SLIME_COLOR, hex));
        }
    }

    public static boolean sendHypnotizedSpeech(UUID target, String message) {
        if (!ClientPlayNetworking.canSend(HypnosisSpeechPayload.TYPE)) {
            return false;
        }
        ClientPlayNetworking.send(new HypnosisSpeechPayload(target, message));
        return true;
    }

    public static VisualState visual(UUID player) {
        return VISUALS.get(player);
    }

    public static boolean latex(UUID player) {
        VisualState visual = VISUALS.get(player);
        return visual != null && visual.latexProfile() != null;
    }

    public static PlayerSkin skin(UUID player) {
        ResolvableProfile profile = PROFILES.get(player);
        return profile == null ? null : Minecraft.getInstance().playerSkinRenderCache().getOrDefault(profile).playerSkin();
    }

    public static Slime slime(AbstractClientPlayer player) {
        Slime slime = SLIMES.computeIfAbsent(player.getUUID(), ignored -> new Slime(EntityTypes.SLIME, player.level()));
        if (slime.level() != player.level()) {
            slime = new Slime(EntityTypes.SLIME, player.level());
            SLIMES.put(player.getUUID(), slime);
        }
        slime.setId(player.getId());
        slime.setUUID(player.getUUID());
        slime.setSize(1, false);
        slime.copyPosition(player);
        slime.setOldPosAndRot(player.oldPosition(), player.yRotO, player.xRotO);
        slime.setDeltaMovement(player.getDeltaMovement());
        slime.setOnGround(player.onGround());
        slime.tickCount = player.tickCount;
        slime.yBodyRot = player.yBodyRot;
        slime.yBodyRotO = player.yBodyRotO;
        slime.yHeadRot = player.yHeadRot;
        slime.yHeadRotO = player.yHeadRotO;
        slime.hurtTime = player.hurtTime;
        slime.deathTime = player.deathTime;
        slime.setInvisible(player.isInvisible());
        slime.setCustomName(player.getDisplayName());
        slime.setCustomNameVisible(true);
        return slime;
    }
}
