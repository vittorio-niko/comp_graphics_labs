package org.bsu.graphics.clipping_algo.ui;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import javax.swing.JPanel;
import org.bsu.graphics.clipping_algo.core.Segment;
import org.bsu.graphics.clipping_algo.core.Vec2;

class PlotPanel extends JPanel {
    static final double MIN_SCALE = 0.5;
    static final double MAX_SCALE = 400;

    static final Color WINDOW = new Color(20, 150, 60);
    static final Color SOURCE = new Color(60, 110, 210);
    static final Color VISIBLE = new Color(225, 30, 30);
    private static final Color GRID_MINOR = new Color(238, 238, 238);
    private static final Color GRID_MAJOR = new Color(212, 212, 212);

    private double scale = 25;
    private double centerX;
    private double centerY;
    private Point drag;
    private DoubleConsumer scaleListener = s -> { };
    private Consumer<String> cursorListener = s -> { };

    private List<Vec2> window = List.of();
    private List<Segment> sourceSegments = List.of();
    private List<Segment> visibleSegments = List.of();
    private List<List<Vec2>> sourcePolygons = List.of();
    private List<List<Vec2>> visiblePolygons = List.of();
    private boolean hasResult;

    PlotPanel() {
        setBackground(Color.WHITE);
        setPreferredSize(new Dimension(900, 700));
        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                drag = e.getPoint();
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                drag = null;
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (drag != null) {
                    centerX -= (e.getX() - drag.x) / scale;
                    centerY += (e.getY() - drag.y) / scale;
                    drag = e.getPoint();
                    repaint();
                }
                reportCursor(e);
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                reportCursor(e);
            }

            @Override
            public void mouseWheelMoved(MouseWheelEvent e) {
                double k = e.getWheelRotation() < 0 ? 1.2 : 1 / 1.2;
                setScaleAt(scale * k, e.getX(), e.getY());
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
        addMouseWheelListener(mouse);
    }

    void onScaleChanged(DoubleConsumer listener) {
        scaleListener = listener;
    }

    void onCursorMoved(Consumer<String> listener) {
        cursorListener = listener;
    }

    double getScale() {
        return scale;
    }

    void setScale(double s) {
        setScaleAt(s, getWidth() / 2, getHeight() / 2);
    }

    void showSegments(List<Vec2> window, List<Segment> source, List<Segment> visible) {
        clear();
        this.window = List.copyOf(window);
        this.sourceSegments = List.copyOf(source);
        this.visibleSegments = visible == null ? List.of() : List.copyOf(visible);
        this.hasResult = visible != null;
        repaint();
    }

    void showPolygons(List<Vec2> window, List<List<Vec2>> source, List<List<Vec2>> visible) {
        clear();
        this.window = List.copyOf(window);
        this.sourcePolygons = List.copyOf(source);
        this.visiblePolygons = visible == null ? List.of() : List.copyOf(visible);
        this.hasResult = visible != null;
        repaint();
    }

    void clear() {
        window = List.of();
        sourceSegments = List.of();
        visibleSegments = List.of();
        sourcePolygons = List.of();
        visiblePolygons = List.of();
        hasResult = false;
        repaint();
    }

    void fitToData() {
        List<Vec2> pts = new ArrayList<>(window);
        sourceSegments.forEach(s -> { pts.add(s.a()); pts.add(s.b()); });
        sourcePolygons.forEach(pts::addAll);
        pts.add(new Vec2(0, 0));
        double x0 = Double.MAX_VALUE, y0 = Double.MAX_VALUE, x1 = -Double.MAX_VALUE, y1 = -Double.MAX_VALUE;
        for (Vec2 p : pts) {
            x0 = Math.min(x0, p.x()); x1 = Math.max(x1, p.x());
            y0 = Math.min(y0, p.y()); y1 = Math.max(y1, p.y());
        }
        int w = Math.max(getWidth(), 200);
        int h = Math.max(getHeight(), 200);
        double s = Math.min((w - 80) / Math.max(x1 - x0, 1e-9), (h - 80) / Math.max(y1 - y0, 1e-9));
        scale = clampScale(s);
        centerX = (x0 + x1) / 2;
        centerY = (y0 + y1) / 2;
        scaleListener.accept(scale);
        repaint();
    }

    private static double clampScale(double s) {
        return Math.max(MIN_SCALE, Math.min(MAX_SCALE, s));
    }

