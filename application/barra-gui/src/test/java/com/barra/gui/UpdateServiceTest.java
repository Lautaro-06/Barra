package com.barra.gui;

import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;

/**
 * Pruebas del sistema de actualizaciones. Sin JUnit a propósito (el proyecto no tiene
 * dependencias): se compila y se corre con
 *
 *   javac -d target/test-classes -cp target/classes src/test/java/com/barra/gui/UpdateServiceTest.java
 *   java -cp target/classes:target/test-classes com.barra.gui.UpdateServiceTest
 *
 * y termina con código distinto de 0 si algo falla.
 */
public class UpdateServiceTest {

    private static int fallas = 0;
    private static int total = 0;

    private static void chequear(String nombre, boolean ok) {
        total++;
        if (!ok) {
            fallas++;
            System.out.println("FALLA  " + nombre);
        } else {
            System.out.println("ok     " + nombre);
        }
    }

    public static void main(String[] args) throws Exception {
        versiones();
        release();
        hashes();
        notas();
        descarga();
        System.out.println(total - fallas + " de " + total + " pruebas OK");
        if (fallas > 0) System.exit(1);
    }

    private static void versiones() {
        chequear("1.0.1 es más nueva que 1.0.0", UpdateService.esMasNueva("1.0.1", "1.0.0"));
        chequear("1.10.0 es más nueva que 1.9.9 (no compara como texto)", UpdateService.esMasNueva("1.10.0", "1.9.9"));
        chequear("2.0.0 es más nueva que 1.99.99", UpdateService.esMasNueva("v2.0.0", "1.99.99"));
        chequear("la misma versión no es nueva", !UpdateService.esMasNueva("1.2.3", "1.2.3"));
        chequear("una versión vieja no es nueva", !UpdateService.esMasNueva("1.0.0", "1.1.0"));
        chequear("en desarrollo (dev) nunca se actualiza", !UpdateService.esMasNueva("9.0.0", "dev"));
        chequear("un tag raro se ignora", !UpdateService.esMasNueva("latest", "1.0.0"));
        chequear("parsearVersion acepta la v", UpdateService.parsearVersion("v1.2.3")[1] == 2);
        chequear("parsearVersion rechaza 1.2", UpdateService.parsearVersion("1.2") == null);
    }

    private static String json(String tag, boolean draft, boolean pre) {
        return """
                {"tag_name":"%s","name":"Barra %s","draft":%b,"prerelease":%b,
                 "body":"- Nueva pantalla\\n- Arreglos","html_url":"https://github.com/Lautaro-06/Barra/releases/tag/%s",
                 "assets":[
                  {"name":"barra-gui-v1.2.0.jar","size":2048,"browser_download_url":"https://github.com/Lautaro-06/Barra/releases/download/%s/barra-gui-v1.2.0.jar"},
                  {"name":"barra-backend-v1.2.0.exe","size":20000000,"browser_download_url":"https://objects.githubusercontent.com/x/barra-backend-v1.2.0.exe"},
                  {"name":"SHA256SUMS.txt","size":200,"browser_download_url":"https://github.com/Lautaro-06/Barra/releases/download/%s/SHA256SUMS.txt"},
                  {"name":"malo.exe","size":1,"browser_download_url":"https://evil.example.com/malo.exe"}
                 ]}
                """.formatted(tag, tag, draft, pre, tag, tag, tag);
    }

    private static void release() {
        UpdateService.Release r = UpdateService.parsearRelease(json("v1.2.0", false, false));
        chequear("parsea la versión sin la v", r != null && r.version().equals("1.2.0"));
        chequear("encuentra la app, el servidor y las sumas", r != null && r.gui().isPresent() && r.backend().isPresent() && r.sumas().isPresent());
        chequear("descarta archivos que no son de GitHub", r != null && r.assets().stream().noneMatch(a -> a.nombre().equals("malo.exe")));
        chequear("guarda las notas", r != null && r.notas().contains("Nueva pantalla"));
        chequear("ignora los borradores", UpdateService.parsearRelease(json("v1.2.0", true, false)) == null);
        chequear("ignora las prereleases", UpdateService.parsearRelease(json("v1.2.0", false, true)) == null);
        chequear("ignora tags que no son versión", UpdateService.parsearRelease(json("nightly", false, false)) == null);
        chequear("https de github es confiable", UpdateService.urlConfiable("https://github.com/a/b/releases/download/v1/x.jar"));
        chequear("http no es confiable", !UpdateService.urlConfiable("http://github.com/a/b.jar"));
        chequear("un dominio parecido no es confiable", !UpdateService.urlConfiable("https://github.com.evil.io/x.jar"));
        chequear("una URL rota no es confiable", !UpdateService.urlConfiable("no es url"));
    }

