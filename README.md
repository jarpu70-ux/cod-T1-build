# COD para Android

Versión 0.1.34 autónoma: genera T1 y T2, administra un catálogo local, escanea varios formatos y abre la plantilla de la aplicación oficial NIMBOT sin depender de COD.xlsx.

## Catálogo local

- Incluye como valores iniciales los cuatro productos T1 y los seis productos T2 del archivo original.
- Las ediciones y productos nuevos se guardan permanentemente en el teléfono.
- Restaurar catálogo original permite recuperar los valores iniciales.
- Cada formulario T1 y T2 permite restablecer únicamente los valores del producto abierto.
- Las fórmulas de T1 y T2 están implementadas directamente en Java.

## T1

1. Seleccionar un producto o Agregar otro código.
2. Editar nombre, código de 7 cifras, precio de 6 cifras y peso de 5 cifras.
3. Calcular el dígito verificador y generar CODE 128 con la geometría validada en la v0.1.6.
4. Guardar, abrir o compartir el PNG.
5. Cancelar desde la imagen para volver al formulario del mismo producto.

## T2

1. Seleccionar un producto o Agregar otro código.
2. Editar nombre, código de 7 cifras y los dos factores.
3. El tercer campo admite de 1 a 4 dígitos sin contar el punto decimal, tanto en productos nuevos como en los ya guardados.
4. Multiplicar los factores, redondear a dos decimales y convertir el importe a cinco posiciones: centenas, decenas, unidades, décimas y centésimas; las posiciones vacías se rellenan con cero.
5. Unir las 12 cifras, calcular el verificador y generar EAN-13.
6. Guardar, abrir o compartir el PNG.
7. Cancelar desde la imagen para volver al formulario del mismo producto.

El EAN-13 conserva la geometría de Codg: símbolo de 570 × 120 px, equivalente a 38 × 8 mm, módulos enteros de 6 px, números de aproximadamente 1 mm y barras uniformes.

## Escáner multiformato

El escáner detecta automáticamente:

- EAN-13
- EAN-8
- UPC-A
- UPC-E
- CODE 128

La lectura conserva su simbología real al volver a generar la imagen. El escáner usa Google Code Scanner; la generación multiformato usa ZXing Core.

## Diseño

La interfaz utiliza controles redondeados, degradados metálicos en acero y vino oscuro, campos con borde y un icono de T-bone estilizado sin antropomorfismo.

## NIMBOT

En la pantalla de la imagen generada, **IMPRIMIR EN NIMBOT**:

1. Guarda automáticamente un PNG nuevo en `Pictures/COD`, de modo que sea la imagen más reciente del selector.
2. Abre NIMBOT.
3. Espera 15 segundos.
4. Abre la plantilla blanca superior izquierda y detiene completamente la automatización.

La primera vez, Android solicitará activar **COD · Automatización NIMBOT** en Accesibilidad. El servicio permanece inactivo salvo cuando se pulsa el botón de impresión dentro de COD y cancela cualquier trabajo pendiente después de un minuto.

La versión 0.1.34 no pulsa Imagen, Álbum de fotos, Código QR ni Imprimir dentro de NIMBOT.

## Orden y catálogo de códigos escaneados

- En las listas T1 y T2, mantener presionado un producto permite arrastrarlo verticalmente. El nuevo orden se conserva al cerrar la aplicación.
- **AGREGAR OTRO CÓDIGO** y **VOLVER** permanecen fijos.
- La pantalla de inicio incluye **CATÁLOGO**.
- Los productos del catálogo se crean desde el PNG generado después de usar el escáner.
- Cada producto muestra primero su PNG, después el nombre y un campo **PESO** acompañado por **KG**.
- Al guardar e imprimir, el peso queda asociado al producto y su botón muestra **NOMBRE · PESO KG**.
- **GUARDAR E IMPRIMIR** crea siempre una copia PNG nueva y abre la plantilla blanca de NIMBOT.
- Toda la interfaz usa mayúsculas y tamaños de fuente más compactos.

## Navegación y papelera

- El botón Atrás de Android reproduce la acción de Volver en cada pantalla; desde Inicio cierra la aplicación normalmente.
- Mantener inmóvil un producto de T1, T2 o Catálogo durante dos segundos abre la confirmación **ELIMINAR PRODUCTO?**.
- Tocar fuera de cualquier confirmación la cancela.
- Los productos eliminados se conservan en **PAPELERA**, junto con su apartado de origen y todos sus datos.
- Mantener un producto de la papelera durante dos segundos permite restablecerlo al final de su apartado original o eliminarlo definitivamente.
- El contenido de la papelera persiste al cerrar la aplicación.
- En T1 y T2, mantener y desplazar el botón conserva el reordenamiento por arrastre.

La aplicación oficial NIMBOT debe estar instalada, la D110_M debe estar conectada desde ella y debe estar seleccionada la etiqueta T14×50.

## Compilación

Abrir el proyecto con Android Studio o ejecutar el flujo de GitHub utilizado anteriormente. La aplicación usa AndroidX y requiere acceso a Google Maven y Maven Central durante la compilación.
