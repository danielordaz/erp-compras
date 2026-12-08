# ERP Meseta · Compras y aprovisionamiento · Grupo 4

Repositorio del módulo **Compras — Aprovisionamiento** del ERP «Meseta».

- **Backend:** `compras-service` · Spring Boot 4.2.0 · Java 21 · Maven · MySQL 8.4
- **Frontend:** `compras-web` · HTML5 · CSS3 · JavaScript ES · `fetch`
- **API:** puerto `8084`
- **Frontend:** puerto `8094`
- **Base de datos:** `compras-db` · base `compras`
- **Red Docker:** `erp-net`

> Estado: **Sprint 3 · documentación completa; pendientes release, E2E y defensa**.
> El tablero de tareas está en GitHub Projects: https://github.com/users/danielordaz/projects/3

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
├─ Dockerfile               # backend: Maven + JRE 21
├─ .dockerignore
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
│  ├─ js/
│  ├─ Dockerfile            # Nginx
│  └─ nginx.conf
├─ docs/
├─ docker-compose.dev.yml   # MySQL solo para desarrollo
├─ docker-compose.yml       # stack completo: BD + API + frontal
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

## Docker del módulo

El stack completo (MySQL + API + frontal servido por Nginx) se levanta con un
solo comando:

```powershell
Copy-Item .env.example .env -ErrorAction SilentlyContinue
docker compose up -d --build
```

| Servicio | URL |
|---|---|
| Frontend | `http://localhost:8094` |
| API | `http://localhost:8084/api` |
| Health | `http://localhost:8084/actuator/health` |
| Swagger | `http://localhost:8084/swagger-ui.html` |

Comprobaciones útiles:

```powershell
docker compose ps
docker compose logs -f compras-service
docker compose logs -f compras-web
```

El compose arranca el backend con `SPRING_PROFILES_ACTIVE=stub` para que el
módulo sea funcional sin depender del Inventario real (A4b pendiente). Para
integración, arranca con un perfil distinto de `stub` (por ejemplo
`integration`) y apunta `INVENTARIO_SERVICE_URL` al servicio real de la red
`erp-net`:

```powershell
$env:SPRING_PROFILES_ACTIVE="integration"
$env:INVENTARIO_SERVICE_URL="http://inventario-service:8082"
docker compose up -d
```

Para parar el módulo sin borrar los datos:

```powershell
docker compose down
```

Para borrar también el volumen de MySQL:

```powershell
docker compose down -v
```

Las imágenes locales se etiquetan como:

- `ghcr.io/danielordaz/compras-service:1.0`
- `ghcr.io/danielordaz/compras-web:1.0`

Para publicarlas en GitHub Container Registry hace falta un PAT con permiso
`write:packages`:

```powershell
docker login ghcr.io -u danielordaz
docker compose push
```

### Entrega offline de imágenes

Si no hay acceso a GHCR (o todavía no existe la organización de clase), el
enunciado permite entregar las imágenes con `docker save`:

```powershell
docker save -o compras-images-1.0.tar `
  ghcr.io/danielordaz/compras-service:1.0 `
  ghcr.io/danielordaz/compras-web:1.0
```

El receptor las carga con:

```powershell
docker load -i compras-images-1.0.tar
```

El compose global debe usar solo `image:` con esas etiquetas, nunca `build:`.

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

El contrato real de Inventario v1.0 está revisado y probado. El detalle de
campos, errores y perfiles está en `docs/INTEGRACIONES.md`.

## Enlaces

- Repositorio: https://github.com/danielordaz/erp-compras
- GitHub Project: https://github.com/users/danielordaz/projects/3
- Repositorio común `erp-integracion`: _pendiente_