    private static void hashes() {
        String h = "a".repeat(64);
        String sumas = h + "  barra-gui-v1.2.0.jar\n" + "B".repeat(64) + " *barra-backend-v1.2.0.exe\n";
        chequear("lee el hash de un archivo", UpdateService.hashEsperado(sumas, "barra-gui-v1.2.0.jar").orElse("").equals(h));
        chequear("lee el hash con asterisco y lo pasa a minúsculas", UpdateService.hashEsperado(sumas, "barra-backend-v1.2.0.exe").orElse("").equals("b".repeat(64)));
        chequear("un archivo que no figura no tiene hash", UpdateService.hashEsperado(sumas, "otro.jar").isEmpty());
    }

    private static void notas() {
        String md = """
                ### Agregado

                - **Actualizaciones automáticas.** La aplicación revisa los Releases
                  de GitHub (`release.yml`) al abrir.
                - Ver [la guía](https://example.com/guia).

                ### Corregido

                * Otra cosa.
                """;
        String texto = UpdateService.notasEnTexto(md);
        chequear("las notas no muestran #, ** ni `", !texto.contains("#") && !texto.contains("**") && !texto.contains("`"));
        chequear("una viñeta cortada en dos renglones queda entera",
                texto.contains("• Actualizaciones automáticas. La aplicación revisa los Releases de GitHub (release.yml) al abrir."));
        chequear("de un enlace queda solo el texto", texto.contains("• Ver la guía.") && !texto.contains("http"));
        chequear("los títulos quedan separados", texto.equals(
                "Agregado\n• Actualizaciones automáticas. La aplicación revisa los Releases de GitHub (release.yml) al abrir.\n"
                        + "• Ver la guía.\n\nCorregido\n• Otra cosa."));
        chequear("sin notas no queda nada", UpdateService.notasEnTexto(null).isEmpty());
    }

    private static String sha(byte[] datos) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(datos));
    }

    private static void descarga() throws Exception {
        byte[] jar = "contenido del jar nuevo".repeat(1000).getBytes(StandardCharsets.UTF_8);
        String sumasOk = sha(jar) + "  barra-gui-v1.2.0.jar\n";
        String sumasMal = sha("otra cosa".getBytes(StandardCharsets.UTF_8)) + "  barra-gui-v1.2.0.jar\n";

        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/jar", ex -> { ex.sendResponseHeaders(200, jar.length); ex.getResponseBody().write(jar); ex.close(); });
        server.createContext("/ok", ex -> { byte[] b = sumasOk.getBytes(StandardCharsets.UTF_8); ex.sendResponseHeaders(200, b.length); ex.getResponseBody().write(b); ex.close(); });
        server.createContext("/mal", ex -> { byte[] b = sumasMal.getBytes(StandardCharsets.UTF_8); ex.sendResponseHeaders(200, b.length); ex.getResponseBody().write(b); ex.close(); });
        server.start();
        String base = "http://127.0.0.1:" + server.getAddress().getPort();

        try {
            Path carpeta = Files.createTempDirectory("barra-update-test");
            UpdateService servicio = new UpdateService();
            UpdateService.Asset asset = new UpdateService.Asset("barra-gui-v1.2.0.jar", jar.length, base + "/jar");

            UpdateService.Release bien = new UpdateService.Release("1.2.0", "t", "", "p",
                    List.of(asset, new UpdateService.Asset("SHA256SUMS.txt", 0, base + "/ok")));
            long[] ultimo = {0};
            Path destino = servicio.descargarVerificado(asset, bien, carpeta, n -> ultimo[0] = n);
            chequear("baja y deja el archivo con su nombre final", Files.exists(destino) && Files.size(destino) == jar.length);
            chequear("informa el avance hasta el final", ultimo[0] == jar.length);
            chequear("no deja archivos .part", !Files.exists(carpeta.resolve("barra-gui-v1.2.0.jar.part")));

            Files.delete(destino);
            UpdateService.Release hashMalo = new UpdateService.Release("1.2.0", "t", "", "p",
                    List.of(asset, new UpdateService.Asset("SHA256SUMS.txt", 0, base + "/mal")));
            boolean rechazo = false;
            try {
                servicio.descargarVerificado(asset, hashMalo, carpeta, null);
            } catch (IOException e) {
                rechazo = e.getMessage().contains("no coincide");
            }
            chequear("rechaza un archivo que no coincide con el hash", rechazo && !Files.exists(destino));

            UpdateService.Asset tamanoMalo = new UpdateService.Asset("barra-gui-v1.2.0.jar", jar.length + 5, base + "/jar");
            boolean incompleto = false;
            try {
                servicio.descargarVerificado(tamanoMalo, bien, carpeta, null);
            } catch (IOException e) {
                incompleto = e.getMessage().contains("incompleta");
            }
            chequear("rechaza una descarga de otro tamaño", incompleto && !Files.exists(destino));

            UpdateService.Release sinSumas = new UpdateService.Release("1.2.0", "t", "", "p", List.of(asset));
            boolean sinVerificar = false;
            try {
                servicio.descargarVerificado(asset, sinSumas, carpeta, null);
            } catch (IOException e) {
                sinVerificar = e.getMessage().contains("SHA256SUMS");
            }
            chequear("no instala nada si la versión no trae sumas de verificación", sinVerificar && !Files.exists(destino));
        } finally {
            server.stop(0);
        }
    }
}
