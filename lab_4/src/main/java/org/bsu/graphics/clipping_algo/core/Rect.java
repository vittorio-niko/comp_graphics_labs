package org.bsu.graphics.clipping_algo.core;

import java.util.List;

public record Rect(double xMin, double yMin, double xMax, double yMax) {
    public static final int LEFT = 1;
    public static final int RIGHT = 2;
    public static final int BOTTOM = 4;
    public static final int TOP = 8;

    public Rect {
        if (xMin > xMax) {
            double t = xMin; xMin = xMax; xMax = t;
        }
        if (yMin > yMax) {
            double t = yMin; yMin = yMax; yMax = t;
        }
    }

    public int code(Vec2 p) {
        int c = 0;
        if (p.x() < xMin) {
            c |= LEFT;
        } else if (p.x() > xMax) {
            c |= RIGHT;
        }
        if (p.y() < yMin) {
            c |= BOTTOM;
        } else if (p.y() > yMax) {
            c |= TOP;
        }
        return c;
    }

    public boolean contains(Vec2 p, double eps) {
        return p.x() >= xMin - eps && p.x() <= xMax + eps && p.y() >= yMin - eps && p.y() <= yMax + eps;
    }

    public List<Vec2> vertices() {
        return List.of(new Vec2(xMin, yMin), new Vec2(xMax, yMin), new Vec2(xMax, yMax), new Vec2(xMin, yMax));
    }

    public static String codeString(int code) {
        StringBuilder s = new StringBuilder(4);
        for (int bit = 3; bit >= 0; bit--) {
            s.append((code >> bit) & 1);
        }
        return s.toString();
    }
}
