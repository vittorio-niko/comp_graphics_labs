package org.bsu.graphics.clipping_algo.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Toolkit;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JSplitPane;
import javax.swing.JTextArea;
import javax.swing.SpinnerNumberModel;
import org.bsu.graphics.clipping_algo.core.Geometry;
import org.bsu.graphics.clipping_algo.core.InputParser;
import org.bsu.graphics.clipping_algo.core.MidpointClipper;
import org.bsu.graphics.clipping_algo.core.PolygonClipper;
import org.bsu.graphics.clipping_algo.core.Segment;
import org.bsu.graphics.clipping_algo.core.Vec2;

public class MainFrame extends JFrame {
    private static final String[] EPS_VALUES = {"1e-1", "1e-2", "1e-3", "1e-6", "1e-9"};

    private final PlotPanel plot = new PlotPanel();
    private final JComboBox<Task> task = new JComboBox<>(Task.values());
    private final JTextArea input = new JTextArea(13, 28);
    private final JComboBox<String> eps = new JComboBox<>(EPS_VALUES);
    private final JLabel epsLabel;
    private final JSpinner scale = new JSpinner(new SpinnerNumberModel(plot.getScale(),
            PlotPanel.MIN_SCALE, PlotPanel.MAX_SCALE, 1.0));
    private final JLabel objects = new JLabel("—");
    private final JLabel visible = new JLabel("—");
    private final JLabel status = new JLabel(" ");
    private final Map<Task, String> texts = new EnumMap<>(Task.class);
    private Task current = Task.SEGMENTS;
    private boolean scaleUpdating;
    private Color defaultStatusColor;

    public MainFrame() {
        super("Алгоритмы отсечения отрезков и многоугольников");
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        Font mono = new Font(Font.MONOSPACED, Font.PLAIN, 13);
        input.setFont(mono);
        eps.setSelectedItem("1e-6");

        Form data = new Form("Исходные данные");
        data.row("Задача", task);
        epsLabel = data.row("Точность ε", eps);
        data.full(new JScrollPane(input));
        JButton open = new JButton("Открыть файл…");
        JButton sample = new JButton("Пример");
        JButton run = new JButton("Отсечь");
        JButton clear = new JButton("Очистить");
        JPanel buttons = new JPanel(new GridLayout(2, 2, 4, 4));
        buttons.add(open);
        buttons.add(sample);
        buttons.add(run);
        buttons.add(clear);
        data.full(buttons);

        Form view = new Form("Вид");
        view.row("Масштаб, px/ед.", scale);
        JButton fit = new JButton("Вписать в область");
        view.full(fit);

        Form result = new Form("Результат");
        result.row("Исходных фигур", objects);
        result.row("Видимых фигур", visible);

        JPanel top = new JPanel();
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.add(data);
        top.add(view);
        top.add(result);

        JPanel side = new JPanel(new BorderLayout());
        side.add(top, BorderLayout.NORTH);
        side.setPreferredSize(new Dimension(440, 700));

        JSplitPane main = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, plot, side);
        main.setResizeWeight(1.0);
        add(main, BorderLayout.CENTER);

        status.setBorder(BorderFactory.createEmptyBorder(3, 8, 3, 8));
        add(status, BorderLayout.SOUTH);
        defaultStatusColor = status.getForeground();

        for (Task t : Task.values()) {
            texts.put(t, readSample(t));
        }
        input.setText(texts.get(current));

