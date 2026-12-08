package mx.edu.utez.cafeorigen.data

import android.util.Base64
import mx.edu.utez.cafeorigen.data.dao.CafeDao
import mx.edu.utez.cafeorigen.data.entities.ProductoEntity
import mx.edu.utez.cafeorigen.data.entities.UsuarioEntity
import java.io.ByteArrayOutputStream
import java.util.zip.Deflater
import java.util.zip.Inflater

object CatalogoCodec {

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

    private fun codificarCategoria(cat: String): String = when (cat) {
        "Bebidas calientes" -> "1"
        "Bebidas frías" -> "2"
        "Alimentos" -> "3"
        else -> cat.replace("~", "").replace(";", "").replace("|", "")
    }

    private fun decodificarCategoria(code: String): String = when (code) {
        "1" -> "Bebidas calientes"
        "2" -> "Bebidas frías"
        "3" -> "Alimentos"
        else -> code
    }

    /**
     * Genera un código ultra-compacto comprimido con toda la información de productos y empleados.
     * Ejemplo de salida: "CAT-eJwz1DMw1jHSMzAw..."
     */
    fun generarCodigoSincronizacion(
        productos: List<ProductoEntity>,
        empleados: List<UsuarioEntity>
    ): String {
        val prodsTexto = productos.joinToString(";") { p ->
            val nom = p.nombre.replace("~", "").replace(";", "").replace("|", "")
            val cat = codificarCategoria(p.categoria)
            val precioStr = if (p.precio % 1.0 == 0.0) p.precio.toInt().toString() else p.precio.toString()
            val est = if (p.estado == "Activo") "1" else "0"
            "${p.id}~$nom~$cat~$precioStr~$est"
        }

        val empsTexto = empleados.joinToString(";") { u ->
            val nom = u.nombreCompleto.replace("~", "").replace(";", "").replace("|", "")
            val puesto = u.puesto.replace("~", "").replace(";", "").replace("|", "")
            val rol = if (u.rol == "ADMINISTRADOR") "A" else "E"
            val est = if (u.estado == "Activo") "1" else "0"
            "${u.id}~$nom~${u.correo}~${u.contrasenaHash}~${u.telefono}~$puesto~$rol~$est"
        }

        val crudo = "$prodsTexto||$empsTexto"
        return "CAT-${comprimirABase64(crudo)}"
    }

    /**
     * Descomprime y aplica el código compacto en el teléfono del Empleado o Cliente.
     */
    suspend fun aplicarCodigoSincronizacion(
        codigoRaw: String,
        dao: CafeDao,
        incluirEmpleados: Boolean = true
    ): Result<String> {
        try {
            val limpio = codigoRaw.trim()
            if (!limpio.startsWith("CAT-", ignoreCase = true) || limpio.length < 10) {
                return Result.failure(Exception("Código inválido. Debe iniciar con CAT-"))
            }

            val payload = limpio.substring(4).trim()
            // Soporta tanto el nuevo formato comprimido como el anterior sin comprimir
            val contenido = if (payload.contains("||")) payload else descomprimirDesdeBase64(payload)

            if (!contenido.contains("||")) {
                return Result.failure(Exception("El código está dañado o incompleto."))
            }

            val bloques = contenido.split("||", limit = 2)
            val bloqueProds = bloques[0]
            val bloqueEmps = bloques[1]

            var productosActualizados = 0
            if (bloqueProds.isNotBlank()) {
                for (item in bloqueProds.split(";")) {
                    val campos = item.split("~")
                    if (campos.size == 5) {
                        val id = campos[0].toIntOrNull() ?: continue
                        val estado = if (campos[4] == "1" || campos[4].equals("Activo", true)) "Activo" else "Inactivo"
                        val producto = ProductoEntity(
                            id = id,
                            nombre = campos[1],
                            categoria = decodificarCategoria(campos[2]),
                            precio = campos[3].toDoubleOrNull() ?: continue,
                            estado = estado
                        )
                        dao.upsertProducto(producto)
                        productosActualizados++
                    }
                }
            }

            var empleadosActualizados = 0
            if (incluirEmpleados && bloqueEmps.isNotBlank()) {
                for (item in bloqueEmps.split(";")) {
                    val campos = item.split("~")
                    if (campos.size == 8) {
                        val id = campos[0].toIntOrNull() ?: continue
                        val rol = if (campos[6] == "A" || campos[6] == "ADMINISTRADOR") "ADMINISTRADOR" else "EMPLEADO"
                        val estado = if (campos[7] == "1" || campos[7].equals("Activo", true)) "Activo" else "Inactivo"
                        val usuario = UsuarioEntity(
                            id = id,
                            nombreCompleto = campos[1],
                            correo = campos[2],
                            contrasenaHash = campos[3],
                            telefono = campos[4],
                            puesto = campos[5],
                            rol = rol,
                            estado = estado
                        )
                        dao.upsertUsuario(usuario)
                        empleadosActualizados++
                    }
                }
            }

            return Result.success(
                if (incluirEmpleados)
                    "Sincronizado: $productosActualizados productos y $empleadosActualizados empleados."
                else
                    "Menú actualizado: $productosActualizados productos sincronizados."
            )
        } catch (e: Exception) {
            return Result.failure(Exception("No se pudo leer el código de actualización."))
        }
    }
}