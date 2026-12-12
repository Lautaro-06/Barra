package com.barra.gui;

import java.net.URISyntaxException;
import java.nio.file.Path;

/**
 * Versión de la app que está corriendo. Sale del manifiesto del .jar
 * (Implementation-Version, que Maven toma del pom.xml), así hay un solo lugar
 * donde cambiarla. Corriendo desde el IDE, sin .jar, devuelve "dev".
 */
public final class AppVersion {

    private AppVersion() {}

    public static String actual() {
        String v = AppVersion.class.getPackage() == null ? null : AppVersion.class.getPackage().getImplementationVersion();
        return (v == null || v.isBlank()) ? "dev" : v;
    }

    /** El .jar desde el que se está ejecutando, o null si corre desde clases sueltas (desarrollo). */
    public static Path jarEnEjecucion() {
        try {
            Path p = Path.of(AppVersion.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            return p.toString().toLowerCase().endsWith(".jar") ? p : null;
        } catch (URISyntaxException | RuntimeException e) {
            return null;
        }
    }
}
