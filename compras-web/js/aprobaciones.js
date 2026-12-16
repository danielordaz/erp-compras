import { aprobarPedido, listarPedidos, rechazarPedido } from './api.js';
import {
  escapeHtml, formatearEuros, formatearFecha, guardarEmpleado, leerEmpleadoGuardado,
  mostrarMensaje, ocultarMensaje
} from './ui.js';

const tbody = document.getElementById('pedidos-body');
const mensaje = document.getElementById('mensaje');
const inputAprobador = document.getElementById('aprobador');
const dialogo = document.getElementById('dialogo-rechazo');
const formRechazo = document.getElementById('form-rechazo');

let pedidoARechazar = null;

async function cargarPendientes() {
  tbody.innerHTML = '<tr><td colspan="8" class="empty">Cargando pedidos...</td></tr>';
  try {
    const pedidos = await listarPedidos({ estado: 'PENDIENTE_APROBACION' });
    renderPedidos(pedidos);
  } catch (error) {
    tbody.innerHTML = '<tr><td colspan="8" class="empty">No se pudieron cargar los pedidos.</td></tr>';
    mostrarMensaje(mensaje, error.message);
  }
}

function renderPedidos(pedidos) {
  if (!pedidos.length) {
    tbody.innerHTML = '<tr><td colspan="8" class="empty">No hay pedidos pendientes de aprobar.</td></tr>';
    return;
  }

  tbody.innerHTML = pedidos.map((pedido) => {
    const quien = pedido.requiereDireccion
      ? '<span class="badge badge-inactive">Solo Dirección</span>'
      : '<span class="badge badge-active">Compras o Dirección</span>';
    const unidades = pedido.lineas.reduce((suma, linea) => suma + linea.cantidad, 0);

    return `
      <tr>
        <td><strong>${escapeHtml(pedido.numero)}</strong></td>
        <td>${formatearFecha(pedido.fecha)}</td>
        <td>${escapeHtml(pedido.proveedorNombre)}</td>
        <td>#${escapeHtml(pedido.solicitanteId)}</td>
        <td>${pedido.lineas.length} (${unidades} uds.)</td>
        <td class="num"><strong>${formatearEuros(pedido.total)}</strong></td>
        <td>${quien}</td>
        <td>
          <div class="actions">
            <button class="btn btn-primary btn-small" type="button"
                    data-action="aprobar" data-id="${pedido.id}" data-numero="${escapeHtml(pedido.numero)}">Aprobar</button>
            <button class="btn btn-danger btn-small" type="button"
                    data-action="rechazar" data-id="${pedido.id}" data-numero="${escapeHtml(pedido.numero)}">Rechazar</button>
          </div>
        </td>
      </tr>`;
  }).join('');
}

/** Devuelve el id del aprobador o null (y avisa) si no se ha indicado. */
function aprobadorActual() {
  const id = inputAprobador.value.trim();
  if (!id || Number(id) < 1) {
    mostrarMensaje(mensaje, 'Indica tu id de empleado antes de aprobar o rechazar.');
    inputAprobador.focus();
    return null;
  }
  guardarEmpleado(id);
  return id;
}

tbody.addEventListener('click', async (event) => {
  const boton = event.target.closest('button[data-action]');
  if (!boton) return;

  const aprobador = aprobadorActual();
  if (!aprobador) return;
  const { action, id, numero } = boton.dataset;

  if (action === 'rechazar') {
    pedidoARechazar = { id, numero, aprobador };
    document.getElementById('rechazo-numero').textContent = numero;
    formRechazo.reset();
    dialogo.showModal();
    return;
  }

  if (!window.confirm(`¿Aprobar el pedido ${numero}?`)) return;
  boton.disabled = true;
  try {
    await aprobarPedido(id, aprobador);
    mostrarMensaje(mensaje, `Pedido ${numero} aprobado. Ya se puede enviar al proveedor.`, 'success');
    await cargarPendientes();
  } catch (error) {
    boton.disabled = false;
    mostrarMensaje(mensaje, error.message);
  }
});

formRechazo.addEventListener('submit', async (event) => {
  event.preventDefault();
  const motivo = document.getElementById('motivo').value.trim();
  if (!motivo || !pedidoARechazar) return;

  const { id, numero, aprobador } = pedidoARechazar;
  try {
    await rechazarPedido(id, aprobador, motivo);
    dialogo.close();
    mostrarMensaje(mensaje, `Pedido ${numero} rechazado y devuelto a borrador.`, 'success');
    await cargarPendientes();
  } catch (error) {
    dialogo.close();
    mostrarMensaje(mensaje, error.message);
  }
});

document.getElementById('cancelar-rechazo').addEventListener('click', () => dialogo.close());

document.getElementById('form-aprobador').addEventListener('submit', (event) => {
  event.preventDefault();
  if (aprobadorActual()) {
    ocultarMensaje(mensaje);
    cargarPendientes();
  }
});

inputAprobador.value = leerEmpleadoGuardado();
cargarPendientes();
