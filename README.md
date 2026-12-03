# Mil Sabores Backend

API REST de la tienda online Pastelería Mil Sabores, desarrollada con Spring Boot 3, Java 17, Spring Security, JPA y MySQL. Este repositorio es independiente del frontend React.

## Requisitos

- Java 17
- Maven 3.9+
- Docker Desktop

## Preparar MySQL

En PowerShell, desde la raíz de este repositorio:

```powershell
Copy-Item .env.example .env
```

Reemplaza `DB_PASSWORD` y `MYSQL_ROOT_PASSWORD` en `.env`, y define una contraseña segura en `ADMIN_PASSWORD`. Luego inicia MySQL:

```powershell
docker compose --env-file .env up -d
```

## Iniciar la API

Spring Boot no carga automáticamente archivos `.env`. En PowerShell define las variables necesarias antes de iniciar Maven:

```powershell
$env:DB_URL = "jdbc:mysql://localhost:3306/milsabores?createDatabaseIfNotExist=true&serverTimezone=UTC"
$env:DB_USERNAME = "milsabores_app"
$env:DB_PASSWORD = "tu_clave_local"
$env:ADMIN_EMAIL = "admin@milsabores.cl"
$env:ADMIN_PASSWORD = "define_una_clave_segura"
$env:FRONTEND_ORIGIN = "http://localhost:5173"
mvn spring-boot:run
```

La API queda disponible en `http://localhost:8080`. En el primer inicio crea las categorías y productos de ejemplo. También crea el usuario administrador configurado en el entorno si todavía no existe.

## Seguridad y roles

- Clientes pueden comprar y consultar sus propios pedidos.
- Vendedores pueden consultar productos y pedidos, incluido el detalle.
- Administradores pueden gestionar productos, categorías, usuarios, pedidos y el resumen de ventas.
- El registro público siempre crea cuentas `CUSTOMER`; no permite asignar privilegios.
- Las contraseñas se guardan con BCrypt. La sesión usa una cookie `HttpOnly` y las operaciones de escritura requieren CSRF.
- El inventario y los precios se verifican en el servidor al crear pedidos.

## Endpoints

| Método | Endpoint | Acceso |
| --- | --- | --- |
| GET | `/api/auth/csrf` | Público |
| POST | `/api/auth/register`, `/api/auth/login` | Público, con CSRF |
| GET | `/api/auth/me` | Sesión iniciada |
| POST | `/api/auth/logout` | Sesión iniciada, con CSRF |
| GET | `/api/products`, `/api/products/{id}`, `/api/categories` | Público |
| POST, GET | `/api/orders` | Cliente |
| GET | `/api/seller/products`, `/api/seller/orders` | Vendedor o administrador |
| GET | `/api/seller/products/{id}`, `/api/seller/orders/{id}` | Vendedor o administrador |
| GET, POST, PUT, DELETE | `/api/admin/products`, `/api/admin/categories` | Administrador |
| GET, PUT, DELETE | `/api/admin/users` | Administrador |
| GET, PUT | `/api/admin/orders` | Administrador |
| GET | `/api/admin/dashboard` | Administrador |
