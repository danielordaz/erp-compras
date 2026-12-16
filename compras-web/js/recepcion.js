import { enviarPedido, listarPedidos, obtenerPedido, recibirPedido } from './api.js';
import { escapeHtml, formatearEuros, formatearFecha, mostrarMensaje } from './ui.js';

const mensaje = document.getElementById('mensaje');
const aprobadosBody = document.getElementById('aprobados-body');
const enviadosBody = document.getElementById('enviados-body');
const panel = document.getElementById('panel-recepcion');
const lineasBody = document.getElementById('lineas-body');
const formRecepcion = document.getElementById('form-recepcion');

let pedidoAbierto = null;

async function cargar() {
  try {
    const [aprobados, enviados] = await Promise.all([
      listarPedidos({ estado: 'APROBADO' }),
      listarPedidos({ estado: 'ENVIADO' })
    ]);
    renderAprobados(aprobados);
    renderEnviados(enviados);
  } catch (error) {
    aprobadosBody.innerHTML = '<tr><td colspan="5" class="empty">No se pudieron cargar los pedidos.</td></tr>';
    enviadosBody.innerHTML = '<tr><td colspan="5" class="empty">No se pudieron cargar los pedidos.</td></tr>';
    mostrarMensaje(mensaje, error.message);
  }
}

function renderAprobados(pedidos) {
  if (!pedidos.length) {
    aprobadosBody.innerHTML = '<tr><td colspan="5" class="empty">No hay pedidos aprobados sin enviar.</td></tr>';
    return;
  }
  aprobadosBody.innerHTML = pedidos.map((pedido) => `
    <tr>
      <td><strong>${escapeHtml(pedido.numero)}</strong></td>
      <td>${escapeHtml(pedido.proveedorNombre)}</td>
      <td>${formatearFecha(pedido.fechaEntregaPrevista)}</td>
      <td class="num">${formatearEuros(pedido.total)}</td>
      <td>
        <button class="btn btn-secondary btn-small" type="button"
                data-action="enviar" data-id="${pedido.id}" data-numero="${escapeHtml(pedido.numero)}">Marcar enviado</button>
      </td>
    </tr>`).join('');
}

function renderEnviados(pedidos) {
  if (!pedidos.length) {
    enviadosBody.innerHTML = '<tr><td colspan="5" class="empty">No hay mercancía pendiente de recibir.</td></tr>';
    return;
  }
  enviadosBody.innerHTML = pedidos.map((pedido) => {
    const pedidas = pedido.lineas.reduce((s, l) => s + l.cantidad, 0);
    const recibidas = pedido.lineas.reduce((s, l) => s + l.cantidadRecibida, 0);
    const parcial = recibidas > 0 ? ' <span class="badge badge-preferred">Parcial</span>' : '';
    return `
      <tr>
        <td><strong>${escapeHtml(pedido.numero)}</strong></td>
        <td>${escapeHtml(pedido.proveedorNombre)}</td>
        <td>${formatearFecha(pedido.fechaEntregaPrevista)}</td>
        <td>${recibidas} / ${pedidas} uds.${parcial}</td>
        <td>
          <button class="btn btn-primary btn-small" type="button"
                  data-action="recepcionar" data-id="${pedido.id}">Recepcionar</button>
        </td>
      </tr>`;
  }).join('');
}

async function abrirRecepcion(id) {
  try {
    pedidoAbierto = await obtenerPedido(id);
  } catch (error) {
    mostrarMensaje(mensaje, error.message);
    return;
  }

  document.getElementById('recepcion-numero').textContent = pedidoAbierto.numero;
  document.getElementById('recepcion-proveedor').textContent =
    `${pedidoAbierto.proveedorNombre} · entrega prevista ${formatearFecha(pedidoAbierto.fechaEntregaPrevista)}`;

  lineasBody.innerHTML = pedidoAbierto.lineas.map((linea) => {
    const pendiente = linea.cantidad - linea.cantidadRecibida;
    return `
      <tr>
        <td>#${escapeHtml(linea.productoId)}</td>
        <td>${escapeHtml(linea.referenciaProveedor ?? '—')}</td>
        <td class="num">${linea.cantidad}</td>
        <td class="num">${linea.cantidadRecibida}</td>
        <td class="num"><strong>${pendiente}</strong></td>
        <td>
          <input type="number" min="0" max="${pendiente}" step="1" value="${pendiente}"
                 data-linea="${linea.id}" aria-label="Unidades recibidas de ${escapeHtml(linea.referenciaProveedor ?? linea.productoId)}"
                 ${pendiente === 0 ? 'disabled' : ''}>
        </td>
      </tr>`;
  }).join('');

  panel.classList.remove('hidden');
  panel.scrollIntoView({ behavior: 'smooth' });
}

function cerrarRecepcion() {
  pedidoAbierto = null;
  panel.classList.add('hidden');
}

document.getElementById('todo-pendiente').addEventListener('click', () => {
  lineasBody.querySelectorAll('input[data-linea]').forEach((input) => { input.value = input.max; });
});

document.getElementById('cerrar-recepcion').addEventListener('click', cerrarRecepcion);

formRecepcion.addEventListener('submit', async (event) => {
  event.preventDefault();
  if (!pedidoAbierto || !formRecepcion.reportValidity()) return;

  const lineas = [...lineasBody.querySelectorAll('input[data-linea]:not(:disabled)')]
    .map((input) => ({ lineaId: Number(input.dataset.linea), cantidad: Number(input.value) }));

  if (!lineas.some((linea) => linea.cantidad > 0)) {
    mostrarMensaje(mensaje, 'Indica al menos una unidad recibida.');
    return;
  }

  const boton = formRecepcion.querySelector('button[type="submit"]');
  boton.disabled = true;
  try {
    const pedido = await recibirPedido(pedidoAbierto.id, lineas);
    const texto = pedido.estado === 'RECIBIDO'
      ? `Pedido ${pedido.numero} recibido completo. Las entradas ya están en Inventario.`
      : `Recepción parcial de ${pedido.numero} registrada. Queda mercancía pendiente.`;
    mostrarMensaje(mensaje, texto, 'success');
    cerrarRecepcion();
    await cargar();
  } catch (error) {
    // Si Inventario cae a mitad, las líneas ya enviadas quedan recibidas: recargamos para verlo.
    mostrarMensaje(mensaje, error.message);
    await cargar();
    if (pedidoAbierto) await abrirRecepcion(pedidoAbierto.id);
  } finally {
    boton.disabled = false;
  }
});

document.addEventListener('click', async (event) => {
  const boton = event.target.closest('button[data-action]');
  if (!boton) return;

  if (boton.dataset.action === 'recepcionar') {
    abrirRecepcion(boton.dataset.id);
    return;
  }

  if (boton.dataset.action === 'enviar') {
    if (!window.confirm(`¿Marcar el pedido ${boton.dataset.numero} como enviado al proveedor?`)) return;
    boton.disabled = true;
    try {
      await enviarPedido(boton.dataset.id);
      mostrarMensaje(mensaje, `Pedido ${boton.dataset.numero} enviado al proveedor.`, 'success');
      await cargar();
    } catch (error) {
      boton.disabled = false;
      mostrarMensaje(mensaje, error.message);
    }
  }
});

cargar();
