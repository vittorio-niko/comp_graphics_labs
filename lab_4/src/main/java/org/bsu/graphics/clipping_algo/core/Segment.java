package org.bsu.graphics.clipping_algo.core;

public record Segment(Vec2 a, Vec2 b) {

    public Segment(double x1, double y1, double x2, double y2) {
        this(new Vec2(x1, y1), new Vec2(x2, y2));
    }
}
