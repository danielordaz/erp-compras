import {
  actualizarPedidoCompra,
  crearPedidoCompra,
  listarCatalogo,
  listarProveedores,
  obtenerPedido,
  obtenerPropuestaReposicion
} from './api.js';
import {
  badgeEstadoPedido,
  escapeHtml,
  formatearEuros,
  mostrarMensaje,
  obtenerParametro,
  ocultarMensaje
} from './ui.js';

// Nombres de los productos semilla de Inventario (4.6), solo para mostrarlos.
const PRODUCTOS_SEMILLA = {
  1: 'PORT-001 · Portátil 15"',
  2: 'MON-024 · Monitor 24"',
  3: 'TEC-010 · Teclado',
  4: 'RAT-005 · Ratón inalámbrico',
  5: 'PAP-A4 · Folios A4 500 h.',
  6: 'TON-HP · Tóner HP'
};
const CLAVE_SOLICITANTE = 'compras.ultimoSolicitante';

const pedidoId = obtenerParametro('id');

const form = document.getElementById('pedido-form');
const campos = document.getElementById('campos');
const titulo = document.getElementById('titulo');
const subtitulo = document.getElementById('subtitulo');
const mensaje = document.getElementById('mensaje');
const propuestaInfo = document.getElementById('propuesta-info');
const selectProveedor = document.getElementById('proveedorId');
const inputSolicitante = document.getElementById('solicitanteId');
const inputFecha = document.getElementById('fechaEntregaPrevista');
const lineasBody = document.getElementById('lineas-body');
const totalEl = document.getElementById('total');
const botonGuardar = document.getElementById('guardar');
const botonPropuesta = document.getElementById('cargar-propuesta');
const botonAnadir = document.getElementById('anadir-linea');

let catalogo = [];          // líneas de catálogo del proveedor elegido
let lineas = [];            // { productoId, cantidad, precioUnitario?, info? }
let soloLectura = false;
let proveedorActual = '';

// ------------------------------------------------------------------ carga

async function iniciar() {
  inputFecha.min = new Date().toISOString().slice(0, 10);

  try {
    const proveedores = await listarProveedores();

    if (pedidoId) {
      const pedido = await obtenerPedido(pedidoId);
      rellenarProveedores(proveedores, pedido.proveedorId);
      await mostrarPedido(pedido);
      return;
    }

    rellenarProveedores(proveedores);
    inputSolicitante.value = leerSolicitanteGuardado();
    renderLineas();

    if (obtenerParametro('propuesta')) {
      await cargarPropuesta();
    }
  } catch (error) {
    mostrarMensaje(mensaje, error.message);
  }
}

/** Solo proveedores activos, salvo el del pedido que se está viendo. */
function rellenarProveedores(proveedores, idSeleccionado = null) {
  const visibles = proveedores.filter((p) => p.activo || p.id === idSeleccionado);
  selectProveedor.insertAdjacentHTML('beforeend', visibles.map((p) => `
    <option value="${p.id}">${escapeHtml(p.razonSocial)}${p.activo ? '' : ' (inactivo)'}</option>`).join(''));
}

async function mostrarPedido(pedido) {
  titulo.innerHTML = `Pedido ${escapeHtml(pedido.numero)} ${badgeEstadoPedido(pedido.estado)}`;
  document.title = `${pedido.numero} · Compras`;

  selectProveedor.value = String(pedido.proveedorId);
  proveedorActual = selectProveedor.value;
  inputSolicitante.value = pedido.solicitanteId;
  inputFecha.value = pedido.fechaEntregaPrevista || '';

  catalogo = await listarCatalogo(pedido.proveedorId);
  lineas = pedido.lineas.map((linea) => ({
    productoId: String(linea.productoId),
    cantidad: linea.cantidad,
    precioUnitario: linea.precioUnitario
  }));

  if (pedido.estado !== 'BORRADOR') {
    soloLectura = true;
    campos.disabled = true;
    botonGuardar.classList.add('hidden');
    inputFecha.removeAttribute('min');
    subtitulo.textContent = 'Este pedido ya no está en borrador y no se puede modificar.';
  } else {
    subtitulo.textContent = 'Pedido en borrador: puedes cambiar proveedor, solicitante y líneas.';
    botonGuardar.textContent = 'Guardar cambios';
  }

  renderLineas();
}

// ------------------------------------------------------------------ líneas

