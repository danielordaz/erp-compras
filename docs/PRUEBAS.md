# Pruebas manuales · Compras A

> Comprobación local antes de hacer push. Hay dos modos:
> **Docker** (stack completo, recomendado para la entrega) y **local**
> (MySQL en `3308`, backend con `mvnw` y frontal con Python).

## 0. Modo Docker (stack completo)

Docker Desktop debe estar abierto. Desde la raíz del proyecto:

```powershell
cd "C:\Users\Dani\Desktop\DAM 2\SIstemas de gestion\compras-erp"
Copy-Item .env.example .env -ErrorAction SilentlyContinue
docker compose up -d --build
docker compose ps
```

Deben quedar `compras-db`, `compras-service` y `compras-web` en estado
`healthy`/`running`:

- Frontend: `http://localhost:8094/proveedores.html`
- API: `http://localhost:8084/api/proveedores`
- Health: `http://localhost:8084/actuator/health`
- Swagger: `http://localhost:8084/swagger-ui.html`

El compose usa el perfil `stub` por defecto. Si el puerto `8084` o `8094`
está ocupado por el arranque local, páralo antes con `Ctrl+C`.

Al terminar:

```powershell
docker compose down
```

No uses `docker compose down -v` si quieres conservar los datos de prueba.

## 1. Preparación (modo local)

Docker Desktop debe estar abierto. Desde la raíz del proyecto:

```powershell
cd "C:\Users\Dani\Desktop\DAM 2\SIstemas de gestion\compras-erp"
Copy-Item .env.example .env -ErrorAction SilentlyContinue
docker compose -f docker-compose.dev.yml up -d
```

Comprueba que MySQL está sano:

```powershell
docker ps --filter "name=compras-db-dev"
```

## 2. Arrancar el backend

En una terminal:

```powershell
cd "C:\Users\Dani\Desktop\DAM 2\SIstemas de gestion\compras-erp"
$env:JAVA_HOME="C:\Program Files\Java\jdk-21"
$env:SPRING_PROFILES_ACTIVE="stub"
.\mvnw.cmd spring-boot:run
```

Comprueba:

- `http://localhost:8084/actuator/health` → `UP`
- `http://localhost:8084/swagger-ui.html` → Swagger carga

## 3. Arrancar el frontend

En otra terminal:

```powershell
cd "C:\Users\Dani\Desktop\DAM 2\SIstemas de gestion\compras-erp\compras-web"
python -m http.server 8094
```

Abre:

`http://localhost:8094/proveedores.html`

> Importante: el frontend debe servirse en el puerto `8094`, porque es el origen
> permitido en `CORS_ALLOWED_ORIGINS`. Si usas otro puerto, añádelo a la variable
> de entorno del backend y reinícialo.

## 4. Checklist funcional

> Verificado el 2026-12-08 sobre el stack Docker (MySQL 8.4), con perfil `stub`
> para Inventario y un contenedor temporal con perfil real para comprobar el 503.

### Proveedores

- [x] Crear un proveedor con CIF único, email válido y todos los campos.
- [x] El proveedor aparece en el listado.
- [x] Buscar por parte de la razón social.
- [x] Buscar por CIF.
- [x] Filtrar por activos.
- [x] Abrir la ficha del proveedor.
- [x] Editar un dato y guardar.
- [x] Dar de baja el proveedor.
- [x] Filtrar por inactivos y comprobar que sigue existiendo con `activo=false`.

### Catálogo

- [x] Abrir la ficha de un proveedor activo.
- [x] Añadir el producto `2` (`MON-024`) con referencia, precio de compra, plazo y preferente.
- [x] La línea aparece en la tabla.
- [x] Editar la línea y comprobar que cambia el precio/plazo.
- [x] Eliminar la línea.
- [x] Intentar añadir dos veces el mismo producto al mismo proveedor → error `409`.
- [x] Intentar añadir el producto `999999` → error `404`.

### I8

Con el backend arrancado y una línea de catálogo creada:

```powershell
Invoke-RestMethod "http://localhost:8084/api/catalogo?productoId=2"
```

Debe devolver un array con los proveedores activos del producto, su nombre
(`proveedorNombre` y `razonSocial`), precio de compra, plazo y `preferente`.

### Errores

- [x] Intentar crear dos proveedores con el mismo CIF → `409`.
- [x] Enviar un email inválido desde Swagger/Postman → `400`.
- [x] Consultar un proveedor inexistente → `404`.
- [x] Probar `503` con perfil real (`integration`) apuntando Inventario a un puerto muerto.

## 5. Postman

1. Importar `docs/postman.json`.
2. Ejecutar **Crear proveedor** (genera un CIF único).
3. Ejecutar **Añadir producto al catálogo**.
4. Ejecutar **Consultar I8 por producto**.
5. Ejecutar las peticiones de actualización y borrado.

## 6. Limpieza

Parar backend y frontend con `Ctrl+C`. Para parar MySQL:

```powershell
docker compose -f docker-compose.dev.yml stop
```

Para borrar también los datos de desarrollo:

```powershell
docker compose -f docker-compose.dev.yml down -v
```

No uses `-v` si quieres conservar los datos de prueba.

## 7. Después de probar

Si todo está correcto:

- Haz commit de cualquier cambio que hayas hecho durante las pruebas.
- Conecta el remoto y sube `main`, `develop` y las ramas `feature/*`.
- No subas `.env` ni `target/`.
