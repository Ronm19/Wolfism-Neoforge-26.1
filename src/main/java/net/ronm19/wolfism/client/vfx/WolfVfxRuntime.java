package net.ronm19.wolfism.client.vfx;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;

/** Owns an admitted effect, including its delayed particles, until its last cue ends. */
final class WolfVfxRuntime {
    record Layer(String texture, int color, int count, int lifetime, float size, boolean glow,
            float opacity, int delay, boolean outward, boolean horizontal,
            float startScale, float endScale, List<Vec3> points) {
        Layer {
            points = List.copyOf(points);
        }
    }

    private final ClientLevel level;
    private final List<WolfVfxParticle> particles = new ArrayList<>();

    WolfVfxRuntime(ClientLevel level, Vec3 origin, List<Layer> layers) {
        this.level = level;
        for (var layer : layers) {
            var shape = new WolfGeometryShape(layer.points());
            var sprite = WolfVfxRender.sprite(layer.texture());
            for (int i = 0; i < layer.count(); i++) {
                var offset = shape.sample(i, layer.count());
                // Settling flecks retain their .05 direction speed times .5 emission speed.
                var velocity = layer.outward() && offset.lengthSqr() > .00001
                        ? offset.normalize().scale(.025) : Vec3.ZERO;
                particles.add(new WolfVfxParticle(level, origin.add(offset), velocity, sprite, layer));
            }
        }
    }

    void emit() {
        // The server and client admission policies already account for settings.
        // Direct insertion preserves authored endpoints and rescue cues on Minimal.
        var engine = Minecraft.getInstance().particleEngine;
        particles.forEach(engine::add);
    }

    void destroy(boolean immediate) {
        particles.forEach(WolfVfxParticle::remove);
    }

    boolean isFinished() { return liveCount() == 0; }
    boolean isValid() { return Minecraft.getInstance().level == level; }
    int liveCount() { return (int) particles.stream().filter(WolfVfxParticle::isAlive).count(); }
    int extractedParticles() { return (int) particles.stream().filter(WolfVfxParticle::wasExtracted).count(); }
    List<WolfVfxParticle> particles() { return List.copyOf(particles); }
}
