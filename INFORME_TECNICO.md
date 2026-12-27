# Informe técnico: Ferretería Ricardo

## 1. Descripción

Ferretería Ricardo es una aplicación web de gestión interna para registrar productos, clientes, proveedores, ventas y compras, mantener el inventario y controlar los accesos según perfiles. El proceso de venta se completa con registro de pago, consulta e impresión del recibo y, si la venta requiere delivery, con su seguimiento desde Ventas.

El sistema se ejecuta como aplicación web del lado del servidor. Los controladores Spring MVC atienden las solicitudes, los repositorios Spring Data JPA acceden a MySQL, y las vistas Thymeleaf presentan los datos con Bootstrap.

## 2. Tecnologías

- Java 25.
- Spring Boot 4.1.3, Spring MVC y Spring Data JPA/Hibernate.
- MySQL Connector/J y base de datos MySQL.
- Thymeleaf y Bootstrap 5.3.3 servido mediante WebJars.
- Maven Wrapper para compilar y ejecutar el proyecto.

La configuración de conexión se encuentra en `src/main/resources/application.properties`. La contraseña de la base de datos no debe incluirse en capturas ni compartirse públicamente; para despliegues conviene administrarla como variable de entorno.

## 3. Organización del código

- `controller`: acceso, dashboard, productos, ventas, compras, clientes, proveedores, Kardex, usuarios, caja y logística.
- `model`: entidades que representan las tablas y relaciones persistentes.
- `repository`: consultas y operaciones CRUD con Spring Data JPA.
- `security`: validación de sesiones, permisos y codificación de contraseñas.
- `service`: generación del recibo PDF.
- `resources/templates`: páginas Thymeleaf agrupadas por módulo.
- `resources/static`: hojas de estilo, JavaScript e imágenes.
- `ferreteria_ricardo.sql`: esquema de referencia para MySQL.

## 4. Módulos e interfaces

| Módulo | Interfaces principales | Funciones |
|---|---|---|
| Acceso | `index.html`, `registro.html` | Iniciar sesión, validar credenciales y registrar usuarios internos. El perfil administrador no se ofrece en el autorregistro. |
| GERENCIA | `dashboard.html`, `usuarios/lista.html`, `usuarios/permisos.html` | El submódulo Dashboard muestra los indicadores. La administración de usuarios está disponible solo para el administrador. |
| VENTAS | `pedidos/formulario.html`, `pedidos/lista.html`, `pedidos/editar.html`, `pedidos/entregas.html`, `pedidos/comprobante.html`, `clientes/lista.html` | Registrar ventas, consultar historial, gestionar el delivery de ventas y mantener clientes. |
| LOGÍSTICA | `facturas/formulario.html`, `facturas/precios.html`, `facturas/editar.html`, `facturas/lista.html`, `proveedores/lista.html` | Registrar compras de mercadería y gestionar proveedores. No incluye transporte de compras. |
| ALMACÉN | `productos/listar.html`, `productos/formulario.html`, `kardex/lista.html` | Consultar y mantener productos, precios/stock y movimientos de inventario. |
| CAJA | `caja/lista.html`, `caja/pagar.html` | Consultar ventas pendientes, confirmar cobros y consultar o descargar el recibo PDF. |

El menú lateral y la pantalla de permisos usan los mismos cinco módulos y muestran dentro de cada uno sus submódulos. El delivery pertenece a Ventas; Logística agrupa compras y proveedores. No se mantienen enlaces duplicados a esas operaciones.

Los enlaces de retorno usan la primera ruta permitida para la sesión, por lo que también funcionan en perfiles sin acceso al dashboard. El retorno desde el seteo de precios conserva los datos de la compra. El acceso al menú y las acciones de escritura se controlan tanto en las vistas como en el interceptor del servidor.

## 5. Flujo de venta, cobro y recibo

