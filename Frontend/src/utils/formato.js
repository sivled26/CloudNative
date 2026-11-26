// Formatea un precio en pesos chilenos sin romper si viene null o como texto.
export function formatearPrecio(precio) {
  const numero = Number(precio);
  if (precio === null || precio === undefined || Number.isNaN(numero)) return '-';
  return numero.toLocaleString('es-CL');
}

// "2026-11-26T17:05:00Z" -> "26-11-2026 14:05" (hora de Chile del navegador).
export function formatearFechaHora(iso) {
  if (!iso) return '-';
  const fecha = new Date(iso);
  if (Number.isNaN(fecha.getTime())) return '-';
  return fecha.toLocaleString('es-CL', {
    day: '2-digit', month: '2-digit', year: 'numeric', hour: '2-digit', minute: '2-digit',
  });
}

// "2026-12-01" -> "lunes 1 de diciembre". Se arma la fecha a mediodía para que no cambie de día por la zona horaria.
export function formatearFecha(isoDia) {
  if (!isoDia) return '-';
  const fecha = new Date(`${isoDia}T12:00:00`);
  if (Number.isNaN(fecha.getTime())) return '-';
  return fecha.toLocaleDateString('es-CL', { weekday: 'long', day: 'numeric', month: 'long' });
}
