import React, { useCallback, useEffect, useState } from 'react';
import { pedidosApi, TEXTO_ESTADO } from '../../api/pedidosApi';
import { formatearPrecio } from '../../utils/formato';

// Métricas de ventas para el administrador (y el supervisor): datos de GET /api/pedidos/resumen.
export default function ResumenVentas() {
  const [resumen, setResumen] = useState(null);
  const [error, setError] = useState('');

  const cargar = useCallback(async () => {
    try {
      setResumen(await pedidosApi.resumen());
      setError('');
    } catch (err) {
      setError(err.userMessage || 'No se pudo cargar el resumen.');
    }
  }, []);

  useEffect(() => {
    cargar();
  }, [cargar]);

  if (error) return <p className="input-error" role="alert">{error}</p>;
  if (!resumen) return <p>Cargando resumen...</p>;

  const maxEstado = Math.max(1, ...Object.values(resumen.pedidosPorEstado));
  const maxVendido = Math.max(1, ...resumen.masVendidos.map((p) => p.unidades));

  return (
    <div className="resumen">
      <div className="kpis">
        <div className="kpi">
          <span className="kpi-label">Ventas totales</span>
          <strong className="kpi-valor">${formatearPrecio(resumen.ventasTotales)}</strong>
          <small>Sin contar cancelados</small>
        </div>
        <div className="kpi">
          <span className="kpi-label">Pedidos</span>
          <strong className="kpi-valor">{resumen.totalPedidos}</strong>
          <small>{resumen.pedidosEnCurso} en curso</small>
        </div>
        <div className="kpi">
          <span className="kpi-label">Unidades vendidas</span>
          <strong className="kpi-valor">{resumen.unidadesVendidas}</strong>
        </div>
        <div className="kpi">
          <span className="kpi-label">Ticket promedio</span>
          <strong className="kpi-valor">${formatearPrecio(resumen.ticketPromedio)}</strong>
        </div>
      </div>

      <div className="resumen-columnas">
        <section className="resumen-bloque">
          <h4>Pedidos por estado</h4>
          <ul className="barras">
            {Object.entries(resumen.pedidosPorEstado).map(([estado, cantidad]) => (
              <li key={estado}>
                <span className="barra-etiqueta">{TEXTO_ESTADO[estado] ?? estado}</span>
                <span className="barra-pista">
                  <span
                    className={`barra estado-${estado.toLowerCase()}`}
                    style={{ width: `${(cantidad / maxEstado) * 100}%` }}
                  />
                </span>
                <span className="barra-valor">{cantidad}</span>
              </li>
            ))}
          </ul>
        </section>

        <section className="resumen-bloque">
          <h4>Más vendidos</h4>
          {resumen.masVendidos.length === 0 ? (
            <p className="texto-suave">Aún no hay ventas.</p>
          ) : (
            <ul className="barras">
              {resumen.masVendidos.map((p) => (
                <li key={p.productoId}>
                  <span className="barra-etiqueta" title={p.nombre}>{p.nombre}</span>
                  <span className="barra-pista">
                    <span className="barra" style={{ width: `${(p.unidades / maxVendido) * 100}%` }} />
                  </span>
                  <span className="barra-valor">{p.unidades} u · ${formatearPrecio(p.ingresos)}</span>
                </li>
              ))}
            </ul>
          )}
        </section>

        <section className="resumen-bloque">
          <h4>Stock bajo (5 o menos)</h4>
          {resumen.stockBajo.length === 0 ? (
            <p className="texto-suave">Todos los productos tienen stock suficiente.</p>
          ) : (
            <ul className="stock-bajo">
              {resumen.stockBajo.map((p) => (
                <li key={p.productoId}>
                  <span>{p.nombre}</span>
                  <span className={p.stock === 0 ? 'estado-chip estado-cancelado' : 'estado-chip estado-en_preparacion'}>
                    {p.stock === 0 ? 'Agotado' : `${p.stock} u`}
                  </span>
                </li>
              ))}
            </ul>
          )}
        </section>
      </div>

      <button type="button" className="btn-link" onClick={cargar}>Actualizar métricas</button>
    </div>
  );
}
