import { Link } from "react-router-dom";
import Logo from "./Logo.jsx";

export default function Footer() {
  return (
    <footer className="border-t border-border bg-white">
      <div className="mx-auto flex max-w-6xl flex-col gap-6 px-6 py-10 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <div className="flex items-center gap-2.5 font-bold text-primary">
            <Logo className="h-6 w-6" />
            Barra
          </div>
          <p className="mt-2 text-sm text-muted">
            Sistema de gestión de pedidos para locales gastronómicos.
          </p>
        </div>
        <nav className="flex flex-wrap gap-x-6 gap-y-2 text-sm font-medium text-secondary">
          <Link to="/descargar" className="hover:text-primary">Descargar</Link>
          <a href="/#planes" className="hover:text-primary">Planes</a>
          <Link to="/recuperar-licencia" className="hover:text-primary">Recuperar licencia</Link>
          <a
            href="https://github.com/Lautaro-06/Barra/releases"
            target="_blank"
            rel="noreferrer"
            className="hover:text-primary"
          >
            Novedades
          </a>
        </nav>
      </div>
      <div className="border-t border-border py-4 text-center text-xs text-muted">
        © {new Date().getFullYear()} Barra · Programación sobre Redes, Grupo 1
      </div>
    </footer>
  );
}
