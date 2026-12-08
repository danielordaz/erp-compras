# ERP Meseta · Compras y aprovisionamiento · Grupo 4

Repositorio del módulo **Compras — Aprovisionamiento** del ERP «Meseta».

- **Backend:** `compras-service` · Spring Boot 4.2.0 · Java 21 · Maven · MySQL 8.4
- **Frontend:** `compras-web` · HTML5 · CSS3 · JavaScript ES · `fetch`
- **API:** puerto `8084`
- **Frontend:** puerto `8094`
- **Base de datos:** `compras-db` · base `compras`
- **Red Docker:** `erp-net`

> Estado: **Sprint 0 · configuración inicial**.
> El tablero de tareas está en GitHub Projects: _pendiente de enlazar_.

## Paquete A

- Entidades `Proveedor` y `ProductoProveedor`.
- CRUD de proveedores y su catálogo.
- Validación del producto en Inventario (I4).
- Frontend de proveedores y catálogo.

## Estructura

```text
compras-erp/
├─ pom.xml
├─ mvnw
├─ mvnw.cmd
├─ src/
│  ├─ main/java/es/meseta/erp/compras/
│  │  ├─ ComprasApplication.java
│  │  ├─ config/
│  │  ├─ controller/
│  │  ├─ dto/
│  │  ├─ service/
│  │  ├─ repository/
│  │  ├─ model/
│  │  ├─ client/
│  │  └─ exception/
│  └─ main/resources/application.properties
├─ compras-web/             # HTML/CSS/JS del paquete A
│  ├─ index.html
│  ├─ proveedores.html
│  ├─ proveedor-form.html
│  ├─ proveedor-detalle.html
│  ├─ css/
│  └─ js/
├─ docs/
├─ docker-compose.dev.yml   # MySQL solo para desarrollo
├─ docker-compose.yml       # se completa en Sprint 2
├─ .env.example
└─ README.md
```

## Requisitos

- Java 21
- Maven 3.9+ o el wrapper `mvnw`
- MySQL 8.4 (local o Docker)
- Docker y Docker Compose v2
- Git

## Base de datos de desarrollo

Para la primera prueba solo se necesita MySQL:

```powershell
Copy-Item .env.example .env
docker compose -f docker-compose.dev.yml up -d
```

Queda escuchando en `localhost:3308` para no chocar con otros MySQL locales.

La configuración por defecto del backend ya apunta a ese puerto:

```powershell
cd "C:\Users\Dani\Desktop\DAM 2\SIstemas de gestion\compras-erp"
$env:SPRING_PROFILES_ACTIVE="stub"
.\mvnw.cmd spring-boot:run
```

- Health: `http://localhost:8084/actuator/health`
- Swagger: `http://localhost:8084/swagger-ui.html`
- OpenAPI: `http://localhost:8084/v3/api-docs`

## Tests

Los tests usan H2 en memoria y no necesitan MySQL:

```powershell
.\mvnw.cmd test
```

## Frontend

El frontal está en `compras-web/` y consume la API en `http://localhost:8084/api` (configurado en `compras-web/js/config.js`).

Para servirlo en local:

```powershell
cd compras-web
python -m http.server 8094
```

Abre `http://localhost:8094`.

El backend debe estar arrancado con el perfil `stub` y MySQL de desarrollo:

```powershell
$env:SPRING_PROFILES_ACTIVE="stub"
.\mvnw.cmd spring-boot:run
```

## Variables de entorno

| Variable | Ejemplo | Uso |
|---|---|---|
| `SERVER_PORT` | `8084` | Puerto del microservicio |
| `SPRING_DATASOURCE_URL` | `jdbc:mysql://compras-db:3306/compras` | Conexión a la BD |
| `SPRING_DATASOURCE_USERNAME` | `erp` | Usuario de la BD |
| `SPRING_DATASOURCE_PASSWORD` | `change_me` | Contraseña de la BD |
| `INVENTARIO_SERVICE_URL` | `http://inventario-service:8082` | URL base de Inventario |
| `RRHH_SERVICE_URL` | `http://rrhh-service:8085` | URL base de RRHH |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:8080,http://localhost:8094` | Orígenes permitidos |

No se debe versionar el archivo `.env`. Solo se versiona `.env.example`.

## Flujo de trabajo

- `main`: estable, solo por pull request.
- `develop`: integración del grupo.
- `feature/<clave>-<slug>`: una rama por historia.
- Commits con Conventional Commits.
- PR a `develop` con al menos una revisión.
- Al final de cada sprint: PR de `develop` a `main`, tag `v0.1` o `v1.0`.

## Integraciones del módulo

| Código | Consumidor | Proveedor | Uso |
|---|---|---|---|
| I4 | Compras | Inventario | Productos bajo mínimo y movimientos de entrada |
| I5 | Compras | RRHH | Validar solicitante y aprobador |
| I8 | Inventario | Compras | Proveedores y precios de compra de un producto |

## Enlaces

- Repositorio: https://github.com/danielordaz/erp-compras
- GitHub Project: https://github.com/users/danielordaz/projects/3
- Repositorio común `erp-integracion`: _pendiente_
