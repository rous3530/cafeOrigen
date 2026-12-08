package mx.edu.utez.cafeorigen.data.dao

import androidx.room.*
import kotlinx.coroutines.flow.Flow
import mx.edu.utez.cafeorigen.data.entities.*

// Clase auxiliar para leer una venta junto con sus productos (RF 1.4, RF 2.10, RF 3.7)
data class VentaConDetalles(
    @Embedded val venta: VentaEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "ventaId"
    )
    val detalles: List<DetalleVentaEntity>
)

data class PedidoConDetalles(
    @Embedded val pedido: PedidoClienteEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "pedidoId"
    )
    val detalles: List<DetallePedidoClienteEntity>
)

@Dao
interface CafeDao {

    // ================= 1. INICIO DE SESIÓN Y USUARIOS (RF 2.1 - 2.5, RF 3.1) =================

    @Query("SELECT * FROM usuarios WHERE LOWER(correo) = LOWER(:correo) LIMIT 1")
    suspend fun buscarUsuarioPorCorreo(correo: String): UsuarioEntity?

    @Query("SELECT COUNT(*) FROM usuarios WHERE LOWER(correo) = LOWER(:correo) AND id != :excludeId")
    suspend fun existeCorreo(correo: String, excludeId: Int = 0): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertarUsuario(usuario: UsuarioEntity): Long

    @Update
    suspend fun actualizarUsuario(usuario: UsuarioEntity)

    @Query("UPDATE usuarios SET estado = :nuevoEstado WHERE id = :usuarioId")
    suspend fun cambiarEstadoUsuario(usuarioId: Int, nuevoEstado: String)

    @Query("""
        SELECT * FROM usuarios 
        WHERE rol = 'EMPLEADO'
        AND (:busqueda = '' OR nombreCompleto LIKE '%' || :busqueda || '%')
        AND (:estado = 'Todos' OR estado = :estado)
        ORDER BY nombreCompleto ASC
    """)
    fun observarEmpleados(busqueda: String = "", estado: String = "Todos"): Flow<List<UsuarioEntity>>

    @Query("SELECT * FROM usuarios WHERE rol = 'EMPLEADO' ORDER BY nombreCompleto ASC")
    suspend fun obtenerListaEmpleados(): List<UsuarioEntity>


    // ================= 2. PRODUCTOS Y MENÚ (RF 1.1, 1.2, 2.6 - 2.9, 3.2) =================

    @Query("SELECT COUNT(*) FROM productos WHERE LOWER(nombre) = LOWER(:nombre) AND id != :excludeId")
    suspend fun existeProductoPorNombre(nombre: String, excludeId: Int = 0): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertarProducto(producto: ProductoEntity): Long

    @Update
    suspend fun actualizarProducto(producto: ProductoEntity)

    @Query("UPDATE productos SET estado = :nuevoEstado WHERE id = :productoId")
    suspend fun cambiarEstadoProducto(productoId: Int, nuevoEstado: String)

    // Para Cliente (RF 1.1) y Empleado (RF 3.2): SOLO productos Activos
    @Query("""
        SELECT * FROM productos 
        WHERE estado = 'Activo'
        AND (:busqueda = '' OR nombre LIKE '%' || :busqueda || '%')
        AND (:categoria = 'Todas' OR categoria = :categoria)
        ORDER BY categoria ASC, nombre ASC
    """)
    fun observarProductosActivos(busqueda: String = "", categoria: String = "Todas"): Flow<List<ProductoEntity>>

    // Para Administrador (RF 2.7): Activos e Inactivos
    @Query("""
        SELECT * FROM productos 
        WHERE (:busqueda = '' OR nombre LIKE '%' || :busqueda || '%')
        AND (:categoria = 'Todas' OR categoria = :categoria)
        AND (:estado = 'Todos' OR estado = :estado)
        ORDER BY categoria ASC, nombre ASC
    """)
    fun observarTodosLosProductos(
        busqueda: String = "",
        categoria: String = "Todas",
        estado: String = "Todos"
    ): Flow<List<ProductoEntity>>

    @Query("SELECT * FROM productos WHERE id = :id LIMIT 1")
    suspend fun obtenerProductoPorId(id: Int): ProductoEntity?


    // ================= 3. VENTAS Y DETALLES (RF 1.4, 2.10, 2.11, 3.3 - 3.7) =================

    @Insert
    suspend fun insertarVenta(venta: VentaEntity): Long

    @Insert
    suspend fun insertarDetallesVenta(detalles: List<DetalleVentaEntity>)

    // Transacción atómica para confirmar venta (RF 3.6)
    @Transaction
    suspend fun registrarVentaCompleta(venta: VentaEntity, detalles: List<DetalleVentaEntity>): Long {
        val idVentaGenerado = insertarVenta(venta)
        val detallesConId = detalles.map { it.copy(ventaId = idVentaGenerado.toInt()) }
        insertarDetallesVenta(detallesConId)
        return idVentaGenerado
    }

