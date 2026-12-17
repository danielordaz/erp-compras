# Integraciones de Compras · Grupo 4

> **Fecha:** 2026-12-08 · **Revisión I5:** 2026-12-16
> **Contrato de referencia:** `Contrato_API_Inventario.docx` v1.0
> (`docs/openapi.yaml` del módulo Inventario, Grupo 2, `inventario-service:8082`).

Este documento resume qué consume y qué expone Compras: el paquete A
(proveedores y catálogo), el paquete B (pedidos de compra y propuesta de
reposición), el paquete C (aprobación y recepción, con registro de
movimientos) y el paquete D (estadísticas, que agrega pedidos y proveedores
propios y no consume servicios externos).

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

## I4 · Productos bajo mínimo (paquete B)

**Uso:** propuesta de reposición (`GET /api/reposicion/propuesta`).

| Elemento | Valor |
|---|---|
| Método y ruta | `GET /api/productos/bajo-minimo` |
| Respuesta correcta | `200` con un array de `Producto` (puede ser vacío) |
| Cualquier error, timeout o conexión rechazada | Compras responde `503` |

Compras usa `id`, `sku`, `nombre`, `stockActual` y `stockMinimo`. Para cada
producto calcula `cantidadSugerida = 2 × stockMinimo − stockActual` y elige el
proveedor activo preferente de su catálogo (si no hay preferente, el más
barato). Si ningún proveedor lo suministra, la línea se devuelve sin proveedor
para que el usuario lo vea.

En el perfil `stub`, `InventarioStubClient.listarBajoMinimo()` simula el estado
del escenario E2E tras la venta de 5 monitores: **MON-024** (stock 1, mínimo 5)
y **TON-HP** (stock 4, mínimo 6). Con los datos semilla reales no habría ningún
producto bajo mínimo.

Pruebas: `InventarioBajoMinimoClientTest` (cliente real contra un servidor HTTP
local) y `ReposicionServiceTest` (reglas).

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

> **Confirmado con el Grupo 5 (revisado el 2026-12-16 contra su rama
> `develop`):** `GET /api/empleados/{id}` devuelve `id`, `nombre`, `apellidos`,
> `rol` (enum `COMERCIAL`, `ALMACEN`, `COMPRAS`, `ADMINISTRACION`, `RRHH`,
> `DIRECCION`) y `activo` (boolean). Los empleados semilla 1-6 coinciden con
> `RrhhStubClient`. Si RRHH cambia los nombres de los roles (su enum está
> marcado como provisional), habrá que ajustar `EmpleadoDTO` y las validaciones
> de Compras.

## Paquete C

### I4 · ENTRADAS en Inventario al recibir

| Elemento | Valor |
|---|---|
| Método y ruta | `POST /api/movimientos` |
| Cuándo | `POST /api/pedidos-compra/{id}/recibir`, una llamada por línea recibida |
| Respuesta correcta | `201` (Compras ignora el cuerpo) |
| Producto inexistente | `404` → Compras responde `404` |
| `400` / `409` de Inventario | Compras responde `409` con el mensaje de Inventario |
| Timeout, conexión rechazada, `5xx` | Compras responde `503` |

Cuerpo que envía Compras (`MovimientoDTO`):

```json
{
  "productoId": 2,
  "tipo": "ENTRADA",
  "cantidad": 9,
  "referenciaExterna": "PC-2026-0007",
  "observaciones": "Recepción del pedido de compra PC-2026-0007"
}
```

Inventario está en otro servicio y no participa en la transacción de Compras.
Para no perder ni duplicar entradas, cada línea se marca como recibida justo
después de que Inventario acepte su ENTRADA. Si Inventario cae a mitad, las
líneas ya enviadas quedan recibidas y el reintento solo envía las pendientes.

En el perfil `stub`, `InventarioStubClient` guarda los movimientos en memoria y
los escribe en el log (`[stub Inventario] ENTRADA de ...`).

> **Pendiente de confirmar con el Grupo 2:** los nombres exactos de los campos
> de `POST /api/movimientos` (el enunciado solo fija `tipo` y
> `referenciaExterna`). Si difieren, basta con cambiar `MovimientoDTO`.

### I5 · Validación del aprobador

Se reutiliza `RrhhClient` (`GET /api/empleados/{id}`).

| Total del pedido | Roles que pueden aprobar o rechazar |
|---|---|
| Hasta 3.000 € (incluido) | `COMPRAS`, `DIRECCION` |
| Más de 3.000 € | `DIRECCION` |

El umbral se configura con `compras.umbral-aprobacion`
(`COMPRAS_UMBRAL_APROBACION`). Empleado inexistente: `404`; inactivo o con
otro rol: `409`; RRHH caído: `503`.
