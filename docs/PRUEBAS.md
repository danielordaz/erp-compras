# Pruebas manuales · Compras A

> Comprobación local antes de hacer push. El backend usa MySQL 8.4 en el puerto
> `3308` y el perfil `stub` para simular Inventario.

## 1. Preparación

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

### Proveedores

- [ ] Crear un proveedor con CIF único, email válido y todos los campos.
- [ ] El proveedor aparece en el listado.
- [ ] Buscar por parte de la razón social.
- [ ] Buscar por CIF.
- [ ] Filtrar por activos.
- [ ] Abrir la ficha del proveedor.
- [ ] Editar un dato y guardar.
- [ ] Dar de baja el proveedor.
- [ ] Filtrar por inactivos y comprobar que sigue existiendo con `activo=false`.

### Catálogo

- [ ] Abrir la ficha de un proveedor activo.
- [ ] Añadir el producto `2` (`MON-024`) con referencia, precio de compra, plazo y preferente.
- [ ] La línea aparece en la tabla.
- [ ] Editar la línea y comprobar que cambia el precio/plazo.
- [ ] Eliminar la línea.
- [ ] Intentar añadir dos veces el mismo producto al mismo proveedor → error `409`.
- [ ] Intentar añadir el producto `999999` → error `404`.

### I8

Con el backend arrancado y una línea de catálogo creada:

```powershell
Invoke-RestMethod "http://localhost:8084/api/catalogo?productoId=2"
```

Debe devolver un array con los proveedores activos del producto, su precio de
compra, plazo y `preferente`.

### Errores

- [ ] Intentar crear dos proveedores con el mismo CIF → `409`.
- [ ] Enviar un email inválido desde Swagger/Postman → `400`.
- [ ] Consultar un proveedor inexistente → `404`.
- [ ] Parar temporalmente el servicio de Inventario no aplica con `stub`; para
      probar `503` hay que usar el perfil real y apuntar a un puerto muerto.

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
