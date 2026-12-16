# Documentación del módulo Compras

Documentación de los paquetes A, B, C y D:

- [x] `openapi.yaml`: contrato de proveedores y catálogo (A), pedidos de compra (B), flujo de aprobación y recepción (C) y estadísticas (D).
- [x] `postman.json`: colección de peticiones del paquete A (proveedores, catálogo e I8).
- [x] `INTEGRACIONES.md`: estado de I4, I5 e I8 y stubs.
- [x] `manual-instalacion.pdf`: instalación local y Docker (RA2).
- [x] `manual-usuario.pdf`: manual con capturas (RA3).

## Notas

- El contrato OpenAPI de este documento cubre los paquetes A, B, C y D:
  proveedores y catálogo, pedidos de compra, flujo de aprobación y recepción,
  y estadísticas.
- I5 (RRHH) está confirmado contra la rama `develop` del Grupo 5: Compras usa
  `GET /api/empleados/{id}` con los campos `id`, `nombre`, `apellidos`, `rol` y
  `activo`.
- Umbral de aprobación: hasta 3.000 € (incluido) aprueba `COMPRAS` o `DIRECCION`;
  por encima, solo `DIRECCION`.
- UML: no requerido por confirmación del profesor (2026-11-30).
