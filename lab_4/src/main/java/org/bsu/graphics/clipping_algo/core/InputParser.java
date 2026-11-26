package org.bsu.graphics.clipping_algo.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class InputParser {
    public record SegmentTask(List<Segment> segments, Rect window) { }

    public record PolygonTask(List<List<Vec2>> polygons, List<Vec2> window, Rect rect) { }

    private final List<String> tokens = new ArrayList<>();
    private int pos;

    private InputParser(String text) {
        for (String line : text.split("\\R")) {
            int hash = line.indexOf('#');
            if (hash >= 0) {
                line = line.substring(0, hash);
            }
            for (String t : line.trim().split("[\\s;]+")) {
                if (!t.isEmpty()) {
                    tokens.add(t);
                }
            }
        }
    }

    public static SegmentTask parseSegments(String text) {
        InputParser p = new InputParser(text);
        int n = p.nextCount("число отрезков n");
        List<Segment> segs = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            String what = "отрезок " + (i + 1);
            segs.add(new Segment(p.next(what), p.next(what), p.next(what), p.next(what)));
        }
        Rect w = new Rect(p.next("окно"), p.next("окно"), p.next("окно"), p.next("окно"));
        p.expectEnd();
        if (w.xMin() == w.xMax() || w.yMin() == w.yMax()) {
            throw new IllegalArgumentException("Окно вырождено: Xmin = Xmax или Ymin = Ymax");
        }
        return new SegmentTask(segs, w);
    }

    public static PolygonTask parsePolygons(String text) {
        InputParser p = new InputParser(text);
        int n = p.nextCount("число многоугольников n");
        List<List<Vec2>> polys = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            polys.add(p.polygon("многоугольник " + (i + 1)));
        }
        int rest = p.tokens.size() - p.pos;
        List<Vec2> window;
        Rect rect = null;
        if (rest == 4) {
            rect = new Rect(p.next("окно"), p.next("окно"), p.next("окно"), p.next("окно"));
            if (rect.xMin() == rect.xMax() || rect.yMin() == rect.yMax()) {
                throw new IllegalArgumentException("Окно вырождено: Xmin = Xmax или Ymin = Ymax");
            }
            window = rect.vertices();
        } else {
            window = p.polygon("окно");
            if (!Geometry.isConvex(window)) {
                throw new IllegalArgumentException("Отсекающее окно должно быть выпуклым");
            }
        }
        p.expectEnd();
        return new PolygonTask(polys, window, rect);
    }

    private List<Vec2> polygon(String what) {
        int k = nextCount("число вершин (" + what + ")");
        if (k < 3) {
            throw new IllegalArgumentException(what + ": нужно не меньше 3 вершин");
        }
        List<Vec2> poly = new ArrayList<>(k);
        for (int j = 0; j < k; j++) {
            poly.add(new Vec2(next(what), next(what)));
        }
        return poly;
    }

    private int nextCount(String what) {
        double v = next(what);
        if (v < 0 || v != Math.rint(v) || v > 1_000_000) {
            throw new IllegalArgumentException("Ожидалось целое неотрицательное число: " + what);
        }
        return (int) v;
    }

    private double next(String what) {
        if (pos >= tokens.size()) {
            throw new IllegalArgumentException("Неожиданный конец данных: " + what);
        }
        String t = tokens.get(pos++);
        try {
            return Double.parseDouble(t.replace(',', '.'));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(String.format(Locale.ROOT, "Не число «%s»: %s", t, what));
        }
    }

    private void expectEnd() {
        if (pos < tokens.size()) {
            throw new IllegalArgumentException("Лишние данные после описания окна: «" + tokens.get(pos) + "»");
        }
    }
}
