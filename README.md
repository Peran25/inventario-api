# Inventario API

API REST de gestión de inventario desarrollada con **Java 21 + Spring Boot 4** y **PostgreSQL**.
Permite gestionar productos y categorías (CRUD con filtros y paginación), controlar el stock mediante
movimientos trazables y protege los endpoints con **autenticación JWT por roles** (`ADMIN` / `USER`).
La documentación se genera automáticamente con **Swagger / OpenAPI**.

## Tecnologías

| Capa | Tecnología |
|------|------------|
| Lenguaje / framework | Java 21, Spring Boot 4.2 (Web MVC, Data JPA, Validation) |
| Seguridad | Spring Security, OAuth2 Resource Server (JWT HS256), BCrypt |
| Base de datos | PostgreSQL 16 (Docker), scripts SQL de esquema y datos |
| Documentación | springdoc-openapi (Swagger UI) |
| Frontend | Panel web en HTML, CSS y JavaScript (sin frameworks) |
| Tests | JUnit 5, Mockito, MockMvc, H2 en memoria |

## Arquitectura

```
controller/   -> Endpoints REST, validación de entrada (@Valid) y documentación OpenAPI
service/      -> Lógica de negocio y transacciones (@Transactional)
repository/   -> Acceso a datos con Spring Data JPA (consultas derivadas, Specifications, bloqueo pesimista)
model/        -> Entidades JPA
dto/          -> Objetos de petición / respuesta (records): las entidades nunca se exponen
security/     -> Login, generación de JWT y carga de usuarios
config/       -> Configuración de Spring Security y Swagger
exception/    -> Excepciones de negocio y manejador global (respuestas RFC 9457 ProblemDetail)
sql/          -> 01_schema.sql (tablas, restricciones, índices) y 02_datos.sql (datos de ejemplo)
```

### Modelo de datos

```
usuarios 1──* movimientos_stock *──1 productos *──1 categorias
```

- **Control de stock:** el stock de un producto solo cambia a través de `movimientos_stock`
  (`ENTRADA` suma, `SALIDA` resta, `AJUSTE` fija el valor tras un recuento). Cada movimiento guarda
  quién lo hizo y cuándo. La fila del producto se bloquea (`SELECT ... FOR UPDATE`) para evitar
  condiciones de carrera, y la base de datos impide el stock negativo con un `CHECK`.
- **Integridad:** no se puede borrar una categoría con productos ni un producto con movimientos (409).

## Puesta en marcha

Requisitos: JDK 21 y Docker Desktop.

```bash
# 1. Base de datos (crea las tablas y carga los datos de ejemplo la primera vez)
docker compose up -d

# 2. API en http://localhost:8080
./mvnw spring-boot:run        # Windows: mvnw.cmd spring-boot:run
```

- **Panel web:** <http://localhost:8080> (login, productos con filtros, movimientos, categorías y usuarios)
- Swagger UI: <http://localhost:8080/swagger-ui.html>
- OpenAPI JSON: <http://localhost:8080/v3/api-docs>

> Los scripts de `sql/` solo se ejecutan cuando el volumen de PostgreSQL está vacío.
> Para recrear la base de datos desde cero: `docker compose down -v && docker compose up -d`.

Variables de entorno opcionales:

| Variable | Uso | Valor por defecto (solo desarrollo) |
|----------|-----|----------------------|
| `DB_PASSWORD` | Contraseña de PostgreSQL | `cambia_esto` |
| `JWT_SECRET` | Clave de firma de los JWT (mín. 32 caracteres) | clave de desarrollo |

### Usuarios de ejemplo

| Usuario | Contraseña | Rol |
|---------|------------|-----|
| `admin` | `Admin123!` | ADMIN |
| `usuario` | `Usuario123!` | USER |

## Panel web

Además de la API, el proyecto incluye un panel web (HTML, CSS y JavaScript sin frameworks) en
`src/main/resources/static/`, servido por el propio Spring Boot. Usa la API con el token JWT del login:

- Resumen con total de productos, productos con bajo stock, categorías y movimientos.
- Tabla de productos con búsqueda, filtros, ordenación, paginación y barra de stock (en rojo si está por debajo del mínimo).
- Registro de entradas, salidas y ajustes con vista previa del stock resultante.
- Historial de movimientos filtrable por producto.
- Según el rol: el ADMIN ve los botones de crear, editar y eliminar, y la gestión de usuarios; el USER no.

## Endpoints

| Método | Ruta | Acceso | Descripción |
|--------|------|--------|-------------|
| POST | `/api/auth/registro` | Público | Registro (rol USER) |
| POST | `/api/auth/login` | Público | Devuelve el token JWT |
| GET | `/api/auth/yo` | Autenticado | Datos del usuario actual |
| GET | `/api/productos` | Autenticado | Listado con filtros y paginación |
| GET | `/api/productos/{id}` | Autenticado | Detalle |
| POST / PUT / DELETE | `/api/productos[/{id}]` | ADMIN | Alta, modificación y baja |
| GET | `/api/categorias[/{id}]` | Autenticado | Listado y detalle |
| POST / PUT / DELETE | `/api/categorias[/{id}]` | ADMIN | Alta, modificación y baja |
| GET | `/api/movimientos?productoId=` | Autenticado | Historial paginado |
| POST | `/api/movimientos` | Autenticado | Registrar entrada, salida o ajuste |
| GET | `/api/usuarios` | ADMIN | Listar usuarios |
| PATCH | `/api/usuarios/{id}/rol?rol=ADMIN` | ADMIN | Cambiar rol |
| PATCH | `/api/usuarios/{id}/activo?activo=false` | ADMIN | Activar / desactivar |

### Filtros y paginación de productos

`GET /api/productos?nombre=monitor&categoriaId=1&precioMin=50&precioMax=300&bajoStock=true&page=0&size=10&sort=precio,desc`

Todos los filtros son opcionales y se combinan. Respuesta:

```json
{
  "contenido": [ { "id": 2, "sku": "INF-0002", "nombre": "Monitor 27\" QHD", "precio": 229.00,
                   "stock": 20, "stockMinimo": 5, "bajoStock": false,
                   "categoria": { "id": 1, "nombre": "Informática" }, "creadoEn": "..." } ],
  "pagina": 0, "tamano": 10, "totalElementos": 1, "totalPaginas": 1, "ultima": true
}
```

### Ejemplo con curl

```bash
TOKEN=$(curl -s -X POST localhost:8080/api/auth/login -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"Admin123!"}' | jq -r .token)

curl -s "localhost:8080/api/productos?bajoStock=true" -H "Authorization: Bearer $TOKEN"

curl -s -X POST localhost:8080/api/movimientos -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" -d '{"productoId":1,"tipo":"SALIDA","cantidad":2,"motivo":"Pedido 123"}'
```

### Errores

Todas las respuestas de error siguen el formato `ProblemDetail`:

```json
{ "status": 409, "title": "Conflicto",
  "detail": "Stock insuficiente para 'INF-0003': disponible 3, solicitado 5" }
```

`400` datos no válidos (incluye `errores` por campo) · `401` sin token o credenciales incorrectas ·
`403` sin permisos · `404` no encontrado · `409` duplicado, registro en uso o stock insuficiente.

## Tests

```bash
./mvnw test
```

Usan H2 en memoria, por lo que no necesitan Docker. Incluyen tests unitarios de la lógica de stock
(Mockito) y tests de integración del flujo completo (login JWT, roles, filtros, paginación, errores).
