package org.bsu.graphics.clipping_algo.core;

import java.util.ArrayList;
import java.util.List;

public final class PolygonClipper {
    private static final double EPS = 1e-9;

    public interface EdgeListener {
        void afterEdge(int edgeIndex, Vec2 a, Vec2 b, List<Vec2> result);
    }

    private PolygonClipper() {
    }

    public static List<Vec2> clip(List<Vec2> subject, List<Vec2> window) {
        return clip(subject, window, null);
    }

    public static List<Vec2> clip(List<Vec2> subject, List<Vec2> window, EdgeListener listener) {
        List<Vec2> win = Geometry.signedArea(window) < 0 ? reversed(window) : window;
        List<Vec2> out = new ArrayList<>(subject);
        int m = win.size();
        for (int i = 0; i < m && !out.isEmpty(); i++) {
            Vec2 a = win.get(i);
            Vec2 b = win.get((i + 1) % m);
            out = clipByEdge(out, a, b);
            if (listener != null) {
                listener.afterEdge(i, a, b, out);
            }
        }
        return out.size() >= 3 ? out : List.of();
    }

    static List<Vec2> clipByEdge(List<Vec2> poly, Vec2 a, Vec2 b) {
        List<Vec2> res = new ArrayList<>(poly.size() + 2);
        int n = poly.size();
        Vec2 s = poly.get(n - 1);
        double ds = side(a, b, s);
        for (Vec2 e : poly) {
            double de = side(a, b, e);
            boolean sIn = ds >= -EPS;
            boolean eIn = de >= -EPS;
            if (eIn) {
                if (!sIn) {
                    add(res, intersect(s, e, ds, de));
                }
                add(res, e);
            } else if (sIn) {
                add(res, intersect(s, e, ds, de));
            }
            s = e;
            ds = de;
        }
        if (res.size() > 1 && res.get(0).distance(res.get(res.size() - 1)) < EPS) {
            res.remove(res.size() - 1);
        }
        return res;
    }

    public static double side(Vec2 a, Vec2 b, Vec2 p) {
        return Vec2.cross(b.minus(a), p.minus(a));
    }

    private static Vec2 intersect(Vec2 s, Vec2 e, double ds, double de) {
        double t = ds / (ds - de);
        return s.plus(e.minus(s).times(t));
    }

    private static void add(List<Vec2> res, Vec2 p) {
        if (res.isEmpty() || res.get(res.size() - 1).distance(p) >= EPS) {
            res.add(p);
        }
    }

    private static List<Vec2> reversed(List<Vec2> list) {
        List<Vec2> r = new ArrayList<>(list);
        java.util.Collections.reverse(r);
        return r;
    }
}
