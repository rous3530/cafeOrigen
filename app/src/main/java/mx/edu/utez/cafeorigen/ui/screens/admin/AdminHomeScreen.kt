package mx.edu.utez.cafeorigen.ui.screens.admin

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.*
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
import mx.edu.utez.cafeorigen.data.CatalogoCodec
import mx.edu.utez.cafeorigen.data.entities.ProductoEntity
import mx.edu.utez.cafeorigen.data.entities.UsuarioEntity
import mx.edu.utez.cafeorigen.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminHomeScreen(
    usuarioActual: UsuarioEntity,
    onCerrarSesion: () -> Unit,
    onIrARegistrarEmpleado: () -> Unit = {},
    onIrAEditarEmpleado: (UsuarioEntity) -> Unit = {},
    onIrARegistrarProducto: () -> Unit = {},
    onIrAEditarProducto: (ProductoEntity) -> Unit = {}
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val dao = remember { CafeOrigenDatabase.getDatabase(context).cafeDao() }

    // 0 = Empleados, 1 = Productos, 2 = Ventas (RF 2.1)
    var tabSeleccionada by remember { mutableIntStateOf(0) }

    // Listas completas en tiempo real para generar el código CAT-...
    val todosProductos by dao.observarTodosLosProductos("", "Todas", "Todos")
        .collectAsState(initial = emptyList())
    val todosEmpleados by dao.observarEmpleados("", "Todos")
        .collectAsState(initial = emptyList())
    var codigoCatalogoExportado by remember { mutableStateOf<String?>(null) }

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
                                text = "Café Origen",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = CafePrimary
                            )
                            Text(
                                text = "Admin • ${usuarioActual.nombreCompleto}",
                                fontSize = 11.sp,
                                color = CafeTextSecondary
                            )
                        }
                    }
                },
                actions = {
                    // Botón para generar el código CAT-... de actualización
                    IconButton(
                        onClick = {
                            codigoCatalogoExportado = CatalogoCodec.generarCodigoSincronizacion(
                                productos = todosProductos,
                                empleados = todosEmpleados
                            )
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = "Exportar código de catálogo",
                            tint = CafeSecondary
                        )
                    }

                    // Botón Cerrar sesión siempre disponible (RF 2.1)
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
                        Text("Salir", fontSize = 12.sp, fontWeight = FontWeight.Bold)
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
                    icon = { Icon(Icons.Rounded.Badge, contentDescription = null) },
                    label = { Text("Empleados", fontWeight = FontWeight.SemiBold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color.White,
                        indicatorColor = CafePrimary,
                        selectedTextColor = CafePrimary
                    )
                )
                NavigationBarItem(
                    selected = tabSeleccionada == 1,
                    onClick = { tabSeleccionada = 1 },
                    icon = { Icon(Icons.Rounded.Coffee, contentDescription = null) },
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
                    icon = { Icon(Icons.Rounded.BarChart, contentDescription = null) },
                    label = { Text("Ventas", fontWeight = FontWeight.SemiBold) },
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
                0 -> SeccionAdminEmpleados(
                    dao = dao,
                    onRegistrarClick = onIrARegistrarEmpleado,
                    onEditarClick = onIrAEditarEmpleado
                )
                1 -> SeccionAdminProductos(
                    dao = dao,
                    onRegistrarClick = onIrARegistrarProducto,
                    onEditarClick = onIrAEditarProducto
                )
                2 -> SeccionAdminVentas(dao = dao)
            }
        }
    }

    // --- MODAL CON EL CÓDIGO GENERADO PARA EMPLEADOS / CLIENTES ---
    codigoCatalogoExportado?.let { codigo ->
        AlertDialog(
            onDismissRequest = { codigoCatalogoExportado = null },
            title = {
                Text(
                    text = "Código de actualización",
                    fontWeight = FontWeight.Bold,
                    color = CafePrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Copia este código y pégalo en el teléfono de los Empleados (o Clientes) para sincronizar productos disponibles, precios y cuentas:",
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
                        clipboardManager.setText(AnnotatedString(codigo))
                        Toast.makeText(context, "Código CAT copiado al portapapeles", Toast.LENGTH_SHORT).show()
                        codigoCatalogoExportado = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CafePrimary)
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Copiar y cerrar")
                }
            },
            dismissButton = {
                TextButton(onClick = { codigoCatalogoExportado = null }) {
                    Text("Cerrar", color = CafeTextSecondary)
                }
            }
        )
    }
}

