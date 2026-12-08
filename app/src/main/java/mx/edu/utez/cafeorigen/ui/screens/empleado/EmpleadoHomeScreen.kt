package mx.edu.utez.cafeorigen.ui.screens.empleado

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import mx.edu.utez.cafeorigen.data.CafeOrigenDatabase
import mx.edu.utez.cafeorigen.data.CatalogoCodec
import mx.edu.utez.cafeorigen.data.TicketCodec
import mx.edu.utez.cafeorigen.data.dao.PedidoConDetalles
import mx.edu.utez.cafeorigen.data.entities.DetallePedidoClienteEntity
import mx.edu.utez.cafeorigen.data.entities.DetalleVentaEntity
import mx.edu.utez.cafeorigen.data.entities.ProductoEntity
import mx.edu.utez.cafeorigen.data.entities.UsuarioEntity
import mx.edu.utez.cafeorigen.data.entities.VentaEntity
import mx.edu.utez.cafeorigen.ui.screens.EtiquetaCampoObligatorio
import mx.edu.utez.cafeorigen.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Share

data class ItemCarritoPOS(
    val producto: ProductoEntity,
    val cantidad: Int
) {
    val subtotal: Double get() = producto.precio * cantidad
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmpleadoHomeScreen(
    empleadoActual: UsuarioEntity,
    onCerrarSesion: () -> Unit
) {
    val context = LocalContext.current
    val dao = remember { CafeOrigenDatabase.getDatabase(context).cafeDao() }

    // 0 = Nueva venta, 1 = Productos disponibles, 2 = Mis ventas (RF 3.1)
    var tabSeleccionada by remember { mutableIntStateOf(0) }

    Scaffold(
        containerColor = CafeNeutralBg,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(CafePrimary)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalCafe,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Café Origen POS",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = CafePrimary
                            )
                            Text(
                                text = "Atiende: ${empleadoActual.nombreCompleto}",
                                fontSize = 11.sp,
                                color = CafeTextSecondary
                            )
                        }
                    }
                },
                actions = {
                    TextButton(
                        onClick = onCerrarSesion,
                        colors = ButtonDefaults.textButtonColors(contentColor = CafeErrorRed)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = "Cerrar sesión",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Cerrar sesión", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CafeSurfaceWhite)
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = CafeSurfaceWhite,
                tonalElevation = 8.dp
            ) {
                NavigationBarItem(
                    selected = tabSeleccionada == 0,
                    onClick = { tabSeleccionada = 0 },
                    icon = { Icon(Icons.Rounded.PointOfSale, contentDescription = null) },
                    label = { Text("Nueva venta", fontWeight = FontWeight.SemiBold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color.White,
                        indicatorColor = CafePrimary,
                        selectedTextColor = CafePrimary
                    )
                )
                NavigationBarItem(
                    selected = tabSeleccionada == 1,
                    onClick = { tabSeleccionada = 1 },
                    icon = { Icon(Icons.Rounded.RestaurantMenu, contentDescription = null) },
                    label = { Text("Productos", fontWeight = FontWeight.SemiBold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color.White,
                        indicatorColor = CafePrimary,
                        selectedTextColor = CafePrimary
                    )
                )
                NavigationBarItem(
                    selected = tabSeleccionada == 2,
                    onClick = { tabSeleccionada = 2 },
                    icon = { Icon(Icons.Rounded.ReceiptLong, contentDescription = null) },
                    label = { Text("Mis ventas", fontWeight = FontWeight.SemiBold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color.White,
                        indicatorColor = CafePrimary,
                        selectedTextColor = CafePrimary
                    )
                )
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when (tabSeleccionada) {
                0 -> SeccionNuevaVentaPOS(dao = dao, empleadoActual = empleadoActual)
                1 -> SeccionProductosDisponibles(dao = dao)
                2 -> SeccionMisVentas(dao = dao, empleadoActual = empleadoActual)
            }
        }
    }
}

// --- PESTAÑA 1: LISTA DE PEDIDOS DE CLIENTES POR TICKET ---
@Composable
private fun SeccionNuevaVentaPOS(
    dao: mx.edu.utez.cafeorigen.data.dao.CafeDao,
    empleadoActual: UsuarioEntity
) {
    var codigoExternoInput by remember { mutableStateOf("") }
    var errorCodigoExterno by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    var busquedaTicket by remember { mutableStateOf("") }
    val pedidosPendientes by dao.observarPedidosPendientes(busquedaTicket)
        .collectAsState(initial = emptyList())

    var pedidoSeleccionado by remember { mutableStateOf<PedidoConDetalles?>(null) }
    var avisoAgotadosModal by remember { mutableStateOf<List<String>>(emptyList()) }
    var formaPago by remember { mutableStateOf<String?>(null) }
    var mensajeError by remember { mutableStateOf<String?>(null) }
    var ticketConfirmado by remember { mutableStateOf<Pair<VentaEntity, List<DetalleVentaEntity>>?>(null) }

    val fmtHora = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "Pedidos de Clientes",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = CafePrimary
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Tarjeta para ingresar el código generado en el teléfono del cliente
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = CafeSurfaceWhite),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = "Recibir pedido por código",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = CafePrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = codigoExternoInput,
                        onValueChange = {
                            codigoExternoInput = it
                            errorCodigoExterno = null
                        },
                        placeholder = { Text("Ej. CO-Arantza|2x1,6x1", fontSize = 13.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            scope.launch {
                                try {
                                    val limpio = codigoExternoInput.trim()

                                    // 1. Si el pedido ya existe en este dispositivo (modo kiosco), revisamos existencias
                                    val existenteLocal = pedidosPendientes.firstOrNull {
                                        it.pedido.codigoTicket.equals(limpio, ignoreCase = true)
                                    }
                                    if (existenteLocal != null) {
                                        val disponibles = mutableListOf<DetallePedidoClienteEntity>()
                                        val agotados = mutableListOf<String>()

                                        for (det in existenteLocal.detalles) {
                                            val prodActual = dao.obtenerProductoPorId(det.productoId)
                                            if (prodActual?.estado == "Activo") {
                                                disponibles.add(det)
                                            } else {
                                                agotados.add("${det.cantidad}x ${det.nombreProducto}")
                                                dao.eliminarDetallePedidoCliente(det.id)
                                            }
                                        }

                                        if (disponibles.isEmpty()) {
                                            dao.cancelarPedidoCliente(existenteLocal.pedido.id)
                                            errorCodigoExterno = "Pedido cancelado: ningún producto tiene existencias."
                                            return@launch
                                        }

                                        val nuevoTotal = disponibles.sumOf { it.subtotal }
                                        if (agotados.isNotEmpty()) {
                                            dao.actualizarTotalPedidoCliente(existenteLocal.pedido.id, nuevoTotal)
                                        }

                                        codigoExternoInput = ""
                                        formaPago = null
                                        mensajeError = null
                                        avisoAgotadosModal = agotados
                                        pedidoSeleccionado = existenteLocal.copy(
                                            pedido = existenteLocal.pedido.copy(total = nuevoTotal),
                                            detalles = disponibles
                                        )
                                        return@launch
                                    }

                                    // 2. Si viene de otro teléfono, decodifica separando los agotados
                                    val resultado = TicketCodec.decodificarPedido(limpio, dao)
                                    resultado.onSuccess { res ->
                                        val codigoUnicoBD = "${res.pedido.codigoTicket}#${System.currentTimeMillis() % 10000}"
                                        val pedidoAGuardar = res.pedido.copy(codigoTicket = codigoUnicoBD)
                                        val idGenerado = dao.crearPedidoCliente(pedidoAGuardar, res.detallesDisponibles).toInt()

                                        val pedidoListo = PedidoConDetalles(
                                            pedido = res.pedido.copy(id = idGenerado),
                                            detalles = res.detallesDisponibles.map { it.copy(pedidoId = idGenerado) }
                                        )
                                        codigoExternoInput = ""
                                        formaPago = null
                                        mensajeError = null
                                        avisoAgotadosModal = res.productosAgotados
                                        pedidoSeleccionado = pedidoListo
                                    }.onFailure { err ->
                                        errorCodigoExterno = err.message
                                    }
                                } catch (e: Exception) {
                                    errorCodigoExterno = "No se pudo cargar el pedido: ${e.message}"
                                }
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CafePrimary),
                        modifier = Modifier.height(54.dp)
                    ) {
                        Text("Cargar", fontWeight = FontWeight.Bold)
                    }
                }
                if (errorCodigoExterno != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(errorCodigoExterno!!, color = CafeErrorRed, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = busquedaTicket,
            onValueChange = { busquedaTicket = it },
            placeholder = { Text("Buscar por código (ej. PED-001) o nombre...", fontSize = 14.sp) },
            leadingIcon = { Icon(Icons.Rounded.QrCodeScanner, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = CafeSurfaceWhite,
                unfocusedContainerColor = CafeSurfaceWhite
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(10.dp))

        if (pedidosPendientes.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "No hay pedidos pendientes por atender",
                    color = CafeTextSecondary,
                    fontSize = 15.sp
                )
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(pedidosPendientes) { item ->
                    // Respaldo automático: si el ticket es CO-... y no tenía detalles en BD, los leemos del código
                    var detallesVisibles by remember(item.pedido.id, item.detalles) {
                        mutableStateOf(item.detalles)
                    }
                    LaunchedEffect(item.pedido.id, item.detalles) {
                        if (detallesVisibles.isEmpty() && item.pedido.codigoTicket.startsWith("CO-", ignoreCase = true)) {
                            val sinSufijo = item.pedido.codigoTicket.substringBefore("#")
                            TicketCodec.decodificarPedido(sinSufijo, dao).onSuccess { res ->
                                detallesVisibles = res.detallesDisponibles
                            }
                        }
                    }

                    val nombreMostrar = item.pedido.nombreCliente.ifBlank {
                        item.pedido.codigoTicket.removePrefix("CO-").substringBefore("|")
                    }

                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = CafeSurfaceWhite),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(CafePrimary)
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = item.pedido.codigoTicket.substringBefore("#"),
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                }
                                Text(
                                    text = "Hora: ${fmtHora.format(Date(item.pedido.fechaHoraMillis))}",
                                    fontSize = 12.sp,
                                    color = CafeTextSecondary
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = nombreMostrar,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = CafeTextPrimary
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            detallesVisibles.forEach { det ->
                                Text(
                                    text = "• ${det.cantidad}x ${det.nombreProducto} (\$${String.format(Locale.US, "%.2f", det.subtotal)})",
                                    fontSize = 13.sp,
                                    color = CafeTextSecondary
                                )
                            }

                            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("Total del pedido", fontSize = 11.sp, color = CafeTextSecondary)
                                    Text(
                                        text = "\$${String.format(Locale.US, "%.2f", item.pedido.total)}",
                                        fontSize = 19.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = CafeTertiary
                                    )
                                }

                                Button(
                                    onClick = {
                                        formaPago = null
                                        mensajeError = null
                                        avisoAgotadosModal = emptyList()
                                        pedidoSeleccionado = item.copy(
                                            pedido = item.pedido.copy(nombreCliente = nombreMostrar),
                                            detalles = detallesVisibles
                                        )
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = CafeSecondary)
                                ) {
                                    Icon(Icons.Rounded.PointOfSale, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Atender pedido", fontWeight = FontWeight.Bold, color = Color.White)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // --- MODAL ESTILIZADO PARA CONFIRMAR VENTA (SIN ETIQUETA VERDE "LISTO") ---
    pedidoSeleccionado?.let { item ->
        androidx.compose.ui.window.Dialog(
            onDismissRequest = {
                pedidoSeleccionado = null
                avisoAgotadosModal = emptyList()
            }
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = CafeSurfaceWhite,
                tonalElevation = 6.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(22.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(CafeInputBg)
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Receipt,
                            contentDescription = null,
                            tint = CafeSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "TICKET ${item.pedido.codigoTicket.substringBefore("#")}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = CafeTextSecondary
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFF9EAD8))
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Payments,
                            contentDescription = null,
                            tint = CafeSecondary,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Confirmar venta",
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        color = CafeTextPrimary
                    )
                    Text(
                        text = "¿Estás seguro de registrar y confirmar esta comanda de ${item.pedido.nombreCliente}?",
                        fontSize = 13.sp,
                        color = CafeTextSecondary,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        modifier = Modifier.padding(top = 4.dp, bottom = 14.dp)
                    )

                    if (avisoAgotadosModal.isNotEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 10.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFFEF3C7))
                                .padding(10.dp)
                        ) {
                            Text(
                                text = "Omitidos por falta de existencias:",
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = Color(0xFF92400E)
                            )
                            avisoAgotadosModal.forEach { agotado ->
                                Text("• $agotado", fontSize = 11.sp, color = Color(0xFF92400E))
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(CafeInputBg)
                            .padding(16.dp)
                    ) {
                        Text(
                            text = "TOTAL A COBRAR",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = CafeTextSecondary
                        )
                        Text(
                            text = "\$${String.format(Locale.US, "%.2f", item.pedido.total)}",
                            fontSize = 28.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = CafeTextPrimary,
                            modifier = Modifier.padding(top = 2.dp, bottom = 12.dp)
                        )

                        // Selector limpio de forma de pago (sin etiqueta verde "Listo")
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            listOf("Efectivo", "Tarjeta").forEach { metodo ->
                                val seleccionado = formaPago == metodo
                                Surface(
                                    onClick = {
                                        formaPago = metodo
                                        mensajeError = null
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (seleccionado) CafeSurfaceWhite else Color(0xFFEBE5DE),
                                    border = if (seleccionado) androidx.compose.foundation.BorderStroke(2.dp, CafePrimary) else null,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (metodo == "Efectivo") Icons.Rounded.Payments else Icons.Rounded.CreditCard,
                                            contentDescription = null,
                                            tint = if (seleccionado) CafePrimary else CafeTextSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = metodo,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (seleccionado) CafePrimary else CafeTextSecondary
                                        )
                                    }
                                }
                            }
                        }

                        if (mensajeError != null) {
                            Text(
                                text = mensajeError!!,
                                color = CafeErrorRed,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = "DETALLE DE PEDIDO",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = CafeTextSecondary,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )

                        item.detalles.forEach { d ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${d.cantidad}x ",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = CafeSecondary
                                    )
                                    Text(
                                        text = d.nombreProducto,
                                        fontSize = 13.sp,
                                        color = CafeTextPrimary
                                    )
                                }
                                Text(
                                    text = "\$${String.format(Locale.US, "%.2f", d.subtotal)}",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = CafeTextPrimary
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Button(
                        onClick = {
                            if (formaPago == null) {
                                mensajeError = "Selecciona Efectivo o Tarjeta para cobrar"
                                return@Button
                            }
                            scope.launch {
                                val inactivo = item.detalles.firstOrNull {
                                    dao.obtenerProductoPorId(it.productoId)?.estado != "Activo"
                                }
                                if (inactivo != null) {
                                    mensajeError = "El producto '${inactivo.nombreProducto}' ya no está activo."
                                    return@launch
                                }

                                val totalPrevias = dao.contarTotalVentas()
                                val folioVenta = String.format(Locale.US, "V-%04d", totalPrevias + 1)
                                val nuevaVenta = VentaEntity(
                                    folio = folioVenta,
                                    fechaHoraMillis = System.currentTimeMillis(),
                                    empleadoId = empleadoActual.id,
                                    empleadoNombre = empleadoActual.nombreCompleto,
                                    formaPago = formaPago!!,
                                    total = item.pedido.total
                                )
                                val detallesVenta = item.detalles.map {
                                    DetalleVentaEntity(
                                        ventaId = 0,
                                        productoId = it.productoId,
                                        nombreProducto = it.nombreProducto,
                                        precioUnitario = it.precioUnitario,
                                        cantidad = it.cantidad,
                                        subtotal = it.subtotal
                                    )
                                }

                                dao.registrarVentaCompleta(nuevaVenta, detallesVenta)
                                dao.marcarPedidoComoAtendido(item.pedido.id)

                                pedidoSeleccionado = null
                                avisoAgotadosModal = emptyList()
                                ticketConfirmado = Pair(nuevaVenta, detallesVenta)
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CafePrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Icon(Icons.Rounded.CheckCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Confirmar venta", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Button(
                        onClick = {
                            pedidoSeleccionado = null
                            avisoAgotadosModal = emptyList()
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CafeInputBg,
                            contentColor = CafeTextPrimary
                        ),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                    ) {
                        Text("Cancelar", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }

                    TextButton(
                        onClick = {
                            scope.launch {
                                dao.cancelarPedidoCliente(item.pedido.id)
                                pedidoSeleccionado = null
                                avisoAgotadosModal = emptyList()
                            }
                        }
                    ) {
                        Text("Anular pedido completo", fontSize = 12.sp, color = CafeErrorRed, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    // --- MODAL DE COMPROBANTE DE VENTA REGISTRADA ---
    ticketConfirmado?.let { (venta, detalles) ->
        val fmt = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
        androidx.compose.ui.window.Dialog(onDismissRequest = { ticketConfirmado = null }) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = CafeSurfaceWhite,
                tonalElevation = 6.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(22.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFDCFCE7))
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = CafeTertiary,
                            modifier = Modifier.size(30.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text("¡Venta registrada!", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = CafePrimary)
                    Text(
                        text = "Folio ${venta.folio} • ${fmt.format(Date(venta.fechaHoraMillis))}",
                        fontSize = 12.sp,
                        color = CafeTextSecondary
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(CafeInputBg)
                            .padding(16.dp)
                    ) {
                        Text("TOTAL COBRADO (${venta.formaPago.uppercase()})", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = CafeTextSecondary)
                        Text(
                            text = "\$${String.format(Locale.US, "%.2f", venta.total)}",
                            fontSize = 26.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = CafeTertiary,
                            modifier = Modifier.padding(bottom = 10.dp)
                        )

                        detalles.forEach { d ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("${d.cantidad}x ${d.nombreProducto}", fontSize = 13.sp, color = CafeTextPrimary)
                                Text("\$${String.format(Locale.US, "%.2f", d.subtotal)}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = { ticketConfirmado = null },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CafePrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text("Listo", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// --- PESTAÑA 2: PRODUCTOS DISPONIBLES + BOTÓN ACTUALIZAR CON CÓDIGO DEL ADMIN ---
@Composable
private fun SeccionProductosDisponibles(dao: mx.edu.utez.cafeorigen.data.dao.CafeDao) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var busqueda by remember { mutableStateOf("") }
    var categoria by remember { mutableStateOf("Todas") }
    val productos by dao.observarProductosActivos(busqueda, categoria).collectAsState(initial = emptyList())

    var mostrarDialogoSync by remember { mutableStateOf(false) }
    var codigoSyncInput by remember { mutableStateOf("") }
    var errorSync by remember { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Productos disponibles",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = CafePrimary
            )
            OutlinedButton(
                onClick = {
                    codigoSyncInput = ""
                    errorSync = null
                    mostrarDialogoSync = true
                },
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Actualizar", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = busqueda,
            onValueChange = { busqueda = it },
            placeholder = { Text("Buscar producto...", fontSize = 14.sp) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = CafeSurfaceWhite,
                unfocusedContainerColor = CafeSurfaceWhite
            ),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(listOf("Todas", "Bebidas calientes", "Bebidas frías", "Alimentos")) { cat ->
                FilterChip(
                    selected = categoria == cat,
                    onClick = { categoria = cat },
                    label = { Text(cat, fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CafePrimary,
                        selectedLabelColor = Color.White
                    )
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(productos) { prod ->
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = CafeSurfaceWhite),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(prod.nombre, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text(prod.categoria, fontSize = 12.sp, color = CafeTextSecondary)
                        }
                        Text(
                            "\$${String.format(Locale.US, "%.2f", prod.precio)}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = CafeSecondary
                        )
                    }
                }
            }
        }
    }

    if (mostrarDialogoSync) {
        AlertDialog(
            onDismissRequest = { mostrarDialogoSync = false },
            title = { Text("Actualizar catálogo", fontWeight = FontWeight.Bold, color = CafePrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Pega el código (CAT-...) generado por el Administrador:",
                        fontSize = 13.sp,
                        color = CafeTextSecondary
                    )
                    OutlinedTextField(
                        value = codigoSyncInput,
                        onValueChange = {
                            codigoSyncInput = it
                            errorSync = null
                        },
                        placeholder = { Text("CAT-...") },
                        maxLines = 3,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (errorSync != null) {
                        Text(errorSync!!, color = CafeErrorRed, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            val res = CatalogoCodec.aplicarCodigoSincronizacion(
                                codigoRaw = codigoSyncInput,
                                dao = dao,
                                incluirEmpleados = true
                            )
                            res.onSuccess { msg ->
                                mostrarDialogoSync = false
                                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                            }.onFailure { err ->
                                errorSync = err.message
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CafePrimary)
                ) {
                    Text("Sincronizar")
                }
            },
            dismissButton = {
                TextButton(onClick = { mostrarDialogoSync = false }) {
                    Text("Cancelar", color = CafeTextSecondary)
                }
            }
        )
    }
}

// --- PESTAÑA 3: MIS VENTAS DEL DÍA (RF 3.7) ---
@Composable
private fun SeccionMisVentas(
    dao: mx.edu.utez.cafeorigen.data.dao.CafeDao,
    empleadoActual: UsuarioEntity
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current

    val inicioDia = remember {
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
    val finDia = remember {
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis
    }

    val misVentas by dao.observarMisVentas(empleadoActual.id, inicioDia, finDia)
        .collectAsState(initial = emptyList())
    val fmt = remember { SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()) }

    var codigoVentasExportado by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Mis ventas de hoy",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = CafePrimary
            )

            if (misVentas.isNotEmpty()) {
                Button(
                    onClick = {
                        codigoVentasExportado = mx.edu.utez.cafeorigen.data.VentasCodec.generarCodigoVentas(misVentas)
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CafePrimary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Enviar corte", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (misVentas.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No se encontraron ventas en el periodo seleccionado", color = CafeTextSecondary)
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(misVentas) { item ->
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = CafeSurfaceWhite),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Folio: ${item.venta.folio}", fontWeight = FontWeight.Bold, color = CafePrimary)
                                Text(fmt.format(Date(item.venta.fechaHoraMillis)), fontSize = 12.sp, color = CafeTextSecondary)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "\$${String.format(Locale.US, "%.2f", item.venta.total)}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = CafeTertiary
                                )
                                Text(item.venta.formaPago, fontSize = 12.sp, color = CafeSecondary, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
    }

    // --- MODAL PARA COPIAR CÓDIGO DE CORTE DE VENTAS (VEN-...) ---
    codigoVentasExportado?.let { codigo ->
        AlertDialog(
            onDismissRequest = { codigoVentasExportado = null },
            title = {
                Text(
                    text = "Corte de ventas del turno",
                    fontWeight = FontWeight.Bold,
                    color = CafePrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Envía este código al Administrador para registrar tus ${misVentas.size} ventas en el historial general:",
                        fontSize = 13.sp,
                        color = CafeTextSecondary
                    )
                    OutlinedTextField(
                        value = codigo,
                        onValueChange = {},
                        readOnly = true,
                        maxLines = 4,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        clipboardManager.setText(androidx.compose.ui.text.AnnotatedString(codigo))
                        android.widget.Toast.makeText(
                            context,
                            "Código VEN copiado al portapapeles",
                            android.widget.Toast.LENGTH_SHORT
                        ).show()
                        codigoVentasExportado = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CafePrimary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Copiar y cerrar")
                }
            },
            dismissButton = {
                TextButton(onClick = { codigoVentasExportado = null }) {
                    Text("Cerrar", color = CafeTextSecondary)
                }
            }
        )
    }
}