package mx.edu.utez.cafeorigen.data

import android.util.Base64
import mx.edu.utez.cafeorigen.data.dao.CafeDao
import mx.edu.utez.cafeorigen.data.entities.DetalleVentaEntity
import mx.edu.utez.cafeorigen.data.dao.VentaConDetalles
import mx.edu.utez.cafeorigen.data.entities.VentaEntity
import java.io.ByteArrayOutputStream
import java.util.zip.Deflater
import java.util.zip.Inflater
import kotlin.collections.joinToString

object VentasCodec {

    private fun comprimirABase64(texto: String): String {
        val input = texto.toByteArray(Charsets.UTF_8)
        val deflater = Deflater(Deflater.BEST_COMPRESSION)
        deflater.setInput(input)
        deflater.finish()

        val outputStream = ByteArrayOutputStream(input.size)
        val buffer = ByteArray(1024)
        while (!deflater.finished()) {
            val count = deflater.deflate(buffer)
            outputStream.write(buffer, 0, count)
        }
        deflater.end()
        return Base64.encodeToString(
            outputStream.toByteArray(),
            Base64.NO_WRAP or Base64.URL_SAFE or Base64.NO_PADDING
        )
    }

    private fun descomprimirDesdeBase64(base64: String): String {
        val comprimido = Base64.decode(base64, Base64.NO_WRAP or Base64.URL_SAFE or Base64.NO_PADDING)
        val inflater = Inflater()
        inflater.setInput(comprimido)

        val outputStream = ByteArrayOutputStream(comprimido.size * 2)
        val buffer = ByteArray(1024)
        while (!inflater.finished()) {
            val count = inflater.inflate(buffer)
            if (count == 0 && inflater.needsInput()) break
            outputStream.write(buffer, 0, count)
        }
        inflater.end()
        return outputStream.toString(Charsets.UTF_8.name())
    }

    /**
     * Genera un código compacto VEN-... con todas las ventas del empleado y su desglose de productos.
     */
    fun generarCodigoVentas(ventas: List<VentaConDetalles>): String {
        val bloques = ventas.joinToString(";;") { item ->
            val v = item.venta
            val empNom = v.empleadoNombre.replace("~", "").replace(";", "").replace("|", "")
            val pagoCode = if (v.formaPago == "Efectivo") "E" else "T"
            val totalStr = if (v.total % 1.0 == 0.0) v.total.toInt().toString() else v.total.toString()

            val detsTexto = item.detalles.joinToString(",") { d ->
                val prodNom = d.nombreProducto.replace("~", "").replace(";", "").replace("|", "").replace(",", "")
                val puStr = if (d.precioUnitario % 1.0 == 0.0) d.precioUnitario.toInt().toString() else d.precioUnitario.toString()
                "${d.productoId}~$prodNom~$puStr~${d.cantidad}"
            }

            "${v.folio}~${v.fechaHoraMillis}~${v.empleadoId}~$empNom~$pagoCode~$totalStr|$detsTexto"
        }
        return "VEN-${comprimirABase64(bloques)}"
    }

    /**
     * Importa el corte de ventas al historial del Administrador evitando ventas duplicadas.
     */
    suspend fun importarCodigoVentas(
        codigoRaw: String,
        dao: CafeDao
    ): Result<String> {
        try {
            val limpio = codigoRaw.trim()
            if (!limpio.startsWith("VEN-", ignoreCase = true) || limpio.length < 10) {
                return Result.failure(Exception("Código inválido. Debe iniciar con VEN-"))
            }

            val payload = limpio.substring(4).trim()
            val contenido = descomprimirDesdeBase64(payload)

            if (contenido.isBlank()) {
                return Result.failure(Exception("El código de ventas está vacío."))
            }

            var importadas = 0
            var omitidasDuplicadas = 0

            for (registro in contenido.split(";;")) {
                if (registro.isBlank() || !registro.contains("|")) continue
                val partes = registro.split("|", limit = 2)
                val camposVenta = partes[0].split("~")
                val bloqueDetalles = partes[1]

                if (camposVenta.size != 6) continue

                val folioOriginal = camposVenta[0]
                val fechaMillis = camposVenta[1].toLongOrNull() ?: continue
                val empId = camposVenta[2].toIntOrNull() ?: 1
                val empNombre = camposVenta[3]
                val formaPago = if (camposVenta[4] == "E") "Efectivo" else "Tarjeta"
                val total = camposVenta[5].toDoubleOrNull() ?: continue

                // Evita duplicados si el empleado envía el mismo corte dos veces
                val yaExiste = dao.existeVentaRegistrada(folioOriginal, fechaMillis, empNombre) > 0
                if (yaExiste) {
                    omitidasDuplicadas++
                    continue
                }

                // Genera un folio único si el dispositivo Admin ya tiene ocupado el folioOriginal
                val folioSeguro = if (dao.existeFolio(folioOriginal) > 0) {
                    "$folioOriginal-E$empId-${fechaMillis % 10000}"
                } else {
                    folioOriginal
                }

                // Asegura que empleadoId exista en la tabla usuarios local para cumplir FOREIGN KEY
                val empleadoLocalId = if (dao.existeUsuarioPorId(empId) > 0) empId else 1

                val ventaNueva = VentaEntity(
                    folio = folioSeguro,
                    fechaHoraMillis = fechaMillis,
                    empleadoId = empleadoLocalId,
                    empleadoNombre = empNombre,
                    formaPago = formaPago,
                    total = total
                )

                val detallesNuevos = mutableListOf<DetalleVentaEntity>()
                if (bloqueDetalles.isNotBlank()) {
                    for (detStr in bloqueDetalles.split(",")) {
                        val cDet = detStr.split("~")
                        if (cDet.size == 4) {
                            val prodId = cDet[0].toIntOrNull() ?: 1
                            val prodNom = cDet[1]
                            val pu = cDet[2].toDoubleOrNull() ?: 0.0
                            val cant = cDet[3].toIntOrNull() ?: 1
                            val prodLocalId = if (dao.existeProductoPorId(prodId) > 0) prodId else 1
                            detallesNuevos.add(
                                DetalleVentaEntity(
                                    ventaId = 0,
                                    productoId = prodLocalId,
                                    nombreProducto = prodNom,
                                    precioUnitario = pu,
                                    cantidad = cant,
                                    subtotal = pu * cant
                                )
                            )
                        }
                    }
                }

                dao.registrarVentaCompleta(ventaNueva, detallesNuevos)
                importadas++
            }

            return Result.success(
                when {
                    importadas > 0 && omitidasDuplicadas > 0 ->
                        "Se agregaron $importadas ventas nuevas ($omitidasDuplicadas ya existían)."
                    importadas > 0 ->
                        "Se importaron $importadas ventas al historial."
                    else ->
                        "Todas las ventas de este código ($omitidasDuplicadas) ya estaban registradas."
                }
            )
        } catch (e: Exception) {
            return Result.failure(Exception("Error al importar código de ventas: ${e.message}"))
        }
    }

}