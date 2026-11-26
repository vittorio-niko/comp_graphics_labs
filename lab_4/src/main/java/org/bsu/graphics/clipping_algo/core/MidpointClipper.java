package org.bsu.graphics.clipping_algo.core;

public final class MidpointClipper {
    public interface StepListener {
        void step(Vec2 lo, Vec2 hi, Vec2 mid, int midCode, boolean moveHi);
    }

    private final double eps;
    private StepListener listener;
    private long iterations;

    public MidpointClipper(double eps) {
        if (!(eps > 0)) {
            throw new IllegalArgumentException("eps must be positive");
        }
        this.eps = eps;
    }

    public double eps() {
        return eps;
    }

    public void setListener(StepListener listener) {
        this.listener = listener;
    }

    public long iterations() {
        return iterations;
    }

    public Segment clip(Segment s, Rect w) {
        Vec2 p1 = s.a();
        Vec2 p2 = s.b();
        int c1 = w.code(p1);
        int c2 = w.code(p2);
        if ((c1 | c2) == 0) {
            return s;
        }
        if ((c1 & c2) != 0) {
            return null;
        }
        Vec2 q2 = farthestVisible(p1, p2, w);
        if (q2 == null) {
            return null;
        }
        Vec2 q1 = farthestVisible(p2, p1, w);
        if (q1 == null) {
            return null;
        }
        return new Segment(q1, q2);
    }

    public Vec2 farthestVisible(Vec2 a, Vec2 b, Rect w) {
        int codeB = w.code(b);
        if (codeB == 0) {
            return b;
        }
        Vec2 lo = a;
        Vec2 hi = b;
        int codeLo = w.code(lo);
        int codeHi = codeB;
        while (lo.distance(hi) > eps) {
            if ((codeLo & codeHi) != 0) {
                return null;
            }
            Vec2 m = Vec2.mid(lo, hi);
            int codeM = w.code(m);
            iterations++;
            boolean moveHi = (codeM & codeHi) != 0;
            if (listener != null) {
                listener.step(lo, hi, m, codeM, moveHi);
            }
            if (moveHi) {
                hi = m;
                codeHi = codeM;
            } else {
                lo = m;
                codeLo = codeM;
            }
        }
        return w.contains(lo, eps) ? lo : null;
    }
}
