package mx.edu.utez.cafeorigen.data.entities

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "usuarios",
    indices = [Index(value = ["correo"], unique = true)] // Regla de negocio: correo único
)
data class UsuarioEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val nombreCompleto: String,
    val correo: String,
    val contrasenaHash: String, // Guardada cifrada (SHA-256)
    val telefono: String,       // 10 dígitos
    val puesto: String,         // Ej. "Administrador", "Cajero", "Barista"
    val rol: String,            // "ADMINISTRADOR" o "EMPLEADO"
    val estado: String = "Activo" // "Activo" o "Inactivo"
)