# Estado de la versión 0.1.34

## Implementado

- Eliminada la selección y lectura de COD.xlsx.
- Fórmulas T1 y T2 integradas directamente.
- El tercer campo T2 admite entre 1 y 4 dígitos sin contar el separador decimal, incluso al editar un producto seleccionado.
- El producto T2 se expresa en cinco posiciones fijas: centenas, decenas, unidades, décimas y centésimas, rellenadas con ceros cuando corresponde.
- Catálogo inicial con los productos actuales.
- Persistencia local de ediciones y productos nuevos.
- Restauración del catálogo original con confirmación.
- Restauración individual desde cada formulario T1 y T2.
- Regreso desde la imagen generada al formulario del mismo producto.
- Automatización reducida a abrir la plantilla blanca de NIMBOT después de 15 segundos.
- El servicio se detiene inmediatamente después de abrir la plantilla y no realiza ninguna acción adicional.
- Botón renombrado a **IMPRIMIR EN NIMBOT**.
- Interfaz completa en mayúsculas con tipografía más compacta.
- Reordenamiento vertical por arrastre de los productos T1 y T2 con persistencia local.
- Los botones **AGREGAR OTRO CÓDIGO** y **VOLVER** quedan fuera del área reordenable.
- Nuevo catálogo persistente de códigos creados desde el escáner.
- Vista de producto del catálogo con PNG, nombre, PESO, KG y **GUARDAR E IMPRIMIR**.
- Peso persistente por producto y visible junto al nombre en cada botón del catálogo.
- Cada uso de **GUARDAR E IMPRIMIR** crea un PNG nuevo para conservarlo como la imagen más reciente.
- El servicio permanece inerte fuera de un trabajo solicitado desde COD y caduca después de un minuto.
- EAN-13 conservado en 38 × 8 mm con números de aproximadamente 1 mm.
- CODE 128 conserva exactamente el patrón Codg: Start A, primer dígito y cambio a Code Set C.
- Los seis PNG Codg aportados coinciden píxel por píxel con el codificador integrado: 156 módulos, 6 px por módulo y barras de x=32 a x=967.
- El PNG mantiene el lienzo Codg original de 1000 × 211 px y el tramo de barras de 936 px; NIMBOT realiza el ajuste físico en su propio formato T14×50.
- Escáner para EAN-13, EAN-8, UPC-A, UPC-E y CODE 128.
- Regeneración de cada lectura conservando su formato.
- Geometría EAN-13 de Codg conservada sin barras extendidas.
- Interfaz rediseñada con botones metálicos, bordes y esquinas redondeadas.
- Nuevo icono de T-bone estilizado y no antropomorfizado.
- Uso compartido de PNG reforzado con `ClipData` y permisos explícitos de lectura.
- Corregida la declaración de excepción del renderizador ZXing que impedía compilar la versión 0.1.30.
- Corregido el recorte visual del borde superior del campo de peso en el catálogo.
- Añadido el botón **GUARDAR**, que actualiza únicamente el catálogo y no crea imágenes en la galería.
- El escáner detecta códigos ya registrados y permite conservarlos o reemplazarlos antes de continuar.
- Reestructurada la fila de peso para impedir que el borde superior del campo quede recortado.
- Añadido el campo **PESO** con la abreviatura **KG** en la pantalla del PNG generado desde el escáner.
- El peso capturado durante el alta se guarda y aparece directamente en el producto nuevo del catálogo.
- El botón Atrás propio de Android vuelve a la pantalla anterior según el flujo de COD.
- Pulsación inmóvil de dos segundos para enviar productos T1, T2 y Catálogo a la papelera.
- Papelera persistente con restauración al final del apartado original y eliminación definitiva.
- Ventanas de eliminación y restauración cancelables tocando fuera de ellas.
- El arrastre de T1 y T2 sigue disponible al mantener y desplazar el producto.
- Versión actualizada a 0.1.34.

## Verificación

- T1: 2503524 + 008490 + 00732 → 2503524008490007320.
- T2: 0201088 + (32 × 0.95 → 03040) → 0201088030402.
- Validación interna de checksum EAN-13 y CODE 128.
- Dependencia de Excel ausente del flujo y del código de producción.
- MainActivity, catálogo, renderizadores y servicio compilados para verificación contra Android API 35 usando sustitutos locales de las dependencias externas.
- XML de manifiesto, servicio y recursos validado.
- Recursos de icono incluidos para mdpi, hdpi, xhdpi, xxhdpi y xxxhdpi.

## Pendiente

Compilar con el flujo de GitHub y probar en el teléfono (el entorno local no pudo descargar el complemento Android de Gradle):

- Persistencia del catálogo después de cerrar la aplicación.
- Lectura física de cada formato admitido.
- Primera activación del servicio en Accesibilidad.
- Apertura física de la plantilla blanca de NIMBOT después de 15 segundos.
- Apariencia de degradados y elevación según la versión de Android.
- Guardado y uso compartido de imágenes.
