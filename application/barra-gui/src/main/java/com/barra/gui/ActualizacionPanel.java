package com.barra.gui;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.net.URI;
import java.util.List;
import java.util.Optional;

/**
 * Aviso de "hay una versión nueva" que vive abajo de la barra lateral.
 * Revisa las Releases de GitHub poco después de abrir la app y cada 6 horas; si hay
 * una más nueva, muestra una tarjetita con un botón. Nunca instala nada sin que se toque.
 */
public class ActualizacionPanel extends RoundedPanel {

    private static final Color FONDO = new Color(0xFF, 0xFF, 0xFF, 22);
    private static final int REVISAR_CADA_MS = 6 * 60 * 60 * 1000;

    private final UpdateService servicio = new UpdateService();
    private final JLabel titulo = new JLabel();
    private final JLabel detalle = new JLabel();
    private final Barra barra = new Barra();
    private final RoundButton boton = new RoundButton("Actualizar", UiTheme.ACENTO, UiTheme.ACENTO_OSCURO);

    private UpdateService.Release release;
    private boolean trabajando = false;

    public ActualizacionPanel() {
        super(new BorderLayout(), 12);
        setColorFondo(FONDO);
        setColorBorde(new Color(0xFF, 0xFF, 0xFF, 30));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        setAlignmentX(Component.LEFT_ALIGNMENT);
        setMaximumSize(new Dimension(Integer.MAX_VALUE, 130));

        titulo.setFont(UiTheme.TEXTO_NEGRITA);
        titulo.setForeground(Color.WHITE);
        detalle.setFont(UiTheme.TEXTO_BASE.deriveFont(11f));
        detalle.setForeground(new Color(0xB8, 0xBA, 0xC4));

        JPanel textos = new JPanel();
        textos.setOpaque(false);
        textos.setLayout(new BoxLayout(textos, BoxLayout.Y_AXIS));
        titulo.setAlignmentX(Component.LEFT_ALIGNMENT);
        detalle.setAlignmentX(Component.LEFT_ALIGNMENT);
        barra.setAlignmentX(Component.LEFT_ALIGNMENT);
        textos.add(titulo);
        textos.add(Box.createVerticalStrut(2));
        textos.add(detalle);
        textos.add(Box.createVerticalStrut(8));
        textos.add(barra);

        boton.setBorder(BorderFactory.createEmptyBorder(7, 12, 7, 12));
        boton.addActionListener(e -> alTocarBoton());

        add(textos, BorderLayout.CENTER);
        add(boton, BorderLayout.SOUTH);
        ((BorderLayout) getLayout()).setVgap(10);
        setVisible(false);
    }

    /** Arranca las revisiones periódicas. */
    public void iniciar() {
        Timer primera = new Timer(8000, e -> revisar());
        primera.setRepeats(false);
        primera.start();
        new Timer(REVISAR_CADA_MS, e -> revisar()).start();

        // La versión nueva limpia los archivos de la anterior, sin apurar el arranque.
        Timer limpieza = new Timer(20000, e -> new Thread(Actualizador::limpiarVersionesViejas, "barra-limpieza").start());
        limpieza.setRepeats(false);
        limpieza.start();
    }

    private void revisar() {
        if (trabajando) return;
        new SwingWorker<Optional<UpdateService.Release>, Void>() {
            @Override
            protected Optional<UpdateService.Release> doInBackground() {
                return servicio.buscarSiHayNueva();
            }

            @Override
            protected void done() {
                try {
                    get().ifPresent(ActualizacionPanel.this::mostrarDisponible);
                } catch (Exception ignorar) {
                    // sin internet o GitHub caído: se vuelve a intentar más tarde
                }
            }
        }.execute();
    }

    /** Muestra el aviso de versión nueva (visible para pruebas visuales). */
    void mostrarDisponible(UpdateService.Release nueva) {
        this.release = nueva;
        titulo.setText("Hay una versión nueva");
        detalle.setText(nueva.version() + "  ·  tenés " + AppVersion.actual());
        barra.setVisible(false);
        boton.setText(Actualizador.puedeAutoActualizar() ? "Actualizar" : "Ver novedades");
        boton.setEnabled(true);
        boton.setVisible(true);
        setVisible(true);
        revalidate();
        repaint();
    }

    private void alTocarBoton() {
        if (release == null || trabajando) return;
        if (!Actualizador.puedeAutoActualizar()) {
            abrirNavegador(release.pagina());
            return;
        }
        confirmar();
    }

