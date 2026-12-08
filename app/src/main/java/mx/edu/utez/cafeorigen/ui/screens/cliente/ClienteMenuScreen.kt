package mx.edu.utez.cafeorigen.ui.screens.cliente

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import mx.edu.utez.cafeorigen.data.CafeOrigenDatabase
import mx.edu.utez.cafeorigen.data.TicketCodec
import mx.edu.utez.cafeorigen.data.entities.DetallePedidoClienteEntity
import mx.edu.utez.cafeorigen.data.entities.PedidoClienteEntity
import mx.edu.utez.cafeorigen.data.entities.ProductoEntity
import mx.edu.utez.cafeorigen.ui.screens.empleado.ItemCarritoPOS
import mx.edu.utez.cafeorigen.ui.theme.*
import java.util.Locale
import kotlin.collections.filterNot
import kotlin.collections.find
import kotlin.collections.isNotEmpty
import kotlin.collections.map

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClienteMenuScreen(
    onVolverInicio: () -> Unit
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val dao = remember { CafeOrigenDatabase.getDatabase(context).cafeDao() }

    var busqueda by remember { mutableStateOf("") }
    var categoriaFiltro by remember { mutableStateOf("Todas") }
    val productosActivos by dao.observarProductosActivos(busqueda, categoriaFiltro)
        .collectAsState(initial = emptyList())

    var carrito by remember { mutableStateOf<List<ItemCarritoPOS>>(emptyList()) }
    var mostrarDialogoNombre by remember { mutableStateOf(false) }
    var nombreCliente by remember { mutableStateOf("") }
    var errorNombre by remember { mutableStateOf<String?>(null) }

    // Código generado para mostrar en caja
    var codigoGenerado by remember { mutableStateOf<String?>(null) }
    var totalPedidoGenerado by remember { mutableDoubleStateOf(0.0) }

    val totalCarrito = carrito.sumOf { it.subtotal }
    val cantidadTotalItems = carrito.sumOf { it.cantidad }

    fun agregarProducto(prod: ProductoEntity) {
        val existente = carrito.find { it.producto.id == prod.id }
        carrito = if (existente != null) {
            carrito.map {
                if (it.producto.id == prod.id) it.copy(cantidad = it.cantidad + 1) else it
            }
        } else {
            carrito + ItemCarritoPOS(prod, 1)
        }
    }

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
                            Text("Menú Café Origen", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = CafePrimary)
                            Text("Arma tu pedido y presenta tu código en caja", fontSize = 11.sp, color = CafeTextSecondary)
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onVolverInicio) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Volver", tint = CafePrimary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CafeSurfaceWhite)
            )
        },
        bottomBar = {
            if (carrito.isNotEmpty()) {
                Surface(
                    color = CafeSurfaceWhite,
                    shadowElevation = 10.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("$cantidadTotalItems productos seleccionados", fontSize = 12.sp, color = CafeTextSecondary)
                            Text(
                                text = "Total: \$${String.format(Locale.US, "%.2f", totalCarrito)}",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = CafePrimary
                            )
                        }
                        Button(
                            onClick = {
                                errorNombre = null
                                mostrarDialogoNombre = true
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CafePrimary),
                            modifier = Modifier.height(50.dp)
                        ) {
                            Icon(Icons.Rounded.ConfirmationNumber, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Generar código", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        }
                    }
                }
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            OutlinedTextField(
                value = busqueda,
                onValueChange = { busqueda = it },
                placeholder = { Text("Buscar bebida o alimento...", fontSize = 14.sp) },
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
                        selected = categoriaFiltro == cat,
                        onClick = { categoriaFiltro = cat },
                        label = { Text(cat, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CafePrimary,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 80.dp)
            ) {
                items(productosActivos) { prod ->
                    val cantidadEnCarrito = carrito.find { it.producto.id == prod.id }?.cantidad ?: 0

                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = CafeSurfaceWhite),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(prod.nombre, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = CafeTextPrimary)
                                Text(prod.categoria, fontSize = 12.sp, color = CafeTextSecondary)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "\$${String.format(Locale.US, "%.2f", prod.precio)}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = CafeSecondary
                                )
                            }

                            if (cantidadEnCarrito == 0) {
                                Button(
                                    onClick = { agregarProducto(prod) },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = CafePrimary)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Agregar", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                }
                            } else {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(CafeInputBg)
                                        .padding(horizontal = 4.dp)
                                ) {
                                    IconButton(
                                        onClick = {
                                            carrito = if (cantidadEnCarrito > 1) {
                                                carrito.map { if (it.producto.id == prod.id) it.copy(cantidad = it.cantidad - 1) else it }
                                            } else {
                                                carrito.filterNot { it.producto.id == prod.id }
                                            }
                                        },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(Icons.Rounded.Remove, contentDescription = "Quitar", tint = CafePrimary)
                                    }
                                    Text(
                                        text = "$cantidadEnCarrito",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        modifier = Modifier.padding(horizontal = 8.dp)
                                    )
                                    IconButton(
                                        onClick = { agregarProducto(prod) },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = "Sumar", tint = CafePrimary)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // --- MODAL PARA PEDIR EL NOMBRE DEL CLIENTE ANTES DE GENERAR CÓDIGO ---
    if (mostrarDialogoNombre) {
        AlertDialog(
            onDismissRequest = { mostrarDialogoNombre = false },
            title = { Text("Finalizar pedido", fontWeight = FontWeight.Bold, color = CafePrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Escribe tu nombre para generar el código que presentarás en mostrador:",
                        fontSize = 13.sp,
                        color = CafeTextSecondary
                    )
                    OutlinedTextField(
                        value = nombreCliente,
                        onValueChange = {
                            nombreCliente = it
                            errorNombre = null
                        },
                        placeholder = { Text("Ej. Arantza") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (errorNombre != null) {
                        Text(errorNombre!!, color = CafeErrorRed, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (nombreCliente.trim().length < 2) {
                            errorNombre = "Ingresa tu nombre para identificar tu orden"
                            return@Button
                        }
                        val pares = carrito.map { Pair(it.producto.id, it.cantidad) }
                        val codigo = TicketCodec.generarCodigoPedido(nombreCliente, pares)
                        val totalFinal = totalCarrito

                        // También lo guarda localmente por si se usa en modo kiosco
                        scope.launch {
                            try {
                                val pedidoLocal = PedidoClienteEntity(
                                    codigoTicket = codigo,
                                    nombreCliente = nombreCliente.trim(),
                                    fechaHoraMillis = System.currentTimeMillis(),
                                    total = totalFinal,
                                    estado = "Pendiente"
                                )
                                val detallesLocal = carrito.map {
                                    DetallePedidoClienteEntity(
                                        pedidoId = 0,
                                        productoId = it.producto.id,
                                        nombreProducto = it.producto.nombre,
                                        precioUnitario = it.producto.precio,
                                        cantidad = it.cantidad,
                                        subtotal = it.subtotal
                                    )
                                }
                                dao.crearPedidoCliente(pedidoLocal, detallesLocal)
                            } catch (_: Exception) {
                                // Si ya existía ese mismo código exacto en local, continúa sin problema
                            }
                        }

                        totalPedidoGenerado = totalFinal
                        codigoGenerado = codigo
                        mostrarDialogoNombre = false
                        carrito = emptyList()
                        nombreCliente = ""
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CafePrimary)
                ) {
                    Text("Obtener código")
                }
            },
            dismissButton = {
                TextButton(onClick = { mostrarDialogoNombre = false }) {
                    Text("Cancelar", color = CafeTextSecondary)
                }
            }
        )
    }

    // --- PANTALLA / DIÁLOGO DEL CÓDIGO DE TICKET GENERADO ---
    codigoGenerado?.let { codigo ->
        AlertDialog(
            onDismissRequest = { codigoGenerado = null },
            title = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.ConfirmationNumber, contentDescription = null, tint = CafeTertiary, modifier = Modifier.size(36.dp))
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("¡Pedido listo para caja!", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = CafePrimary)
                }
            },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "Muestra o dicta este código al empleado en el mostrador para pagar en Efectivo o Tarjeta:",
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                        color = CafeTextSecondary
                    )

                    // Caja destacada con el código portátil
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(CafeInputBg)
                            .border(2.dp, CafePrimary, RoundedCornerShape(14.dp))
                            .padding(16.dp)
                    ) {
                        Text(
                            text = codigo,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = CafePrimary,
                            textAlign = TextAlign.Center
                        )
                    }

                    Text(
                        text = "Total estimado: \$${String.format(Locale.US, "%.2f", totalPedidoGenerado)}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = CafeTertiary
                    )

                    OutlinedButton(
                        onClick = {
                            clipboardManager.setText(AnnotatedString(codigo))
                            Toast.makeText(context, "Código copiado", Toast.LENGTH_SHORT).show()
                        },
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Copiar código", fontWeight = FontWeight.Bold)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { codigoGenerado = null },
                    colors = ButtonDefaults.buttonColors(containerColor = CafePrimary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Entendido")
                }
            }
        )
    }
}