package com.barra.gui;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.function.BiConsumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Aplica una actualización: baja la app (y el servidor, si corresponde), y después
 * reinicia todo con la versión nueva.
 *
 * Los archivos nuevos se guardan con su número de versión en el nombre
 * (barra-gui-v1.2.0.jar), así nunca hay que pisar un archivo que Windows tiene en uso;
 * al arrancar, la versión nueva borra las viejas. Los datos del local (barra.db, copias
 * de seguridad) viven junto al .exe del servidor, y el servidor nuevo se deja en la
 * misma carpeta que el anterior, así que no se pierde nada.
 */
public final class Actualizador {

    private Actualizador() {}

    /** Lo que quedó descargado y listo para reiniciar. */
    public record Preparada(Path guiNuevo, Optional<Path> backendNuevo, List<ProcessHandle> backendsViejos) {}

    private static final Pattern NOMBRE_VERSIONADO = Pattern.compile("^barra-(gui|backend)-v(\\d+\\.\\d+\\.\\d+)\\.(jar|exe)$");

    public static boolean esWindows() {
        return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
    }

    /** Solo se puede actualizar solo si la app corre desde un .jar (no desde el IDE). */
    public static boolean puedeAutoActualizar() {
        return AppVersion.jarEnEjecucion() != null && !"dev".equals(AppVersion.actual());
    }

    /** Carpeta del .jar en uso; si no se puede escribir ahí, ~/Barra. */
    static Path carpetaDeInstalacion() {
        Path jar = AppVersion.jarEnEjecucion();
        Path carpeta = jar == null ? null : jar.toAbsolutePath().getParent();
        if (carpeta != null && Files.isWritable(carpeta)) return carpeta;
        return Path.of(System.getProperty("user.home"), "Barra");
    }

    /** Procesos del servidor (barra-backend-*.exe) que están corriendo ahora. */
    static List<ProcessHandle> backendsEnEjecucion() {
        List<ProcessHandle> lista = new ArrayList<>();
        ProcessHandle.allProcesses().forEach(p -> {
            String cmd = p.info().command().orElse("").toLowerCase(Locale.ROOT);
            String nombre = Path.of(cmd.isEmpty() ? "x" : cmd).getFileName().toString();
            if (nombre.startsWith("barra-backend") && nombre.endsWith(".exe")) lista.add(p);
        });
        return lista;
    }

    /**
     * Descarga lo necesario. No toca nada de lo que está corriendo.
     *
     * @param aviso recibe (mensaje, fracción 0..1) para mostrar el avance
     */
    public static Preparada preparar(UpdateService servicio, UpdateService.Release release, BiConsumer<String, Double> aviso)
            throws IOException, InterruptedException {
        UpdateService.Asset gui = release.gui()
                .orElseThrow(() -> new IOException("Esta versión no trae la aplicación (barra-gui-v*.jar)."));
        Path carpeta = carpetaDeInstalacion();

        List<ProcessHandle> backends = esWindows() ? backendsEnEjecucion() : List.of();
        Path carpetaBackend = backends.stream()
                .map(p -> p.info().command().map(Path::of).map(Path::getParent).orElse(null))
                .filter(java.util.Objects::nonNull)
                .findFirst().orElse(carpeta);
        boolean actualizaBackend = esWindows() && release.backend().isPresent()
                && (!backends.isEmpty() || hayBackendVersionado(carpetaBackend));

        long total = gui.tamano() + (actualizaBackend ? release.backend().get().tamano() : 0);
        long[] yaBajado = {0};

        aviso.accept("Descargando la aplicación…", 0.0);
        Path guiNuevo = servicio.descargarVerificado(gui, release, carpeta,
                n -> aviso.accept("Descargando la aplicación…", fraccion(n, total)));
        yaBajado[0] = gui.tamano();

        Optional<Path> backendNuevo = Optional.empty();
        if (actualizaBackend) {
            UpdateService.Asset be = release.backend().get();
            backendNuevo = Optional.of(servicio.descargarVerificado(be, release, carpetaBackend,
                    n -> aviso.accept("Descargando el servidor…", fraccion(yaBajado[0] + n, total))));
        }
        aviso.accept("Listo para reiniciar", 1.0);
        return new Preparada(guiNuevo, backendNuevo, backends);
    }

    private static double fraccion(long n, long total) {
        return total <= 0 ? 0 : Math.min(1.0, (double) n / total);
    }

    private static boolean hayBackendVersionado(Path carpeta) {
        try (DirectoryStream<Path> ds = Files.newDirectoryStream(carpeta, "barra-backend-v*.exe")) {
            return ds.iterator().hasNext();
        } catch (IOException e) {
            return false;
        }
    }

    /**
     * Cierra el servidor viejo, abre el nuevo y la app nueva, y termina este proceso.
     * Si algo falla antes de cerrar nada, lanza la excepción y la app sigue como estaba.
     */
    public static void reiniciar(Preparada p) throws IOException {
        Path javaExe = Path.of(System.getProperty("java.home"), "bin", esWindows() ? "javaw.exe" : "java");

        if (p.backendNuevo().isPresent()) {
            for (ProcessHandle viejo : p.backendsViejos()) {
                viejo.destroy();
                try {
                    viejo.onExit().get(6, TimeUnit.SECONDS);
                } catch (Exception e) {
                    viejo.destroyForcibly();
                }
            }
            Path exe = p.backendNuevo().get();
            new ProcessBuilder(exe.toString())
                    .directory(exe.getParent().toFile())
                    .redirectErrorStream(true)
                    .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                    .start();
        }

        new ProcessBuilder(javaExe.toString(), "-jar", p.guiNuevo().toString())
                .directory(p.guiNuevo().getParent().toFile())
                .start();
        System.exit(0);
    }

    /**
     * Borra las versiones viejas que quedaron en la carpeta (la app y el servidor).
     * Lo que Windows todavía tenga en uso no se puede borrar: se ignora y se reintenta la próxima vez.
     */
    public static void limpiarVersionesViejas() {
        Path jar = AppVersion.jarEnEjecucion();
        if (jar == null) return;
        Path carpeta = jar.toAbsolutePath().getParent();
        String actual = AppVersion.actual();
        try (DirectoryStream<Path> ds = Files.newDirectoryStream(carpeta, "barra-*-v*.*")) {
            List<Path> archivos = new ArrayList<>();
            ds.forEach(archivos::add);

            // El servidor más nuevo que hay en la carpeta: los anteriores sobran.
            String backendMasNuevo = null;
            for (Path a : archivos) {
                Matcher m = NOMBRE_VERSIONADO.matcher(a.getFileName().toString());
                if (m.matches() && m.group(1).equals("backend")
                        && (backendMasNuevo == null || UpdateService.esMasNueva(m.group(2), backendMasNuevo))) {
                    backendMasNuevo = m.group(2);
                }
            }

            for (Path archivo : archivos) {
                Matcher m = NOMBRE_VERSIONADO.matcher(archivo.getFileName().toString());
                if (!m.matches() || archivo.equals(jar)) continue;
                boolean sobra = m.group(1).equals("gui")
                        ? UpdateService.esMasNueva(actual, m.group(2))
                        : backendMasNuevo != null && UpdateService.esMasNueva(backendMasNuevo, m.group(2));
                if (sobra) {
                    try {
                        Files.deleteIfExists(archivo);
                    } catch (IOException ignorar) {
                        // todavía en uso: se reintenta la próxima vez
                    }
                }
            }
        } catch (IOException ignorar) {
            // sin carpeta o sin permisos: no pasa nada
        }
    }
}
