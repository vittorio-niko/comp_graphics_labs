package org.bsu.graphics.clipping_algo;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import org.bsu.graphics.clipping_algo.ui.MainFrame;

public class ClippingApp {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) { }
            new MainFrame().setVisible(true);
        });
    }
}