1. El vendedor inicia una venta y selecciona un cliente activo.
2. Agrega productos y cantidades. La interfaz calcula los subtotales y total; el servidor vuelve a validar los datos, la existencia del producto, el precio y el stock disponible.
3. Al guardar se crea el pedido, se descuenta el stock y se registra un movimiento de salida en Kardex dentro de una transacción. Se utiliza un código de operación único para reconocer el reenvío accidental del mismo formulario.
4. Una venta sin delivery queda `Pendiente de pago` y se deriva a Caja. Una venta con delivery queda `Pendiente de preparación` y se muestra en Ventas > Delivery.
5. Caja registra el método, importe, fecha y usuario que cobra. La tabla `pagos` tiene una relación uno a uno con el pedido, por lo que un pedido no admite dos pagos.
6. Después del pago, se muestra un resumen con opciones para volver al historial, abrir/imprimir el PDF o descargarlo. El historial mantiene las opciones de abrir/imprimir y descargar para repetir la impresión luego.

El PDF se identifica como **RECIBO**. El número se forma a partir del ID de venta e incluye datos de cliente y vendedor, fecha, productos, cantidades, precios, subtotales, total y método de pago. El sistema no integra con SUNAT ni con un proveedor autorizado de comprobantes electrónicos.

## 6. Flujo de delivery en ventas y estados

Para los pedidos que requieren entrega:

1. La venta captura la dirección y el teléfono de contacto y deja el pedido en `Pendiente de preparación`.
2. Desde Ventas > Delivery, un usuario con permiso de delivery marca la preparación como `Preparado`.
3. Caja puede cobrar el pedido ya preparado.
4. Una vez pagado, Ventas registra el repartidor y, opcionalmente, el vehículo; el estado cambia a `Programado`.
5. Se puede cambiar a `En ruta`, registrar una `Incidencia` durante el trayecto y reanudar la ruta desde el mismo módulo de Ventas.
6. Solo un pedido pagado que esté `En ruta` puede confirmarse como `ENTREGADO`. Esta operación actualiza tanto el estado logístico como el estado del pedido.

Las ventas sin delivery siguen el flujo de venta y cobro sin requerir preparación, asignación de repartidor ni entrega. El delivery pertenece al módulo Ventas y no se mezcla con los procesos de compra.

## 7. Inventario y cancelaciones

El stock se descuenta una sola vez al guardar la venta. El pago y los cambios de estado del delivery no vuelven a alterar el inventario. La cancelación de una venta pendiente que no tenga delivery devuelve las unidades y genera movimientos de entrada en Kardex. Las ventas pagadas o con delivery no se cancelan desde la edición ordinaria.

Los productos tienen estado `Activo` o `Inactivo`. El catálogo permite dar de baja o reactivar sin borrar el historial, y la venta valida que el producto siga activo al confirmar. Los productos se bloquean durante la verificación y actualización del stock para reducir el riesgo de sobreventa por operaciones simultáneas.

## 8. Base de datos

El esquema de referencia ahora contiene 12 tablas:

1. `perfiles`
2. `perfil_permisos`
3. `usuarios`
4. `clientes`
5. `proveedores`
6. `productos`
7. `pedidos`
8. `pedido_detalles`
9. `facturas_compra`
10. `factura_compra_detalles`
11. `kardex`
12. `pagos`

Los datos del delivery de ventas se guardan en `pedidos`: indicador de entrega, dirección y teléfono, repartidor, vehículo y estado de entrega. No se creó una tabla de repartidores porque el flujo guarda la asignación por pedido. No se agregó una tabla ni seguimiento de transporte para compras.

El archivo SQL contiene el esquema para instalaciones nuevas. La configuración JPA usa `ddl-auto=update` para agregar las columnas y la tabla nuevas al iniciar sobre una base existente. No se pudo comprobar ni aplicar ese ajuste en la base local porque MySQL no respondió en `127.0.0.1:3308` durante la revisión.

Al iniciar, `InicializadorPerfiles` también prepara los perfiles y sus permisos, migra usuarios del antiguo perfil `cliente` a `vendedor` y limpia el índice único de perfil y la columna obsoleta de permisos por usuario si todavía existen. Estos cambios no se ejecutaron durante esta auditoría porque MySQL no estaba disponible.

