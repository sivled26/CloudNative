import api from './AxiosConfig';

// Pedidos y seguimiento. El token va automático gracias al interceptor de AxiosConfig.
export const pedidosApi = {
  // Cliente
  crear: (items, direccionEnvio) =>
    api.post('/pedidos', { items, direccionEnvio }).then((res) => res.data),
  misPedidos: () => api.get('/pedidos/mios').then((res) => res.data),
  obtener: (id) => api.get(`/pedidos/${id}`).then((res) => res.data),

  // Administrador (y supervisor en solo lectura)
  listarTodos: () => api.get('/pedidos').then((res) => res.data),
  resumen: () => api.get('/pedidos/resumen').then((res) => res.data),
  cambiarEstado: (id, estado, ubicacion, nota) =>
    api.patch(`/pedidos/${id}/estado`, { estado, ubicacion, nota }).then((res) => res.data),
};

// Orden del seguimiento (CANCELADO queda fuera de la línea de avance).
export const PASOS_PEDIDO = [
  { estado: 'CONFIRMADO', texto: 'Confirmado' },
  { estado: 'EN_PREPARACION', texto: 'En preparación' },
  { estado: 'ENVIADO', texto: 'Enviado' },
  { estado: 'EN_CAMINO', texto: 'En camino' },
  { estado: 'ENTREGADO', texto: 'Entregado' },
];

export const TEXTO_ESTADO = {
  CONFIRMADO: 'Confirmado',
  EN_PREPARACION: 'En preparación',
  ENVIADO: 'Enviado',
  EN_CAMINO: 'En camino',
  ENTREGADO: 'Entregado',
  CANCELADO: 'Cancelado',
};

// Estados a los que el administrador puede mover un pedido desde su estado actual.
export function siguientesEstados(actual) {
  if (actual === 'ENTREGADO' || actual === 'CANCELADO') return [];
  const indice = PASOS_PEDIDO.findIndex((p) => p.estado === actual);
  const adelante = PASOS_PEDIDO.slice(indice + 1).map((p) => p.estado);
  const cancelable = actual === 'CONFIRMADO' || actual === 'EN_PREPARACION';
  return cancelable ? [...adelante, 'CANCELADO'] : adelante;
}
