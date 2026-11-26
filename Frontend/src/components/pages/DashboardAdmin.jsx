import React, { useState } from 'react';
import AgregarProductos from '../organisms/AgregarProductos';
import ListaProductos from '../organisms/ListaProductos';
import EditarProductos from '../organisms/EditarProductos';
import ResumenVentas from '../organisms/ResumenVentas';
import GestionPedidos from '../organisms/GestionPedidos';
import { productosApi } from '../../api/productosApi';

const PESTANAS = [
  { id: 'resumen', texto: 'Resumen' },
  { id: 'pedidos', texto: 'Pedidos' },
  { id: 'productos', texto: 'Productos y stock' },
];

// El acceso a esta página lo controla <ProtectedRoute roles={['ADMIN']}> en App.jsx.
export default function DashboardAdmin() {
  const [pestana, setPestana] = useState('resumen');
  const [refresh, setRefresh] = useState(0);
  const [productoEditar, setProductoEditar] = useState(null);

  const recargar = () => setRefresh((r) => r + 1);

  const handleDelete = async (id) => {
    if (!window.confirm('¿Eliminar este producto?')) return;
    try {
      await productosApi.eliminar(id);
      alert('Producto eliminado');
      recargar();
    } catch (error) {
      console.error(error);
      alert(error.userMessage || 'Error al eliminar producto');
    }
  };

  return (
    <div className="dashboard">
      <h2>Panel de Administración</h2>

      <div className="pestanas" role="tablist" aria-label="Secciones del panel">
        {PESTANAS.map((p) => (
          <button
            key={p.id}
            type="button"
            role="tab"
            id={`tab-${p.id}`}
            aria-selected={pestana === p.id}
            aria-controls={`panel-${p.id}`}
            className={pestana === p.id ? 'pestana activa' : 'pestana'}
            onClick={() => setPestana(p.id)}
          >
            {p.texto}
          </button>
        ))}
      </div>

      <section role="tabpanel" id={`panel-${pestana}`} aria-labelledby={`tab-${pestana}`}>
        {pestana === 'resumen' && <ResumenVentas />}

        {pestana === 'pedidos' && <GestionPedidos />}

        {pestana === 'productos' && (
          <>
            <div className="admin-form">
              <h3>Agregar Producto</h3>
              <AgregarProductos onSuccess={recargar} />
            </div>

            <ListaProductos key={refresh} onEdit={setProductoEditar} onDelete={handleDelete} />

            {productoEditar && (
              <EditarProductos
                producto={productoEditar}
                onClose={() => setProductoEditar(null)}
                onSuccess={recargar}
              />
            )}
          </>
        )}
      </section>
    </div>
  );
}