    private void setScaleAt(double s, int mx, int my) {
        s = clampScale(s);
        if (Math.abs(s - scale) < 1e-9) {
            return;
        }
        double wx = worldX(mx);
        double wy = worldY(my);
        scale = s;
        centerX = wx - (mx - getWidth() / 2.0) / s;
        centerY = wy + (my - getHeight() / 2.0) / s;
        scaleListener.accept(s);
        repaint();
    }

    private void reportCursor(MouseEvent e) {
        cursorListener.accept(String.format(Locale.US, "Курсор: (%.2f, %.2f)", worldX(e.getX()), worldY(e.getY())));
    }

    private double sx(double x) {
        return getWidth() / 2.0 + (x - centerX) * scale;
    }

    private double sy(double y) {
        return getHeight() / 2.0 - (y - centerY) * scale;
    }

    private double worldX(double px) {
        return centerX + (px - getWidth() / 2.0) / scale;
    }

    private double worldY(double py) {
        return centerY - (py - getHeight() / 2.0) / scale;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        int w = getWidth();
        int h = getHeight();
        double step = labelStep();
        double minor = step / (isPowerOfTenTimes(step, 2) ? 4 : 5);

        drawGrid(g2, minor, GRID_MINOR, w, h);
        drawGrid(g2, step, GRID_MAJOR, w, h);
        drawAxes(g2, step, w, h);

        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

        if (!window.isEmpty()) {
            Path2D win = path(window);
            fill(g2, win, WINDOW, 0.10f);
            g2.setColor(WINDOW);
            g2.setStroke(new BasicStroke(2.2f));
            g2.draw(win);
        }

        Stroke thin = new BasicStroke(1.5f);
        Stroke dashed = new BasicStroke(1.4f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10, new float[]{6, 4}, 0);
        g2.setColor(SOURCE);
        g2.setStroke(hasResult ? dashed : thin);
        for (Segment s : sourceSegments) {
            g2.draw(line(s));
        }
        for (List<Vec2> p : sourcePolygons) {
            Path2D path = path(p);
            fill(g2, path, SOURCE, 0.08f);
            g2.setColor(SOURCE);
            g2.draw(path);
        }

        g2.setColor(VISIBLE);
        g2.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (Segment s : visibleSegments) {
            g2.draw(line(s));
        }
        for (List<Vec2> p : visiblePolygons) {
            Path2D path = path(p);
            fill(g2, path, VISIBLE, 0.30f);
            g2.setColor(VISIBLE);
            g2.draw(path);
        }

        drawEndpoints(g2);
        drawLegend(g2);
        g2.dispose();
    }

    private void drawEndpoints(Graphics2D g2) {
        g2.setColor(SOURCE);
        for (Segment s : sourceSegments) {
            dot(g2, s.a(), 2.5);
            dot(g2, s.b(), 2.5);
        }
        for (List<Vec2> p : sourcePolygons) {
            p.forEach(v -> dot(g2, v, 2.5));
        }
        g2.setColor(VISIBLE);
        for (Segment s : visibleSegments) {
            dot(g2, s.a(), 3.5);
            dot(g2, s.b(), 3.5);
        }
        for (List<Vec2> p : visiblePolygons) {
            p.forEach(v -> dot(g2, v, 3.5));
        }
    }

    private void dot(Graphics2D g2, Vec2 p, double r) {
        g2.fill(new java.awt.geom.Ellipse2D.Double(sx(p.x()) - r, sy(p.y()) - r, 2 * r, 2 * r));
    }

    private static void fill(Graphics2D g2, Path2D path, Color c, float alpha) {
        Composite old = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
        g2.setColor(c);
        g2.fill(path);
        g2.setComposite(old);
    }

    private Line2D line(Segment s) {
        return new Line2D.Double(sx(s.a().x()), sy(s.a().y()), sx(s.b().x()), sy(s.b().y()));
    }

    private Path2D path(List<Vec2> poly) {
        Path2D.Double p = new Path2D.Double();
        for (int i = 0; i < poly.size(); i++) {
            Vec2 v = poly.get(i);
            if (i == 0) {
                p.moveTo(sx(v.x()), sy(v.y()));
            } else {
                p.lineTo(sx(v.x()), sy(v.y()));
            }
        }
        p.closePath();
        return p;
    }

