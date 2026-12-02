import React, { useMemo, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { pedidosApi } from '../../api/pedidosApi';
import { formatearPrecio } from '../../utils/formato';

function leerCarrito() {
  try {
    return JSON.parse(localStorage.getItem('products')) || [];
  } catch {
    return [];
  }
}

function guardarCarrito(productos) {
  try {
    localStorage.setItem('products', JSON.stringify(productos));
  } catch {
    // Si el navegador no deja guardar, el carrito igual funciona en esta pestaña.
  }
}

// Agrupa los productos repetidos del carrito en una línea con su cantidad.
function agrupar(productos) {
  const mapa = new Map();
  productos.forEach((p) => {
    const actual = mapa.get(p.code);
    if (actual) actual.cantidad += 1;
    else mapa.set(p.code, { ...p, cantidad: 1 });
  });
  return Array.from(mapa.values());
}

export default function Carrito() {
  const navigate = useNavigate();
  const [productos, setProductos] = useState(leerCarrito);
  const [direccion, setDireccion] = useState('');
  const [enviando, setEnviando] = useState(false);
  const [error, setError] = useState('');
  // Modo prueba de carga: no vacía el carro al comprar, para comprar muchas veces seguidas
  const [mantenerCarro, setMantenerCarro] = useState(false);
  // Último pedido creado y por qué broker salió (RABBITMQ o KAFKA)
  const [ultimoPedido, setUltimoPedido] = useState(null);

  const lineas = useMemo(() => agrupar(productos), [productos]);
  const totalEstimado = lineas.reduce((suma, l) => suma + (Number(l.precio) || 0) * l.cantidad, 0);

  const actualizar = (nuevos) => {
    setProductos(nuevos);
    guardarCarrito(nuevos);
  };

  const sumar = (linea) => {
    const copia = { ...linea };
    delete copia.cantidad;
    actualizar([...productos, copia]);
  };

  const restar = (linea) => {
    const indice = productos.findIndex((p) => p.code === linea.code);
    if (indice === -1) return;
    actualizar(productos.filter((_, i) => i !== indice));
  };

  const quitar = (linea) => actualizar(productos.filter((p) => p.code !== linea.code));

  const vaciar = () => {
    localStorage.removeItem('products');
    setProductos([]);
  };

  const comprar = async (e) => {
    e.preventDefault();
    setError('');
    setEnviando(true);
    try {
      const items = lineas.map((l) => ({ productoId: Number(l.code), cantidad: l.cantidad }));
      // El backend responde { pedido, canal }: canal dice si salió por RabbitMQ o Kafka
      const { pedido, canal } = await pedidosApi.crear(items, direccion.trim());
      if (mantenerCarro) {
        // Se queda en el carro para volver a comprar al tiro
        setUltimoPedido({ id: pedido.id, canal });
      } else {
        vaciar();
        navigate('/mis-pedidos', { state: { recienCreado: pedido.id, canal } });
      }
    } catch (err) {
      setError(err.userMessage || 'No se pudo confirmar la compra.');
    } finally {
      setEnviando(false);
    }
  };

  return (
    <main className="main-content">
      <h2 className="section-title">Tu Carrito</h2>
      {lineas.length === 0 ? (
        <div className="product-card">
          <h3>No has agregado nada al carrito</h3>
        </div>
      ) : (
        <div className="carrito">
          <ul className="carrito-lista">
            {lineas.map((l) => (
              <li key={l.code} className="carrito-linea">
                {l.image && <img src={l.image} alt="" className="carrito-img" />}
                <div className="carrito-info">
                  <strong>{l.name}</strong>
                  <span>${l.precio !== undefined ? formatearPrecio(l.precio) : l.price} c/u</span>
                </div>
                <div className="carrito-cantidad" aria-label={`Cantidad de ${l.name}`}>
                  <button type="button" onClick={() => restar(l)} aria-label="Quitar uno">−</button>
                  <span>{l.cantidad}</span>
                  <button type="button" onClick={() => sumar(l)} aria-label="Agregar uno">+</button>
                </div>
                <button type="button" className="btn-link" onClick={() => quitar(l)}>Quitar</button>
              </li>
            ))}
          </ul>

          <form className="carrito-checkout" onSubmit={comprar}>
            <h3>Confirmar compra</h3>
            {totalEstimado > 0 && (
              <p className="carrito-total">
                Total estimado <strong>${formatearPrecio(totalEstimado)}</strong>
              </p>
            )}
            <label htmlFor="direccion-envio">Dirección de envío</label>
            <input
              id="direccion-envio"
              type="text"
              value={direccion}
              onChange={(e) => setDireccion(e.target.value)}
              placeholder="Calle, número, comuna"
              required
            />
            <label className="check-carga">
              <input
                type="checkbox"
                checked={mantenerCarro}
                onChange={(e) => setMantenerCarro(e.target.checked)}
              />
              Mantener el carro después de comprar (prueba de carga)
            </label>
            {ultimoPedido && (
              <p className="aviso-ok" role="status">
                Pedido #{ultimoPedido.id} enviado por{' '}
                <strong>{ultimoPedido.canal === 'KAFKA' ? 'Kafka' : 'RabbitMQ'}</strong>
              </p>
            )}  
            {error && <p className="input-error" role="alert">{error}</p>}
            <button type="submit" disabled={enviando}>
              {enviando ? 'Confirmando...' : 'Comprar'}
            </button>
            <button type="button" className="btn btn-eliminar" onClick={vaciar} disabled={enviando}>
              Vaciar carrito
            </button>
            <small>El precio final y el stock los confirma la tienda al comprar.</small>
          </form>
        </div>
      )}
    </main>
  );
}
