package com.barra.gui;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.LongConsumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Busca versiones nuevas de Barra en las Releases de GitHub y descarga sus archivos.
 *
 * No manda ningún dato del local: es un GET público a la API de GitHub. Cada archivo
 * descargado se verifica contra el SHA256SUMS.txt que acompaña a la versión; sin ese
 * archivo de sumas no se instala nada automáticamente.
 */
public final class UpdateService {

    /** Repositorio donde se publican las versiones (se puede cambiar con -Dbarra.repo=dueño/repo). */
    public static final String REPO = System.getProperty("barra.repo", "Lautaro-06/Barra");

    public record Asset(String nombre, long tamano, String url) {}

    public record Release(String version, String titulo, String notas, String pagina, List<Asset> assets) {
        public Optional<Asset> gui() {
            return buscar("^barra-gui-v.+\\.jar$");
        }

        public Optional<Asset> backend() {
            return buscar("^barra-backend-v.+\\.exe$");
        }

        public Optional<Asset> sumas() {
            return buscar("^SHA256SUMS\\.txt$");
        }

        private Optional<Asset> buscar(String regex) {
            return assets.stream().filter(a -> a.nombre().matches(regex)).findFirst();
        }
    }

    private static final Pattern VERSION = Pattern.compile("^v?(\\d+)\\.(\\d+)\\.(\\d+)$");

