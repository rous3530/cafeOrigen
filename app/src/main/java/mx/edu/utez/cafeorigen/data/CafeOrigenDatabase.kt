package mx.edu.utez.cafeorigen.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import mx.edu.utez.cafeorigen.data.dao.CafeDao
import mx.edu.utez.cafeorigen.data.entities.*
import java.security.MessageDigest

@Database(
    entities = [
        UsuarioEntity::class,
        ProductoEntity::class,
        VentaEntity::class,
        DetalleVentaEntity::class,
        PedidoClienteEntity::class,
        DetallePedidoClienteEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class CafeOrigenDatabase : RoomDatabase() {

    abstract fun cafeDao(): CafeDao

    companion object {
        @Volatile
        private var INSTANCE: CafeOrigenDatabase? = null

        fun getDatabase(context: Context): CafeOrigenDatabase {
            return INSTANCE ?: synchronized(this) {
                val appContext = context.applicationContext
                val instance = Room.databaseBuilder(
                    appContext,
                    CafeOrigenDatabase::class.java,
                    "cafe_origen_db"
                )
                    .fallbackToDestructiveMigration()
                    .addCallback(SeedDatabaseCallback(appContext))
                    .build()
                INSTANCE = instance
                instance
            }
        }

        fun cifrarPassword(password: String): String {
            val bytes = MessageDigest.getInstance("SHA-256").digest(password.toByteArray())
            return bytes.joinToString("") { "%02x".format(it) }
        }
    }

    private class SeedDatabaseCallback(private val context: Context) : Callback() {
        override fun onOpen(db: SupportSQLiteDatabase) {
            super.onOpen(db)
            CoroutineScope(Dispatchers.IO).launch {
                val dao = getDatabase(context).cafeDao()
                if (dao.buscarUsuarioPorCorreo("admin@cafeorigen.com") == null) {

                    // 1. Usuarios iniciales
                    dao.insertarUsuario(
                        UsuarioEntity(
                            nombreCompleto = "Administrador General",
                            correo = "admin@cafeorigen.com",
                            contrasenaHash = cifrarPassword("admin123"),
                            telefono = "7771234567",
                            puesto = "Gerente",
                            rol = "ADMINISTRADOR",
                            estado = "Activo"
                        )
                    )
                    dao.insertarUsuario(
                        UsuarioEntity(
                            nombreCompleto = "Lucero Bahena",
                            correo = "empleado@cafeorigen.com",
                            contrasenaHash = cifrarPassword("empleado123"),
                            telefono = "7779876543",
                            puesto = "Cajero / Barista",
                            rol = "EMPLEADO",
                            estado = "Activo"
                        )
                    )
                    dao.insertarUsuario(
                        UsuarioEntity(
                            nombreCompleto = "Oswaldo Valentin",
                            correo = "inactivo@cafeorigen.com",
                            contrasenaHash = cifrarPassword("12345678"),
                            telefono = "7775554433",
                            puesto = "Barista",
                            rol = "EMPLEADO",
                            estado = "Inactivo"
                        )
                    )

                    // 2. Productos iniciales
                    val productosIniciales = listOf(
                        ProductoEntity(nombre = "Café Americano", categoria = "Bebidas calientes", precio = 35.00, estado = "Activo"),
                        ProductoEntity(nombre = "Capuchino Clásico", categoria = "Bebidas calientes", precio = 48.00, estado = "Activo"),
                        ProductoEntity(nombre = "Latte Vainilla", categoria = "Bebidas calientes", precio = 52.00, estado = "Activo"),
                        ProductoEntity(nombre = "Chocolate Artesanal", categoria = "Bebidas calientes", precio = 45.00, estado = "Inactivo"),
                        ProductoEntity(nombre = "Cold Brew", categoria = "Bebidas frías", precio = 55.00, estado = "Activo"),
                        ProductoEntity(nombre = "Frappé Mocha", categoria = "Bebidas frías", precio = 62.00, estado = "Activo"),
                        ProductoEntity(nombre = "Té Helado de Durazno", categoria = "Bebidas frías", precio = 40.00, estado = "Activo"),
                        ProductoEntity(nombre = "Croissant de Mantequilla", categoria = "Alimentos", precio = 38.00, estado = "Activo"),
                        ProductoEntity(nombre = "Rebanada Pastel de Zanahoria", categoria = "Alimentos", precio = 58.00, estado = "Activo"),
                        ProductoEntity(nombre = "Galleta Chispas de Chocolate", categoria = "Alimentos", precio = 25.00, estado = "Activo")
                    )
                    productosIniciales.forEach { dao.insertarProducto(it) }

                    // 3. Pedidos iniciales de clientes en espera
                    val p1Id = dao.insertarPedidoCliente(
                        PedidoClienteEntity(
                            codigoTicket = "PED-001",
                            nombreCliente = "Arantza Hernández",
                            fechaHoraMillis = System.currentTimeMillis() - 300_000,
                            total = 110.00,
                            estado = "Pendiente"
                        )
                    ).toInt()
                    dao.insertarDetallesPedidoCliente(
                        listOf(
                            DetallePedidoClienteEntity(pedidoId = p1Id, productoId = 2, nombreProducto = "Capuchino Clásico", precioUnitario = 48.00, cantidad = 1, subtotal = 48.00),
                            DetallePedidoClienteEntity(pedidoId = p1Id, productoId = 6, nombreProducto = "Frappé Mocha", precioUnitario = 62.00, cantidad = 1, subtotal = 62.00)
                        )
                    )

                    val p2Id = dao.insertarPedidoCliente(
                        PedidoClienteEntity(
                            codigoTicket = "PED-002",
                            nombreCliente = "Melisa Sánchez",
                            fechaHoraMillis = System.currentTimeMillis() - 120_000,
                            total = 95.00,
                            estado = "Pendiente"
                        )
                    ).toInt()
                    dao.insertarDetallesPedidoCliente(
                        listOf(
                            DetallePedidoClienteEntity(pedidoId = p2Id, productoId = 1, nombreProducto = "Café Americano", precioUnitario = 35.00, cantidad = 2, subtotal = 70.00),
                            DetallePedidoClienteEntity(pedidoId = p2Id, productoId = 10, nombreProducto = "Galleta Chispas de Chocolate", precioUnitario = 25.00, cantidad = 1, subtotal = 25.00)
                        )
                    )
                }
            }
        }
    }
}