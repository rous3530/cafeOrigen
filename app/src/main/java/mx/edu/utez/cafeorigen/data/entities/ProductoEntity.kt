package mx.edu.utez.cafeorigen.data.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "productos")
data class ProductoEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val nombre: String,
    val categoria: String,
    val precio: Double,
    val estado: String = "Activo",
    val stock: Int = 20,
    val imagenPath: String? = null
)