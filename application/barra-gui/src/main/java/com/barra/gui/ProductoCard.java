package com.barra.gui;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.function.Consumer;

/**
 * Tarjeta de producto reutilizada por "Vender" y por la cuenta de una mesa:
 * muestra nombre/precio/stock, se ve apagada si no se puede vender (sin
 * stock o marcado "no disponible" desde Admin), y al tocarla dispara la
 * acción que le pases.
 */
public final class ProductoCard {

    private static final int ANCHO = 150;
    private static final int MARGEN = 14;

    private ProductoCard() {}

    public static JComponent crear(Producto p, Consumer<Producto> alTocar) {
        RoundedPanel tarjeta = new RoundedPanel(new BorderLayout(), 16).setSombra(true);
        tarjeta.setPreferredSize(new Dimension(ANCHO, 104));
        tarjeta.setBorder(BorderFactory.createEmptyBorder(12, MARGEN, 14, MARGEN));

        boolean vendible = p.disponible && p.stock > 0;

        // El nombre en hasta dos renglones; si es más largo termina en "…" y se ve entero al pasar el mouse.
        // Se rearma si la tarjeta cambia de ancho (en la cuenta de una mesa las tarjetas se estiran).
        JPanel nombre = new JPanel();
        nombre.setOpaque(false);
        nombre.setLayout(new BoxLayout(nombre, BoxLayout.Y_AXIS));
        nombre.setAlignmentX(Component.LEFT_ALIGNMENT);
        int[] anchoArmado = {-1};
        Runnable armarNombre = () -> {
            int ancho = (tarjeta.getWidth() > 0 ? tarjeta.getWidth() : ANCHO) - 2 * MARGEN;
            if (ancho == anchoArmado[0]) return;
            anchoArmado[0] = ancho;
            nombre.removeAll();
            List<String> renglones = UiKit.partirEnRenglones(p.nombre, tarjeta.getFontMetrics(UiTheme.TEXTO_NEGRITA), ancho, 2);
            for (String renglon : renglones) {
                JLabel l = new JLabel(renglon);
                l.setFont(UiTheme.TEXTO_NEGRITA);
                l.setForeground(UiTheme.TEXTO);
                l.setAlignmentX(Component.LEFT_ALIGNMENT);
                nombre.add(l);
            }
            String completo = p.nombre == null ? "" : p.nombre.trim().replaceAll("\\s+", " ");
            tarjeta.setToolTipText(String.join(" ", renglones).equals(completo) ? null : p.nombre);
            nombre.revalidate();
            nombre.repaint();
        };
        armarNombre.run();
        tarjeta.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                armarNombre.run();
            }
        });

        JLabel precio = new JLabel(UiTheme.moneda(p.precio));
        precio.setFont(UiTheme.SUBTITULO);
        precio.setForeground(UiTheme.ACENTO_TEXTO);
        precio.setAlignmentX(Component.LEFT_ALIGNMENT);

        String estadoTxt;
        if (!p.disponible) {
            estadoTxt = "No disponible";
        } else if (p.stock <= 0) {
            estadoTxt = "Sin stock";
        } else {
            estadoTxt = "Stock: " + p.stock;
        }
        JLabel estadoLbl = new JLabel(estadoTxt);
        estadoLbl.setFont(UiTheme.TEXTO_BASE.deriveFont(11f));
        estadoLbl.setForeground(!vendible ? UiTheme.PELIGRO : (p.stock < 5 ? UiTheme.ACENTO_TEXTO : UiTheme.MUTED));
        estadoLbl.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel textos = new JPanel();
        textos.setOpaque(false);
        textos.setLayout(new BoxLayout(textos, BoxLayout.Y_AXIS));
        textos.add(nombre);
        textos.add(Box.createVerticalStrut(6));
        textos.add(precio);
        textos.add(estadoLbl);

        tarjeta.add(textos, BorderLayout.CENTER);

        if (!vendible) {
            tarjeta.setColorFondo(new Color(0xF1, 0xF1, 0xEE));
        } else {
            tarjeta.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            tarjeta.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    tarjeta.setColorFondo(new Color(0xFF, 0xF4, 0xEC));
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    tarjeta.setColorFondo(UiTheme.TARJETA);
                }

                @Override
                public void mouseClicked(MouseEvent e) {
                    alTocar.accept(p);
                }
            });
        }
        return tarjeta;
    }
}
