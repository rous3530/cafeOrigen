package mx.edu.utez.cafeorigen.ui.screens.admin

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import mx.edu.utez.cafeorigen.data.CafeOrigenDatabase
import mx.edu.utez.cafeorigen.data.entities.ProductoEntity
import mx.edu.utez.cafeorigen.ui.theme.*
import java.io.File
import java.io.FileOutputStream

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegistrarProductoScreen(
    productoEditar: ProductoEntity? = null,
    onVolver: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val dao = remember { CafeOrigenDatabase.getDatabase(context).cafeDao() }
    val esEdicion = productoEditar != null

    var nombre by remember { mutableStateOf(productoEditar?.nombre ?: "") }
    var categoria by remember { mutableStateOf(productoEditar?.categoria ?: "Bebidas calientes") }
    var precioTexto by remember {
        mutableStateOf(
            if (productoEditar != null) {
                String.format(java.util.Locale.US, "%.2f", productoEditar.precio)
            } else ""
        )
    }
    var stockTexto by remember { mutableStateOf((productoEditar?.stock ?: 20).toString()) }
    var estadoMenu by remember { mutableStateOf(productoEditar?.estado ?: "Activo") }
    var imagenLocalPath by remember { mutableStateOf(productoEditar?.imagenPath) }

    var errorNombre by remember { mutableStateOf<String?>(null) }
    var errorPrecio by remember { mutableStateOf<String?>(null) }
    var intentoGuardar by remember { mutableStateOf(false) }

    val cantidadErrores = listOfNotNull(errorNombre, errorPrecio).size

    // Selector de fotos reales desde la galería del teléfono
    val selectorGaleria = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            val rutaGuardada = guardarImagenEnAlmacenamientoInterno(context, uri)
            if (rutaGuardada != null) {
                imagenLocalPath = rutaGuardada
                Toast.makeText(context, "Foto cargada correctamente", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "No se pudo procesar la imagen", Toast.LENGTH_SHORT).show()
            }
        }
    }

    suspend fun validarYGuardar() {
        val nomLimpio = nombre.trim()
        val precioVal = precioTexto.trim().toDoubleOrNull()
        val stockVal = stockTexto.trim().toIntOrNull() ?: 0

        errorNombre = when {
            nomLimpio.isBlank() -> "El nombre del producto es obligatorio"
            else -> {
                val duplicado = dao.buscarProductoPorNombre(nomLimpio)
                if (duplicado != null && duplicado.id != productoEditar?.id) {
                    "Ya existe un producto con ese nombre"
                } else null
            }
        }

        errorPrecio = if (precioVal == null || precioVal <= 0.0) {
            "El precio debe ser mayor a 0"
        } else null

        intentoGuardar = true
        if (errorNombre != null || errorPrecio != null) return

        val productoFinal = ProductoEntity(
            id = productoEditar?.id ?: 0,
            nombre = nomLimpio,
            categoria = categoria,
            precio = precioVal!!,
            estado = if (stockVal <= 0 && estadoMenu == "Activo") "Inactivo" else estadoMenu,
            stock = stockVal.coerceAtLeast(0),
            imagenPath = imagenLocalPath
        )

        dao.upsertProducto(productoFinal)
        Toast.makeText(
            context,
            if (esEdicion) "Producto actualizado" else "Producto guardado en el catálogo",
            Toast.LENGTH_SHORT
        ).show()
        onVolver()
    }

    Scaffold(
        containerColor = CafeNeutralBg,
        topBar = {
            Surface(color = CafeSurfaceWhite, shadowElevation = 2.dp) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Barra superior marca
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp, bottom = 6.dp)
                    ) {
                        Text(
                            text = "CAFÉ ORIGEN",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = CafeSecondary,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = "Panel Admin",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = CafeTextPrimary
                        )
                    }

                    // Encabezado estilo boceto: Botón volver + GESTIÓN DE CATÁLOGO + Píldora de errores
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                onClick = onVolver,
                                shape = RoundedCornerShape(12.dp),
                                color = CafeInputBg,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = "Volver",
                                        tint = CafeTextPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "GESTIÓN DE CATÁLOGO",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CafeSecondary,
                                    letterSpacing = 0.8.sp
                                )
                                Text(
                                    text = if (esEdicion) "Editar producto" else "Registrar nuevo producto",
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CafeTextPrimary
                                )
                            }
                        }

                        if (intentoGuardar && cantidadErrores > 0) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color(0xFFFEE2E2))
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(CafeErrorRed)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "$cantidadErrores ${if (cantidadErrores == 1) "Error" else "Errores"}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CafeErrorRed
                                )
                            }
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
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            // --- BANNER DE ALERTA ROJO (EXACTO AL BOCETO) ---
            if (intentoGuardar && cantidadErrores > 0) {
                Row(
                    verticalAlignment = Alignment.Top,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 14.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFFFEE2E2))
                        .padding(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Error,
                        contentDescription = null,
                        tint = CafeErrorRed,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "No se pudo guardar el producto",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = CafeErrorRed
                        )
                        Text(
                            text = "Corrige los campos señalados en rojo para registrar el ítem en el inventario activo del POS.",
                            fontSize = 12.sp,
                            color = CafeErrorRed
                        )
                    }
                }
            }

            // --- TARJETA CONTENEDORA PRINCIPAL ---
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = CafeSurfaceWhite),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {

                    // 1. NOMBRE DEL PRODUCTO *
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        EtiquetaCampoProd("Nombre del producto")
                        Text("Requerido único", fontSize = 11.sp, color = CafeTextSecondary)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = nombre,
                        onValueChange = {
                            nombre = it
                            errorNombre = null
                        },
                        placeholder = { Text("Ej. Latte Vainilla") },
                        trailingIcon = {
                            if (nombre.isNotEmpty()) {
                                IconButton(onClick = {
                                    nombre = ""
                                    errorNombre = null
                                }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Cancel,
                                        contentDescription = "Limpiar",
                                        tint = if (errorNombre != null) CafeErrorRed else CafeTextSecondary
                                    )
                                }
                            }
                        },
                        isError = errorNombre != null,
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = CafeSurfaceWhite,
                            unfocusedContainerColor = CafeSurfaceWhite,
                            errorContainerColor = Color(0xFFFEF2F2)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (errorNombre != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            Icon(Icons.Rounded.Warning, contentDescription = null, tint = CafeErrorRed, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(errorNombre!!, fontSize = 12.sp, color = CafeErrorRed, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // 2. CATEGORÍA * (3 TARJETAS VISUALES COMO EN EL BOCETO)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        EtiquetaCampoProd("Categoría")
                        Text("Punto de preparación", fontSize = 11.sp, color = CafeTextSecondary)
                    }
                    Spacer(modifier = Modifier.height(8.dp))

                    val opcionesCategorias = listOf(
                        Triple("Bebidas calientes", Icons.Rounded.LocalCafe, "Bebidas\ncalientes"),
                        Triple("Bebidas frías", Icons.Rounded.AcUnit, "Bebidas\nfrías"),
                        Triple("Alimentos", Icons.Rounded.BakeryDining, "Alimentos\n")
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        opcionesCategorias.forEach { (valorCat, iconoCat, etiquetaVisual) ->
                            val seleccionada = categoria == valorCat
                            Surface(
                                onClick = { categoria = valorCat },
                                shape = RoundedCornerShape(14.dp),
                                color = if (seleccionada) CafePrimary else CafeInputBg,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(84.dp)
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(8.dp)
                                ) {
                                    Icon(
                                        imageVector = iconoCat,
                                        contentDescription = valorCat,
                                        tint = if (seleccionada) MaterialTheme.colorScheme.onPrimary else CafeTextSecondary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = etiquetaVisual.trim(),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center,
                                        lineHeight = 14.sp,
                                        color = if (seleccionada) MaterialTheme.colorScheme.onPrimary else CafeTextPrimary
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // 3. PRECIO * ($0.00) + EXISTENCIAS
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row {
                            EtiquetaCampoProd("Precio")
                            Text(" ($0.00)", fontSize = 12.sp, color = CafeTextSecondary)
                        }
                        Text("IVA incluido", fontSize = 11.sp, color = CafeTextSecondary)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = precioTexto,
                        onValueChange = { nuevo ->
                            if (nuevo.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                                precioTexto = nuevo
                                errorPrecio = null
                            }
                        },
                        placeholder = { Text("0.00", fontSize = 20.sp, fontWeight = FontWeight.Bold) },
                        textStyle = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.ExtraBold),
                        leadingIcon = {
                            Text(
                                text = "$",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (errorPrecio != null) CafeErrorRed else CafePrimary
                            )
                        },
                        trailingIcon = {
                            if (errorPrecio != null) {
                                Icon(Icons.Rounded.Error, contentDescription = null, tint = CafeErrorRed)
                            }
                        },
                        isError = errorPrecio != null,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = CafeSurfaceWhite,
                            unfocusedContainerColor = CafeSurfaceWhite,
                            errorContainerColor = Color(0xFFFEF2F2)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (errorPrecio != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            Icon(Icons.Rounded.Warning, contentDescription = null, tint = CafeErrorRed, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(errorPrecio!!, fontSize = 12.sp, color = CafeErrorRed, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Cantidad en existencia (unidades disponibles)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Cantidad en existencia",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = CafeTextPrimary
                        )
                        Text("Unidades disponibles", fontSize = 11.sp, color = CafeTextSecondary)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = stockTexto,
                        onValueChange = { nuevo ->
                            if (nuevo.length <= 4 && nuevo.all { it.isDigit() }) {
                                stockTexto = nuevo
                            }
                        },
                        placeholder = { Text("Ej. 20") },
                        leadingIcon = { Icon(Icons.Rounded.Inventory2, contentDescription = null, tint = CafeSecondary) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = CafeInputBg,
                            unfocusedContainerColor = CafeInputBg,
                            unfocusedBorderColor = Color.Transparent
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // 4. ESTADO EN MENÚ * (Activo / Inactivo)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        EtiquetaCampoProd("Estado en Menú")
                        Text("Visibilidad POS", fontSize = 11.sp, color = CafeTextSecondary)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(CafeInputBg)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf("Activo", "Inactivo").forEach { op ->
                            val sel = estadoMenu == op
                            Surface(
                                onClick = { estadoMenu = op },
                                shape = RoundedCornerShape(10.dp),
                                color = if (sel) CafeSurfaceWhite else Color.Transparent,
                                shadowElevation = if (sel) 1.dp else 0.dp,
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(vertical = 11.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(if (op == "Activo") CafeTertiary else Color(0xFFD6CCC2))
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = op,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (sel) CafeTextPrimary else CafeTextSecondary
                                    )
                                }
                            }
                        }
                    }
                    Text(
                        text = "Los productos en estado \"Activo\" aparecen inmediatamente disponibles para comanda en la caja.",
                        fontSize = 11.sp,
                        color = CafeTextSecondary,
                        modifier = Modifier.padding(top = 4.dp, bottom = 14.dp)
                    )

                    // 5. TARJETA DE FOTO REAL / ILUSTRACIÓN AUTOMÁTICA (EXACTA AL BOCETO)
                    val bitmapPreview = remember(imagenLocalPath) {
                        imagenLocalPath?.let { path ->
                            val file = File(path)
                            if (file.exists()) BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap() else null
                        }
                    }

                    Surface(
                        onClick = { selectorGaleria.launch("image/*") },
                        shape = RoundedCornerShape(14.dp),
                        color = CafeInputBg,
                        border = BorderStroke(1.dp, CafeSecondary.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFFEBE4DC))
                            ) {
                                if (bitmapPreview != null) {
                                    Image(
                                        bitmap = bitmapPreview,
                                        contentDescription = "Foto del producto",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(
                                        imageVector = iconoPorCategoria(categoria),
                                        contentDescription = null,
                                        tint = CafeSecondary,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (bitmapPreview != null) "Fotografía real cargada" else "Ilustración asignada automáticamente",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CafeTextPrimary
                                )
                                Text(
                                    text = if (bitmapPreview != null)
                                        "Toca aquí para cambiar la imagen desde tu galería."
                                    else
                                        "Basada en \"$categoria\". Toca aquí para subir una foto real.",
                                    fontSize = 11.sp,
                                    color = CafeTextSecondary
                                )
                            }

                            Icon(
                                imageVector = Icons.Rounded.AddPhotoAlternate,
                                contentDescription = "Subir foto",
                                tint = CafeSecondary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    if (bitmapPreview != null) {
                        TextButton(
                            onClick = { imagenLocalPath = null },
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Text("Quitar foto y usar ilustración", fontSize = 11.sp, color = CafeErrorRed)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // --- BOTÓN GUARDAR PRODUCTO ---
            Button(
                onClick = { scope.launch { validarYGuardar() } },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CafePrimary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (esEdicion) "Guardar cambios" else "Guardar producto",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // --- BOTÓN CANCELAR ---
            Button(
                onClick = onVolver,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CafeInputBg,
                    contentColor = CafeTextPrimary
                ),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("Cancelar", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

private fun iconoPorCategoria(categoria: String): ImageVector = when (categoria) {
    "Bebidas frías" -> Icons.Rounded.AcUnit
    "Alimentos" -> Icons.Rounded.BakeryDining
    else -> Icons.Rounded.CoffeeMaker
}

private fun guardarImagenEnAlmacenamientoInterno(context: Context, uri: Uri): String? {
    return try {
        val carpeta = File(context.filesDir, "productos_img").apply { if (!exists()) mkdirs() }
        val archivoDestino = File(carpeta, "prod_${System.currentTimeMillis()}.jpg")
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(archivoDestino).use { output ->
                input.copyTo(output)
            }
        }
        archivoDestino.absolutePath
    } catch (e: Exception) {
        null
    }
}

@Composable
private fun EtiquetaCampoProd(texto: String) {
    Row {
        Text(text = texto, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = CafeTextPrimary)
        Text(text = " *", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = CafeErrorRed)
    }
}