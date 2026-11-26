import React from 'react'

function addToCart(product){
  const products = JSON.parse(localStorage.getItem('products')) || []

  products.push(product)
  localStorage.setItem('products',JSON.stringify(products))
}

export default function Producto(props) {
  const { image, name, price, description, category, stock } = props
  // stock undefined = dato no disponible (no se bloquea la compra); 0 = agotado.
  const agotado = stock !== undefined && stock !== null && Number(stock) <= 0
  return (
    <div className="producto">
        <a href="/resena">
            <div className="productolink">
                <div className="imagenProducto" style={{backgroundImage: `url(${image})`}}></div>
                <div className="prod">
                    <p className="nombreprod">{name}</p>
                </div>
            </div>
        </a>
        <p className="precio">${price}</p>
        <p className="categoria">Categoría<br/>{category}</p>
        <p className="descripcion">{description}</p>
        {stock !== undefined && stock !== null && (
          <p className={agotado ? 'stock agotado' : 'stock'}>
            {agotado ? 'Agotado' : `${stock} disponibles`}
          </p>
        )}
        <button type="button" className="agregar" onClick={()=>addToCart(props)} disabled={agotado}>
          {agotado ? 'Sin stock' : 'Agregar al carro'}
        </button>
    </div>
  )
}
