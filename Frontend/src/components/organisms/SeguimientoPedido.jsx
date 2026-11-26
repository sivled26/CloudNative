import React from 'react';
import { PASOS_PEDIDO } from '../../api/pedidosApi';
import { formatearFecha, formatearFechaHora, formatearPrecio } from '../../utils/formato';

// Seguimiento de un pedido: línea de estados, dónde está, cuándo llega y el historial.
// Lo usan el cliente (Mis pedidos) y el administrador (detalle del pedido).
export default function SeguimientoPedido({ pedido, mostrarCliente = false }) {
  const cancelado = pedido.estado === 'CANCELADO';
  const pasoActual = PASOS_PEDIDO.findIndex((p) => p.estado === pedido.estado);
  const ultimoAntesDeCancelar = cancelado
    ? Math.max(...pedido.historial
      .map((e) => PASOS_PEDIDO.findIndex((p) => p.estado === e.estado))
      .filter((i) => i >= 0), 0)
    : pasoActual;

  return (
    <article className={`pedido ${cancelado ? 'pedido-cancelado' : ''}`}>
      <header className="pedido-cabecera">
        <div>
          <h3>Pedido #{pedido.id}</h3>
          <small>Comprado el {formatearFechaHora(pedido.fechaCreacion)}</small>
          {mostrarCliente && (
            <small> · {pedido.clienteNombre} ({pedido.clienteEmail})</small>
          )}
        </div>
        <span className={`estado-chip estado-${pedido.estado.toLowerCase()}`}>{pedido.estadoTexto}</span>
      </header>

      {!cancelado && (
        <ol className="pasos" aria-label="Avance del pedido">
          {PASOS_PEDIDO.map((paso, i) => (
            <li
              key={paso.estado}
              className={i < pasoActual ? 'paso hecho' : i === pasoActual ? 'paso actual' : 'paso'}
              aria-current={i === pasoActual ? 'step' : undefined}
            >
              <span className="paso-punto" aria-hidden="true" />
              <span className="paso-texto">{paso.texto}</span>
            </li>
          ))}
        </ol>
      )}

      <dl className="pedido-datos">
        <div>
          <dt>{cancelado ? 'Estado' : 'Dónde está'}</dt>
          <dd>{pedido.ubicacionActual || '-'}</dd>
        </div>
        <div>
          <dt>{pedido.estado === 'ENTREGADO' ? 'Entregado' : 'Llega aprox.'}</dt>
          <dd>
            {cancelado
              ? `Cancelado tras "${PASOS_PEDIDO[ultimoAntesDeCancelar]?.texto ?? 'Confirmado'}"`
              : pedido.estado === 'ENTREGADO'
                ? formatearFechaHora(pedido.historial[pedido.historial.length - 1]?.fecha)
                : formatearFecha(pedido.fechaEstimadaEntrega)}
          </dd>
        </div>
        <div>
          <dt>Envío a</dt>
          <dd>{pedido.direccionEnvio}</dd>
        </div>
        <div>
          <dt>Total</dt>
          <dd>${formatearPrecio(pedido.total)}</dd>
        </div>
      </dl>

      <details className="pedido-detalle">
        <summary>Productos ({pedido.items.length}) e historial ({pedido.historial.length})</summary>
        <ul className="pedido-items">
          {pedido.items.map((i) => (
            <li key={i.productoId}>
              <span>{i.cantidad} × {i.nombre}</span>
              <span>${formatearPrecio(i.subtotal)}</span>
            </li>
          ))}
        </ul>
        <ol className="historial">
          {[...pedido.historial].reverse().map((e, i) => (
            <li key={`${e.fecha}-${i}`}>
              <time dateTime={e.fecha}>{formatearFechaHora(e.fecha)}</time>
              <strong>{e.estadoTexto}</strong>
              <span>{e.descripcion}{e.ubicacion ? ` · ${e.ubicacion}` : ''}</span>
            </li>
          ))}
        </ol>
      </details>
    </article>
  );
}
