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