    private void drawGrid(Graphics2D g2, double step, Color color, int w, int h) {
        if (step * scale < 6) {
            return;
        }
        g2.setColor(color);
        for (double x = Math.floor(worldX(0) / step) * step; x <= worldX(w); x += step) {
            int px = (int) Math.round(sx(x));
            g2.drawLine(px, 0, px, h);
        }
        for (double y = Math.floor(worldY(h) / step) * step; y <= worldY(0); y += step) {
            int py = (int) Math.round(sy(y));
            g2.drawLine(0, py, w, py);
        }
    }

    private void drawAxes(Graphics2D g2, double step, int w, int h) {
        int ox = (int) Math.round(sx(0));
        int oy = (int) Math.round(sy(0));
        g2.setColor(Color.BLACK);
        g2.drawLine(0, oy, w, oy);
        g2.drawLine(ox, 0, ox, h);
        g2.fillPolygon(new int[]{w - 1, w - 11, w - 11}, new int[]{oy, oy - 5, oy + 5}, 3);
        g2.fillPolygon(new int[]{ox, ox - 5, ox + 5}, new int[]{0, 10, 10}, 3);
        g2.drawString("x", w - 14, oy - 8);
        g2.drawString("y", ox + 8, 14);

        FontMetrics fm = g2.getFontMetrics();
        int labelY = Math.max(fm.getAscent() + 2, Math.min(h - 4, oy + fm.getAscent() + 4));
        for (double x = Math.floor(worldX(0) / step) * step; x <= worldX(w); x += step) {
            int cx = (int) Math.round(sx(x));
            if (Math.abs(x) < step / 2 || cx > w - 24) {
                continue;
            }
            g2.drawLine(cx, oy - 3, cx, oy + 3);
            String s = format(x, step);
            g2.drawString(s, cx - fm.stringWidth(s) / 2, labelY);
        }
        for (double y = Math.floor(worldY(h) / step) * step; y <= worldY(0); y += step) {
            int cy = (int) Math.round(sy(y));
            if (Math.abs(y) < step / 2 || cy < 22) {
                continue;
            }
            g2.drawLine(ox - 3, cy, ox + 3, cy);
            String s = format(y, step);
            int labelX = Math.max(2, Math.min(w - fm.stringWidth(s) - 2, ox + 6));
            g2.drawString(s, labelX, cy + fm.getAscent() / 2 - 1);
        }
        g2.drawString("0", ox + 4, oy + fm.getAscent() + 2);
    }

    private void drawLegend(Graphics2D g2) {
        String[] names = {"Отсекающее окно",
                sourcePolygons.isEmpty() ? "Исходные отрезки" : "Исходные многоугольники",
                "Видимые части"};
        Color[] colors = {WINDOW, SOURCE, VISIBLE};
        FontMetrics fm = g2.getFontMetrics();
        int lineH = fm.getHeight() + 4;
        int width = 0;
        for (String n : names) {
            width = Math.max(width, fm.stringWidth(n));
        }
        int x = 10, y = 10;
        g2.setColor(new Color(255, 255, 255, 225));
        g2.fillRect(x, y, width + 48, lineH * names.length + 8);
        g2.setColor(GRID_MAJOR);
        g2.setStroke(new BasicStroke(1f));
        g2.drawRect(x, y, width + 48, lineH * names.length + 8);
        for (int i = 0; i < names.length; i++) {
            int cy = y + 4 + lineH * i + lineH / 2;
            g2.setColor(colors[i]);
            g2.setStroke(new BasicStroke(i == 2 ? 3f : 2f));
            g2.drawLine(x + 8, cy, x + 34, cy);
            g2.setColor(Color.DARK_GRAY);
            g2.drawString(names[i], x + 42, cy + fm.getAscent() / 2 - 1);
        }
    }

    private double labelStep() {
        double raw = 50 / scale;
        double base = Math.pow(10, Math.floor(Math.log10(raw)));
        for (double f : new double[]{1, 2, 5, 10}) {
            if (base * f >= raw) {
                return base * f;
            }
        }
        return base * 10;
    }

    private static boolean isPowerOfTenTimes(double step, double factor) {
        double m = step / Math.pow(10, Math.floor(Math.log10(step)));
        return Math.abs(m - factor) < 1e-6;
    }

    private static String format(double v, double step) {
        if (step >= 1) {
            return Long.toString(Math.round(v));
        }
        int digits = (int) Math.ceil(-Math.log10(step) - 1e-9);
        return String.format(Locale.US, "%." + digits + "f", v);
    }
}
