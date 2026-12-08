package mx.edu.utez.cafeorigen.data.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "pedidos_clientes",
    indices = [Index(value = ["codigoTicket"], unique = true)]
)
data class PedidoClienteEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val codigoTicket: String,       // Ej. "PED-001"
    val nombreCliente: String,      // Ej. "Arantza Hernández"
    val fechaHoraMillis: Long,
    val total: Double,
    val estado: String = "Pendiente" // "Pendiente" o "Atendido"
)

@Entity(
    tableName = "detalle_pedidos_clientes",
    foreignKeys = [
        ForeignKey(
            entity = PedidoClienteEntity::class,
            parentColumns = ["id"],
            childColumns = ["pedidoId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["pedidoId"])]
)
data class DetallePedidoClienteEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val pedidoId: Int,
    val productoId: Int,
    val nombreProducto: String,
    val precioUnitario: Double,
    val cantidad: Int,
    val subtotal: Double
)