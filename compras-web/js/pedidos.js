import { listarPedidos, listarProveedores } from './api.js';
import {
  badgeEstadoPedido,
  escapeHtml,
  formatearEuros,
  formatearFecha,
  mostrarMensaje,
  obtenerParametro
} from './ui.js';

const formFiltros = document.getElementById('filtros');
const selectEstado = document.getElementById('estado');
const selectProveedor = document.getElementById('proveedorId');
const tbody = document.getElementById('pedidos-body');
const mensaje = document.getElementById('mensaje');

async function cargarProveedores() {
  try {
    const proveedores = await listarProveedores();
    selectProveedor.insertAdjacentHTML('beforeend', proveedores.map((proveedor) => `
      <option value="${proveedor.id}">${escapeHtml(proveedor.razonSocial)}${proveedor.activo ? '' : ' (inactivo)'}</option>`).join(''));
  } catch (error) {
    mostrarMensaje(mensaje, error.message);
  }
}

async function cargarPedidos() {
  tbody.innerHTML = '<tr><td colspan="8" class="empty">Cargando pedidos...</td></tr>';

  try {
    const pedidos = await listarPedidos({
      estado: selectEstado.value,
      proveedorId: selectProveedor.value
    });
    renderPedidos(pedidos);
  } catch (error) {
    tbody.innerHTML = '<tr><td colspan="8" class="empty">No se pudieron cargar los pedidos.</td></tr>';
    mostrarMensaje(mensaje, error.message);
  }
}

function renderPedidos(pedidos) {
  if (!pedidos.length) {
    tbody.innerHTML = '<tr><td colspan="8" class="empty">No hay pedidos que coincidan con los filtros.</td></tr>';
    return;
  }

  tbody.innerHTML = pedidos.map((pedido) => {
    const accion = pedido.estado === 'BORRADOR' ? 'Editar' : 'Ver';
    return `
      <tr>
        <td><strong>${escapeHtml(pedido.numero)}</strong></td>
        <td>${formatearFecha(pedido.fecha)}</td>
        <td>${escapeHtml(pedido.proveedorNombre)}</td>
        <td>${pedido.lineas.length}</td>
        <td class="num">${formatearEuros(pedido.total)}</td>
        <td>${formatearFecha(pedido.fechaEntregaPrevista)}</td>
        <td>${badgeEstadoPedido(pedido.estado)}</td>
        <td>
          <a class="btn btn-secondary btn-small" href="pedido-form.html?id=${pedido.id}">${accion}</a>
        </td>
      </tr>`;
  }).join('');
}

formFiltros.addEventListener('submit', (event) => {
  event.preventDefault();
  cargarPedidos();
});

// Aviso que deja el formulario al guardar (pedidos.html?guardado=PC-2026-0001).
const guardado = obtenerParametro('guardado');
if (guardado) {
  mostrarMensaje(mensaje, `Pedido ${guardado} guardado en borrador.`, 'success');
}

cargarProveedores();
cargarPedidos();
