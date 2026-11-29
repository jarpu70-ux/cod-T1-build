package com.muse.niimbot

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/** Java-friendly printing entry point used by COD. */
object CodNiimbotPrinter {
    private const val LABEL_WIDTH_PX = 96
    private const val LABEL_LENGTH_PX = 400
    private const val EAN13_BARS_LENGTH_PX = 304 // 38 mm × 8 px/mm
    // The user-specified physical target is 47 mm for the bar span itself.
    // At 203 dpi this is 376 feed-direction dots, centered on the 50 mm label.
    private const val CODE128_BARS_LENGTH_PX = 376
    private const val EXPECTED_MODEL_ID = 2320

    interface Listener {
        fun onStatus(message: String)
        fun onSuccess()
        fun onError(message: String)
    }

    /**
     * Prints the same generated barcode twice: first at density 3, then at density 5.
     * The second job starts only after the printer confirms completion of the first one.
     */
    @JvmStatic
    fun printTwoDensities(context: Context, source: Bitmap, listener: Listener) {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        scope.launch {
            var printer: NiimbotPrinter? = null
            var prepared: Bitmap? = null
            try {
                listener.onStatus("Preparando etiqueta…")
                val label = prepareForD110M(source)
                prepared = label

                listener.onStatus("Conectando con NIIMBOT D110_M…")
                val connector = NiimbotPrinterConnector(context.applicationContext)
                val transport = connector.connect(scope)
                val activePrinter = NiimbotPrinter(transport, scope)
                printer = activePrinter
                val info = activePrinter.connect()
                if (info.modelId != EXPECTED_MODEL_ID) {
                    throw NiimbotException(
                        "La impresora conectada es ${info.modelName}; se requiere una NIIMBOT D110_M."
                    )
                }

                listener.onStatus("Imprimiendo densidad 1 (1 de 2)…")
                activePrinter.printBitmap(label, density = 1, labelType = 1, copies = 1)

                listener.onStatus("Imprimiendo densidad 2 (2 de 2)…")
                activePrinter.printBitmap(label, density = 2, labelType = 1, copies = 1)

                listener.onSuccess()
            } catch (error: Exception) {
                listener.onError(localizedMessage(error))
            } finally {
                printer?.disconnect()
                prepared?.recycle()
                scope.cancel()
            }
        }
    }

    /**
     * COD images use a 211 px canvas with the useful content between approximately
     * y=20 and y=200. Cropping that area preserves the requested 8 mm bars and 1 mm
     * numbers when fitted to the D110_M's 96 px (12 mm) printhead. Filtered scaling
     * followed by Floyd–Steinberg dithering reproduces the serrated fractional edges
     * observed in NIIMBOT's own rasterization. The barcode is centered on a 50 mm label.
     */
    private fun prepareForD110M(source: Bitmap): Bitmap {
        val cropTop = (source.height * 20 / 211).coerceIn(0, source.height - 1)
        val cropBottom = (source.height * 200 / 211).coerceIn(cropTop + 1, source.height)
        val bounds = findBarBounds(source)
        val cropped = Bitmap.createBitmap(
            source, bounds.first, cropTop, bounds.second - bounds.first, cropBottom - cropTop
        )
        val contentLength = contentLengthPx(source.width, bounds.second - bounds.first)
        val scaled = Bitmap.createScaledBitmap(cropped, contentLength, LABEL_WIDTH_PX, true)
        if (cropped !== source) cropped.recycle()
        val landscape = scaled.copy(Bitmap.Config.ARGB_8888, true)
        if (landscape !== scaled) scaled.recycle()
        floydSteinbergDither(landscape)

        val rotation = Matrix().apply { postRotate(90f) }
        val portrait = Bitmap.createBitmap(
            landscape, 0, 0, landscape.width, landscape.height, rotation, false
        )
        if (portrait !== landscape) landscape.recycle()
        require(portrait.width == LABEL_WIDTH_PX && portrait.height == contentLength) {
            "No se pudo preparar el código para la etiqueta NIIMBOT."
        }

        val label = Bitmap.createBitmap(
            LABEL_WIDTH_PX, LABEL_LENGTH_PX, Bitmap.Config.ARGB_8888
        )
        label.eraseColor(Color.WHITE)
        val top = (LABEL_LENGTH_PX - contentLength) / 2f
        Canvas(label).drawBitmap(portrait, 0f, top, null)
        portrait.recycle()
        return label
    }

