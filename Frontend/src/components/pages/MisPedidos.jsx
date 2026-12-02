import React, { useCallback, useEffect, useState } from 'react';
import { Link, useLocation } from 'react-router-dom';
import { pedidosApi } from '../../api/pedidosApi';
import SeguimientoPedido from '../organisms/SeguimientoPedido';

// Cada cuánto se consulta de nuevo el estado de los pedidos.
const INTERVALO_MS = 15000;

// Página del cliente: sus pedidos con el seguimiento, actualizado automáticamente.
export default function MisPedidos() {
  const location = useLocation();
  const recienCreado = location.state?.recienCreado;
  const canal = location.state?.canal;
  const [pedidos, setPedidos] = useState([]);
  const [cargando, setCargando] = useState(true);
  const [error, setError] = useState('');
  const [actualizado, setActualizado] = useState(null);

  const cargar = useCallback(async () => {
    try {
      setPedidos(await pedidosApi.misPedidos());
      setError('');
      setActualizado(new Date());
    } catch (err) {
      setError(err.userMessage || 'No se pudieron cargar tus pedidos.');
    } finally {
      setCargando(false);
    }
  }, []);

  useEffect(() => {
    cargar();
    const id = setInterval(cargar, INTERVALO_MS);
    return () => clearInterval(id);
  }, [cargar]);

  const enCurso = pedidos.filter((p) => p.estado !== 'ENTREGADO' && p.estado !== 'CANCELADO');
  const terminados = pedidos.filter((p) => p.estado === 'ENTREGADO' || p.estado === 'CANCELADO');

  return (
    <main className="main-content pedidos-pagina">
      <div className="pedidos-titulo">
        <h2 className="section-title">Mis pedidos</h2>
        <p className="pedidos-actualizado" aria-live="polite">
          {actualizado ? `Actualizado a las ${actualizado.toLocaleTimeString('es-CL')} · se refresca cada 15 s` : ''}
          <button type="button" className="btn-link" onClick={cargar}>Actualizar ahora</button>
        </p>
      </div>

      {recienCreado && (
        <p className="aviso-ok" role="status">
          ¡Compra confirmada! Tu pedido #{recienCreado} ya está registrado
          {canal && <> (enviado por <strong>{canal === 'KAFKA' ? 'Kafka' : 'RabbitMQ'}</strong>)</>}
          : aquí puedes seguir cada paso del envío.        </p>
      )}
      {error && <p className="input-error" role="alert">{error}</p>}
      {cargando && <p>Cargando tus pedidos...</p>}

      {!cargando && pedidos.length === 0 && !error && (
        <div className="product-card">
          <h3>Todavía no tienes pedidos</h3>
          <p><Link to="/catalogo">Ve al catálogo</Link>, agrega productos al carro y cómpralos desde ahí.</p>
        </div>
      )}

      {enCurso.length > 0 && (
        <section>
          <h3 className="pedidos-grupo">En curso ({enCurso.length})</h3>
          {enCurso.map((p) => <SeguimientoPedido key={p.id} pedido={p} />)}
        </section>
      )}
      {terminados.length > 0 && (
        <section>
          <h3 className="pedidos-grupo">Anteriores ({terminados.length})</h3>
          {terminados.map((p) => <SeguimientoPedido key={p.id} pedido={p} />)}
        </section>
      )}
    </main>
  );
}
