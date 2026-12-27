# Ferretería Ricardo — Sistema Web de Gestión

![Java](https://img.shields.io/badge/Java-25-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.1.3-6DB33F?logo=springboot&logoColor=white)
![Spring MVC](https://img.shields.io/badge/Spring%20MVC-6DB33F)
![Spring Data JPA](https://img.shields.io/badge/Spring%20Data%20JPA-Hibernate-6DB33F)
![MySQL](https://img.shields.io/badge/MySQL-4479A1?logo=mysql&logoColor=white)
![Thymeleaf](https://img.shields.io/badge/Thymeleaf-005F0F?logo=thymeleaf&logoColor=white)
![Bootstrap](https://img.shields.io/badge/Bootstrap-5.3-7952B3?logo=bootstrap&logoColor=white)
![Maven](https://img.shields.io/badge/Maven-Wrapper-C71A36?logo=apachemaven&logoColor=white)

Aplicación web de gestión interna para una ferretería: **ventas, compras, inventario (Kardex), caja, clientes, proveedores y control de acceso por perfiles**, desarrollada con **Java 25, Spring Boot 4, Spring MVC, Spring Data JPA/Hibernate, MySQL, Thymeleaf y Bootstrap 5**.

> Proyecto académico desarrollado en equipo (Grupo 21) para el curso de **Marcos de Desarrollo Web** — Universidad Tecnológica del Perú (UTP), 2026.

---

## Descripción

**Ferretería Ricardo** es una aplicación web del lado del servidor que centraliza la operación diaria de una ferretería. Permite registrar productos, clientes, proveedores, ventas y compras; mantener el inventario actualizado mediante movimientos de Kardex; cobrar las ventas en Caja con emisión de recibo en PDF; y controlar el acceso a cada módulo según el perfil del usuario.

Los controladores **Spring MVC** atienden las solicitudes, los repositorios **Spring Data JPA** acceden a **MySQL** y las vistas **Thymeleaf** presentan la información con **Bootstrap 5**.

## Funcionalidades principales

### Acceso y seguridad
- Inicio y cierre de sesión de usuarios internos.
- Perfiles con permisos configurables: **administrador**, **vendedor**, **almacén** y **logística**.
- Interceptor que valida en cada solicitud la sesión y el estado activo de la cuenta.
- Contraseñas almacenadas con **PBKDF2** y sal aleatoria (nunca en texto plano).
- Autorregistro de usuarios para perfiles operativos (el perfil administrador no está disponible en el registro público).

### Módulos

| Módulo | Funcionalidades |
|---|---|
| **Gerencia** | Dashboard con indicadores (ventas, compras, stock bajo, valor de inventario, etc.); administración de usuarios; gestión de permisos por perfil. |
| **Ventas** | Registro de ventas con validación de stock, precio y producto activo; historial y edición; gestión de clientes; flujo de **delivery** (preparación → pago → programación → ruta → entrega) con registro de incidencias. |
| **Logística** | Registro de compras de mercadería (facturas de compra), actualización de precios y gestión de proveedores. |
| **Almacén** | Catálogo de productos (activo/inactivo), precios, stock, ajustes de inventario y consulta de movimientos de **Kardex**. |
| **Caja** | Ventas pendientes de cobro, registro del pago (relación 1 a 1 con el pedido), consulta, impresión y descarga del **recibo en PDF**. |

### Flujo de venta y cobro
1. El vendedor registra la venta seleccionando un cliente activo y los productos.
2. El servidor valida los datos, la existencia del producto, el precio y el stock disponible.
3. Al guardar, se crea el pedido, se descuenta el stock y se registra la salida en Kardex **dentro de una transacción**; un código de operación único evita duplicados por reenvío del formulario.
4. Sin delivery: la venta queda *Pendiente de pago* y pasa a Caja. Con delivery: queda *Pendiente de preparación* y se gestiona en Ventas → Delivery.
5. Caja registra método, importe, fecha y usuario del cobro, y emite el recibo en PDF.

> El PDF es un **recibo interno**; el sistema no está integrado con SUNAT ni con un proveedor de comprobantes electrónicos.

## Tecnologías

| Capa | Tecnologías |
|---|---|
| **Backend** | Java 25, Spring Boot 4.1.3, Spring MVC, Spring Data JPA, Hibernate, Maven Wrapper |
| **Frontend** | Thymeleaf, Bootstrap 5.3.3 (WebJars), HTML5, CSS3, JavaScript |
| **Base de datos** | MySQL 8 + MySQL Connector/J |
| **Seguridad** | Sesiones con interceptor, permisos por perfil, hash de contraseñas PBKDF2 |
| **Build** | Maven Wrapper (`mvnw` / `mvnw.cmd`) |

## Arquitectura y estructura del proyecto

```
src/main/java/com/gruporicardo/ferreteriaricardo/
├── controller/      Controladores MVC (Inicio, Producto, Pedido, FacturaCompra, Caja, Kardex, Usuario, ...)
├── model/           Entidades JPA (Usuario, Perfil, Cliente, Proveedor, Producto, Pedido, Pago, Kardex, ...)
├── repository/      Repositorios Spring Data JPA
├── security/        AutenticacionInterceptor, PermisosSistema, ClaveSegura, ConfiguracionWeb
├── service/         ComprobantePdfService (generación del recibo PDF)
└── FerreteriaricardoApplication.java

src/main/resources/
├── templates/       Vistas Thymeleaf por módulo (27 plantillas HTML)
├── static/          CSS, JavaScript e imágenes
└── application.properties
```

## Base de datos

El esquema de referencia está en [`ferreteria_ricardo.sql`](ferreteria_ricardo.sql) e incluye **12 tablas**:

`perfiles`, `perfil_permisos`, `usuarios`, `clientes`, `proveedores`, `productos`, `pedidos`, `pedido_detalles`, `facturas_compra`, `factura_compra_detalles`, `kardex`, `pagos`.

- Los perfiles y sus permisos iniciales se crean automáticamente al iniciar la aplicación (`InicializadorPerfiles`).
- El script `database/limpiar_esquema_anterior.sql` permite limpiar esquemas de versiones anteriores.
- Documentación técnica detallada: [`INFORME_TECNICO.md`](INFORME_TECNICO.md).

## Puesta en marcha

### Requisitos
- **JDK 25**
- **MySQL** (el proyecto usa por defecto el puerto `3308` y la base `ferreteria_ricardo`)
- **Git** (para clonar) — Maven se descarga automáticamente con el wrapper incluido

### 1. Clonar el repositorio
```bash
git clone https://github.com/Norbert0304/ferreteria-ricardo.git
cd ferreteria-ricardo
```

### 2. Crear la base de datos e importar el esquema
```bash
mysql -u root -p < ferreteria_ricardo.sql
```
El script crea la base `ferreteria_ricardo` y sus tablas. Si tu MySQL usa el puerto estándar `3306`, ajusta la URL en el paso siguiente.

### 3. Configurar las credenciales
Copia `.env.example` como `.env` y completa tus datos locales:

```bash
copy .env.example .env     # Windows (CMD)
cp .env.example .env       # Linux / macOS
```

```env
DB_URL=jdbc:mysql://localhost:3308/ferreteria_ricardo
DB_USERNAME=root
DB_PASSWORD=tu_contrasena
```

> El archivo `.env` **no se sube al repositorio** (está en `.gitignore`). También puedes definir `DB_URL`, `DB_USERNAME` y `DB_PASSWORD` como variables de entorno del sistema o de tu IDE.

### 4. Ejecutar la aplicación
```bash
.\mvnw.cmd spring-boot:run      # Windows
./mvnw spring-boot:run          # Linux / macOS
```

También puedes iniciar la aplicación desde **VS Code** (la configuración de `launch.json` carga automáticamente el archivo `.env`) o desde **IntelliJ IDEA** ejecutando `FerreteriaricardoApplication`.

Luego abre: **http://localhost:8080**

### 5. Primer usuario administrador
1. Regístrate en `/registro` con un perfil operativo (vendedor, almacén o logística).
2. Promueve esa cuenta a administrador desde MySQL:
   ```sql
   UPDATE usuarios SET perfil = 'administrador' WHERE usuario = 'tu_usuario';
   ```
3. Cierra sesión y vuelve a iniciar; ya podrás administrar usuarios y permisos desde **Gerencia**.

## Pruebas

El directorio `src/test/java` incluye pruebas de permisos, generación de comprobantes PDF y flujo de interfaces. Para ejecutarlas se requiere una base de datos MySQL accesible:

```bash
.\mvnw.cmd test
```

## Capturas de pantalla

<!--
Cuando tengas capturas reales de la aplicación, guárdalas en docs/screenshots/ y activa esta sección:

| Vista | Captura |
|---|---|
| Login | ![Login](docs/screenshots/login.png) |
| Dashboard | ![Dashboard](docs/screenshots/dashboard.png) |
| Ventas | ![Ventas](docs/screenshots/ventas.png) |
| Inventario / Kardex | ![Kardex](docs/screenshots/kardex.png) |
| Caja / Recibo PDF | ![Caja](docs/screenshots/caja.png) |
-->

## Próximos pasos

- Integración con SUNAT / comprobantes electrónicos.
- Catálogo de repartidores y vehículos para el delivery.
- Transporte asociado a las compras de mercadería.
- Alta guiada del primer administrador y datos de demostración.
- Pruebas automatizadas con base de datos de prueba (H2 / Testcontainers) e integración continua.
- Docker Compose para levantar aplicación + MySQL.

## Autor

**Norbert Alexis López Valdiviezo** — Estudiante de Ingeniería de Sistemas e Informática (UTP)

[LinkedIn](https://www.linkedin.com/in/norbertlopezv/) · [GitHub](https://github.com/Norbert0304) · norbertlopezv@gmail.com

### Contexto académico

Proyecto académico desarrollado en equipo (**Grupo 21**) para el curso de **Marcos de Desarrollo Web** de la **Universidad Tecnológica del Perú (UTP)**, 2026.
