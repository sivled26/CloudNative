import React from 'react';
import { Link } from 'react-router-dom';
import { useAuth } from '../../auth/useAuth';

export default function Header() {
  const { isAuthenticated, isAdmin, isSupervisor, name, login, logout } = useAuth();

  // Texto del rol que se muestra bajo el nombre
  const rolTexto =
    [isAdmin && 'Admin', isSupervisor && 'Supervisor'].filter(Boolean).join(' · ') || 'Cliente';

  return (
    <header>
      <div id="logo">
        <Link to="/">
          <img src="/images/Level-Up.png" alt="Level-Up" />
        </Link>
      </div>

      <nav id="catalogonav">
        <Link to="/">Inicio</Link>
        <Link to="/catalogo">Catalogo</Link>
        <Link to="/aboutus">Nosotros</Link>
        <Link to="/blog">Blog</Link>
        <Link to="/carrito">Carro 🛒</Link>
      </nav>

      <div id="extra">
        <div className="extra-centro">
          {isAuthenticated && <Link to="/mis-pedidos">Mis pedidos</Link>}
          {isAuthenticated && isAdmin && <Link to="/admin">Admin</Link>}
          {isAuthenticated && isSupervisor && <Link to="/supervisor">Supervisor</Link>}
          {isAuthenticated && (
            <Link to="/perfil" className="usuario">
              <span>{name || 'Mi perfil'}</span>
              <small>{rolTexto}</small>
            </Link>
          )}
        </div>

        <div className="extra-derecha">
          {isAuthenticated ? (
            <button type="button" onClick={logout} className="logout-btn">
              Cerrar Sesión
            </button>
          ) : (
            <button type="button" onClick={login} className="logout-btn">
              Iniciar Sesión
            </button>
          )}
        </div>
      </div>
    </header>
  );
}