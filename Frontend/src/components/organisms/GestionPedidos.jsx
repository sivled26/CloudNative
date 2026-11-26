import React, { useCallback, useEffect, useState } from 'react';
import { pedidosApi, siguientesEstados, TEXTO_ESTADO } from '../../api/pedidosApi';
import SeguimientoPedido from './SeguimientoPedido';

const FILTROS = ['TODOS', 'CONFIRMADO', 'EN_PREPARACION', 'ENVIADO', 'EN_CAMINO', 'ENTREGADO', 'CANCELADO'];

// Formulario para avanzar el estado de un pedido (solo ADMIN).
function CambiarEstado({ pedido, onCambiado }) {
  const opciones = siguientesEstados(pedido.estado);
  const [estado, setEstado] = useState(opciones[0] ?? '');
  const [ubicacion, setUbicacion] = useState('');
  const [nota, setNota] = useState('');
  const [enviando, setEnviando] = useState(false);
  const [error, setError] = useState('');

  if (opciones.length === 0) return null;

  const guardar = async (e) => {
    e.preventDefault();
    setEnviando(true);
    setError('');
    try {
      await pedidosApi.cambiarEstado(pedido.id, estado, ubicacion.trim(), nota.trim());
      setUbicacion('');
      setNota('');
      onCambiado();
    } catch (err) {
      setError(err.userMessage || 'No se pudo actualizar el pedido.');
    } finally {
      setEnviando(false);
    }
  };

  return (
    <form className="cambiar-estado" onSubmit={guardar}>
      <label htmlFor={`estado-${pedido.id}`}>Pasar a</label>
      <select id={`estado-${pedido.id}`} value={estado} onChange={(e) => setEstado(e.target.value)}>
        {opciones.map((o) => <option key={o} value={o}>{TEXTO_ESTADO[o]}</option>)}
      </select>
      <input
        id={`ubicacion-${pedido.id}`}
        type="text"
        value={ubicacion}
        onChange={(e) => setUbicacion(e.target.value)}
        placeholder="Ubicación (opcional)"
        aria-label="Ubicación"
      />
      <input
        id={`nota-${pedido.id}`}
        type="text"
        value={nota}
        onChange={(e) => setNota(e.target.value)}
        placeholder="Nota para el cliente (opcional)"
        aria-label="Nota"
      />
      <button type="submit" disabled={enviando}>{enviando ? 'Guardando...' : 'Actualizar'}</button>
      {error && <p className="input-error" role="alert">{error}</p>}
    </form>
  );
}

// Lista de todos los pedidos con su seguimiento. El admin puede cambiar el estado;
// con soloLectura (supervisor) solo se ven.
export default function GestionPedidos({ soloLectura = false }) {
  const [pedidos, setPedidos] = useState([]);
  const [filtro, setFiltro] = useState('TODOS');
  const [cargando, setCargando] = useState(true);
  const [error, setError] = useState('');

  const cargar = useCallback(async () => {
    try {
      setPedidos(await pedidosApi.listarTodos());
      setError('');
    } catch (err) {
      setError(err.userMessage || 'No se pudieron cargar los pedidos.');
    } finally {
      setCargando(false);
    }
  }, []);

  useEffect(() => {
    cargar();
  }, [cargar]);

  const visibles = filtro === 'TODOS' ? pedidos : pedidos.filter((p) => p.estado === filtro);
  const cuenta = (f) => (f === 'TODOS' ? pedidos.length : pedidos.filter((p) => p.estado === f).length);

  return (
    <div className="gestion-pedidos">
      <div className="filtros" role="group" aria-label="Filtrar por estado">
        {FILTROS.map((f) => (
          <button
            key={f}
            type="button"
            className={f === filtro ? 'filtro activo' : 'filtro'}
            aria-pressed={f === filtro}
            onClick={() => setFiltro(f)}
          >
            {f === 'TODOS' ? 'Todos' : TEXTO_ESTADO[f]} ({cuenta(f)})
          </button>
        ))}
        <button type="button" className="btn-link" onClick={cargar}>Actualizar</button>
      </div>

      {error && <p className="input-error" role="alert">{error}</p>}
      {cargando && <p>Cargando pedidos...</p>}
      {!cargando && visibles.length === 0 && <p className="texto-suave">No hay pedidos en este estado.</p>}

      {visibles.map((p) => (
        <div key={p.id} className="pedido-admin">
          <SeguimientoPedido pedido={p} mostrarCliente />
          {!soloLectura && <CambiarEstado key={p.estado} pedido={p} onCambiado={cargar} />}
        </div>
      ))}
    </div>
  );
}