// --- SUB-VISTA 1: GESTIÓN DE EMPLEADOS (RF 2.3 y RF 2.5) ---
@Composable
private fun SeccionAdminEmpleados(
    dao: mx.edu.utez.cafeorigen.data.dao.CafeDao,
    onRegistrarClick: () -> Unit,
    onEditarClick: (UsuarioEntity) -> Unit
) {
    val scope = rememberCoroutineScope()
    var busqueda by remember { mutableStateOf("") }
    var filtroEstado by remember { mutableStateOf("Todos") }
    val empleados by dao.observarEmpleados(busqueda, filtroEstado).collectAsState(initial = emptyList())

    var empleadoACambiarEstado by remember { mutableStateOf<UsuarioEntity?>(null) }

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
                text = "Empleados",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = CafePrimary
            )
            Button(
                onClick = onRegistrarClick,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CafePrimary)
            ) {
                Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Registrar empleado", fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = busqueda,
            onValueChange = { busqueda = it },
            placeholder = { Text("Buscar empleado por nombre...", fontSize = 14.sp) },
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

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Todos", "Activo", "Inactivo").forEach { estado ->
                FilterChip(
                    selected = filtroEstado == estado,
                    onClick = { filtroEstado = estado },
                    label = { Text(estado) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CafePrimary,
                        selectedLabelColor = Color.White
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (empleados.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No se encontraron empleados", color = CafeTextSecondary, fontSize = 15.sp)
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(empleados) { emp ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = CafeSurfaceWhite),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = emp.nombreCompleto,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = CafeTextPrimary
                                )
                                BadgeEstado(estado = emp.estado)
                            }
                            Text(text = "${emp.puesto} • ${emp.telefono}", fontSize = 13.sp, color = CafeTextSecondary)
                            Text(text = emp.correo, fontSize = 12.sp, color = CafeTextSecondary)

                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                OutlinedButton(
                                    onClick = { onEditarClick(emp) },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Editar", fontSize = 12.sp)
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                val esActivo = emp.estado == "Activo"
                                Button(
                                    onClick = { empleadoACambiarEstado = emp },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (esActivo) Color(0xFFFEE2E2) else Color(0xFFDCFCE7),
                                        contentColor = if (esActivo) CafeErrorRed else CafeTertiary
                                    ),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = if (esActivo) "Desactivar" else "Activar",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    empleadoACambiarEstado?.let { emp ->
        val nuevoEstado = if (emp.estado == "Activo") "Inactivo" else "Activo"
        AlertDialog(
            onDismissRequest = { empleadoACambiarEstado = null },
            title = { Text("Confirmar cambio de estado", fontWeight = FontWeight.Bold) },
            text = {
                Text("¿Deseas cambiar el estado de ${emp.nombreCompleto} a $nuevoEstado?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            dao.cambiarEstadoUsuario(emp.id, nuevoEstado)
                            empleadoACambiarEstado = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CafePrimary)
                ) {
                    Text("Confirmar")
                }
            },
            dismissButton = {
                TextButton(onClick = { empleadoACambiarEstado = null }) {
                    Text("Cancelar", color = CafeTextSecondary)
                }
            }
        )
    }
}

// --- SUB-VISTA 2: GESTIÓN DE PRODUCTOS (RF 2.7 y RF 2.9) ---
@Composable
private fun SeccionAdminProductos(
    dao: mx.edu.utez.cafeorigen.data.dao.CafeDao,
    onRegistrarClick: () -> Unit,
    onEditarClick: (ProductoEntity) -> Unit
) {
    val scope = rememberCoroutineScope()
    var busqueda by remember { mutableStateOf("") }
    var filtroCategoria by remember { mutableStateOf("Todas") }
    var filtroEstado by remember { mutableStateOf("Todos") }
    val productos by dao.observarTodosLosProductos(busqueda, filtroCategoria, filtroEstado)
        .collectAsState(initial = emptyList())

    var productoACambiarEstado by remember { mutableStateOf<ProductoEntity?>(null) }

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
                text = "Productos",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = CafePrimary
            )
            Button(
                onClick = onRegistrarClick,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CafePrimary)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Registrar producto", fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = busqueda,
            onValueChange = { busqueda = it },
            placeholder = { Text("Buscar producto por nombre...", fontSize = 14.sp) },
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

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Todos", "Activo", "Inactivo").forEach { est ->
                FilterChip(
                    selected = filtroEstado == est,
                    onClick = { filtroEstado = est },
                    label = { Text(est, fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CafePrimary,
                        selectedLabelColor = Color.White
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (productos.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No se encontraron productos", color = CafeTextSecondary, fontSize = 15.sp)
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(productos) { prod ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = CafeSurfaceWhite),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = prod.nombre,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp,
                                        color = CafeTextPrimary
                                    )
                                    Text(
                                        text = "${prod.categoria} • \$${String.format(Locale.US, "%.2f", prod.precio)}",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = CafeSecondary
                                    )
                                }
                                BadgeEstado(estado = prod.estado)
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                OutlinedButton(
                                    onClick = { onEditarClick(prod) },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Editar", fontSize = 12.sp)
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                val esActivo = prod.estado == "Activo"
                                Button(
                                    onClick = { productoACambiarEstado = prod },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (esActivo) Color(0xFFFEE2E2) else Color(0xFFDCFCE7),
                                        contentColor = if (esActivo) CafeErrorRed else CafeTertiary
                                    ),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = if (esActivo) "Desactivar" else "Activar",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    productoACambiarEstado?.let { prod ->
        val nuevoEstado = if (prod.estado == "Activo") "Inactivo" else "Activo"
        AlertDialog(
            onDismissRequest = { productoACambiarEstado = null },
            title = { Text("Confirmar cambio de estado", fontWeight = FontWeight.Bold) },
            text = {
                Text("¿Deseas cambiar el estado de '${prod.nombre}' a $nuevoEstado?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            dao.cambiarEstadoProducto(prod.id, nuevoEstado)
                            productoACambiarEstado = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CafePrimary)
                ) {
                    Text("Confirmar")
                }
            },
            dismissButton = {
                TextButton(onClick = { productoACambiarEstado = null }) {
                    Text("Cancelar", color = CafeTextSecondary)
                }
            }
        )
    }
}

// --- SUB-VISTA 3: CONSULTA Y REPORTES DE VENTAS (RF 2.10 y RF 2.11) ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SeccionAdminVentas(dao: mx.edu.utez.cafeorigen.data.dao.CafeDao) {
    val scope = rememberCoroutineScope()
    val fmtSoloFecha = remember { SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()) }
    val formatoFechaHora = remember { SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()) }

    fun inicioDelDia(millis: Long): Long = Calendar.getInstance().apply {
        timeInMillis = millis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    fun finDelDia(millis: Long): Long = Calendar.getInstance().apply {
        timeInMillis = millis
        set(Calendar.HOUR_OF_DAY, 23)
        set(Calendar.MINUTE, 59)
        set(Calendar.SECOND, 59)
        set(Calendar.MILLISECOND, 999)
    }.timeInMillis

    var periodoSeleccionado by remember { mutableStateOf("Hoy") }
    var fechaInicioMillis by remember { mutableLongStateOf(inicioDelDia(System.currentTimeMillis())) }
    var fechaFinMillis by remember { mutableLongStateOf(finDelDia(System.currentTimeMillis())) }
    var busquedaRapida by remember { mutableStateOf("") }

    var abriendoFechaInicio by remember { mutableStateOf(false) }
    var abriendoFechaFin by remember { mutableStateOf(false) }

    // Estados para importar corte de ventas del empleado (VEN-...)
    var mostrandoImportarVentas by remember { mutableStateOf(false) }
    var codigoVenInput by remember { mutableStateOf("") }
    var mensajeImportacion by remember { mutableStateOf<String?>(null) }
    var esErrorImportacion by remember { mutableStateOf(false) }

    fun aplicarPreset(preset: String) {
        periodoSeleccionado = preset
        val ahora = System.currentTimeMillis()
        val cal = Calendar.getInstance()
        when (preset) {
            "Hoy" -> {
                fechaInicioMillis = inicioDelDia(ahora)
                fechaFinMillis = finDelDia(ahora)
            }
            "Semana" -> {
                cal.add(Calendar.DAY_OF_YEAR, -6)
                fechaInicioMillis = inicioDelDia(cal.timeInMillis)
                fechaFinMillis = finDelDia(ahora)
            }
            "Mes" -> {
                cal.set(Calendar.DAY_OF_MONTH, 1)
                fechaInicioMillis = inicioDelDia(cal.timeInMillis)
                fechaFinMillis = finDelDia(ahora)
            }
        }
    }

    val rangoInvalido = inicioDelDia(fechaInicioMillis) > finDelDia(fechaFinMillis)

    val ventasConsultadas by dao.observarVentasAdmin(
        inicioMillis = inicioDelDia(fechaInicioMillis),
        finMillis = finDelDia(fechaFinMillis)
    ).collectAsState(initial = emptyList())

    val ventasFiltradas = remember(ventasConsultadas, busquedaRapida, rangoInvalido) {
        if (rangoInvalido) {
            emptyList()
        } else if (busquedaRapida.isBlank()) {
            ventasConsultadas
        } else {
            val q = busquedaRapida.trim().lowercase()
            ventasConsultadas.filter {
                it.venta.folio.lowercase().contains(q) ||
                        it.venta.empleadoNombre.lowercase().contains(q) ||
                        it.detalles.any { d -> d.nombreProducto.lowercase().contains(q) }
            }
        }
    }

    val totalVendido = ventasFiltradas.sumOf { it.venta.total }
    val totalEfectivo = ventasFiltradas.filter { it.venta.formaPago == "Efectivo" }.sumOf { it.venta.total }
    val totalTarjeta = ventasFiltradas.filter { it.venta.formaPago == "Tarjeta" }.sumOf { it.venta.total }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(16.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Consulta y Reportes de Ventas",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = CafePrimary
                    )
                    Text(
                        text = "Monitorea transacciones e importa cortes de empleados.",
                        fontSize = 12.sp,
                        color = CafeTextSecondary
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Button(
                    onClick = {
                        codigoVenInput = ""
                        mensajeImportacion = null
                        mostrandoImportarVentas = true
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CafeSecondary,
                        contentColor = Color.White
                    )
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Importar corte", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // --- CHIPS RÁPIDOS: HOY / SEMANA / MES ---
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Hoy", "Semana", "Mes").forEach { preset ->
                    FilterChip(
                        selected = periodoSeleccionado == preset,
                        onClick = { aplicarPreset(preset) },
                        label = { Text(preset, fontWeight = FontWeight.SemiBold, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CafePrimary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                }
            }
        }

        // --- TARJETA DE FILTRO POR RANGO DE FECHAS + BÚSQUEDA ---
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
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
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = null,
                                tint = CafeSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Filtrar por Rango de Fechas",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = CafeTextPrimary
                            )
                        }
                        if (rangoInvalido) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color(0xFFFEE2E2))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = "Error en rango",
                                    color = CafeErrorRed,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Fecha inicial *
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Fecha inicial *", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = CafeTextPrimary)
                        if (rangoInvalido) {
                            Text("Mayor que final", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = CafeErrorRed)
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        onClick = { abriendoFechaInicio = true },
                        shape = RoundedCornerShape(12.dp),
                        color = if (rangoInvalido) Color(0xFFFEF2F2) else CafeInputBg,
                        border = if (rangoInvalido) BorderStroke(1.dp, CafeErrorRed) else null,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Event,
                                contentDescription = null,
                                tint = if (rangoInvalido) CafeErrorRed else CafeTextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = fmtSoloFecha.format(Date(fechaInicioMillis)),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = CafeTextPrimary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Fecha final *
                    Text("Fecha final *", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = CafeTextPrimary)
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        onClick = { abriendoFechaFin = true },
                        shape = RoundedCornerShape(12.dp),
                        color = CafeInputBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EventAvailable,
                                contentDescription = null,
                                tint = CafeTextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = fmtSoloFecha.format(Date(fechaFinMillis)),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = CafeTextPrimary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Búsqueda rápida
                    Text("Búsqueda rápida (folio, empleado o producto)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = CafeTextPrimary)
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(
                        value = busquedaRapida,
                        onValueChange = { busquedaRapida = it },
                        placeholder = { Text("Ej. V-0001, Carlos, Capuchino...", fontSize = 13.sp) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = CafeInputBg,
                            unfocusedContainerColor = CafeInputBg,
                            unfocusedBorderColor = Color.Transparent
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Botón Restablecer filtros
                    OutlinedButton(
                        onClick = {
                            busquedaRapida = ""
                            aplicarPreset("Hoy")
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Restablecer filtros", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // --- TARJETAS DE RESUMEN DEL PERIODO ---
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CafePrimary),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Total del periodo", color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.75f), fontSize = 12.sp)
                        Text(
                            text = "\$${String.format(Locale.US, "%.2f", totalVendido)}",
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp
                        )
                        Text("${ventasFiltradas.size} ventas", color = CafeSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Card(
                    colors = CardDefaults.cardColors(containerColor = CafeSurfaceWhite),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Efectivo: \$${String.format(Locale.US, "%.2f", totalEfectivo)}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = CafeTextPrimary)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Tarjeta: \$${String.format(Locale.US, "%.2f", totalTarjeta)}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = CafeTextPrimary)
                    }
                }
            }
        }

        // --- LISTADO DE RESULTADOS O ESTADO VACÍO ---
        if (ventasFiltradas.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = CafeSurfaceWhite),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ReceiptLong,
                            contentDescription = null,
                            tint = CafeTextSecondary,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "No se encontraron ventas",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = CafeTextPrimary
                        )
                        Text(
                            text = if (rangoInvalido)
                                "Tip: Revisa que la fecha inicial sea anterior o igual a la final."
                            else
                                "No hay ventas en el periodo seleccionado (${fmtSoloFecha.format(Date(fechaInicioMillis))} - ${fmtSoloFecha.format(Date(fechaFinMillis))}).",
                            fontSize = 12.sp,
                            color = if (rangoInvalido) CafeErrorRed else CafeTextSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }
        } else {
            items(ventasFiltradas) { item ->
                Card(
                    shape = RoundedCornerShape(14.dp),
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Folio: ${item.venta.folio}", fontWeight = FontWeight.Bold, color = CafePrimary)
                            Text("Atendió: ${item.venta.empleadoNombre}", fontSize = 12.sp, color = CafeTextSecondary)
                            Text(formatoFechaHora.format(Date(item.venta.fechaHoraMillis)), fontSize = 11.sp, color = CafeTextSecondary)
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

    // --- MODAL PARA IMPORTAR CÓDIGO DE CORTE DE EMPLEADO (VEN-...) ---
    if (mostrandoImportarVentas) {
        AlertDialog(
            onDismissRequest = { mostrandoImportarVentas = false },
            title = {
                Text(
                    text = "Importar ventas de empleado",
                    fontWeight = FontWeight.Bold,
                    color = CafePrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Pega aquí el código VEN-... generado por el empleado en su dispositivo:",
                        fontSize = 13.sp,
                        color = CafeTextSecondary
                    )
                    OutlinedTextField(
                        value = codigoVenInput,
                        onValueChange = {
                            codigoVenInput = it
                            mensajeImportacion = null
                        },
                        placeholder = { Text("VEN-...") },
                        maxLines = 4,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (mensajeImportacion != null) {
                        Text(
                            text = mensajeImportacion!!,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (esErrorImportacion) CafeErrorRed else CafeTertiary
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            val res = mx.edu.utez.cafeorigen.data.VentasCodec.importarCodigoVentas(codigoVenInput, dao)
                            res.onSuccess { msg ->
                                esErrorImportacion = false
                                mensajeImportacion = msg
                                codigoVenInput = ""
                            }.onFailure { err ->
                                esErrorImportacion = true
                                mensajeImportacion = err.message
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CafePrimary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text("Registrar en historial")
                }
            },
            dismissButton = {
                TextButton(onClick = { mostrandoImportarVentas = false }) {
                    Text("Cerrar", color = CafeTextSecondary)
                }
            }
        )
    }

    // --- SELECTOR DE CALENDARIO PARA FECHA INICIAL ---
    if (abriendoFechaInicio) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = fechaInicioMillis)
        DatePickerDialog(
            onDismissRequest = { abriendoFechaInicio = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { seleccionada ->
                            val calUtc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = seleccionada }
                            val calLocal = Calendar.getInstance().apply {
                                set(calUtc.get(Calendar.YEAR), calUtc.get(Calendar.MONTH), calUtc.get(Calendar.DAY_OF_MONTH))
                            }
                            fechaInicioMillis = inicioDelDia(calLocal.timeInMillis)
                            periodoSeleccionado = "Personalizado"
                        }
                        abriendoFechaInicio = false
                    }
                ) {
                    Text("Aceptar", color = CafePrimary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { abriendoFechaInicio = false }) {
                    Text("Cancelar", color = CafeTextSecondary)
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    // --- SELECTOR DE CALENDARIO PARA FECHA FINAL ---
    if (abriendoFechaFin) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = fechaFinMillis)
        DatePickerDialog(
            onDismissRequest = { abriendoFechaFin = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { seleccionada ->
                            val calUtc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = seleccionada }
                            val calLocal = Calendar.getInstance().apply {
                                set(calUtc.get(Calendar.YEAR), calUtc.get(Calendar.MONTH), calUtc.get(Calendar.DAY_OF_MONTH))
                            }
                            fechaFinMillis = finDelDia(calLocal.timeInMillis)
                            periodoSeleccionado = "Personalizado"
                        }
                        abriendoFechaFin = false
                    }
                ) {
                    Text("Aceptar", color = CafePrimary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { abriendoFechaFin = false }) {
                    Text("Cancelar", color = CafeTextSecondary)
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}
@Composable
fun BadgeEstado(estado: String) {
    val esActivo = estado == "Activo"
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (esActivo) Color(0xFFDCFCE7) else Color(0xFFF3F4F6))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = estado,
            color = if (esActivo) CafeTertiary else CafeTextSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
    }
}