## 9. Seguridad y permisos

Los perfiles considerados son `vendedor`, `almacen`, `logistico` y `administrador`. El administrador conserva todos los permisos. Los valores iniciales de vendedor incluyen ventas, clientes, caja y delivery; almacén se limita a Kardex; logística tiene acceso a compras y proveedores, sin acceso a ventas. Los permisos se editan agrupados en los cinco módulos y se comparten entre las cuentas del mismo perfil. La migración elimina los permisos antiguos del módulo de logística y conserva los demás permisos configurados.

El interceptor valida la sesión y el estado activo de la cuenta en cada solicitud. La contraseña se almacena con PBKDF2 y sal aleatoria. El registro público rechaza la creación de administradores; ese perfil debe asignarse desde la administración interna.

## 10. Pruebas realizadas y límites

- La compilación Maven y la compilación de clases de prueba con JDK 25 terminaron correctamente tras agrupar el menú y los permisos en cinco módulos.
- No se ejecutaron las pruebas automatizadas en esta revisión. La conexión a MySQL local sigue sin estar disponible, por lo que tampoco se validó el flujo contra la base activa.
- La comprobación TCP a MySQL en `127.0.0.1:3308` falló. Por esa razón no se ejecutó el test de contexto de Spring ni pruebas de extremo a extremo contra datos reales: el test existente arranca la aplicación y su inicializador puede modificar el esquema de la base.
- No se pudo comprobar desde el navegador el registro efectivo de un pago, la persistencia en la base activa, la descarga/impresión en la máquina del usuario ni las transiciones completas de un delivery.
- No se generaron capturas de las nuevas interfaces porque la aplicación no pudo conectarse a la base local.

Cuando la aplicación vuelva a tener conexión con MySQL, agregar capturas reales de: lista de Caja y formulario de cobro en el apartado de módulos; resumen del pago y PDF abierto; pantalla Ventas > Delivery con un pedido `En ruta` y otro `ENTREGADO`.

Para completar la validación manual, iniciar MySQL y la aplicación, crear una venta sin delivery y otra con delivery, comprobar el stock/Kardex tras cada una, registrar los pagos, volver a abrir y descargar sus recibos desde el historial y llevar la segunda venta por `Preparado` → pago → `Programado` → `En ruta` → `ENTREGADO`. También probar un reenvío del mismo formulario y un segundo intento de cobro.

## 11. Archivos principales agregados o ajustados

- Agregados: `controller/CajaController.java`, `controller/EntregaVentaController.java`, `controller/ComprobanteVentaController.java`, `model/Pago.java`, `repository/PagoRepository.java`, `service/ComprobantePdfService.java`, `templates/caja/lista.html`, `templates/caja/pagar.html`, `templates/pedidos/entregas.html` y `templates/pedidos/comprobante.html`.
- Ajustados: `Pedido`, `PedidoController`, `PedidoRepository`, `Perfil`, `InicioController`, `PermisosSistema`, `InicializadorPerfiles`, el menú lateral, la pantalla de permisos por perfil, las vistas de ventas y `ferreteria_ricardo.sql`.

La auditoría encontró y corrigió también el requisito de producto activo, añadió bloqueos de fila para evitar conflictos de stock en ventas, compras y cancelaciones, y bloqueos de pedido para cobros/transiciones logísticas. Limitó la cancelación a ventas nuevas pendientes de pago y ajustó la autorización de las rutas de compras (`/facturas`) y de los alias (`/pedidos`, `/productos`).

## 12. Limitaciones pendientes

- No hay integración SUNAT; el PDF es únicamente una constancia interna.
- No se administra un catálogo de repartidores ni vehículos; los datos se registran por pedido.
- No se implementa transporte para las compras de mercadería.
- No se almacena una dirección permanente en la ficha del cliente; la dirección se captura por cada pedido con entrega.
- La base MySQL local debe estar disponible para validar migración y pruebas de extremo a extremo.
