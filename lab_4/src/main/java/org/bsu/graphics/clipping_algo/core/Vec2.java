package org.bsu.graphics.clipping_algo.core;

public record Vec2(double x, double y) {
    public Vec2 plus(Vec2 o) {
        return new Vec2(x + o.x, y + o.y);
    }

    public Vec2 minus(Vec2 o) {
        return new Vec2(x - o.x, y - o.y);
    }

    public Vec2 times(double k) {
        return new Vec2(x * k, y * k);
    }

    public static Vec2 mid(Vec2 a, Vec2 b) {
        return new Vec2((a.x + b.x) / 2, (a.y + b.y) / 2);
    }

    public static double cross(Vec2 a, Vec2 b) {
        return a.x * b.y - a.y * b.x;
    }

    public double distance(Vec2 o) {
        return Math.hypot(x - o.x, y - o.y);
    }
}
