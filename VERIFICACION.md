# Verificación de COD 0.1.34

## Fórmulas autónomas

Las fórmulas ya no leen ni modifican un libro de Excel.

Caso T1:

- Código: 2503524
- Precio: 008490
- Peso: 00732
- Resultado: 2503524008490007320

Caso T2:

- Código de producto: 0201088
- Segundo campo: 32
- Tercer campo: 0.95
- Producto: 30.40
- Importe de cinco cifras: 03040
- Resultado EAN-13: 0201088030402

El tercer campo T2 acepta de 1 a 4 dígitos sin contar el punto decimal. El producto se redondea a centésimas y se representa con cinco posiciones fijas; por ejemplo, `1 × 1 = 00100`, `10 × 1.2 = 01200` y `1 × 12.34 = 01234`.

Las pruebas de núcleo validan el checksum y el recorrido de codificación y decodificación.

## Catálogo

Los productos originales se cargan la primera vez. Las ediciones y altas posteriores se guardan mediante preferencias privadas de Android. La restauración reemplaza el catálogo local por los valores iniciales.

Cada formulario puede recuperar los valores originales del producto abierto sin alterar los demás productos. En productos añadidos por el usuario, el botón recupera los últimos valores guardados; en un alta todavía no guardada, limpia los campos.

Después de generar la imagen, Cancelar vuelve al formulario del mismo producto con sus datos capturados.

La navegación mantiene una acción de regreso específica por pantalla para que el botón Atrás de Android coincida con Volver. T1, T2 y Catálogo comparten el mismo detector de pulsación: dos segundos sin movimiento abren la eliminación, mientras que el desplazamiento de T1 y T2 inicia el arrastre. La papelera guarda el tipo de producto, su identificador y todos sus campos; al restablecer, se añade al final del apartado de origen.

## Escáner

Google Code Scanner queda configurado para EAN-13, EAN-8, UPC-A, UPC-E y CODE 128. El formato informado por el escáner se conserva al regenerar la imagen. EAN-13 mantiene el renderizador exacto de Codg; los otros formatos se generan mediante ZXing Core.

## Recursos

- XML de interfaz validado.
- Iconos incluidos en cinco densidades Android.
- AndroidX activado.
- Fuentes Java verificadas contra Android API 35; las pruebas del núcleo CODE 128/EAN-13 finalizaron correctamente.
- Integridad del ZIP verificada antes de entregar.

## NIIMBOT D110_M

- La aplicación oficial identificada es `com.gengcon.android.jccloudprinter`.
- COD guarda un PNG nuevo antes de abrir NIMBOT para que aparezca como la foto más reciente.
- El servicio de accesibilidad actúa únicamente cuando existe un trabajo iniciado desde COD y lo cancela después de un minuto.
- El recorrido se limita a esperar 15 segundos, abrir la plantilla blanca superior izquierda y detener el servicio.
- No se pulsa Imagen, Álbum de fotos, QR, Aceptar ni Imprimir.
- Los seis PNG Codg de referencia decodifican correctamente y coinciden sin diferencias con Start A + primer dígito + cambio a C.
- Cada PNG Codg usa 156 módulos de 6 px, con un tramo de barras de 936 px dentro de un lienzo de 1000 px.
- El uso compartido del PNG incluye `ClipData` y permisos explícitos de lectura para las aplicaciones receptoras.
