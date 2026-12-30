package net.ronm19.wolfism.client.vfx;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.QuadParticleGroup;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterParticleGroupsEvent;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;
import net.neoforged.neoforge.client.event.TextureAtlasStitchedEvent;
import net.ronm19.wolfism.Wolfism;

/** Client registrations for Wolfism-owned sprites and Minecraft's native quad renderer. */
@EventBusSubscriber(modid = Wolfism.MOD_ID, value = Dist.CLIENT)
public final class WolfVfxRender {
    static final ParticleRenderType GROUP = new ParticleRenderType("wolfism_native_vfx");
    static final List<String> TEXTURES = List.of("native_glint", "native_ring", "native_mist", "native_fleck", "native_streak");
    private static final Map<String, TextureAtlasSprite> SPRITES = new HashMap<>();
    private static final RenderPipeline GLOW_PIPELINE = pipeline("native_vfx_glow", BlendFunction.LIGHTNING);
    private static final RenderPipeline SOFT_PIPELINE = pipeline("native_vfx_soft", BlendFunction.TRANSLUCENT);
    static final SingleQuadParticle.Layer GLOW = new SingleQuadParticle.Layer(true, TextureAtlas.LOCATION_PARTICLES, GLOW_PIPELINE);
    static final SingleQuadParticle.Layer SOFT = new SingleQuadParticle.Layer(true, TextureAtlas.LOCATION_PARTICLES, SOFT_PIPELINE);

    private WolfVfxRender() {}

    private static RenderPipeline pipeline(String name, BlendFunction blend) {
        return RenderPipeline.builder(RenderPipelines.PARTICLE_SNIPPET)
                .withLocation(Identifier.fromNamespaceAndPath(Wolfism.MOD_ID, "pipeline/" + name))
                .withFragmentShader(Identifier.fromNamespaceAndPath(Wolfism.MOD_ID, "core/native_particle"))
                .withColorTargetState(new ColorTargetState(blend))
                .withDepthStencilState(new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, false))
                .withCull(false).build();
    }

    @SubscribeEvent
    public static void registerPipelines(RegisterRenderPipelinesEvent event) {
        event.registerPipeline(GLOW_PIPELINE);
        event.registerPipeline(SOFT_PIPELINE);
    }

    @SubscribeEvent
    public static void registerGroups(RegisterParticleGroupsEvent event) {
        // Separate from vanilla's group, so unrelated particle spam cannot evict
        // an admitted rescue confirmation or one of an authored path's endpoints.
        event.register(GROUP, engine -> new QuadParticleGroup(engine, GROUP));
    }

    @SubscribeEvent
    public static void atlasStitched(TextureAtlasStitchedEvent event) {
        if (!event.getAtlas().location().equals(TextureAtlas.LOCATION_PARTICLES)) return;
        WolfVfxClient.clearEffects();
        SPRITES.clear();
        for (var name : TEXTURES) {
            var id = Identifier.fromNamespaceAndPath(Wolfism.MOD_ID, name);
            var sprite = event.getAtlas().getSprite(id);
            if (!sprite.contents().name().equals(id)) {
                Wolfism.LOGGER.error("Missing native Wolfism effect sprite: {}", id);
            } else SPRITES.put(name, sprite);
        }
    }

    static boolean ready() { return SPRITES.size() == TEXTURES.size(); }

    static TextureAtlasSprite sprite(String name) {
        var result = SPRITES.get(name);
        if (result == null) throw new IllegalStateException("Native Wolfism effect sprite is not loaded: " + name);
        return result;
    }
}