function lineaCatalogo(productoId) {
  return catalogo.find((item) => String(item.productoId) === String(productoId));
}

function nombreProducto(productoId) {
  return PRODUCTOS_SEMILLA[productoId] || `Producto ${productoId}`;
}

/** En borrador se muestra el precio actual del catálogo (es el que aplicará el servidor). */
function precioDe(linea) {
  if (!soloLectura) {
    const enCatalogo = lineaCatalogo(linea.productoId);
    if (enCatalogo) return Number(enCatalogo.precioCompra);
  }
  return linea.precioUnitario != null ? Number(linea.precioUnitario) : null;
}

function importeDe(linea) {
  const precio = precioDe(linea);
  const cantidad = Number(linea.cantidad);
  if (precio == null || !cantidad) return null;
  return Math.round(precio * cantidad * 100) / 100;
}

function opcionesProducto(seleccionado) {
  const usados = new Set(lineas.map((l) => String(l.productoId)));
  const opciones = catalogo.map((item) => {
    const id = String(item.productoId);
    const deshabilitado = usados.has(id) && id !== String(seleccionado) ? ' disabled' : '';
    const marcado = id === String(seleccionado) ? ' selected' : '';
    return `<option value="${id}"${marcado}${deshabilitado}>
      ${escapeHtml(nombreProducto(id))} · ref. ${escapeHtml(item.referenciaProveedor)}</option>`;
  });

  // Producto del pedido que ya no está en el catálogo: se muestra para que se vea el problema.
  if (seleccionado && !lineaCatalogo(seleccionado)) {
    opciones.unshift(`<option value="${escapeHtml(seleccionado)}" selected>
      ${escapeHtml(nombreProducto(seleccionado))} (no está en el catálogo)</option>`);
  }

  return `<option value="">Elige un producto…</option>${opciones.join('')}`;
}

function renderLineas() {
  if (!selectProveedor.value) {
    lineasBody.innerHTML = '<tr><td colspan="5" class="empty">Selecciona un proveedor para añadir líneas.</td></tr>';
    actualizarTotal();
    return;
  }

  if (!lineas.length) {
    lineasBody.innerHTML = '<tr><td colspan="5" class="empty">El pedido no tiene líneas. Usa «Añadir línea» o «Cargar propuesta de reposición».</td></tr>';
    actualizarTotal();
    return;
  }

  lineasBody.innerHTML = lineas.map((linea, indice) => {
    const precio = precioDe(linea);
    const importe = importeDe(linea);
    const info = linea.info ? `<span class="muted small info-producto">${escapeHtml(linea.info)}</span>` : '';

    return `
      <tr data-indice="${indice}">
        <td>
          <select data-campo="productoId" required aria-label="Producto">${opcionesProducto(linea.productoId)}</select>
          ${info}
        </td>
        <td class="num">
          <input data-campo="cantidad" type="number" min="1" step="1" required
                 value="${escapeHtml(linea.cantidad)}" aria-label="Cantidad">
        </td>
        <td class="num" data-precio>${precio == null ? '—' : formatearEuros(precio)}</td>
        <td class="num" data-importe>${importe == null ? '—' : formatearEuros(importe)}</td>
        <td class="num">
          <button class="btn btn-danger btn-small" type="button" data-action="quitar"
                  aria-label="Quitar línea">Quitar</button>
        </td>
      </tr>`;
  }).join('');

  actualizarTotal();
}

function actualizarTotal() {
  const total = lineas.reduce((suma, linea) => suma + (importeDe(linea) || 0), 0);
  totalEl.textContent = formatearEuros(Math.round(total * 100) / 100);
}

function anadirLinea(productoId = '', cantidad = 1, info = '') {
  lineas.push({ productoId: String(productoId), cantidad, info });
}

// Cambios dentro de la tabla: producto o cantidad.
lineasBody.addEventListener('input', (event) => {
  const fila = event.target.closest('tr[data-indice]');
  const campo = event.target.dataset.campo;
  if (!fila || !campo) return;

  const linea = lineas[Number(fila.dataset.indice)];
  linea[campo] = event.target.value;

  if (campo === 'productoId') {
    linea.info = '';
    linea.precioUnitario = null;
    renderLineas(); // refresca precios y los productos disponibles en las demás líneas
    return;
  }

  const importe = importeDe(linea);
  fila.querySelector('[data-importe]').textContent = importe == null ? '—' : formatearEuros(importe);
  actualizarTotal();
});

