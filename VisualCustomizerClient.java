package dev.visualcustomizer;

import dev.visualcustomizer.gui.CustomizerScreen;
import dev.visualcustomizer.gui.VoidScreen;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.resource.ResourceManager;
import net.minecraft.resource.ResourceType;
import net.minecraft.util.Identifier;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.ActionResult;
import org.lwjgl.glfw.GLFW;

public class VisualCustomizerClient implements ClientModInitializer {
    public static final String ID = "visualcustomizer";
    private static boolean texturesDirty = true;

    @Override
    public void onInitializeClient() {
        ModConfig.load();
        KeyBinding open = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.visualcustomizer.open", InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT, "category.visualcustomizer"));

        // A resource reload rebuilds the atlas, so overrides must be applied again.
        ResourceManagerHelper.get(ResourceType.CLIENT_RESOURCES).registerReloadListener(
                new SimpleSynchronousResourceReloadListener() {
                    @Override public Identifier getFabricId() { return Identifier.of(ID, "textures"); }
                    @Override public void reload(ResourceManager manager) { texturesDirty = true; }
                });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (texturesDirty && client.getOverlay() == null) {
                texturesDirty = false;
                PackTextureManager.scan();
                PackTextureManager.applyAll();
            }
            while (open.wasPressed()) {
                if (client.currentScreen == null) client.setScreen(new VoidScreen(null));
            }
        });

        WorldRenderEvents.AFTER_ENTITIES.register(VoidSkyRenderer::render);
        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
            if (renderer instanceof PlayerEntityRenderer player) helper.register(new CosmeticFeature(player));
        });
        WorldRenderEvents.AFTER_ENTITIES.register(WorldSnowRenderer::render);

        ClientTickEvents.END_CLIENT_TICK.register(TargetESP::tick);
        ClientTickEvents.END_CLIENT_TICK.register(GroundSnow::tick);
        ClientTickEvents.END_CLIENT_TICK.register(DeathEffects::tick);
        WorldRenderEvents.AFTER_ENTITIES.register(DeathEffects::render);
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient && entity instanceof LivingEntity living) TargetESP.mark(living);
            return ActionResult.PASS;
        });
        WorldRenderEvents.AFTER_ENTITIES.register(GroundSnow::render);
        WorldRenderEvents.AFTER_TRANSLUCENT.register(TargetESP::render);
        HudRenderCallback.EVENT.register((context, tickCounter) -> Hud.render(context));

        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (screen instanceof ChatScreen) {
                ScreenMouseEvents.allowMouseClick(screen).register((s, mx, my, button) -> button != 0 || !Hud.press(mx, my));
                ScreenMouseEvents.afterMouseRelease(screen).register((s, mx, my, button) -> Hud.release());
                ScreenEvents.afterRender(screen).register((s, context, mx, my, delta) -> Hud.drag(mx, my));
                ScreenEvents.remove(screen).register(s -> Hud.release());
            }
            boolean menu = screen instanceof TitleScreen || screen instanceof GameMenuScreen;
            if (menu) {
                ScreenKeyboardEvents.afterKeyPress(screen).register((s, key, scan, mods) -> {
                    if (open.matchesKey(key, scan)) client.setScreen(new VoidScreen(s));
                });
            }
            if (!(screen instanceof ChatScreen)) { // snow on every menu and tab
                ScreenEvents.afterRender(screen).register((s, context, mx, my, delta) ->
                        MenuSnowRenderer.render(context, s.width, s.height));
            }
        });
    }
}
