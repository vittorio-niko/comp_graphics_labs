package org.bsu.graphics.clipping_algo.core;

import java.util.List;

public final class Geometry {
    private Geometry() {
    }

    public static double signedArea(List<Vec2> poly) {
        double s = 0;
        int n = poly.size();
        for (int i = 0; i < n; i++) {
            s += Vec2.cross(poly.get(i), poly.get((i + 1) % n));
        }
        return s / 2;
    }

    public static boolean isConvex(List<Vec2> poly) {
        int n = poly.size();
        if (n < 3) {
            return false;
        }
        int sign = 0;
        for (int i = 0; i < n; i++) {
            Vec2 a = poly.get(i);
            Vec2 b = poly.get((i + 1) % n);
            Vec2 c = poly.get((i + 2) % n);
            double z = Vec2.cross(b.minus(a), c.minus(b));
            if (Math.abs(z) < 1e-12) {
                continue;
            }
            int s = z > 0 ? 1 : -1;
            if (sign == 0) {
                sign = s;
            } else if (s != sign) {
                return false;
            }
        }
        return sign != 0;
    }
}
