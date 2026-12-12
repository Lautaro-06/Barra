// Última versión publicada de Barra, leída de los Releases de GitHub.
// Si GitHub no responde (o todavía no hay ningún release), la página de
// descarga usa los archivos que vienen incluidos en public/downloads/.
const REPO = "Lautaro-06/Barra";

export const RESPALDO = {
  version: "1.0.0",
  fecha: null,
  notas: "",
  pagina: `https://github.com/${REPO}/releases`,
  servidor: { url: "/downloads/barra-backend-v1.0.0.exe", nombre: "barra-backend-v1.0.0.exe", tamano: 18.9 * 1024 * 1024 },
  aplicacion: { url: "/downloads/barra-gui-v1.0.0.jar", nombre: "barra-gui-v1.0.0.jar", tamano: 101 * 1024 },
  origen: "respaldo",
};

/** Convierte la respuesta de la API de GitHub en lo que necesita la página. Devuelve null si no sirve. */
export function interpretarRelease(json) {
  if (!json || json.draft || json.prerelease || typeof json.tag_name !== "string") return null;
  const version = json.tag_name.replace(/^v/i, "");
  if (!/^\d+\.\d+\.\d+$/.test(version)) return null;

  const assets = Array.isArray(json.assets) ? json.assets : [];
  const buscar = (patron) => {
    const a = assets.find((x) => patron.test(x.name || ""));
    return a ? { url: a.browser_download_url, nombre: a.name, tamano: a.size } : null;
  };
  const servidor = buscar(/^barra-backend-v.+\.exe$/);
  const aplicacion = buscar(/^barra-gui-v.+\.jar$/);
  if (!servidor || !aplicacion) return null;

  return {
    version,
    fecha: json.published_at || null,
    notas: json.body || "",
    pagina: json.html_url || `https://github.com/${REPO}/releases`,
    servidor,
    aplicacion,
    origen: "github",
  };
}

export async function ultimaVersion(fetchFn = fetch) {
  try {
    const r = await fetchFn(`https://api.github.com/repos/${REPO}/releases/latest`, {
      headers: { Accept: "application/vnd.github+json" },
    });
    if (!r.ok) return RESPALDO;
    return interpretarRelease(await r.json()) || RESPALDO;
  } catch {
    return RESPALDO;
  }
}

export function formatearTamano(bytes) {
  if (!bytes) return "";
  if (bytes < 1024 * 1024) return `${Math.max(1, Math.round(bytes / 1024))} KB`;
  return `${(bytes / (1024 * 1024)).toFixed(1).replace(".", ",")} MB`;
}

export function formatearFecha(iso) {
  if (!iso) return "";
  const d = new Date(iso);
  if (Number.isNaN(d.getTime())) return "";
  return d.toLocaleDateString("es-AR", { day: "numeric", month: "long", year: "numeric", timeZone: "America/Argentina/Buenos_Aires" });
}

/** Lista de viñetas ("- algo" o "* algo") de las notas de una versión, sin encabezados. */
export function viñetas(notas) {
  return (notas || "")
    .split(/\r?\n/)
    .map((l) => l.trim())
    .filter((l) => /^[-*]\s+/.test(l))
    .map((l) => l.replace(/^[-*]\s+/, ""))
    .slice(0, 8);
}
