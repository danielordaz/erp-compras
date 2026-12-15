export function mostrarMensaje(elemento, texto, tipo = 'error') {
  if (!elemento) return;
  elemento.textContent = texto;
  elemento.className = `alert alert-${tipo}`;
}

export function ocultarMensaje(elemento) {
  if (!elemento) return;
  elemento.textContent = '';
  elemento.className = 'alert hidden';
}

export function escapeHtml(valor) {
  return String(valor ?? '').replace(/[&<>"']/g, (caracter) => {
    switch (caracter) {
      case '&': return '&amp;';
      case '<': return '&lt;';
      case '>': return '&gt;';
      case '"': return '&quot;';
      case "'": return '&#39;';
      default: return caracter;
    }
  });
}

export function formatearEuros(valor) {
  if (valor === null || valor === undefined || valor === '') return '—';
  return new Intl.NumberFormat('es-ES', {
    style: 'currency',
    currency: 'EUR',
    minimumFractionDigits: 2
  }).format(Number(valor));
}

export function obtenerParametro(nombre) {
  return new URLSearchParams(window.location.search).get(nombre);
}

const ESTADOS_PEDIDO = {
  BORRADOR: 'Borrador',
  PENDIENTE_APROBACION: 'Pendiente de aprobación',
  APROBADO: 'Aprobado',
  ENVIADO: 'Enviado',
  RECIBIDO: 'Recibido',
  CANCELADO: 'Cancelado'
};

export function badgeEstadoPedido(estado) {
  const texto = ESTADOS_PEDIDO[estado] || estado;
  return `<span class="badge badge-estado badge-${String(estado).toLowerCase()}">${escapeHtml(texto)}</span>`;
}

export function formatearFecha(valor) {
  if (!valor) return '—';
  const [anio, mes, dia] = String(valor).split('-');
  return `${dia}/${mes}/${anio}`;
}

/** Id del empleado que usa la pantalla (aprobador), recordado en el navegador. */
const CLAVE_EMPLEADO = 'compras.empleadoId';

export function leerEmpleadoGuardado() {
  return window.localStorage.getItem(CLAVE_EMPLEADO) || '';
}

export function guardarEmpleado(id) {
  window.localStorage.setItem(CLAVE_EMPLEADO, id);
}
