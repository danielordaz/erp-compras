# Integraciones de Compras · Grupo 4

> **Fecha:** 2026-12-08
> **Contrato de referencia:** `Contrato_API_Inventario.docx` v1.0
> (`docs/openapi.yaml` del módulo Inventario, Grupo 2, `inventario-service:8082`).

Este documento resume qué consume y qué expone Compras: el paquete A
(proveedores y catálogo) y el paquete B (pedidos de compra). La recepción (paquete C) usa los mismos contratos.

## I4 · Compras consume Inventario

**Uso:** validar que un producto existe y está activo antes de añadirlo al
catálogo de un proveedor.

| Elemento | Valor |
|---|---|
| Método y ruta | `GET /api/productos/{id}` |
| URL base | `INVENTARIO_SERVICE_URL` (`http://inventario-service:8082` en Docker) |
| Respuesta correcta | `200` con el producto |
| Producto inexistente | `404` |
| Errores de regla | `409` |
| Servicio caído / error inesperado | Compras responde `503` |

### Campos que usa Compras

Del esquema `Producto` del contrato se consumen:

- `id`
- `sku`
- `nombre`
- `descripcion`
- `stockActual`
- `stockMinimo`
- `activo`

El contrato devuelve más campos (`categoriaId`, `categoriaNombre`,
`precioCoste`, `precioVenta`, `iva`, `ubicacion`, `bajoMinimo`). El DTO
`ProductoDTO` modela solo el subconjunto necesario; Jackson ignora el resto.

### Tratamiento de errores

| Respuesta de Inventario | Excepción en Compras | HTTP en Compras |
|---|---|---|
| `404` | `RecursoNoEncontradoException` | `404` |
| `409` | `ReglaNegocioException` | `409` |
| Timeout, conexión rechazada o `5xx` | `ServicioExternoNoDisponibleException` | `503` |

El formato de error del contrato (`timestamp`, `status`, `error`, `message`,
`path`) coincide con `ErrorResponse` de Compras.

### Perfiles

- `stub`: usa `InventarioStubClient` con los productos semilla. Es el perfil por
  defecto del compose del módulo y de los tests.
- Cualquier perfil distinto de `stub` (por ejemplo `integration`): usa
  `InventarioRestClient` contra `INVENTARIO_SERVICE_URL`.

Prueba automatizada: `InventarioRestClientTest` levanta un servidor HTTP local y
deserializa el JSON exacto del contrato v1.0, incluidos los campos que Compras
ignora.

## I8 · Compras expone proveedores a Inventario

**Uso:** Inventario consulta qué proveedores activos suministran un producto.

| Elemento | Valor |
|---|---|
| Método y ruta | `GET /api/catalogo?productoId={id}` |
| Consumidor | Inventario (`GET /api/productos/{id}/proveedores`) |
| Respuesta | `200` con un array; puede ser vacío |

### Campos de la respuesta

| Campo | Origen |
|---|---|
| `proveedorId` | Proveedor |
| `proveedorNombre` | **Campo del contrato I8**; alias de `razonSocial` |
| `razonSocial` | Se mantiene por compatibilidad |
| `cif` | Proveedor |
| `productoId` | Línea de catálogo |
| `referenciaProveedor` | Línea de catálogo |
| `precioCompra` | Línea de catálogo |
| `plazoEntregaDias` | Línea de catálogo |
| `preferente` | Línea de catálogo |

Solo se devuelven líneas de proveedores activos. El contrato de Inventario
marcaba este esquema como provisional y pedía que coincidiera con Compras; se
ha añadido `proveedorNombre` como alias para que ambos nombres funcionen.

## I5 · Compras consume RRHH

**Uso:** validar al **solicitante** al crear o modificar un pedido de compra
(paquete B). El paquete C reutiliza el mismo cliente para el **aprobador**.

| Elemento | Valor |
|---|---|
| Método y ruta | `GET /api/empleados/{id}` |
| URL base | `RRHH_SERVICE_URL` (`http://rrhh-service:8085` en Docker) |
| Respuesta correcta | `200` con el empleado |
| Empleado inexistente | `404` → Compras responde `404` |
| Timeout, conexión rechazada, `5xx` | Compras responde `503` |

### Campos que usa Compras

`EmpleadoDTO` modela `id`, `nombre`, `apellidos`, `rol` y `activo`; el resto de
campos del contrato de RRHH se ignoran. Si RRHH no envía `activo`, se considera
activo.

### Reglas

| Situación | HTTP en Compras |
|---|---|
| El solicitante no existe en RRHH | `404` |
| El solicitante está inactivo | `409` |
| Rol distinto de `COMPRAS` o `DIRECCION` | `409` |
| RRHH caído o timeout (3 s) | `503` con `El servicio RRHH no está disponible` |

### Perfiles

- `stub`: `RrhhStubClient` con los 6 empleados semilla del enunciado
  (5 = Elena Ruiz, COMPRAS; 1 = Marta Gil, DIRECCION; 2 = Lucía Pardo, COMERCIAL…).
- Cualquier otro perfil: `RrhhRestClient` contra `RRHH_SERVICE_URL`.

Pruebas: `RrhhRestClientTest` (JSON de ejemplo con campos extra, 404, 500 y
servicio caído).

> **Pendiente de confirmar con el Grupo 5:** el nombre exacto de los campos
> `rol` y `activo` en su contrato. Si difieren, basta con cambiar `EmpleadoDTO`.

## Pendiente para el paquete B (siguiente PR)

- I4 `GET /api/productos/bajo-minimo` para la propuesta de reposición.

## Pendiente para el paquete C

- `POST /api/movimientos` de Inventario para registrar la ENTRADA al recibir.
- Validación del aprobador con `RrhhClient` (rol `DIRECCION` por encima del
  umbral de 3.000 €; `COMPRAS` o `DIRECCION` por debajo).
