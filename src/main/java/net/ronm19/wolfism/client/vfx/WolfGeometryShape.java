package net.ronm19.wolfism.client.vfx;

import java.util.List;
import net.minecraft.world.phys.Vec3;

/** Samples Wolfism's authored contours evenly, retaining both ends of a path. */
final class WolfGeometryShape {
    private final List<Vec3> points;

    WolfGeometryShape(List<Vec3> points) {
        this.points = List.copyOf(points);
    }

    Vec3 sample(int batch, int total) {
        if (points.isEmpty()) return Vec3.ZERO;
        int index = total <= 1 ? 0 : Math.min(points.size() - 1,
                Math.round(batch * (points.size() - 1f) / (total - 1)));
        return points.get(index);
    }
}
