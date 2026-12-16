import {
  actualizarCatalogo,
  crearCatalogo,
  eliminarCatalogo,
  listarCatalogo,
  obtenerProveedor
} from './api.js';
import {
  escapeHtml,
  formatearEuros,
  mostrarMensaje,
  obtenerParametro
} from './ui.js';

const proveedorId = obtenerParametro('id');
if (!proveedorId) {
  window.location.href = 'proveedores.html';
}

const tituloProveedor = document.getElementById('titulo-proveedor');
const datosProveedor = document.getElementById('datos-proveedor');
const editarProveedor = document.getElementById('editar-proveedor');
const catalogoBody = document.getElementById('catalogo-body');
const mensaje = document.getElementById('mensaje');
const form = document.getElementById('catalogo-form');
const tituloCatalogo = document.getElementById('titulo-catalogo');
const botonGuardar = document.getElementById('guardar-catalogo');
const botonCancelar = document.getElementById('cancelar-edicion');
const botonNuevoProducto = document.getElementById('nuevo-producto');
const formCard = document.getElementById('form-catalogo-card');

let catalogo = [];

async function cargarTodo() {
  try {
    const [proveedor, lineas] = await Promise.all([
      obtenerProveedor(proveedorId),
      listarCatalogo(proveedorId)
    ]);
    catalogo = lineas;
    renderProveedor(proveedor);
    renderCatalogo();
  } catch (error) {
    mostrarMensaje(mensaje, error.message);
    catalogoBody.innerHTML = '<tr><td colspan="6" class="empty">No se pudo cargar el catálogo.</td></tr>';
  }
}

function renderProveedor(proveedor) {
  tituloProveedor.textContent = proveedor.razonSocial;
  editarProveedor.href = `proveedor-form.html?id=${proveedor.id}`;

  const estado = proveedor.activo
    ? '<span class="badge badge-active">Activo</span>'
    : '<span class="badge badge-inactive">Inactivo</span>';

  datosProveedor.innerHTML = `
    <dl class="details-list">
      <div><dt>CIF</dt><dd>${escapeHtml(proveedor.cif)}</dd></div>
      <div><dt>Razón social</dt><dd>${escapeHtml(proveedor.razonSocial)}</dd></div>
      <div><dt>Email</dt><dd>${escapeHtml(proveedor.email)}</dd></div>
      <div><dt>Teléfono</dt><dd>${escapeHtml(proveedor.telefono)}</dd></div>
      <div><dt>Dirección</dt><dd>${escapeHtml(proveedor.direccion)}</dd></div>
      <div><dt>Condiciones de pago</dt><dd>${escapeHtml(proveedor.condicionesPago)}</dd></div>
      <div><dt>Estado</dt><dd>${estado}</dd></div>
    </dl>`;
}

function renderCatalogo() {
  if (!catalogo.length) {
    catalogoBody.innerHTML = '<tr><td colspan="6" class="empty">Este proveedor todavía no tiene productos en su catálogo.</td></tr>';
    return;
  }

  catalogoBody.innerHTML = catalogo.map((linea) => `
    <tr>
      <td><strong>${linea.productoId}</strong></td>
      <td>${escapeHtml(linea.referenciaProveedor)}</td>
      <td>${formatearEuros(linea.precioCompra)}</td>
      <td>${linea.plazoEntregaDias} días</td>
      <td>${linea.preferente ? '<span class="badge badge-preferred">Preferente</span>' : '—'}</td>
      <td>
        <div class="actions">
          <button class="btn btn-secondary btn-small"
                  type="button"
                  data-action="editar"
                  data-id="${linea.id}">Editar</button>
          <button class="btn btn-danger btn-small"
                  type="button"
                  data-action="eliminar"
                  data-id="${linea.id}">Eliminar</button>
        </div>
      </td>
    </tr>`).join('');
}

function rellenarFormulario(linea) {
  form.productoId.value = linea.productoId;
  form.referenciaProveedor.value = linea.referenciaProveedor;
  form.precioCompra.value = linea.precioCompra;
  form.plazoEntregaDias.value = linea.plazoEntregaDias;
  form.preferente.checked = linea.preferente;

  form.dataset.catalogoId = linea.id;
  tituloCatalogo.textContent = 'Editar producto del catálogo';
  botonGuardar.textContent = 'Guardar cambios';
  botonCancelar.classList.remove('hidden');
  formCard.classList.add('editing');
  formCard.scrollIntoView({ behavior: 'smooth', block: 'start' });
}

function resetFormulario() {
  form.reset();
  delete form.dataset.catalogoId;
  tituloCatalogo.textContent = 'Añadir producto al catálogo';
  botonGuardar.textContent = 'Añadir producto';
  botonCancelar.classList.add('hidden');
  formCard.classList.remove('editing');
}

async function guardarLinea(event) {
  event.preventDefault();

  const datos = {
    productoId: Number(form.productoId.value),
    referenciaProveedor: form.referenciaProveedor.value.trim(),
    precioCompra: Number(form.precioCompra.value),
    plazoEntregaDias: Number(form.plazoEntregaDias.value),
    preferente: form.preferente.checked
  };

  const catalogoId = form.dataset.catalogoId;
  botonGuardar.disabled = true;

  try {
    if (catalogoId) {
      await actualizarCatalogo(catalogoId, datos);
      mostrarMensaje(mensaje, 'Línea de catálogo actualizada.', 'success');
    } else {
      await crearCatalogo(proveedorId, datos);
      mostrarMensaje(mensaje, 'Producto añadido al catálogo.', 'success');
    }

    resetFormulario();
    await cargarTodo();
  } catch (error) {
    mostrarMensaje(mensaje, error.message);
  } finally {
    botonGuardar.disabled = false;
    botonGuardar.textContent = form.dataset.catalogoId ? 'Guardar cambios' : 'Añadir producto';
  }
}

form.addEventListener('submit', guardarLinea);

botonCancelar.addEventListener('click', resetFormulario);

botonNuevoProducto.addEventListener('click', () => {
  resetFormulario();
  formCard.scrollIntoView({ behavior: 'smooth', block: 'start' });
  form.productoId.focus({ preventScroll: true });
});

catalogoBody.addEventListener('click', async (event) => {
  const boton = event.target.closest('button[data-action]');
  if (!boton) return;

  const linea = catalogo.find((item) => String(item.id) === boton.dataset.id);
  if (!linea) return;

  if (boton.dataset.action === 'editar') {
    rellenarFormulario(linea);
    return;
  }

  if (!window.confirm(`¿Eliminar la referencia "${linea.referenciaProveedor}" del catálogo?`)) return;

  boton.disabled = true;
  try {
    await eliminarCatalogo(linea.id);
    mostrarMensaje(mensaje, 'Línea de catálogo eliminada.', 'success');
    await cargarTodo();
  } catch (error) {
    boton.disabled = false;
    mostrarMensaje(mensaje, error.message);
  }
});

cargarTodo();
