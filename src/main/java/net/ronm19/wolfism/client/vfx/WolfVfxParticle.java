package net.ronm19.wolfism.client.vfx;

import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/** A bounded native quad with Wolfism's fade, scale, facing and delayed emission. */
final class WolfVfxParticle extends SingleQuadParticle {
    private final WolfVfxRuntime.Layer settings;
    private boolean extracted;

    WolfVfxParticle(ClientLevel level, Vec3 position, Vec3 velocity, TextureAtlasSprite sprite,
            WolfVfxRuntime.Layer settings) {
        super(level, position.x, position.y, position.z, sprite);
        this.settings = settings;
        this.lifetime = settings.lifetime() + settings.delay();
        this.hasPhysics = false;
        this.gravity = 0;
        this.friction = 1;
        this.xd = velocity.x; this.yd = velocity.y; this.zd = velocity.z;
        // Authored size is a half-extent, matching native quad vertices at +/-1.
        this.quadSize = settings.size();
        if (settings.texture().equals("native_streak")) {
            // The narrow shape is authored into transparent padding in the sprite.
            // Native quads therefore retain the old .5 by 3.8 aspect without a mesh.
            this.quadSize *= 3.8f;
            this.roll = this.oRoll = (random.nextFloat() * 70 - 35) * ((float) Math.PI / 180);
        }
        setColor(((settings.color() >> 16) & 255) / 255f,
                ((settings.color() >> 8) & 255) / 255f, (settings.color() & 255) / 255f);
    }

    @Override
    public void tick() {
        xo = x; yo = y; zo = z;
        if (++age >= lifetime) { remove(); return; }
        if (age > settings.delay()) move(xd, yd, zd);
    }

    @Override
    public void extract(QuadParticleRenderState state, Camera camera, float partialTick) {
        // Removal can occur after the engine's tick, e.g. under pressure or reload.
        // Suppress that same frame instead of drawing a retired cue once more.
        if (!isAlive() || age + partialTick < settings.delay()) return;
        float t = progress(partialTick);
        float envelope = t < .08f ? t / .08f
                : t < .42f ? 1 - (t - .08f) / .34f * .3f : (1 - t) / .58f * .7f;
        this.alpha = Math.max(0, envelope) * settings.opacity();
        if (alpha <= .001f) return;
        if (settings.horizontal()) {
            extractRotatedQuad(state, camera, new Quaternionf().rotationX((float) Math.PI / 2), partialTick);
        } else super.extract(state, camera, partialTick);
        extracted = true;
    }

    private float progress(float partialTick) {
        return Math.clamp((age - settings.delay() + partialTick) / settings.lifetime(), 0f, 1f);
    }

    @Override
    public float getQuadSize(float partialTick) {
        float t = progress(partialTick);
        float smooth = t * t * (3 - 2 * t);
        return quadSize * (settings.startScale() + (settings.endScale() - settings.startScale()) * smooth);
    }

    @Override
    protected int getLightCoords(float partialTick) {
        // Both soft and additive effect materials are unlit. The blend choice
        // controls glow, while emergency confirmations stay readable in darkness.
        return 15728880;
    }

    @Override
    protected Layer getLayer() { return settings.glow() ? WolfVfxRender.GLOW : WolfVfxRender.SOFT; }

    @Override
    public ParticleRenderType getGroup() { return WolfVfxRender.GROUP; }

    boolean wasExtracted() { return extracted; }
}