    private final HttpClient http = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1)
            .followRedirects(HttpClient.Redirect.NORMAL)
            .connectTimeout(Duration.ofSeconds(8))
            .build();

    // ---------- Lógica pura (con pruebas en UpdateServiceTest) ----------

    /** "v1.2.3" o "1.2.3" -> {1,2,3}; null si no tiene ese formato. */
    static int[] parsearVersion(String texto) {
        if (texto == null) return null;
        Matcher m = VERSION.matcher(texto.trim());
        if (!m.matches()) return null;
        return new int[]{Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2)), Integer.parseInt(m.group(3))};
    }

    /** true si {@code candidata} es estrictamente más nueva que {@code actual}. "dev" nunca se actualiza. */
    static boolean esMasNueva(String candidata, String actual) {
        int[] c = parsearVersion(candidata);
        int[] a = parsearVersion(actual);
        if (c == null || a == null) return false;
        for (int i = 0; i < 3; i++) {
            if (c[i] != a[i]) return c[i] > a[i];
        }
        return false;
    }

    /** Convierte la respuesta de /releases/latest en un Release; null si no es una versión usable. */
    @SuppressWarnings("unchecked")
    static Release parsearRelease(String json) {
        Map<String, Object> raiz = Json.parseObject(json);
        if (Boolean.TRUE.equals(raiz.get("draft")) || Boolean.TRUE.equals(raiz.get("prerelease"))) return null;
        Object tag = raiz.get("tag_name");
        if (!(tag instanceof String t) || parsearVersion(t) == null) return null;

        List<Asset> assets = new ArrayList<>();
        if (raiz.get("assets") instanceof List<?> lista) {
            for (Object o : lista) {
                if (!(o instanceof Map<?, ?> m)) continue;
                Map<String, Object> a = (Map<String, Object>) m;
                Object nombre = a.get("name");
                Object url = a.get("browser_download_url");
                Object tam = a.get("size");
                if (nombre instanceof String n && url instanceof String u && urlConfiable(u)) {
                    assets.add(new Asset(n, tam instanceof Number num ? num.longValue() : -1, u));
                }
            }
        }
        String titulo = raiz.get("name") instanceof String s && !s.isBlank() ? s : t;
        String notas = raiz.get("body") instanceof String b ? b : "";
        String pagina = raiz.get("html_url") instanceof String h ? h : "https://github.com/" + REPO + "/releases/latest";
        return new Release(t.startsWith("v") ? t.substring(1) : t, titulo, notas, pagina, assets);
    }

    /** Solo se descarga de GitHub, por https. */
    static boolean urlConfiable(String url) {
        try {
            URI u = URI.create(url);
            String host = u.getHost() == null ? "" : u.getHost().toLowerCase();
            return "https".equals(u.getScheme())
                    && (host.equals("github.com") || host.endsWith(".githubusercontent.com"));
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    /** Busca el hash de un archivo en el contenido de un SHA256SUMS.txt ("hash  nombre" por línea). */
    static Optional<String> hashEsperado(String sumas, String nombreArchivo) {
        for (String linea : sumas.split("\\R")) {
            String[] partes = linea.trim().split("\\s+", 2);
            if (partes.length == 2 && partes[0].matches("(?i)[0-9a-f]{64}")
                    && partes[1].replaceFirst("^\\*", "").equals(nombreArchivo)) {
                return Optional.of(partes[0].toLowerCase());
            }
        }
        return Optional.empty();
    }

    /**
     * Pasa las notas de una versión (el Markdown del CHANGELOG) a texto para mostrar en la app:
     * títulos sin "#", cada viñeta en un solo renglón con "•", y sin **negritas**, `código` ni
     * [enlaces](url).
     */
    static String notasEnTexto(String markdown) {
        List<String> salida = new ArrayList<>();
        StringBuilder bloque = null; // viñeta o párrafo que se está armando
        for (String cruda : (markdown == null ? "" : markdown).split("\\R", -1)) {
            String l = cruda.trim();
            boolean vineta = l.matches("[-*+]\\s+.*");
            boolean titulo = l.startsWith("#");
            if (bloque != null && (l.isEmpty() || vineta || titulo)) {
                salida.add(sinMarcas(bloque));
                bloque = null;
            }
            if (titulo) {
                if (!salida.isEmpty()) salida.add("");
                salida.add(sinMarcas(l.replaceFirst("^#+\\s*", "")));
            } else if (vineta) {
                bloque = new StringBuilder("• ").append(l.replaceFirst("^[-*+]\\s+", ""));
            } else if (!l.isEmpty()) {
                // renglón que sigue a la viñeta o párrafo anterior (el CHANGELOG corta las líneas largas)
                if (bloque == null) bloque = new StringBuilder(l);
                else bloque.append(' ').append(l);
            }
        }
        if (bloque != null) salida.add(sinMarcas(bloque));
        return String.join("\n", salida).trim();
    }

    private static String sinMarcas(CharSequence texto) {
        return texto.toString()
                .replaceAll("\\[([^\\]]+)\\]\\([^)]*\\)", "$1")
                .replaceAll("\\*\\*(.+?)\\*\\*", "$1")
                .replaceAll("__(.+?)__", "$1")
                .replaceAll("`([^`]*)`", "$1")
                .replaceAll("\\s+", " ")
                .trim();
    }

    // ---------- Red ----------

    /** Última versión publicada, o vacío si no hay, no hay internet o GitHub no contesta. */
    public Optional<Release> buscarUltima() {
        try {
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create("https://api.github.com/repos/" + REPO + "/releases/latest"))
                    .header("Accept", "application/vnd.github+json")
                    .header("User-Agent", "Barra/" + AppVersion.actual())
                    .timeout(Duration.ofSeconds(10))
                    .GET()
                    .build();
            HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (resp.statusCode() != 200) return Optional.empty();
            return Optional.ofNullable(parsearRelease(resp.body()));
        } catch (IOException | RuntimeException e) {
            return Optional.empty();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return Optional.empty();
        }
    }

    public Optional<Release> buscarSiHayNueva() {
        return buscarUltima().filter(r -> esMasNueva(r.version(), AppVersion.actual()));
    }

    /**
     * Descarga {@code asset} dentro de {@code carpeta} y lo deja con su nombre final solo si
     * el tamaño y el hash SHA-256 coinciden con lo publicado.
     *
     * @param progreso recibe los bytes descargados hasta el momento
     */
    public Path descargarVerificado(Asset asset, Release release, Path carpeta, LongConsumer progreso)
            throws IOException, InterruptedException {
        Asset sumasAsset = release.sumas()
                .orElseThrow(() -> new IOException("La versión no trae SHA256SUMS.txt: no se puede verificar la descarga."));
        String sumas = descargarTexto(sumasAsset);
        String esperado = hashEsperado(sumas, asset.nombre())
                .orElseThrow(() -> new IOException("SHA256SUMS.txt no incluye " + asset.nombre() + "."));

        Files.createDirectories(carpeta);
        Path parcial = carpeta.resolve(asset.nombre() + ".part");
        Path destino = carpeta.resolve(asset.nombre());
        try {
            MessageDigest sha = MessageDigest.getInstance("SHA-256");
            HttpRequest req = HttpRequest.newBuilder().uri(URI.create(asset.url()))
                    .header("User-Agent", "Barra/" + AppVersion.actual())
                    .GET().build();
            HttpResponse<InputStream> resp = http.send(req, HttpResponse.BodyHandlers.ofInputStream());
            if (resp.statusCode() != 200) throw new IOException("GitHub respondió " + resp.statusCode() + " al bajar " + asset.nombre());
            long total = 0;
            try (InputStream in = resp.body(); var out = Files.newOutputStream(parcial)) {
                byte[] buf = new byte[64 * 1024];
                int n;
                while ((n = in.read(buf)) > 0) {
                    out.write(buf, 0, n);
                    sha.update(buf, 0, n);
                    total += n;
                    if (progreso != null) progreso.accept(total);
                }
            }
            if (asset.tamano() >= 0 && total != asset.tamano()) {
                throw new IOException("Descarga incompleta de " + asset.nombre() + " (" + total + " de " + asset.tamano() + " bytes).");
            }
            String obtenido = HexFormat.of().formatHex(sha.digest());
            if (!obtenido.equalsIgnoreCase(esperado)) {
                throw new IOException("El archivo " + asset.nombre() + " no coincide con el hash publicado. Se descartó.");
            }
            Files.move(parcial, destino, StandardCopyOption.REPLACE_EXISTING);
            return destino;
        } catch (NoSuchAlgorithmException e) {
            throw new IOException(e);
        } finally {
            Files.deleteIfExists(parcial);
        }
    }

    private String descargarTexto(Asset asset) throws IOException, InterruptedException {
        HttpRequest req = HttpRequest.newBuilder().uri(URI.create(asset.url()))
                .header("User-Agent", "Barra/" + AppVersion.actual())
                .timeout(Duration.ofSeconds(15)).GET().build();
        HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (resp.statusCode() != 200) throw new IOException("No se pudo bajar SHA256SUMS.txt (" + resp.statusCode() + ").");
        return resp.body();
    }
}