lineasBody.addEventListener('click', (event) => {
  const boton = event.target.closest('button[data-action="quitar"]');
  if (!boton) return;

  lineas.splice(Number(boton.closest('tr').dataset.indice), 1);
  renderLineas();
});

botonAnadir.addEventListener('click', () => {
  if (!selectProveedor.value) {
    mostrarMensaje(mensaje, 'Selecciona primero el proveedor.');
    selectProveedor.focus();
    return;
  }
  if (lineas.length >= catalogo.length) {
    mostrarMensaje(mensaje, 'Ya están en el pedido todos los productos del catálogo de este proveedor.');
    return;
  }
  anadirLinea();
  renderLineas();
  lineasBody.querySelector('tr:last-child select')?.focus();
});

// ------------------------------------------------------------------ proveedor

async function cambiarProveedor(nuevoId) {
  selectProveedor.value = String(nuevoId);
  proveedorActual = selectProveedor.value;
  lineas = [];
  catalogo = [];

  if (!nuevoId) {
    renderLineas();
    return;
  }

  catalogo = await listarCatalogo(nuevoId);
  if (!catalogo.length) {
    mostrarMensaje(mensaje, 'Este proveedor no tiene productos en su catálogo. Añádelos desde su ficha.');
  }
  renderLineas();
}

selectProveedor.addEventListener('change', async () => {
  const hayLineas = lineas.some((linea) => linea.productoId);
  if (hayLineas && !window.confirm('Al cambiar de proveedor se quitarán las líneas actuales. ¿Continuar?')) {
    selectProveedor.value = proveedorActual;
    return;
  }

  ocultarMensaje(mensaje);
  ocultarMensaje(propuestaInfo);
  try {
    await cambiarProveedor(selectProveedor.value);
  } catch (error) {
    mostrarMensaje(mensaje, error.message);
  }
});

// ------------------------------------------------------------------ propuesta

/**
 * Carga la propuesta de reposición (I4).
 * - Con proveedor elegido: solo lo que ese proveedor suministra, a su precio.
 * - Sin proveedor: elige el proveedor con más sugerencias y avisa del resto.
 */
async function cargarPropuesta() {
  ocultarMensaje(mensaje);
  ocultarMensaje(propuestaInfo);
  botonPropuesta.disabled = true;
  botonPropuesta.textContent = 'Cargando propuesta…';

  try {
    if (selectProveedor.value) {
      const propuesta = await obtenerPropuestaReposicion(selectProveedor.value);
      if (!propuesta.length) {
        mostrarMensaje(propuestaInfo,
          'Este proveedor no suministra ningún producto que esté bajo mínimo.', 'info');
        return;
      }
      aplicarPropuesta(propuesta);
      mostrarMensaje(propuestaInfo,
        `Propuesta cargada: ${propuesta.length} producto(s) bajo mínimo. Revisa las cantidades antes de guardar.`,
        'info');
      return;
    }

    const propuesta = await obtenerPropuestaReposicion();
    if (!propuesta.length) {
      mostrarMensaje(propuestaInfo, 'No hay productos bajo mínimo en Inventario. No hace falta reponer.', 'info');
      return;
    }

    const conProveedor = propuesta.filter((linea) => linea.proveedorId != null);
    const sinProveedor = propuesta.filter((linea) => linea.proveedorId == null);
    const grupos = agruparPorProveedor(conProveedor);

    if (!grupos.length) {
      mostrarAvisoPropuesta(null, [], sinProveedor);
      return;
    }

    const [principal, ...otros] = grupos;
    await cambiarProveedor(principal.proveedorId);
    aplicarPropuesta(principal.lineas);
    mostrarAvisoPropuesta(principal, otros, sinProveedor);
  } catch (error) {
    mostrarMensaje(mensaje, error.message);
  } finally {
    botonPropuesta.disabled = false;
    botonPropuesta.textContent = 'Cargar propuesta de reposición';
  }
}

function agruparPorProveedor(lineasPropuesta) {
  const grupos = new Map();
  lineasPropuesta.forEach((linea) => {
    if (!grupos.has(linea.proveedorId)) {
      grupos.set(linea.proveedorId, {
        proveedorId: linea.proveedorId,
        proveedorNombre: linea.proveedorNombre,
        lineas: []
      });
    }
    grupos.get(linea.proveedorId).lineas.push(linea);
  });
  return [...grupos.values()].sort((a, b) => b.lineas.length - a.lineas.length);
}

