package org.bsu.graphics.clipping_algo.ui;

public enum Task {
    SEGMENTS("Алгоритм средней точки", "samples/segments.txt"),
    POLYGONS("Отсечение выпуклого многоугольника", "samples/polygons.txt");

    private final String title;
    private final String sample;

    Task(String title, String sample) {
        this.title = title;
        this.sample = sample;
    }

    String sample() {
        return sample;
    }

    @Override
    public String toString() {
        return title;
    }
}
