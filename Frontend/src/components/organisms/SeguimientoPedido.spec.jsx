import React from 'react';
import { render, screen } from '@testing-library/react';
import '@testing-library/jest-dom';
import SeguimientoPedido from './SeguimientoPedido';

const pedidoBase = {
  id: 7,
  clienteNombre: 'Cliente Prueba',
  clienteEmail: 'cliente@duocuc.cl',
  direccionEnvio: 'Av. Siempre Viva 123, Santiago',
  estado: 'EN_CAMINO',
  estadoTexto: 'En camino',
  ubicacionActual: 'En reparto',
  total: 29990,
  fechaCreacion: '2026-11-20T15:00:00Z',
  fechaEstimadaEntrega: '2026-11-25',
  items: [{ productoId: 1, nombre: 'Control Pro', precioUnitario: 29990, cantidad: 1, subtotal: 29990 }],
  historial: [
    { estado: 'CONFIRMADO', estadoTexto: 'Pedido confirmado', descripcion: 'Recibimos tu pedido', ubicacion: 'Bodega', fecha: '2026-11-20T15:00:00Z' },
    { estado: 'EN_CAMINO', estadoTexto: 'En camino', descripcion: 'En camino', ubicacion: 'En reparto', fecha: '2026-11-22T15:00:00Z' },
  ],
};

describe('SeguimientoPedido', () => {
  test('marca el paso actual y muestra dónde está el pedido', () => {
    render(<SeguimientoPedido pedido={pedidoBase} />);
    expect(screen.getByText('Pedido #7')).toBeInTheDocument();
    const actual = screen.getByRole('listitem', { current: 'step' });
    expect(actual).toHaveTextContent('En camino');
    expect(screen.getAllByText('En reparto').length).toBeGreaterThan(0);
  });

  test('un pedido cancelado no muestra la línea de avance', () => {
    render(<SeguimientoPedido pedido={{ ...pedidoBase, estado: 'CANCELADO', estadoTexto: 'Cancelado' }} />);
    expect(screen.queryByLabelText('Avance del pedido')).not.toBeInTheDocument();
    expect(screen.getAllByText('Cancelado').length).toBeGreaterThan(0);
  });
});
