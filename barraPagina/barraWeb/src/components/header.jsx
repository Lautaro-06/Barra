import { Link } from "react-router-dom";
import Logo from "./Logo.jsx";

export default function Header({ oscuro = false }) {
  const base = oscuro
    ? "border-white/10 bg-primary/80 text-white"
    : "border-border bg-white/80 text-primary";
  const link = oscuro ? "text-white/70 hover:text-white" : "text-secondary hover:text-primary";

  return (
    <header className={`sticky top-0 z-20 border-b backdrop-blur ${base}`}>
      <div className="mx-auto flex max-w-6xl items-center justify-between px-6 py-3.5">
        <Link to="/" className="flex items-center gap-2.5 text-lg font-bold">
          <Logo />
          Barra
        </Link>
        <nav className={`flex items-center gap-4 text-sm font-medium sm:gap-7`}>
          <a href="/#funciones" className={`hidden sm:inline ${link}`}>
            Funciones
          </a>
          <a href="/#planes" className={`hidden sm:inline ${link}`}>
            Planes
          </a>
          <Link to="/recuperar-licencia" className={`hidden md:inline ${link}`}>
            Recuperar licencia
          </Link>
          <Link
            to="/descargar"
            className="rounded-md bg-brand px-4 py-2 font-semibold text-primary transition-colors hover:bg-[#f48f50]"
          >
            Descargar
          </Link>
        </nav>
      </div>
    </header>
  );
}
