import { actualizarProveedor, crearProveedor, obtenerProveedor } from './api.js';
import { mostrarMensaje, obtenerParametro } from './ui.js';

const form = document.getElementById('proveedor-form');
const mensaje = document.getElementById('mensaje');
const titulo = document.getElementById('titulo');
const botonGuardar = document.getElementById('guardar');
const proveedorId = obtenerParametro('id');

if (proveedorId) {
  titulo.textContent = 'Editar proveedor';
  botonGuardar.textContent = 'Guardar cambios';
  cargarProveedor(proveedorId);
}

async function cargarProveedor(id) {
  try {
    const proveedor = await obtenerProveedor(id);
    form.cif.value = proveedor.cif;
    form.razonSocial.value = proveedor.razonSocial;
    form.email.value = proveedor.email;
    form.telefono.value = proveedor.telefono;
    form.direccion.value = proveedor.direccion;
    form.condicionesPago.value = proveedor.condicionesPago;
  } catch (error) {
    mostrarMensaje(mensaje, error.message);
    botonGuardar.disabled = true;
  }
}

form.addEventListener('submit', async (event) => {
  event.preventDefault();

  const datos = {
    cif: form.cif.value.trim(),
    razonSocial: form.razonSocial.value.trim(),
    email: form.email.value.trim(),
    telefono: form.telefono.value.trim(),
    direccion: form.direccion.value.trim(),
    condicionesPago: form.condicionesPago.value.trim()
  };

  botonGuardar.disabled = true;
  botonGuardar.textContent = 'Guardando...';

  try {
    if (proveedorId) {
      await actualizarProveedor(proveedorId, datos);
      window.location.href = `proveedor-detalle.html?id=${proveedorId}`;
    } else {
      await crearProveedor(datos);
      window.location.href = 'proveedores.html';
    }
  } catch (error) {
    mostrarMensaje(mensaje, error.message);
    botonGuardar.disabled = false;
    botonGuardar.textContent = proveedorId ? 'Guardar cambios' : 'Guardar proveedor';
  }
});