    private void confirmar() {
        boolean reiniciaServidor = Actualizador.esWindows() && release.backend().isPresent();
        JDialog dialogo = new JDialog(SwingUtilities.getWindowAncestor(this), "Actualizar Barra", JDialog.DEFAULT_MODALITY_TYPE);
        JPanel raiz = new JPanel(new BorderLayout(0, 12));
        raiz.setBackground(UiTheme.TARJETA);
        raiz.setBorder(BorderFactory.createEmptyBorder(20, 22, 18, 22));

        JLabel t = new JLabel("Barra " + release.version());
        t.setFont(UiTheme.TITULO);
        JLabel sub = new JLabel("<html><body style='width:380px'>Tenés la " + AppVersion.actual()
                + ". " + (reiniciaServidor
                ? "Se descarga la versión nueva y Barra se reinicia sola; el servidor también, así que por unos segundos no se van a poder tomar pedidos. Tus datos no se tocan."
                : "Se descarga la versión nueva y Barra se reinicia sola. Tus datos no se tocan.")
                + "</body></html>");
        sub.setFont(UiTheme.TEXTO_BASE);
        sub.setForeground(UiTheme.MUTED);

        JPanel arriba = new JPanel();
        arriba.setOpaque(false);
        arriba.setLayout(new BoxLayout(arriba, BoxLayout.Y_AXIS));
        t.setAlignmentX(Component.LEFT_ALIGNMENT);
        sub.setAlignmentX(Component.LEFT_ALIGNMENT);
        arriba.add(t);
        arriba.add(Box.createVerticalStrut(6));
        arriba.add(sub);

        JTextArea notas = new JTextArea(resumirNotas(release.notas()));
        notas.setEditable(false);
        notas.setLineWrap(true);
        notas.setWrapStyleWord(true);
        notas.setFont(UiTheme.TEXTO_BASE);
        notas.setForeground(UiTheme.TEXTO);
        notas.setBackground(UiTheme.FONDO);
        notas.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        JScrollPane scroll = new JScrollPane(notas);
        scroll.setBorder(BorderFactory.createLineBorder(UiTheme.BORDE));
        scroll.setPreferredSize(new Dimension(420, 150));

        RoundButton si = new RoundButton("Actualizar ahora", UiTheme.ACENTO, UiTheme.ACENTO_OSCURO);
        RoundButton no = new RoundButton("Más tarde", UiTheme.MUTED, UiTheme.TEXTO);
        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        botones.setOpaque(false);
        botones.add(no);
        botones.add(si);
        no.addActionListener(e -> dialogo.dispose());
        si.addActionListener(e -> {
            dialogo.dispose();
            iniciarActualizacion();
        });

        raiz.add(arriba, BorderLayout.NORTH);
        raiz.add(scroll, BorderLayout.CENTER);
        raiz.add(botones, BorderLayout.SOUTH);
        dialogo.setContentPane(raiz);
        dialogo.pack();
        dialogo.setLocationRelativeTo(SwingUtilities.getWindowAncestor(this));
        dialogo.setVisible(true);
    }

    private static String resumirNotas(String notas) {
        String limpio = notas == null ? "" : notas.replace("\r", "").trim();
        if (limpio.isEmpty()) return "Mejoras y correcciones.";
        return limpio.length() > 1500 ? limpio.substring(0, 1500) + "…" : limpio;
    }

    private void iniciarActualizacion() {
        trabajando = true;
        boton.setVisible(false);
        barra.setVisible(true);
        barra.setFraccion(0);
        titulo.setText("Actualizando a " + release.version());
        detalle.setText("Preparando…");

        new SwingWorker<Actualizador.Preparada, Object[]>() {
            @Override
            protected Actualizador.Preparada doInBackground() throws Exception {
                return Actualizador.preparar(servicio, release, (msg, f) -> publish(new Object[]{msg, f}));
            }

            @Override
            protected void process(List<Object[]> trozos) {
                Object[] ultimo = trozos.get(trozos.size() - 1);
                detalle.setText((String) ultimo[0]);
                barra.setFraccion((Double) ultimo[1]);
            }

            @Override
            protected void done() {
                try {
                    Actualizador.Preparada lista = get();
                    detalle.setText("Reiniciando…");
                    Actualizador.reiniciar(lista);
                } catch (Exception ex) {
                    Throwable causa = ex.getCause() != null ? ex.getCause() : ex;
                    trabajando = false;
                    titulo.setText("No se pudo actualizar");
                    detalle.setText(corto(causa.getMessage()));
                    barra.setVisible(false);
                    boton.setText("Reintentar");
                    boton.setVisible(true);
                    revalidate();
                    repaint();
                }
            }
        }.execute();
    }

    private static String corto(String s) {
        if (s == null || s.isBlank()) return "Probá de nuevo más tarde.";
        return s.length() > 48 ? s.substring(0, 47) + "…" : s;
    }

    private static void abrirNavegador(String url) {
        try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(URI.create(url));
            }
        } catch (Exception ignorar) {
            // sin navegador: no hay nada más que hacer
        }
    }

    /** Barra de progreso finita, con el naranja de la marca. */
    private static final class Barra extends JPanel {
        private double fraccion = 0;

        Barra() {
            setOpaque(false);
            setPreferredSize(new Dimension(10, 6));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 6));
        }

        void setFraccion(double f) {
            this.fraccion = Math.max(0, Math.min(1, f));
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(0xFF, 0xFF, 0xFF, 36));
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
            g2.setColor(UiTheme.ACENTO);
            g2.fillRoundRect(0, 0, (int) (getWidth() * fraccion), getHeight(), getHeight(), getHeight());
            g2.dispose();
        }
    }
}
