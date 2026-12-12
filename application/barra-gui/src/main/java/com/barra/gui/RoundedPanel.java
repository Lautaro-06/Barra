package com.barra.gui;

import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;

/**
 * Panel con esquinas redondeadas y color de fondo propio: sirve de base
 * para las "tarjetas" de producto, de pedido y de mesa. Con sombra suave
 * opcional (setSombra) para que las tarjetas se despeguen del fondo.
 */
public class RoundedPanel extends JPanel {

    private static final Color COLOR_SOMBRA = new Color(0x16, 0x17, 0x1D, 9);

    private final int arco;
    private Color colorFondo = UiTheme.TARJETA;
    private Color colorBorde = UiTheme.BORDE;
    private boolean sombra = false;

    public RoundedPanel(LayoutManager layout, int arco) {
        super(layout);
        this.arco = arco;
        setOpaque(false);
    }

    public void setColorFondo(Color c) {
        this.colorFondo = c;
        repaint();
    }

    public void setColorBorde(Color c) {
        this.colorBorde = c;
        repaint();
    }

    /** Dibuja una sombra suave abajo de la tarjeta (usa 2 px a los costados y 4 abajo). */
    public RoundedPanel setSombra(boolean sombra) {
        this.sombra = sombra;
        repaint();
        return this;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int x = 0;
        int y = 0;
        int w = getWidth() - 1;
        int h = getHeight() - 1;
        if (sombra) {
            x = 2;
            y = 0;
            w -= 4;
            h -= 4;
            g2.setColor(COLOR_SOMBRA);
            for (int i = 1; i <= 4; i++) {
                g2.fillRoundRect(x - (i - 1) / 2, y + i, w + (i - 1), h, arco + i, arco + i);
            }
        }
        g2.setColor(colorFondo);
        g2.fillRoundRect(x, y, w, h, arco, arco);
        g2.setColor(colorBorde);
        g2.drawRoundRect(x, y, w, h, arco, arco);
        g2.dispose();
        super.paintComponent(g);
    }
}
