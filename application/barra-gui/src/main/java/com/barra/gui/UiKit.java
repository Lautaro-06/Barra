package com.barra.gui;

import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.border.Border;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;
import javax.swing.text.JTextComponent;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Path2D;
import java.util.ArrayList;

/**
 * UiKit
 *
 * Componentes y ajustes visuales compartidos: instala un aspecto único para toda la app
 * (el mismo en Windows, Mac y Linux), y trae los campos de texto, botones chicos, casillas,
 * barras de desplazamiento y tablas con el estilo de Barra.
 */
public final class UiKit {

    private UiKit() {}

    private static final Color ENFOQUE_SUAVE = new Color(0xED, 0x7D, 0x3A, 60);

    /** Se llama una sola vez, antes de crear cualquier ventana. */
    public static void instalar() {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");
        try {
            // Aspecto propio de Java (no el nativo): se ve igual en todas las PCs y se puede
            // diseñar sin depender de cómo pinte cada sistema operativo.
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ignorada) {
            // seguimos con el aspecto por defecto
        }

        for (Object clave : new ArrayList<>(UIManager.getDefaults().keySet())) {
            if (clave instanceof String s && s.endsWith(".font")) UIManager.put(s, UiTheme.TEXTO_BASE);
        }
        UIManager.put("Panel.background", UiTheme.FONDO);
        UIManager.put("OptionPane.background", UiTheme.TARJETA);
        UIManager.put("OptionPane.messageForeground", UiTheme.TEXTO);
        UIManager.put("Label.foreground", UiTheme.TEXTO);
        UIManager.put("ToolTip.background", UiTheme.SIDEBAR);
        UIManager.put("ToolTip.foreground", Color.WHITE);
        UIManager.put("ToolTip.border", BorderFactory.createEmptyBorder(6, 10, 6, 10));
        UIManager.put("ScrollBarUI", ScrollUI.class.getName());
        UIManager.put("ScrollPane.border", BorderFactory.createEmptyBorder());
        UIManager.put("Table.cellNoFocusBorder", BorderFactory.createEmptyBorder(0, 12, 0, 12));
        UIManager.put("Table.focusCellHighlightBorder", BorderFactory.createEmptyBorder(0, 12, 0, 12));
        UIManager.put("TextArea.foreground", UiTheme.TEXTO);
    }

    // ---------- Campos de texto ----------

