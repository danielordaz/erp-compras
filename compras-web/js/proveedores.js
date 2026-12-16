import { darDeBajaProveedor, listarProveedores } from './api.js';
import { escapeHtml, mostrarMensaje } from './ui.js';

const formFiltros = document.getElementById('filtros');
const tbody = document.getElementById('proveedores-body');
const mensaje = document.getElementById('mensaje');

async function cargarProveedores() {
  const q = document.getElementById('q').value;
  const activo = document.getElementById('activo').value;

  tbody.innerHTML = '<tr><td colspan="6" class="empty">Cargando proveedores...</td></tr>';

  try {
    const proveedores = await listarProveedores({ q, activo });
    renderProveedores(proveedores);
  } catch (error) {
    tbody.innerHTML = '<tr><td colspan="6" class="empty">No se pudieron cargar los proveedores.</td></tr>';
    mostrarMensaje(mensaje, error.message);
  }
}

function renderProveedores(proveedores) {
  if (!proveedores.length) {
    tbody.innerHTML = '<tr><td colspan="6" class="empty">No hay proveedores que coincidan con los filtros.</td></tr>';
    return;
  }

  tbody.innerHTML = proveedores.map((proveedor) => {
    const estado = proveedor.activo
      ? '<span class="badge badge-active">Activo</span>'
      : '<span class="badge badge-inactive">Inactivo</span>';

    return `
      <tr>
        <td>${escapeHtml(proveedor.cif)}</td>
        <td><strong>${escapeHtml(proveedor.razonSocial)}</strong></td>
        <td>${escapeHtml(proveedor.email)}</td>
        <td>${escapeHtml(proveedor.telefono)}</td>
        <td>${estado}</td>
        <td>
          <div class="actions">
            <a class="btn btn-secondary btn-small" href="proveedor-detalle.html?id=${proveedor.id}">Ver</a>
            <a class="btn btn-secondary btn-small" href="proveedor-form.html?id=${proveedor.id}">Editar</a>
            <button class="btn btn-danger btn-small"
                    type="button"
                    data-action="baja"
                    data-id="${proveedor.id}"
                    data-nombre="${escapeHtml(proveedor.razonSocial)}">Baja</button>
          </div>
        </td>
      </tr>`;
  }).join('');
}

formFiltros.addEventListener('submit', (event) => {
  event.preventDefault();
  cargarProveedores();
});

tbody.addEventListener('click', async (event) => {
  const boton = event.target.closest('button[data-action="baja"]');
  if (!boton) return;

  const { id, nombre } = boton.dataset;
  if (!window.confirm(`¿Dar de baja el proveedor "${nombre}"?`)) return;

  boton.disabled = true;
  try {
    await darDeBajaProveedor(id);
    mostrarMensaje(mensaje, 'Proveedor dado de baja correctamente.', 'success');
    await cargarProveedores();
  } catch (error) {
    boton.disabled = false;
    mostrarMensaje(mensaje, error.message);
  }
});

cargarProveedores();
