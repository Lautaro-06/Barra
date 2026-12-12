package com.barra.gui;

import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.SwingConstants;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * Botón de la barra lateral: transparente en reposo, se ilumina un poco al pasar el mouse
 * y se pinta de naranja cuando la pantalla correspondiente es la que está activa - para que
 * se sepa de un vistazo en cuál se está parado.
 */
public class NavButton extends JButton {

    private static final Color TEXTO_INACTIVO = new Color(0xB4, 0xB7, 0xC3);

    private boolean seleccionado = false;
    private boolean encima = false;

    public NavButton(String texto, Icon icono) {
        super(texto, icono);
        setHorizontalAlignment(SwingConstants.LEFT);
        setIconTextGap(12);
        setForeground(TEXTO_INACTIVO);
        setFont(UiTheme.TEXTO_NEGRITA);
        setBorder(BorderFactory.createEmptyBorder(11, 14, 11, 12));
        setFocusPainted(false);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setAlignmentX(Component.LEFT_ALIGNMENT);
        setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                encima = true;
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                encima = false;
                repaint();
            }
        });
    }

    public void setSeleccionado(boolean seleccionado) {
        this.seleccionado = seleccionado;
        setForeground(seleccionado ? Color.WHITE : TEXTO_INACTIVO);
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        if (seleccionado) {
            g2.setColor(UiTheme.ACENTO);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
        } else if (encima) {
            g2.setColor(new Color(0xFF, 0xFF, 0xFF, 18));
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
        }
        g2.dispose();
        super.paintComponent(g);
    }
}
