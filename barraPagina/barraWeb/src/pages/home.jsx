import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import Header from "../components/header.jsx";
import Footer from "../components/footer.jsx";
import PlanCard from "../components/PlanCard.jsx";
import { api } from "../services/api.js";

const FUNCIONES = [
  {
    titulo: "Caja rápida",
    texto: "Tocás los productos, armás el pedido y lo confirmás en segundos. El stock se descuenta solo.",
    icono: "M3 6h18M3 12h18M3 18h12",
  },
  {
    titulo: "Mesas y cuentas",
    texto: "Abrí una mesa, sumá rondas de pedidos y cerrá la cuenta con el ticket listo para imprimir.",
    icono: "M4 10h16M6 10v9M18 10v9M5 6h14l1 4H4l1-4Z",
  },
  {
    titulo: "Pantalla de cocina",
    texto: "Los pedidos llegan a la cocina al instante, ordenados por hora y con las notas del cliente.",
    icono: "M6 14a4 4 0 1 1 1.5-7.7A5 5 0 0 1 17 7a3.5 3.5 0 0 1 1 6.8V19H6v-5Z",
  },
  {
    titulo: "Stock con alertas",
    texto: "Definí cuánto es poco y recibí un email cuando un producto se está por terminar.",
    icono: "M12 3 2.5 20h19L12 3Zm0 6v5m0 3v.01",
  },
  {
    titulo: "Resumen diario",
    texto: "Cada día te llega por email lo que vendiste, sin tener que abrir nada.",
    icono: "M4 5h16v14H4V5Zm0 4 8 5 8-5",
  },
  {
    titulo: "Siempre al día",
    texto: "Barra se actualiza sola: te avisa cuando hay una versión nueva y la instalás con un clic.",
    icono: "M20 12a8 8 0 1 1-2.3-5.7M20 4v5h-5",
  },
];

const PASOS = [
  { n: "1", titulo: "Descargá Barra", texto: "Son dos archivos: el servidor que guarda tus datos y la aplicación del local." },
  { n: "2", titulo: "Cargá tus productos", texto: "Nombre, precio y stock. Las mesas se agregan desde Admin en un minuto." },
  { n: "3", titulo: "Empezá a vender", texto: "Caja, mesas y cocina funcionan juntas desde el primer pedido." },
];

const PANTALLAS = [
  { clave: "vender", nombre: "Caja", img: "/img/vender.png", texto: "Armá el pedido tocando los productos." },
  { clave: "mesas", nombre: "Mesas", img: "/img/mesas.png", texto: "Ocupadas y libres de un vistazo." },
  { clave: "cocina", nombre: "Cocina", img: "/img/cocina.png", texto: "Cada pedido, en el orden en que llegó." },
  { clave: "admin", nombre: "Admin", img: "/img/admin.png", texto: "Productos, stock y precios bajo control." },
];

const PREGUNTAS = [
  {
    p: "¿Necesito internet para usar Barra?",
    r: "No para vender: tus datos viven en tu computadora. Internet se usa para buscar actualizaciones y enviar los emails de alertas y resumen.",
  },
  {
    p: "¿En qué computadoras funciona?",
    r: "El servidor está pensado para Windows de 64 bits y la aplicación necesita Java 17 o superior. La página de descarga te guía paso a paso.",
  },
  {
    p: "¿Cómo se actualiza?",
    r: "La aplicación revisa sola si hay una versión nueva. Si la hay, aparece un aviso en el menú lateral y la instalás con un clic. Antes de instalar verifica que los archivos sean los originales.",
  },
  {
    p: "¿Qué pasa con mis datos al actualizar?",
    r: "Se conservan: los datos quedan en tu carpeta de Barra y la actualización solo reemplaza los programas.",
  },
  {
    p: "¿Cuánto cuesta?",
    r: "Mirá los planes más abajo. La licencia se compra online y te llega por email; si la perdés, la recuperás desde la web.",
  },
];

function Icono({ d }) {
  return (
    <svg
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth="1.8"
      strokeLinecap="round"
      strokeLinejoin="round"
      className="h-5 w-5"
      aria-hidden="true"
    >
      <path d={d} />
    </svg>
  );
}

