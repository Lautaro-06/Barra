package com.barra.gui;

import javax.swing.SwingUtilities;

public class Main {
    public static void main(String[] args) {
        // Aspecto propio de Barra: tipografía, colores, campos y barras iguales en cualquier PC.
        UiKit.instalar();

        SwingUtilities.invokeLater(() -> {
            MainWindow window = new MainWindow();
            window.setVisible(true);
        });
    }
}