/** Añade las sugerencias; si el producto ya estaba, ajusta su cantidad. */
function aplicarPropuesta(lineasPropuesta) {
  lineas = lineas.filter((linea) => linea.productoId);

  lineasPropuesta.forEach((sugerencia) => {
    const info = `${sugerencia.sku} · stock ${sugerencia.stockActual} / mín. ${sugerencia.stockMinimo}`
      + ` · sugerido 2 × ${sugerencia.stockMinimo} − ${sugerencia.stockActual}`;
    const existente = lineas.find((linea) => String(linea.productoId) === String(sugerencia.productoId));

    if (existente) {
      existente.cantidad = sugerencia.cantidadSugerida;
      existente.info = info;
    } else {
      anadirLinea(sugerencia.productoId, sugerencia.cantidadSugerida, info);
    }
  });

  renderLineas();
}

function mostrarAvisoPropuesta(principal, otros, sinProveedor) {
  const partes = [];

  if (principal) {
    partes.push(`<strong>Propuesta cargada para ${escapeHtml(principal.proveedorNombre)}</strong>
      (${principal.lineas.length} producto(s), proveedor preferente). Revisa las cantidades antes de guardar.`);
  }

  const avisos = [
    ...otros.map((grupo) => `${escapeHtml(grupo.proveedorNombre)}: ${grupo.lineas
      .map((l) => `${escapeHtml(l.sku)} (${l.cantidadSugerida} ud.)`).join(', ')} — crea otro pedido para este proveedor.`),
    ...sinProveedor.map((l) => `${escapeHtml(l.sku)} · ${escapeHtml(l.nombre)} (${l.cantidadSugerida} ud.):
      ningún proveedor activo lo tiene en su catálogo.`)
  ];

  if (avisos.length) {
    partes.push(`También hay productos bajo mínimo que no entran en este pedido:
      <ul class="propuesta-list">${avisos.map((a) => `<li>${a}</li>`).join('')}</ul>`);
  }

  propuestaInfo.innerHTML = partes.join(' ');
  propuestaInfo.className = 'alert alert-info';
}

botonPropuesta.addEventListener('click', cargarPropuesta);

// ------------------------------------------------------------------ guardar

function construirPeticion() {
  return {
    proveedorId: Number(selectProveedor.value),
    solicitanteId: Number(inputSolicitante.value),
    fechaEntregaPrevista: inputFecha.value || null,
    lineas: lineas.map((linea) => ({
      productoId: Number(linea.productoId),
      cantidad: Number(linea.cantidad)
    }))
  };
}

function validarEnCliente() {
  if (!form.checkValidity()) {
    form.reportValidity();
    return false;
  }
  if (!lineas.length) {
    mostrarMensaje(mensaje, 'El pedido debe tener al menos una línea.');
    return false;
  }
  return true;
}

form.addEventListener('submit', async (event) => {
  event.preventDefault();
  if (soloLectura) return;

  ocultarMensaje(mensaje);
  if (!validarEnCliente()) return;

  botonGuardar.disabled = true;
  try {
    const peticion = construirPeticion();
    const guardado = pedidoId
      ? await actualizarPedidoCompra(pedidoId, peticion)
      : await crearPedidoCompra(peticion);

    guardarSolicitante(peticion.solicitanteId);
    window.location.href = `pedidos.html?guardado=${encodeURIComponent(guardado.numero)}`;
  } catch (error) {
    // 400, 404 (solicitante o proveedor), 409 (reglas) o 503 (RRHH caído): se muestra el message.
    mostrarMensaje(mensaje, error.message);
    mensaje.scrollIntoView({ behavior: 'smooth', block: 'center' });
  } finally {
    botonGuardar.disabled = false;
  }
});

// ------------------------------------------------------------------ utilidades

function leerSolicitanteGuardado() {
  try {
    return window.localStorage.getItem(CLAVE_SOLICITANTE) || '';
  } catch {
    return '';
  }
}

function guardarSolicitante(id) {
  try {
    window.localStorage.setItem(CLAVE_SOLICITANTE, String(id));
  } catch {
    // Sin almacenamiento local: no pasa nada, solo no se recuerda.
  }
}

iniciar();
