# Pasteleria Mil Sabores - Backend

API REST desarrollada para la asignatura Desarrollo Fullstack II de Duoc UC.

## Tecnologias

- Java 17 o 21 (recomendado Java 21)
- Spring Boot 3.4.4
- Spring Security
- JWT
- Spring Data JPA
- MySQL
- Maven Wrapper
- Swagger / OpenAPI
- Webpay Plus Sandbox
- JUnit y JaCoCo

## 1. Requisitos previos

Instalar:

- Java JDK 21
- MySQL Server
- Git
- Visual Studio Code (opcional)
- MySQL Workbench o DBeaver (opcional)

Comprobar Java y Git:

```powershell
java -version
git --version
```

No es necesario instalar Maven porque el proyecto incluye Maven Wrapper.

## 2. Clonar el repositorio

```powershell
git clone -b feature/webpay https://github.com/Joweeell/MilSabores-Backend.git
cd MilSabores-Backend
```

## 3. Configurar MySQL

Iniciar MySQL Server y ejecutar las siguientes instrucciones SQL
desde una cuenta administradora de MySQL.

```sql
CREATE DATABASE IF NOT EXISTS milsabores
CHARACTER SET utf8mb4
COLLATE utf8mb4_unicode_ci;

CREATE USER IF NOT EXISTS 'milsabores_app'@'localhost'
IDENTIFIED BY 'CambiarClaveLocal';

GRANT ALL PRIVILEGES ON milsabores.*
TO 'milsabores_app'@'localhost';

FLUSH PRIVILEGES;
```

Reemplazar CambiarClaveLocal por una clave propia.

Spring Boot crea y actualiza automaticamente las tablas
mediante Hibernate.

## 4. Configurar variables de entorno

Ejecutar en PowerShell, dentro del proyecto:

```powershell
$env:DB_USERNAME="milsabores_app"

$env:DB_PASSWORD = [System.Net.NetworkCredential]::new("", (Read-Host "Clave MySQL" -AsSecureString)).Password

$env:DB_URL="jdbc:mysql://localhost:3306/milsabores?createDatabaseIfNotExist=true&serverTimezone=UTC"

$env:ADMIN_EMAIL="admin@duoc.cl"

$env:ADMIN_PASSWORD = [System.Net.NetworkCredential]::new("", (Read-Host "Clave administrador" -AsSecureString)).Password

$env:ADMIN_NAME="Administracion"

$env:FRONTEND_ORIGIN="http://localhost:5173"

$bytes = New-Object byte[] 32
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($bytes)
$env:JWT_SECRET = [Convert]::ToBase64String($bytes)
$rng.Dispose()
```

La clave del administrador inicial debe tener entre 4 y 10 caracteres.

El administrador se crea durante la inicializacion si no existe.
Cambiar ADMIN_PASSWORD no necesariamente modifica una cuenta existente.

Las variables deben configurarse nuevamente al abrir otra terminal.
No compartir ni subir claves privadas a GitHub.

## 5. Configurar Webpay Plus

La integracion utiliza exclusivamente el ambiente de pruebas
de Transbank, sin cobros reales.

Obtener las credenciales publicas de integracion de Webpay Plus
desde la documentacion oficial:

https://www.transbankdevelopers.cl/

Configurar en la misma terminal:

```powershell
$env:WEBPAY_COMMERCE_CODE = Read-Host "Codigo de comercio sandbox"
$env:WEBPAY_API_KEY = Read-Host "API Key sandbox"
$env:WEBPAY_RETURN_URL="http://localhost:8080/api/payments/return"
$env:WEBPAY_FRONTEND_URL="http://localhost:5173"
```

No utilizar credenciales de produccion ni tarjetas bancarias reales.

## 6. Iniciar el backend

En la misma terminal donde se configuraron las variables:

```powershell
.\mvnw.cmd spring-boot:run
```

Esperar hasta que aparezca:

Tomcat started on port 8080

El backend debe permanecer ejecutandose mientras se utiliza el frontend.

## 7. Accesos

- API: http://localhost:8080/api
- Swagger: http://localhost:8080/swagger-ui/index.html
- OpenAPI: http://localhost:8080/v3/api-docs
- Catalogo: http://localhost:8080/api/products
- Categorias: http://localhost:8080/api/categories

## 8. Funcionalidades

- Registro e inicio de sesion.
- Autenticacion JWT y renovacion de sesiones.
- Roles ADMIN, SELLER y CUSTOMER.
- Gestion de usuarios.
- Gestion de productos y categorias.
- Control de inventario y stock critico.
- Descuentos y ofertas.
- Gestion de pedidos.
- Pagos mediante Webpay Plus Sandbox.
- Registro de transacciones en MySQL.
- Formulario de contacto.
- Subida de imagenes de productos.

## 9. Subida de imagenes

Los administradores pueden subir imagenes JPG y PNG.

- Tamano maximo: 5 MB.
- Dimensiones maximas: 4096 x 4096 pixeles.
- Endpoint de subida: POST /api/admin/images
- Consulta publica: GET /api/images/{nombre}

Las imagenes se almacenan en uploads/products.
MySQL guarda la ruta correspondiente.

La carpeta uploads no se incluye en GitHub.
Debe respaldarse junto con la base de datos para conservar
las imagenes al cambiar de computador.

## 10. Base de datos

Tablas principales:

- users
- categories
- products
- customer_orders
- order_items
- payments
- refresh_tokens
- contact_messages

Consulta para revisar pagos y clientes:

```sql
SELECT
    p.id AS pago_id,
    u.name AS cliente,
    u.email AS correo,
    p.amount AS monto,
    p.status AS estado_pago,
    p.authorization_code,
    o.id AS pedido_id,
    o.status AS estado_pedido
FROM milsabores.payments p
JOIN milsabores.users u ON p.customer_id = u.id
LEFT JOIN milsabores.customer_orders o ON p.order_id = o.id
ORDER BY p.id DESC;
```

## 11. Compilacion y pruebas

```powershell
.\mvnw.cmd clean compile
.\mvnw.cmd test
.\mvnw.cmd clean verify
```

Reporte JaCoCo:

target/site/jacoco/index.html

Las pruebas anteriores a la integracion de Webpay deben
volver a ejecutarse y actualizarse cuando corresponda.

## 12. Problemas frecuentes

### Access denied for user

Revisar DB_USERNAME, DB_PASSWORD y los permisos de MySQL.

### Communications link failure

Comprobar que MySQL Server esta iniciado en el puerto 3306.

### JWT_SECRET no configurado

Ejecutar nuevamente el bloque de variables de entorno.

### JAVA_HOME incorrecto

Comprobar la instalacion de Java:

```powershell
java -version
where.exe java
```

### Puerto 8080 ocupado

Comprobar si existe otra instancia del backend ejecutandose.

```powershell
netstat -ano | findstr :8080
```

### El frontend no conecta

Comprobar que el backend esta iniciado y que el proxy de
Vite apunta a http://localhost:8080.

## 13. Estado de Webpay

Integracion academica en ambiente sandbox.
Se ha verificado un pago aprobado y su registro en MySQL.

Quedan pendientes pruebas adicionales de rechazo, abandono,
duplicidad y recuperacion de transacciones.

No utilizar en produccion sin completar estas validaciones.

## Repositorio frontend

https://github.com/Joweeell/FullStack_2_Transversal/tree/feature/webpay

## Proyecto academico

Duoc UC - Ingenieria en Informatica
Desarrollo Fullstack II
Pasteleria Mil Sabores