    private static void pintarFondoCampo(Graphics g, JTextComponent c) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(c.isEnabled() ? Color.WHITE : UiTheme.FONDO);
        g2.fillRoundRect(0, 0, c.getWidth() - 1, c.getHeight() - 1, 12, 12);
        g2.dispose();
    }

    private static void configurarCampo(JTextComponent c) {
        c.setOpaque(false);
        c.setFont(UiTheme.TEXTO_BASE);
        c.setForeground(UiTheme.TEXTO);
        c.setCaretColor(UiTheme.ACENTO_TEXTO);
        c.setSelectionColor(new Color(0xF9, 0xD4, 0xBC));
        c.setSelectedTextColor(UiTheme.TEXTO);
        c.setBorder(new BordeCampo());
        c.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                c.repaint();
            }

            @Override
            public void focusLost(FocusEvent e) {
                c.repaint();
            }
        });
    }

    /** Campo de texto redondeado, con anillo naranja al enfocarlo y un texto de ayuda opcional. */
    public static class Campo extends JTextField {
        private String ayuda = "";

        public Campo() {
            configurarCampo(this);
        }

        public Campo(String ayuda) {
            this();
            this.ayuda = ayuda;
        }

        public void setAyuda(String ayuda) {
            this.ayuda = ayuda;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            pintarFondoCampo(g, this);
            super.paintComponent(g);
            if (getText().isEmpty() && !ayuda.isEmpty() && !isFocusOwner()) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g2.setFont(getFont());
                g2.setColor(new Color(0xA7, 0xAB, 0xB5));
                Insets in = getInsets();
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(ayuda, in.left, (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
                g2.dispose();
            }
        }
    }

    /** Igual que {@link Campo} pero para contraseñas. */
    public static class Clave extends JPasswordField {
        public Clave() {
            configurarCampo(this);
        }

        @Override
        protected void paintComponent(Graphics g) {
            pintarFondoCampo(g, this);
            super.paintComponent(g);
        }
    }

    private static final class BordeCampo implements Border {
        @Override
        public void paintBorder(Component c, Graphics g, int x, int y, int w, int h) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            boolean foco = c.hasFocus();
            if (foco) {
                g2.setColor(ENFOQUE_SUAVE);
                g2.setStroke(new BasicStroke(3f));
                g2.drawRoundRect(x + 1, y + 1, w - 3, h - 3, 12, 12);
            }
            g2.setColor(foco ? UiTheme.ACENTO : new Color(0xD9, 0xD9, 0xD3));
            g2.setStroke(new BasicStroke(1f));
            g2.drawRoundRect(x, y, w - 1, h - 1, 12, 12);
            g2.dispose();
        }

        @Override
        public Insets getBorderInsets(Component c) {
            return new Insets(8, 12, 8, 12);
        }

        @Override
        public boolean isBorderOpaque() {
            return false;
        }
    }

    // ---------- Texto en renglones ----------

    /**
     * Parte {@code texto} en renglones que entran en {@code ancho} píxeles con la fuente de
     * {@code fm}, como mucho {@code maxRenglones}; si no entra todo, el último termina en "…".
     *
     * Se usa en lugar de {@code <body style='width:…px'>}: Swing multiplica los px de CSS por
     * 1,3, así que el texto no saltaba de renglón a tiempo y quedaba cortado contra el borde.
     */
    public static java.util.List<String> partirEnRenglones(String texto, FontMetrics fm, int ancho, int maxRenglones) {
        java.util.List<String> renglones = new ArrayList<>();
        StringBuilder actual = new StringBuilder();
        for (String palabra : (texto == null ? "" : texto.trim()).split("\\s+")) {
            if (palabra.isEmpty()) continue;
            String conPalabra = actual.length() == 0 ? palabra : actual + " " + palabra;
            if (fm.stringWidth(conPalabra) <= ancho) {
                actual.setLength(0);
                actual.append(conPalabra);
                continue;
            }
            if (actual.length() > 0) {
                renglones.add(actual.toString());
                actual.setLength(0);
            }
            String resto = palabra;
            while (fm.stringWidth(resto) > ancho) {         // una palabra sola más ancha que el renglón
                int n = letrasQueEntran(resto, fm, ancho);
                renglones.add(resto.substring(0, n));
                resto = resto.substring(n);
            }
            actual.append(resto);
        }
        if (actual.length() > 0) renglones.add(actual.toString());
        if (renglones.size() <= maxRenglones) return renglones;

        java.util.List<String> recortados = new ArrayList<>(renglones.subList(0, maxRenglones));
        String ultimo = recortados.get(maxRenglones - 1);
        while (!ultimo.isEmpty() && fm.stringWidth(ultimo + "…") > ancho) {
            ultimo = ultimo.substring(0, ultimo.length() - 1);
        }
        recortados.set(maxRenglones - 1, ultimo.stripTrailing() + "…");
        return recortados;
    }

    private static int letrasQueEntran(String s, FontMetrics fm, int ancho) {
        int n = 1;
        while (n < s.length() && fm.stringWidth(s.substring(0, n + 1)) <= ancho) n++;
        if (n < s.length() && Character.isLowSurrogate(s.charAt(n))) n++;  // no partir un emoji al medio
        return n;
    }

    // ---------- Botones chicos (+ / – / ×) ----------

    /** Botón redondo y chico para sumar, restar o quitar cantidades. */
    public static JButton botonIcono(String texto) {
        JButton b = new JButton(texto) {
            private boolean encima = false;

            {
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

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(encima ? new Color(0xE6, 0xE4, 0xDC) : new Color(0xEF, 0xEE, 0xE9));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        b.setFont(UiTheme.TEXTO_NEGRITA);
        b.setForeground(UiTheme.TEXTO);
        b.setHorizontalAlignment(SwingConstants.CENTER);
        b.setMargin(new Insets(0, 0, 0, 0));
        b.setBorder(BorderFactory.createEmptyBorder());
        b.setPreferredSize(new Dimension(26, 26));
        b.setFocusPainted(false);
        b.setContentAreaFilled(false);
        b.setOpaque(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    /** Botón de texto sin fondo (para acciones secundarias como "Cancelar"). */
    public static JButton botonTexto(String texto) {
        JButton b = new JButton(texto);
        b.setFont(UiTheme.TEXTO_NEGRITA);
        b.setForeground(UiTheme.MUTED);
        b.setContentAreaFilled(false);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                b.setForeground(UiTheme.TEXTO);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                b.setForeground(UiTheme.MUTED);
            }
        });
        return b;
    }

    /** Punto de color (estado de conexión, columnas de cocina). */
    public static JComponent punto(Color color, int diametro) {
        JComponent p = new JComponent() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getForeground());
                int d = Math.min(Math.min(getWidth(), getHeight()), diametro);
                g2.fillOval((getWidth() - d) / 2, (getHeight() - d) / 2, d, d);
                g2.dispose();
            }
        };
        p.setForeground(color);
        Dimension tam = new Dimension(diametro + 2, diametro + 2);
        p.setPreferredSize(tam);
        p.setMinimumSize(tam);
        p.setMaximumSize(tam);
        return p;
    }

    // ---------- Casillas ----------

    /** Casilla de verificación redondeada, con el naranja de la marca. */
    public static JCheckBox estilizarCheck(JCheckBox check) {
        check.setIcon(new IconoCheck(false));
        check.setSelectedIcon(new IconoCheck(true));
        check.setIconTextGap(10);
        check.setFocusPainted(false);
        check.setOpaque(false);
        check.setFont(UiTheme.TEXTO_BASE);
        check.setForeground(UiTheme.TEXTO);
        check.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return check;
    }

    private record IconoCheck(boolean marcado) implements Icon {
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            if (marcado) {
                g2.setColor(UiTheme.ACENTO);
                g2.fillRoundRect(x, y, 18, 18, 6, 6);
                g2.setColor(Color.WHITE);
                g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                Path2D tilde = new Path2D.Float();
                tilde.moveTo(x + 4.5, y + 9.5);
                tilde.lineTo(x + 7.8, y + 12.8);
                tilde.lineTo(x + 13.5, y + 5.8);
                g2.draw(tilde);
            } else {
                g2.setColor(Color.WHITE);
                g2.fillRoundRect(x, y, 18, 18, 6, 6);
                g2.setColor(new Color(0xC9, 0xC9, 0xC2));
                g2.drawRoundRect(x, y, 17, 17, 6, 6);
            }
            g2.dispose();
        }

        @Override
        public int getIconWidth() {
            return 18;
        }

        @Override
        public int getIconHeight() {
            return 18;
        }
    }

    // ---------- Barras de desplazamiento ----------

    /** Barra finita y redondeada, sin flechas. Se instala para todas con instalar(). */
    public static class ScrollUI extends BasicScrollBarUI {
        public static javax.swing.plaf.ComponentUI createUI(JComponent c) {
            return new ScrollUI();
        }

        private static JButton sinBoton() {
            JButton b = new JButton();
            Dimension cero = new Dimension(0, 0);
            b.setPreferredSize(cero);
            b.setMinimumSize(cero);
            b.setMaximumSize(cero);
            return b;
        }

        @Override
        protected JButton createDecreaseButton(int orientation) {
            return sinBoton();
        }

        @Override
        protected JButton createIncreaseButton(int orientation) {
            return sinBoton();
        }

        @Override
        public Dimension getPreferredSize(JComponent c) {
            return new Dimension(12, 12);
        }

        @Override
        protected void paintTrack(Graphics g, JComponent c, Rectangle r) {
            JScrollPane panel = (JScrollPane) SwingUtilities.getAncestorOfClass(JScrollPane.class, c);
            Color fondo = panel != null && panel.getViewport() != null ? panel.getViewport().getBackground() : UiTheme.FONDO;
            g.setColor(fondo);
            g.fillRect(r.x, r.y, r.width, r.height);
        }

        @Override
        protected void paintThumb(Graphics g, JComponent c, Rectangle r) {
            if (r.isEmpty() || !scrollbar.isEnabled()) return;
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(isDragging ? new Color(0xA2, 0xA5, 0xAF) : isThumbRollover() ? new Color(0xB8, 0xBB, 0xC4) : new Color(0xCF, 0xD1, 0xD8));
            boolean vertical = scrollbar.getOrientation() == java.awt.Adjustable.VERTICAL;
            int pad = 3;
            if (vertical) {
                g2.fillRoundRect(r.x + pad, r.y + 1, r.width - 2 * pad, r.height - 2, r.width - 2 * pad, r.width - 2 * pad);
            } else {
                g2.fillRoundRect(r.x + 1, r.y + pad, r.width - 2, r.height - 2 * pad, r.height - 2 * pad, r.height - 2 * pad);
            }
            g2.dispose();
        }
    }

    // ---------- Tablas ----------

    /** Tabla limpia: encabezado liviano, filas altas con líneas finas y selección en tono naranja. */
    public static void estilizarTabla(JTable tabla) {
        tabla.setFont(UiTheme.TEXTO_BASE);
        tabla.setForeground(UiTheme.TEXTO);
        tabla.setBackground(UiTheme.TARJETA);
        tabla.setRowHeight(44);
        tabla.setShowGrid(false);
        tabla.setShowHorizontalLines(true);
        tabla.setGridColor(new Color(0xF0, 0xF0, 0xEB));
        tabla.setIntercellSpacing(new Dimension(0, 1));
        tabla.setSelectionBackground(new Color(0xFF, 0xF1, 0xE6));
        tabla.setSelectionForeground(UiTheme.TEXTO);
        tabla.setFillsViewportHeight(true);

        JTableHeader encabezado = tabla.getTableHeader();
        encabezado.setReorderingAllowed(false);
        encabezado.setPreferredSize(new Dimension(0, 40));
        TableCellRenderer render = (t, valor, sel, foco, fila, col) -> {
            JLabel l = new JLabel(valor == null ? "" : valor.toString().toUpperCase());
            l.setOpaque(true);
            l.setBackground(UiTheme.TARJETA);
            l.setForeground(UiTheme.MUTED);
            l.setFont(UiTheme.TEXTO_NEGRITA.deriveFont(11f));
            l.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, UiTheme.BORDE),
                    BorderFactory.createEmptyBorder(0, 12, 0, 12)));
            return l;
        };
        encabezado.setDefaultRenderer(render);
    }

    /** Un scroll sin marco, con el fondo indicado (para listas dentro de tarjetas). */
    public static JScrollPane scrollSinMarco(JScrollPane scroll, Color fondo) {
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(fondo);
        return scroll;
    }
}
