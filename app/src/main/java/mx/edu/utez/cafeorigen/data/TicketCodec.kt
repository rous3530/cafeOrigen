package mx.edu.utez.cafeorigen.data

import mx.edu.utez.cafeorigen.data.dao.CafeDao
import mx.edu.utez.cafeorigen.data.entities.DetallePedidoClienteEntity
import mx.edu.utez.cafeorigen.data.entities.PedidoClienteEntity

data class ResultadoDecodificacionPedido(
    val pedido: PedidoClienteEntity,
    val detallesDisponibles: List<DetallePedidoClienteEntity>,
    val productosAgotados: List<String>
)

object TicketCodec {

    fun generarCodigoPedido(
        nombreCliente: String,
        items: List<Pair<Int, Int>>
    ): String {
        val nombreLimpio = nombreCliente.trim()
            .replace("|", "")
            .replace(":", "")
            .replace("\n", " ")
        val itemsTexto = items.joinToString(",") { "${it.first}x${it.second}" }
        return "CO-$nombreLimpio|$itemsTexto"
    }

    suspend fun decodificarPedido(
        codigoRaw: String,
        dao: CafeDao
    ): Result<ResultadoDecodificacionPedido> {
        try {
            val limpio = codigoRaw.trim()
            if (!limpio.startsWith("CO-", ignoreCase = true) || !limpio.contains("|")) {
                return Result.failure(Exception("Formato inválido. Debe iniciar con CO- (ej. CO-Juan|1x2,6x1)"))
            }

            val sinPrefijo = limpio.substring(3)
            val partes = sinPrefijo.split("|", limit = 2)
            val nombreCliente = partes[0].trim()
            val itemsParte = partes[1].trim()

            if (nombreCliente.isBlank() || itemsParte.isBlank()) {
                return Result.failure(Exception("El código está incompleto."))
            }

            val paresTexto = itemsParte.split(",")
            val detallesDisponibles = mutableListOf<DetallePedidoClienteEntity>()
            val productosAgotados = mutableListOf<String>()

            for (par in paresTexto) {
                val piezas = par.trim().lowercase().split("x")
                if (piezas.size != 2) {
                    return Result.failure(Exception("Detalle de producto inválido en '$par'."))
                }
                val productoId = piezas[0].toIntOrNull()
                    ?: return Result.failure(Exception("ID de producto inválido: '${piezas[0]}'."))
                val cantidad = piezas[1].toIntOrNull()
                    ?: return Result.failure(Exception("Cantidad inválida: '${piezas[1]}'."))

                if (cantidad <= 0) continue

                val producto = dao.obtenerProductoPorId(productoId)
                    ?: return Result.failure(Exception("El producto #$productoId no existe en el catálogo."))

                if (producto.estado != "Activo") {
                    productosAgotados.add("${cantidad}x ${producto.nombre}")
                } else {
                    detallesDisponibles.add(
                        DetallePedidoClienteEntity(
                            pedidoId = 0,
                            productoId = producto.id,
                            nombreProducto = producto.nombre,
                            precioUnitario = producto.precio,
                            cantidad = cantidad,
                            subtotal = producto.precio * cantidad
                        )
                    )
                }
            }

            if (detallesDisponibles.isEmpty()) {
                val listaAgotados = productosAgotados.joinToString(", ")
                return Result.failure(Exception("Pedido cancelado: ningún producto tiene existencias ($listaAgotados)."))
            }

            val total = detallesDisponibles.sumOf { it.subtotal }
            val pedido = PedidoClienteEntity(
                codigoTicket = limpio,
                nombreCliente = nombreCliente,
                fechaHoraMillis = System.currentTimeMillis(),
                total = total,
                estado = "Pendiente"
            )

            return Result.success(
                ResultadoDecodificacionPedido(
                    pedido = pedido,
                    detallesDisponibles = detallesDisponibles,
                    productosAgotados = productosAgotados
                )
            )
        } catch (e: Exception) {
            return Result.failure(Exception("No se pudo leer el código del pedido."))
        }
    }
}