function Ventana({ src, alt }) {
  return (
    <div className="overflow-hidden rounded-xl border border-white/10 bg-[#16171D] shadow-2xl shadow-black/40">
      <div className="flex items-center gap-1.5 border-b border-white/10 px-4 py-2.5">
        <span className="h-2.5 w-2.5 rounded-full bg-white/20" />
        <span className="h-2.5 w-2.5 rounded-full bg-white/20" />
        <span className="h-2.5 w-2.5 rounded-full bg-white/20" />
        <span className="ml-3 text-xs text-white/40">Barra</span>
      </div>
      <img src={src} alt={alt} className="block w-full bg-surface" loading="lazy" />
    </div>
  );
}

export default function Home() {
  const [planes, setPlanes] = useState([]);
  const [cargando, setCargando] = useState(true);
  const [error, setError] = useState(null);
  const [pantalla, setPantalla] = useState(PANTALLAS[0].clave);
  const actual = PANTALLAS.find((p) => p.clave === pantalla);

  useEffect(() => {
    api
      .listarPlanes()
      .then(setPlanes)
      .catch((err) => setError(err.message))
      .finally(() => setCargando(false));
  }, []);

  return (
    <div className="flex min-h-screen flex-col">
      <Header oscuro />

      <main className="flex-1">
        {/* Portada */}
        <section className="relative overflow-hidden bg-primary text-white">
          <div
            aria-hidden="true"
            className="pointer-events-none absolute -top-40 left-1/2 h-[520px] w-[820px] -translate-x-1/2 rounded-full bg-brand/25 blur-[120px]"
          />
          <div className="relative mx-auto max-w-6xl px-6 pb-20 pt-20 text-center sm:pt-24">
            <span className="inline-flex items-center gap-2 rounded-full border border-white/15 bg-white/5 px-3.5 py-1 text-xs font-medium text-white/80">
              <span className="h-1.5 w-1.5 rounded-full bg-brand" />
              Para rotiserías, dietéticas y cafés
            </span>
            <h1 className="mx-auto mt-6 max-w-3xl text-4xl font-bold leading-tight tracking-tight sm:text-6xl">
              Tu local, <span className="text-brand">ordenado</span> de la caja a la cocina
            </h1>
            <p className="mx-auto mt-6 max-w-2xl text-lg text-white/70">
              Barra junta pedidos, mesas, stock y ventas en un solo lugar. Sin planillas, sin papelitos
              y con avisos cuando algo se está terminando.
            </p>
            <div className="mt-9 flex flex-col items-center justify-center gap-3 sm:flex-row">
              <Link
                to="/descargar"
                className="rounded-md bg-brand px-7 py-3 text-sm font-semibold text-primary transition-colors hover:bg-[#f48f50]"
              >
                Descargar Barra
              </Link>
              <a
                href="#funciones"
                className="rounded-md border border-white/20 px-7 py-3 text-sm font-semibold text-white transition-colors hover:bg-white/10"
              >
                Ver cómo funciona
              </a>
            </div>
            <p className="mt-4 text-xs text-white/50">Windows · Se actualiza sola · Tus datos quedan en tu computadora</p>

            <div className="mx-auto mt-14 max-w-4xl">
              <Ventana src="/img/vender.png" alt="Pantalla de caja de Barra con un pedido armado" />
            </div>
          </div>
        </section>

        {/* Funciones */}
        <section id="funciones" className="mx-auto max-w-6xl scroll-mt-20 px-6 py-24">
          <div className="mx-auto max-w-2xl text-center">
            <p className="text-sm font-semibold uppercase tracking-wider text-cta">Todo en uno</p>
            <h2 className="mt-3 text-3xl font-bold text-primary sm:text-4xl">
              Lo que necesitás para atender, nada más
            </h2>
          </div>
          <div className="mt-14 grid grid-cols-1 gap-5 sm:grid-cols-2 lg:grid-cols-3">
            {FUNCIONES.map((f) => (
              <div key={f.titulo} className="rounded-xl border border-border bg-white p-6">
                <div className="flex h-10 w-10 items-center justify-center rounded-lg bg-brand/15 text-cta">
                  <Icono d={f.icono} />
                </div>
                <h3 className="mt-4 text-lg font-bold text-primary">{f.titulo}</h3>
                <p className="mt-2 text-sm leading-relaxed text-muted">{f.texto}</p>
              </div>
            ))}
          </div>
        </section>

        {/* Pantallas */}
        <section className="border-y border-border bg-white py-24">
          <div className="mx-auto max-w-6xl px-6">
            <div className="mx-auto max-w-2xl text-center">
              <p className="text-sm font-semibold uppercase tracking-wider text-cta">Así se ve</p>
              <h2 className="mt-3 text-3xl font-bold text-primary sm:text-4xl">Pensado para usar con apuro</h2>
            </div>
            <div className="mt-10 flex flex-wrap justify-center gap-2" role="tablist">
              {PANTALLAS.map((p) => (
                <button
                  key={p.clave}
                  type="button"
                  role="tab"
                  aria-selected={pantalla === p.clave}
                  onClick={() => setPantalla(p.clave)}
                  className={`cursor-pointer rounded-md px-5 py-2 text-sm font-semibold transition-colors ${
                    pantalla === p.clave ? "bg-primary text-white" : "bg-surface text-secondary hover:bg-border"
                  }`}
                >
                  {p.nombre}
                </button>
              ))}
            </div>
            <p className="mt-4 text-center text-sm text-muted">{actual.texto}</p>
            <div className="mx-auto mt-8 max-w-4xl">
              <Ventana src={actual.img} alt={`Pantalla ${actual.nombre} de Barra`} />
            </div>
          </div>
        </section>

        {/* Pasos */}
        <section className="mx-auto max-w-6xl px-6 py-24">
          <div className="mx-auto max-w-2xl text-center">
            <p className="text-sm font-semibold uppercase tracking-wider text-cta">Empezar es simple</p>
            <h2 className="mt-3 text-3xl font-bold text-primary sm:text-4xl">De la descarga a la primera venta</h2>
          </div>
          <ol className="mt-14 grid grid-cols-1 gap-6 md:grid-cols-3">
            {PASOS.map((p) => (
              <li key={p.n} className="relative rounded-xl border border-border bg-white p-6">
                <span className="flex h-9 w-9 items-center justify-center rounded-full bg-primary text-sm font-bold text-white">
                  {p.n}
                </span>
                <h3 className="mt-4 text-lg font-bold text-primary">{p.titulo}</h3>
                <p className="mt-2 text-sm leading-relaxed text-muted">{p.texto}</p>
              </li>
            ))}
          </ol>
        </section>

        {/* Planes */}
        <section id="planes" className="scroll-mt-20 border-t border-border bg-white py-24">
          <div className="mx-auto max-w-5xl px-6">
            <div className="mx-auto max-w-2xl text-center">
              <p className="text-sm font-semibold uppercase tracking-wider text-cta">Planes</p>
              <h2 className="mt-3 text-3xl font-bold text-primary sm:text-4xl">Elegí cómo usar Barra</h2>
            </div>

            {cargando && <p className="mt-10 text-center text-muted">Cargando planes…</p>}
            {error && <p className="mt-10 text-center text-danger">No se pudieron cargar los planes: {error}</p>}

            {!cargando && !error && (
              <div className="mt-12 grid grid-cols-1 gap-6 sm:grid-cols-3">
                {planes.map((plan) => (
                  <PlanCard key={plan.id} plan={plan} />
                ))}
              </div>
            )}
          </div>
        </section>

        {/* Preguntas */}
        <section className="mx-auto max-w-3xl px-6 py-24">
          <h2 className="text-center text-3xl font-bold text-primary sm:text-4xl">Preguntas frecuentes</h2>
          <div className="mt-10 divide-y divide-border rounded-xl border border-border bg-white">
            {PREGUNTAS.map((q) => (
              <details key={q.p} className="group px-6 py-5">
                <summary className="flex cursor-pointer list-none items-center justify-between gap-4 font-semibold text-primary">
                  {q.p}
                  <span className="text-xl text-cta transition-transform group-open:rotate-45" aria-hidden="true">
                    +
                  </span>
                </summary>
                <p className="mt-3 text-sm leading-relaxed text-muted">{q.r}</p>
              </details>
            ))}
          </div>
        </section>

        {/* Cierre */}
        <section className="bg-primary px-6 py-20 text-center text-white">
          <h2 className="text-3xl font-bold sm:text-4xl">Probá Barra en tu local hoy</h2>
          <p className="mx-auto mt-4 max-w-xl text-white/70">
            Descargala, cargá tus productos y atendé el próximo pedido con todo en orden.
          </p>
          <Link
            to="/descargar"
            className="mt-8 inline-block rounded-md bg-brand px-8 py-3 text-sm font-semibold text-primary transition-colors hover:bg-[#f48f50]"
          >
            Ir a la descarga
          </Link>
        </section>
      </main>

      <Footer />
    </div>
  );
}
