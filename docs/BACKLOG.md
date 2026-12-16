# Backlog y GitHub Project · Compras A

> Estado: 2026-12-08. El tablero de GitHub Projects está creado y poblado con las tareas A0–A12:
> https://github.com/users/danielordaz/projects/3

## 1. Configuración del GitHub Project

En el repositorio `compras-erp`:

1. **Projects → New project → Board**.
2. Nombre: `ERP Compras · Grupo 4`.
3. Columnas:
   - `Por hacer`
   - `En curso`
   - `En revisión`
   - `Hecho`
4. Campos:
   - `Sprint`: `Backlog`, `Sprint 0`, `Sprint 1`, `Sprint 2`, `Sprint 3`.
   - `Component`: `Backend`, `Frontend`, `Integraciones`, `Docker`, `Docs`, `Bug`.
   - `Priority`: `Alta`, `Media`, `Baja`.
5. Etiquetas: `epic`, `backend`, `frontend`, `integraciones`, `docker`, `docs`, `bug`, `bloqueado`.
6. Vistas: Board, Backlog, Sprint actual, Mis tareas.
7. Workflows: item añadido → `Por hacer`; issue cerrada → `Hecho`; PR mergeada → `Hecho`.

No hay que crear todas las tareas de golpe. Para reflejar el trabajo ya hecho, crea las completadas y márcalas como `Hecho`; para lo siguiente, crea solo las 2–3 próximas en `Por hacer`.

## 2. Tareas completadas (crear y marcar Hecho)

| Título | Componente | Sprint |
|---|---|---|
| `[A0] Configurar proyecto Spring Boot y MySQL` | Backend | Sprint 0 |
| `[A1] Contrato OpenAPI de proveedores y catálogo` | Docs | Sprint 0 |
| `[A2] Cliente de Inventario y stub` | Integraciones | Sprint 0 |
| `[A3] Entidades y repositorios de proveedores` | Backend | Sprint 1 |
| `[A4] API de proveedores y catálogo` | Backend | Sprint 1 |
| `[A5] Colección Postman del paquete A` | Docs | Sprint 1 |
| `[A6] Frontend de proveedores y catálogo` | Frontend | Sprint 1 |
| `[A7] Guía de pruebas manuales` | Docs | Sprint 1 |
| `[A8] Dockerfile del backend` | Docker | Sprint 2 |
| `[A9] Dockerfile del frontend con Nginx` | Docker | Sprint 2 |
| `[A10] docker-compose del módulo e imágenes` | Docker | Sprint 2 |
| `[A11] Revisar RestClient real de Inventario (A4b)` | Integraciones | Sprint 2 |
| `[A12] Prueba manual completa con MySQL` | Docs | Sprint 2 |
| `[A13] Manual de instalación (RA2)` | Docs | Sprint 3 |
| `[A14] Manual de usuario (RA3)` | Docs | Sprint 3 |
| `[A15] Análisis ERP-CRM (RA1)` | Docs | Sprint 3 |

## 2b. Paquete B (pedidos de compra)

| Título | Componente | Sprint |
|---|---|---|
| `[B1] Entidades PedidoCompra y LineaPedidoCompra` | Backend | Sprint 1 |
| `[B2] Alta y edición en BORRADOR con totales y numeración PC-AAAA-NNNN` | Backend | Sprint 1 |
| `[B3] Cliente RRHH y validación del solicitante (I5)` | Integraciones | Sprint 2 |
| `[B4] Propuesta de reposición con productos bajo mínimo (I4)` | Integraciones | Sprint 2 |
| `[B5] Tests unitarios y de integración del paquete B` | Backend | Sprint 2 |
| `[B6] Listado y formulario de pedidos con «Cargar propuesta de reposición»` | Frontend | Sprint 2 |
| `[B7] Contrato OpenAPI y Postman del paquete B` | Docs | Sprint 2 |

## 3. Próximas tareas

| Título | Componente | Prioridad |
|---|---|---|
| `[A16] Cierre de release: tag v1.0 y main` | Docs | Alta |
| `[A17] E2E y compose global` | Integraciones | Alta |
| `[A18] Diario, coevaluación y defensa` | Docs | Alta |

## 4. Entregables que faltan

- Publicación de imágenes en GHCR (pendiente de organización/PAT); la entrega
  offline en `.tar` ya está preparada.
- Escenario E2E de Compras con Inventario y RRHH.
- Diario semanal, autoevaluación/coevaluación y defensa individual.

## 5. Notas

- UML: omitido por confirmación del profesor.
- Postman: la colección de A está en `docs/postman.json`; la final del módulo la compila calidad/documentación.
- El backend usa MySQL en `3308` para desarrollo y perfil `stub` para Inventario.
- El frontend se sirve en `8094` para respetar CORS.
- Docker: `docker compose up -d --build` levanta MySQL, API y Nginx; ver `README.md` y `docs/PRUEBAS.md`.
- Contrato de Inventario v1.0 revisado (A4b); detalle en `docs/INTEGRACIONES.md`.