    @Query("SELECT COUNT(*) FROM ventas")
    suspend fun contarTotalVentas(): Int

    // Consulta de ventas para Administrador (RF 2.10): de más reciente a más antigua
    @Transaction
    @Query("""
        SELECT * FROM ventas
        WHERE fechaHoraMillis BETWEEN :inicioMillis AND :finMillis
        AND (:empleadoId IS NULL OR empleadoId = :empleadoId)
        AND (:formaPago = 'Todas' OR formaPago = :formaPago)
        ORDER BY fechaHoraMillis DESC
    """)
    fun observarVentasAdmin(
        inicioMillis: Long,
        finMillis: Long,
        empleadoId: Int? = null,
        formaPago: String = "Todas"
    ): Flow<List<VentaConDetalles>>

    // Consulta de "Mis ventas" para Empleado (RF 3.7): solo las suyas
    @Transaction
    @Query("""
        SELECT * FROM ventas
        WHERE empleadoId = :empleadoId
        AND fechaHoraMillis BETWEEN :inicioMillis AND :finMillis
        ORDER BY fechaHoraMillis DESC
    """)
    fun observarMisVentas(
        empleadoId: Int,
        inicioMillis: Long,
        finMillis: Long
    ): Flow<List<VentaConDetalles>>

    @Transaction
    @Query("SELECT * FROM ventas WHERE id = :ventaId LIMIT 1")
    suspend fun obtenerVentaPorId(ventaId: Int): VentaConDetalles?

    // ================= 4. PEDIDOS DE CLIENTES EN MOSTRADOR =================

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertarPedidoCliente(pedido: PedidoClienteEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarDetallesPedidoCliente(detalles: List<DetallePedidoClienteEntity>)

    @Transaction
    suspend fun crearPedidoCliente(
        pedido: PedidoClienteEntity,
        detalles: List<DetallePedidoClienteEntity>
    ): Long {
        val nuevoId = insertarPedidoCliente(pedido)
        if (nuevoId > 0L) {
            val detallesConId = detalles.map { it.copy(pedidoId = nuevoId.toInt()) }
            insertarDetallesPedidoCliente(detallesConId)
        }
        return nuevoId
    }

    @Query("SELECT COUNT(*) FROM pedidos_clientes")
    suspend fun contarTotalPedidosClientes(): Int

    // Lista de pedidos pendientes filtrable por nombre del cliente o código de ticket
    @Transaction
    @Query("""
        SELECT * FROM pedidos_clientes
        WHERE estado = 'Pendiente'
        AND (:busqueda = '' OR nombreCliente LIKE '%' || :busqueda || '%' OR codigoTicket LIKE '%' || :busqueda || '%')
        ORDER BY fechaHoraMillis ASC
    """)
    fun observarPedidosPendientes(busqueda: String = ""): Flow<List<PedidoConDetalles>>

    @Query("UPDATE pedidos_clientes SET estado = 'Atendido' WHERE id = :pedidoId")
    suspend fun marcarPedidoComoAtendido(pedidoId: Int)

    @Upsert
    suspend fun upsertProducto(producto: ProductoEntity)

    @Upsert
    suspend fun upsertUsuario(usuario: UsuarioEntity)

    @Query("UPDATE pedidos_clientes SET estado = 'Cancelado' WHERE id = :pedidoId")
    suspend fun cancelarPedidoCliente(pedidoId: Int)

    @Query("DELETE FROM detalle_pedidos_clientes WHERE id = :detalleId")
    suspend fun eliminarDetallePedidoCliente(detalleId: Int)

    @Query("UPDATE pedidos_clientes SET total = :nuevoTotal WHERE id = :pedidoId")
    suspend fun actualizarTotalPedidoCliente(pedidoId: Int, nuevoTotal: Double)

    @Query("SELECT * FROM productos WHERE LOWER(nombre) = LOWER(:nombre) LIMIT 1")
    suspend fun buscarProductoPorNombre(nombre: String): ProductoEntity?

    @Query("SELECT COUNT(*) FROM ventas WHERE folio = :folio AND fechaHoraMillis = :fechaMillis AND empleadoNombre = :empleadoNombre")
    suspend fun existeVentaRegistrada(folio: String, fechaMillis: Long, empleadoNombre: String): Int

    @Query("SELECT COUNT(*) FROM usuarios WHERE id = :id")
    suspend fun existeUsuarioPorId(id: Int): Int

    @Query("SELECT COUNT(*) FROM productos WHERE id = :id")
    suspend fun existeProductoPorId(id: Int): Int

    @Transaction
    @Query("SELECT * FROM ventas WHERE fechaHoraMillis BETWEEN :inicioMillis AND :finMillis ORDER BY fechaHoraMillis DESC")
    fun observarVentasAdmin(inicioMillis: Long, finMillis: Long): Flow<List<VentaConDetalles>>

    @Query("SELECT COUNT(*) FROM ventas WHERE folio = :folio")
    suspend fun existeFolio(folio: String): Int

}