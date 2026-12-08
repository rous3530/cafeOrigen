package mx.edu.utez.cafeorigen.data.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "ventas",
    foreignKeys = [
        ForeignKey(
            entity = UsuarioEntity::class,
            parentColumns = ["id"],
            childColumns = ["empleadoId"],
            onDelete = ForeignKey.RESTRICT // Nunca borrar historial si se desactiva empleado
        )
    ],
    indices = [Index(value = ["empleadoId"]), Index(value = ["folio"], unique = true)]
)
data class VentaEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val folio: String,          // Número único asignado por el sistema (ej. "V-0001")
    val fechaHoraMillis: Long,  // Timestamp para ordenar de más reciente a más antigua y filtrar fechas
    val empleadoId: Int,
    val empleadoNombre: String, // Guardado para consultas rápidas y resumen
    val formaPago: String,      // "Efectivo" o "Tarjeta"
    val total: Double
)

@Entity(
    tableName = "detalle_ventas",
    foreignKeys = [
        ForeignKey(
            entity = VentaEntity::class,
            parentColumns = ["id"],
            childColumns = ["ventaId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["ventaId"])]
)
data class DetalleVentaEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val ventaId: Int,
    val productoId: Int,
    val nombreProducto: String, // Congelado al momento de la venta
    val precioUnitario: Double, // Congelado al momento de la venta (RF 2.8)
    val cantidad: Int,
    val subtotal: Double
)