import { API_BASE_URL } from './config.js';

async function request(path, options = {}) {
  const headers = {
    Accept: 'application/json',
    ...(options.body ? { 'Content-Type': 'application/json' } : {}),
    ...(options.headers || {})
  };

  const response = await fetch(`${API_BASE_URL}${path}`, { ...options, headers });

  if (!response.ok) {
    let payload = null;
    try {
      payload = await response.json();
    } catch {
      // La respuesta de error no era JSON.
    }

    const error = new Error(payload?.message || `Error HTTP ${response.status}`);
    error.status = response.status;
    throw error;
  }

  if (response.status === 204) {
    return null;
  }

  return response.json();
}

export function listarProveedores({ q = '', activo = '' } = {}) {
  const params = new URLSearchParams();
  if (q.trim()) params.set('q', q.trim());
  if (activo !== '' && activo != null) params.set('activo', activo);

  const query = params.toString();
  return request(`/proveedores${query ? `?${query}` : ''}`);
}

export function obtenerProveedor(id) {
  return request(`/proveedores/${id}`);
}

export function crearProveedor(proveedor) {
  return request('/proveedores', {
    method: 'POST',
    body: JSON.stringify(proveedor)
  });
}

export function actualizarProveedor(id, proveedor) {
  return request(`/proveedores/${id}`, {
    method: 'PUT',
    body: JSON.stringify(proveedor)
  });
}

export function darDeBajaProveedor(id) {
  return request(`/proveedores/${id}`, { method: 'DELETE' });
}

export function listarCatalogo(proveedorId) {
  return request(`/proveedores/${proveedorId}/catalogo`);
}

export function crearCatalogo(proveedorId, linea) {
  return request(`/proveedores/${proveedorId}/catalogo`, {
    method: 'POST',
    body: JSON.stringify(linea)
  });
}

export function actualizarCatalogo(catalogoId, linea) {
  return request(`/catalogo/${catalogoId}`, {
    method: 'PUT',
    body: JSON.stringify(linea)
  });
}

export function eliminarCatalogo(catalogoId) {
  return request(`/catalogo/${catalogoId}`, { method: 'DELETE' });
}

export function buscarCatalogoPorProducto(productoId) {
  return request(`/catalogo?productoId=${encodeURIComponent(productoId)}`);
}

// ---------------------------------------------------------------------------
// Paquete C: flujo de aprobación y recepción de pedidos de compra.

export function listarPedidos({ estado = '', proveedorId = '' } = {}) {
  const params = new URLSearchParams();
  if (estado) params.set('estado', estado);
  if (proveedorId) params.set('proveedorId', proveedorId);

  const query = params.toString();
  return request(`/pedidos-compra${query ? `?${query}` : ''}`);
}

export function obtenerPedido(id) {
  return request(`/pedidos-compra/${id}`);
}

function transicion(id, accion, cuerpo) {
  return request(`/pedidos-compra/${id}/${accion}`, {
    method: 'POST',
    ...(cuerpo ? { body: JSON.stringify(cuerpo) } : {})
  });
}

export function aprobarPedido(id, aprobadorId) {
  return transicion(id, 'aprobar', { aprobadorId: Number(aprobadorId) });
}

export function rechazarPedido(id, aprobadorId, motivo) {
  return transicion(id, 'rechazar', { aprobadorId: Number(aprobadorId), motivo });
}

export function enviarPedido(id) {
  return transicion(id, 'enviar');
}

/** lineas: [{ lineaId, cantidad }]; vacío o sin indicar = recibir todo lo pendiente. */
export function recibirPedido(id, lineas = []) {
  return transicion(id, 'recibir', { lineas });
}

export function obtenerEstadisticas() {
  return request('/estadisticas');
}

// ---------------------------------------------------------------- Paquete B

export function crearPedidoCompra(pedido) {
  return request('/pedidos-compra', {
    method: 'POST',
    body: JSON.stringify(pedido)
  });
}

export function actualizarPedidoCompra(id, pedido) {
  return request(`/pedidos-compra/${id}`, {
    method: 'PUT',
    body: JSON.stringify(pedido)
  });
}

export function obtenerPropuestaReposicion(proveedorId = '') {
  const query = proveedorId ? `?proveedorId=${encodeURIComponent(proveedorId)}` : '';
  return request(`/reposicion/propuesta${query}`);
}
