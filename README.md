# Dentmarc
Proyecto web de tienda online de productos para uso dental

## Avance 02 · Panel de administración

Panel web independiente (Spring Boot + Thymeleaf) en `/admin`, protegido con Spring Security. Solo entran usuarios con rol `ADMINISTRADOR`.

**Módulos:** Resumen, Productos, Inventario, Categorías, Clientes y Usuarios y roles.

**Cómo ejecutarlo**

1. Tener MySQL en `localhost:3306` (la base `dentmarcdb` se crea sola). Si tus credenciales de MySQL son distintas a las configuradas en `application.properties`, define las variables de entorno `DB_USERNAME` y `DB_PASSWORD`.
2. Desde la carpeta `Dentmarc`, ejecutar `.\mvnw.cmd spring-boot:run` (Linux/macOS: `./mvnw spring-boot:run`).
3. La tienda para clientes se abre normalmente en <http://localhost:8080/> (también está disponible en `/inicio`).
4. Para entrar al panel administrativo, cambia directamente la ruta en el navegador a <http://localhost:8080/admin/login>. El formulario envía el inicio de sesión por `POST /admin/login`; al autenticarse correctamente, el sistema redirige a `/admin/resumen`.

La tienda y el panel son partes de la misma aplicación: no se necesita cambiar el puerto ni iniciar otro programa. El panel requiere una cuenta con rol `ADMINISTRADOR`.

**Datos mock iniciales** (se insertan al arrancar si las tablas están vacías)

| Rol | Correo | Contraseña |
| --- | --- | --- |
| Administrador | `admin@dentmarc.mx` | `Admin123!` |
| Cliente | `mariana@clinicadental.mx` | `Cliente123!` |

**Documentación:** [`Dentmarc/docs/modelo-de-datos.md`](Dentmarc/docs/modelo-de-datos.md) contiene la justificación de SQL, el diagrama UML y el modelo entidad–relación.

> CSRF permanece habilitado para los formularios web; la API `/api/**` es stateless y se protege con JWT.

**Tecnologías:** Java 21, Spring Boot, Spring MVC, Thymeleaf, Spring Security,
Spring Data JPA/Hibernate, MySQL, H2 para pruebas, Bean Validation y JJWT.

**Estructura general:**
- `Dentmarc/src/main/java/.../api/`: endpoints REST, DTOs y autenticación JWT.
- `Dentmarc/src/main/java/.../models/`, `repository/` y `service/`: persistencia y lógica de negocio.
- `Dentmarc/src/main/resources/templates/` y `static/`: pantallas del storefront y JavaScript que consume la API con Fetch.
- `Dentmarc/src/test/`: pruebas de integración con base H2.
- `Dentmarc/postman/`: colección y entorno local para probar la API.

## Avances 3 y 4 · API REST y storefront de clientes

La API para el storefront está disponible bajo `/api/v1`. Los catálogos y la
autenticación son públicos; cuenta y carrito requieren
`Authorization: Bearer <JWT>`. Los controladores REST usan DTOs, Bean
Validation y errores JSON estructurados. Las pantallas Thymeleaf de catálogo, autenticación,
cuenta y carrito consumen la API; el flujo del panel de administración se conserva.

| Pantalla/acción | Endpoint | ¿JWT? |
| --- | --- | --- |
| Registro de cliente | `POST /api/v1/customers` | No |
| Inicio de sesión | `POST /api/v1/tokens` | No |
| Navegación por categorías | `GET /api/v1/categories` | No |
| Catálogo y búsqueda | `GET /api/v1/products?search=&categoryId=` | No |
| Detalle de producto | `GET /api/v1/products/{id}` | No |
| Mi cuenta | `GET /api/v1/account` | Sí |
| Actualizar datos de cuenta | `PUT /api/v1/account` | Sí |
| Ver carrito | `GET /api/v1/cart` | Sí |
| Agregar producto al carrito | `POST /api/v1/cart/items` | Sí |
| Actualizar o quitar producto | `PUT/DELETE /api/v1/cart/items/{productId}` | Sí |
| Crear pedido desde el carrito | `POST /api/v1/orders` | Sí |
| Consultar historial/detalle de pedidos | `GET /api/v1/orders[/{id}]` | Sí |

El checkout registra la dirección de entrega, guarda una copia de los productos y
precios, descuenta existencias y registra los movimientos de inventario. Los
pedidos comienzan con estado `RECIBIDO` y cada cliente solo puede consultar los
suyos. El pago en línea no está integrado; cerrar sesión no necesita endpoint:
el JWT es stateless y solo se descarta en el navegador.

**Postman** (archivos en `Dentmarc/postman/`):
1. Importa `Dentmarc-Storefront.postman_collection.json` y `Dentmarc-Local.postman_environment.json`.
2. Selecciona el entorno **Dentmarc local**.
3. Ejecuta primero **1. Autenticación → Iniciar sesión**: guarda el JWT en la variable `jwt` y las peticiones protegidas lo envían solas.
4. La carpeta **5. Casos de error** demuestra las respuestas 400, 401, 404 y 409.
5. Puedes correr toda la colección con el Collection Runner.

Las variables `productId`, `categoryId`, `search` y `soldOutProductId` se pueden cambiar en el entorno.

**JWT:** se configura con `JWT_SECRET` (mínimo 32 bytes) y
`JWT_EXPIRATION_MS` (por defecto, 3 600 000 ms). El valor predeterminado es
solo para desarrollo local; reemplázalo antes de cualquier despliegue.

Ejemplo de autenticación:

```http
POST /api/v1/tokens
Content-Type: application/json

{"email":"mariana@clinicadental.mx","contrasenia":"Cliente123!"}
```

La respuesta incluye `token`; envíalo como `Authorization: Bearer <token>` al
consultar `/api/v1/account` o `/api/v1/cart`.

**Pruebas:** desde `Dentmarc`, ejecutar `.\mvnw.cmd test`.
