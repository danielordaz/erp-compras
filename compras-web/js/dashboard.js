import { buscarCatalogoPorProducto, obtenerEstadisticas } from './api.js';
import { escapeHtml, formatearEuros, mostrarMensaje, ocultarMensaje } from './ui.js';

const alerta = document.getElementById('mensaje');
const graficos = {};

function pintarKpis(kpis = {}) {
  document.getElementById('kpi-total-pedidos').textContent = kpis.totalPedidos ?? 0;
  document.getElementById('kpi-pendientes').textContent = kpis.pedidosPendientesAprobacion ?? 0;
  document.getElementById('kpi-proveedores').textContent = kpis.proveedoresActivos ?? 0;
  document.getElementById('kpi-importe').textContent = formatearEuros(kpis.importeTotalEstimado ?? 0);
}

function crearGrafico(canvasId, tipo, serie) {
  const canvas = document.getElementById(canvasId);
  if (!canvas || typeof Chart === 'undefined') return;

  if (graficos[canvasId]) {
    graficos[canvasId].destroy();
  }

  const puntos = serie?.puntos ?? [];
  const labels = puntos.map((p) => p.etiqueta);
  const valores = puntos.map((p) => Number(p.valor ?? 0));

  graficos[canvasId] = new Chart(canvas, {
    type: tipo,
    data: {
      labels,
      datasets: [
        {
          label: serie?.etiqueta ?? canvasId,
          data: valores
        }
      ]
    },
    options: {
      responsive: true,
      plugins: {
        legend: { display: false }
      }
    }
  });
}

async function cargarDashboard() {
  ocultarMensaje(alerta);
  try {
    const data = await obtenerEstadisticas();
    pintarKpis(data?.kpis);

    const porClave = Object.fromEntries(
      (data?.series ?? []).map((serie) => [serie.clave, serie])
    );

    crearGrafico('grafico-proveedor', 'bar', porClave.gasto_por_proveedor);
    crearGrafico('grafico-mes', 'line', porClave.gasto_por_mes);
    crearGrafico('grafico-pendientes', 'bar', porClave.pedidos_pendientes_aprobar);
    crearGrafico('grafico-plazo', 'bar', porClave.plazo_medio_entrega);
  } catch (err) {
    mostrarMensaje(alerta, `Error al cargar estadísticas: ${err.message}`, 'error');
  }
}

function inicializarCatalogo() {
  const form = document.getElementById('form-catalogo');
  const tbody = document.getElementById('resultado-catalogo');
  if (!form || !tbody) return;

  form.addEventListener('submit', async (event) => {
    event.preventDefault();
    ocultarMensaje(alerta);

    const productoId = document.getElementById('productoId').value.trim();
    if (!productoId) return;

    tbody.innerHTML = '<tr><td colspan="4" class="empty">Consultando catálogo...</td></tr>';

    try {
      const filas = await buscarCatalogoPorProducto(productoId);
      if (!Array.isArray(filas) || filas.length === 0) {
        tbody.innerHTML = '<tr><td colspan="4" class="empty">No hay proveedores con ese producto.</td></tr>';
        return;
      }

      tbody.innerHTML = filas
        .map((fila) => {
          const proveedor = fila.razonSocial ?? fila.proveedorRazonSocial ?? fila.proveedorNombre ?? fila.proveedorId ?? '—';
          const precio = fila.precioCompra != null ? formatearEuros(fila.precioCompra) : '—';
          const plazo = fila.plazoEntregaDias != null ? escapeHtml(fila.plazoEntregaDias) : '—';
          return `
            <tr>
              <td>${escapeHtml(fila.proveedorId ?? fila.id ?? '—')}</td>
              <td>${escapeHtml(proveedor)}</td>
              <td>${escapeHtml(precio)}</td>
              <td>${plazo}</td>
            </tr>
          `;
        })
        .join('');
    } catch (err) {
      tbody.innerHTML = '<tr><td colspan="4" class="empty">Sin resultados o error en la consulta.</td></tr>';
      mostrarMensaje(alerta, `Error al consultar catálogo: ${err.message}`, 'error');
    }
  });
}

cargarDashboard();
inicializarCatalogo();