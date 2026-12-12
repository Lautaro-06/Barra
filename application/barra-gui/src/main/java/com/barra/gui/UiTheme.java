package com.barra.gui;

import java.awt.Color;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.io.InputStream;
import java.text.NumberFormat;
import java.util.Locale;

/**
 * UiTheme
 *
 * Paleta de colores, tipografías y pequeños helpers compartidos por toda la
 * GUI, para que todas las pantallas tengan una misma cara en vez de que cada
 * una use lo que Swing trae por defecto. La tipografía es Plus Jakarta Sans
 * (la misma de la web de Barra), incluida en el .jar: se ve igual en cualquier PC.
 */
public final class UiTheme {

    private UiTheme() {}

    // ---------- Colores ----------

    public static final Color FONDO = new Color(0xF5, 0xF5, 0xF2);
    public static final Color SIDEBAR = new Color(0x16, 0x17, 0x1D);
    public static final Color TARJETA = Color.WHITE;
    public static final Color BORDE = new Color(0xE6, 0xE6, 0xE1);

    public static final Color ACENTO = new Color(0xED, 0x7D, 0x3A);        // naranja de la marca: acciones principales
    public static final Color ACENTO_OSCURO = new Color(0xD1, 0x68, 0x26); // hover del naranja
    public static final Color ACENTO_TEXTO = new Color(0xB8, 0x54, 0x1A);  // naranja para texto sobre blanco (contraste)
    public static final Color EXITO = new Color(0x2F, 0x9E, 0x63);         // verde: confirmar / entregar
    public static final Color EXITO_OSCURO = new Color(0x25, 0x80, 0x4F);
    public static final Color INFO = new Color(0x3B, 0x7D, 0xDD);          // azul: pedido "listo"
    public static final Color PELIGRO = new Color(0xD6, 0x45, 0x45);       // rojo: sin conexión / sin stock
    public static final Color MUTED = new Color(0x7E, 0x83, 0x90);

    public static final Color TEXTO = new Color(0x1E, 0x1F, 0x25);

    // ---------- Tipografías ----------

    private static final Font REGULAR = cargar("PlusJakartaSans-Regular.ttf", Font.PLAIN);
    private static final Font MEDIUM = cargar("PlusJakartaSans-Medium.ttf", Font.PLAIN);
    private static final Font SEMIBOLD = cargar("PlusJakartaSans-SemiBold.ttf", Font.BOLD);
    private static final Font BOLD = cargar("PlusJakartaSans-Bold.ttf", Font.BOLD);

    public static final Font TITULO = BOLD.deriveFont(22f);
    public static final Font SUBTITULO = BOLD.deriveFont(15f);
    public static final Font TEXTO_BASE = REGULAR.deriveFont(13f);
    public static final Font TEXTO_MEDIO = MEDIUM.deriveFont(13f);
    public static final Font TEXTO_NEGRITA = SEMIBOLD.deriveFont(13f);
    public static final Font TOTAL = BOLD.deriveFont(24f);

    private static Font cargar(String archivo, int estiloDeRespaldo) {
        try (InputStream in = UiTheme.class.getResourceAsStream("/fonts/" + archivo)) {
            if (in == null) throw new IllegalStateException("falta " + archivo);
            Font f = Font.createFont(Font.TRUETYPE_FONT, in);
            GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(f);
            return f;
        } catch (Exception e) {
            // Sin la fuente (por ejemplo corriendo desde el IDE sin recursos): se usa la del sistema.
            return new Font("SansSerif", estiloDeRespaldo, 13);
        }
    }

    // ---------- Helpers ----------

    private static final NumberFormat FORMATO_MONEDA =
            NumberFormat.getCurrencyInstance(new Locale("es", "AR"));

    /** Formatea un precio como "$ 1.800,00" en vez de un double pelado. */
    public static String moneda(double valor) {
        return FORMATO_MONEDA.format(valor);
    }

    /** Color asociado al estado de un pedido, usado como acento en las tarjetas de Cocina. */
    public static Color colorEstado(String estado) {
        return switch (estado) {
            case "listo" -> INFO;
            case "entregado" -> MUTED;
            default -> ACENTO; // en_preparacion
        };
    }

    public static String escapeHtml(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