        task.addActionListener(e -> switchTask());
        open.addActionListener(e -> openFile());
        sample.addActionListener(e -> input.setText(readSample(current)));
        run.addActionListener(e -> {
            if (runClipping()) {
                plot.fitToData();
            }
        });
        clear.addActionListener(e -> clearResult());
        fit.addActionListener(e -> plot.fitToData());
        scale.addChangeListener(e -> {
            if (!scaleUpdating) {
                plot.setScale((Double) scale.getValue());
            }
        });
        plot.onScaleChanged(s -> {
            scaleUpdating = true;
            scale.setValue(Math.round(s * 10) / 10.0);
            scaleUpdating = false;
        });
        plot.onCursorMoved(status::setText);
        updateRows();

        Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
        setSize(Math.min(1400, screen.width - 40), Math.min(900, screen.height - 60));
        setLocationRelativeTo(null);
    }

    public void load(Task t, String text) {
        task.setSelectedItem(t);
        input.setText(text);
    }

    public void setEps(String value) {
        eps.setSelectedItem(value);
    }

    public boolean runClipping() {
        try {
            if (current == Task.SEGMENTS) {
                clipSegments();
            } else {
                clipPolygons();
            }
            status.setForeground(defaultStatusColor);
            return true;
        } catch (IllegalArgumentException ex) {
            status.setForeground(new Color(180, 0, 0));
            status.setText("Ошибка: " + ex.getMessage());
            if (isShowing()) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Ошибка во входных данных",
                        JOptionPane.ERROR_MESSAGE);
            }
            return false;
        }
    }

    public void fitView() {
        plot.fitToData();
    }

    private void clipSegments() {
        InputParser.SegmentTask t = InputParser.parseSegments(input.getText());
        MidpointClipper clipper = new MidpointClipper(Double.parseDouble((String) eps.getSelectedItem()));
        List<Segment> result = new ArrayList<>();
        for (Segment s : t.segments()) {
            Segment c = clipper.clip(s, t.window());
            if (c != null) {
                result.add(c);
            }
        }
        plot.showSegments(t.window().vertices(), t.segments(), result);
        objects.setText(Integer.toString(t.segments().size()));
        visible.setText(Integer.toString(result.size()));
        status.setText("Алгоритм средней точки: отсечено " + t.segments().size() + " отрезков");
    }

    private void clipPolygons() {
        InputParser.PolygonTask t = InputParser.parsePolygons(input.getText());
        List<List<Vec2>> result = new ArrayList<>();
        int nonConvex = 0;
        for (List<Vec2> p : t.polygons()) {
            if (!Geometry.isConvex(p)) {
                nonConvex++;
            }
            List<Vec2> c = PolygonClipper.clip(p, t.window());
            if (!c.isEmpty()) {
                result.add(c);
            }
        }
        plot.showPolygons(t.window(), t.polygons(), result);
        objects.setText(Integer.toString(t.polygons().size()));
        visible.setText(Integer.toString(result.size()));
        status.setText("Отсечение выпуклого многоугольника: "
                + (t.rect() != null ? "прямоугольное окно" : "выпуклое окно из " + t.window().size() + " вершин")
                + (nonConvex > 0 ? "; невыпуклых многоугольников: " + nonConvex : ""));
    }

    private void switchTask() {
        Task t = (Task) task.getSelectedItem();
        if (t == current) {
            return;
        }
        texts.put(current, input.getText());
        current = t;
        input.setText(texts.get(t));
        clearResult();
        updateRows();
    }

    private void updateRows() {
        boolean seg = current == Task.SEGMENTS;
        for (JComponent c : new JComponent[]{epsLabel, eps}) {
            c.setVisible(seg);
        }
        revalidate();
    }

    private void clearResult() {
        plot.clear();
        objects.setText("—");
        visible.setText("—");
        status.setText(" ");
    }

    private void openFile() {
        Path samples = Path.of("samples");
        JFileChooser chooser = new JFileChooser(Files.isDirectory(samples) ? samples.toFile() : null);
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        try {
            input.setText(Files.readString(chooser.getSelectedFile().toPath(), StandardCharsets.UTF_8));
            if (runClipping()) {
                plot.fitToData();
            }
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Ошибка чтения файла", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static String readSample(Task t) {
        try (InputStream in = MainFrame.class.getClassLoader().getResourceAsStream(t.sample())) {
            return in == null ? "" : new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            return "";
        }
    }
}