    /**
     * Converts the filtered grayscale edges to the printer's 1-bit raster while
     * preserving fractional bar widths across adjacent rows. Pure black and white
     * pixels remain unchanged; only antialiased edge coverage becomes serrated.
     */
    private fun floydSteinbergDither(bitmap: Bitmap) {
        val width = bitmap.width
        val height = bitmap.height
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
        val luminance = DoubleArray(pixels.size)
        for (i in pixels.indices) {
            val pixel = pixels[i]
            luminance[i] = (((pixel shr 16) and 0xFF) * 299
                + ((pixel shr 8) and 0xFF) * 587
                + (pixel and 0xFF) * 114) / 1000.0
        }

        fun addError(x: Int, y: Int, value: Double) {
            if (x !in 0 until width || y !in 0 until height) return
            val index = y * width + x
            luminance[index] = (luminance[index] + value).coerceIn(0.0, 255.0)
        }

        for (y in 0 until height) {
            for (x in 0 until width) {
                val index = y * width + x
                val oldValue = luminance[index]
                val newValue = if (oldValue < 128.0) 0.0 else 255.0
                pixels[index] = if (newValue == 0.0) Color.BLACK else Color.WHITE
                val error = oldValue - newValue
                addError(x + 1, y, error * 7.0 / 16.0)
                addError(x - 1, y + 1, error * 3.0 / 16.0)
                addError(x, y + 1, error * 5.0 / 16.0)
                addError(x + 1, y + 1, error / 16.0)
            }
        }
        bitmap.setPixels(pixels, 0, width, 0, 0, width, height)
    }

    private fun contentLengthPx(sourceWidth: Int, barsWidth: Int): Int {
        if (sourceWidth >= 900) return CODE128_BARS_LENGTH_PX
        if (sourceWidth in 600..700) return EAN13_BARS_LENGTH_PX
        return (barsWidth * 8f / 15f).toInt().coerceIn(200, LABEL_LENGTH_PX - 16)
    }

    private fun findBarBounds(source: Bitmap): Pair<Int, Int> {
        val yStart = (source.height * 32 / 211).coerceIn(0, source.height - 1)
        val yEnd = (source.height * 152 / 211).coerceIn(yStart + 1, source.height)
        var left = source.width
        var right = -1
        for (x in 0 until source.width) {
            var black = false
            for (y in yStart until yEnd) {
                val pixel = source.getPixel(x, y)
                val luminance = (((pixel shr 16) and 0xFF) * 299
                    + ((pixel shr 8) and 0xFF) * 587
                    + (pixel and 0xFF) * 114) / 1000
                if (luminance < 128) {
                    black = true
                    break
                }
            }
            if (black) {
                if (x < left) left = x
                right = x
            }
        }
        if (right < left) return 0 to source.width
        return left to (right + 1)
    }

    private fun localizedMessage(error: Exception): String {
        val message = error.message.orEmpty()
        return when {
            message.contains("No NIIMBOT D110_M", ignoreCase = true) ->
                "No se encontró la D110_M. Enciéndela, activa Bluetooth y Ubicación, y desconéctala de la aplicación NIIMBOT antes de reintentar."
            message.contains("BLE scan", ignoreCase = true) ->
                "No se pudo buscar la D110_M por Bluetooth. Activa Bluetooth y Ubicación, y comprueba el permiso de Dispositivos cercanos."
            message.contains("BLE connect", ignoreCase = true) ->
                "Se encontró la D110_M, pero no aceptó la conexión. Desconéctala de la aplicación NIIMBOT y vuelve a intentar."
            message.contains("Bluetooth is turned off", ignoreCase = true) ->
                "Bluetooth está apagado. Actívalo y vuelve a intentar."
            message.contains("could be reached", ignoreCase = true) ->
                "No se pudo conectar con la D110_M. Comprueba que esté encendida, cercana y desconectada de la aplicación NIIMBOT."
            message.isNotBlank() -> message
            else -> "No se pudo completar la impresión."
        }
    }
}
