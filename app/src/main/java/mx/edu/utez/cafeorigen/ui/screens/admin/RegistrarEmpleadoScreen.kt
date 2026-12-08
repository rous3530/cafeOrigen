package mx.edu.utez.cafeorigen.ui.screens.admin

import android.util.Patterns
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import mx.edu.utez.cafeorigen.data.CafeOrigenDatabase
import mx.edu.utez.cafeorigen.data.entities.UsuarioEntity
import mx.edu.utez.cafeorigen.ui.theme.*
import java.security.MessageDigest

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegistrarEmpleadoScreen(
    empleadoEditar: UsuarioEntity? = null,
    onVolver: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val dao = remember { CafeOrigenDatabase.getDatabase(context).cafeDao() }
    val esEdicion = empleadoEditar != null

    var nombreCompleto by remember { mutableStateOf(empleadoEditar?.nombreCompleto ?: "") }
    var correo by remember { mutableStateOf(empleadoEditar?.correo ?: "") }
    var telefono by remember { mutableStateOf(empleadoEditar?.telefono ?: "") }
    var contrasena by remember { mutableStateOf("") }
    var mostrarContrasena by remember { mutableStateOf(false) }

    val opcionesPuesto = listOf(
        "Barista en Turno",
        "Cajero / Mostrador",
        "Supervisor de Barra",
        "Auxiliar de Cocina"
    )
    var puesto by remember { mutableStateOf(empleadoEditar?.puesto ?: opcionesPuesto[0]) }
    var menuPuestoExpandido by remember { mutableStateOf(false) }
    var estadoCuenta by remember { mutableStateOf(empleadoEditar?.estado ?: "Activo") }

    // Errores de validación
    var errorNombre by remember { mutableStateOf<String?>(null) }
    var errorCorreo by remember { mutableStateOf<String?>(null) }
    var errorTelefono by remember { mutableStateOf<String?>(null) }
    var errorContrasena by remember { mutableStateOf<String?>(null) }
    var intentoGuardarConErrores by remember { mutableStateOf(false) }

    val nombreValido = nombreCompleto.trim().length >= 3

    fun hashSha256(texto: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(texto.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }

    suspend fun validarYGuardar() {
        val nomLimpio = nombreCompleto.trim()
        val correoLimpio = correo.trim().lowercase()
        val telLimpio = telefono.trim()

        errorNombre = if (nomLimpio.length < 3) "Ingresa el nombre completo del colaborador" else null

        errorCorreo = when {
            correoLimpio.isBlank() || !Patterns.EMAIL_ADDRESS.matcher(correoLimpio).matches() ->
                "Ingresa un correo electrónico válido"
            else -> {
                val existente = dao.buscarUsuarioPorCorreo(correoLimpio)
                if (existente != null && existente.id != empleadoEditar?.id) {
                    "El correo electrónico ya está registrado"
                } else null
            }
        }

        errorTelefono = if (telLimpio.length != 10 || !telLimpio.all { it.isDigit() }) {
            "El teléfono debe tener 10 dígitos numéricos"
        } else null

        errorContrasena = if (!esEdicion && contrasena.length < 8) {
            "La contraseña debe tener mínimo 8 caracteres"
        } else if (esEdicion && contrasena.isNotEmpty() && contrasena.length < 8) {
            "La contraseña debe tener mínimo 8 caracteres"
        } else null

        val hayErrores = listOf(errorNombre, errorCorreo, errorTelefono, errorContrasena).any { it != null }
        intentoGuardarConErrores = hayErrores
        if (hayErrores) return

        val hashFinal = if (contrasena.isNotBlank()) {
            hashSha256(contrasena)
        } else {
            empleadoEditar?.contrasenaHash ?: hashSha256("12345678")
        }

        val usuarioAGuardar = UsuarioEntity(
            id = empleadoEditar?.id ?: 0,
            nombreCompleto = nomLimpio,
            correo = correoLimpio,
            contrasenaHash = hashFinal,
            telefono = telLimpio,
            puesto = puesto,
            rol = "EMPLEADO",
            estado = estadoCuenta
        )

        dao.upsertUsuario(usuarioAGuardar)
        Toast.makeText(
            context,
            if (esEdicion) "Empleado actualizado correctamente" else "Empleado registrado correctamente",
            Toast.LENGTH_SHORT
        ).show()
        onVolver()
    }

    Scaffold(
        containerColor = CafeNeutralBg,
        topBar = {
            Surface(color = CafeSurfaceWhite, shadowElevation = 2.dp) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp, bottom = 6.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "CAFÉ ORIGEN",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = CafeSecondary,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = "Panel Administrador",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = CafeTextPrimary
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        TextButton(onClick = onVolver) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Volver",
                                tint = CafeTextPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Volver",
                                color = CafeTextPrimary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            )
                        }

                        Box(
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .clip(CircleShape)
                                .background(CafeInputBg)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        )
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
            // Título de sección con ícono de credencial
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Badge,
                    contentDescription = null,
                    tint = CafeSecondary,
                    modifier = Modifier.size(26.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (esEdicion) "Editar empleado" else "Registrar nuevo empleado",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = CafeTextPrimary
                )
            }
            Text(
                text = "Alta de colaboradores para el sistema de caja y gestión de cafetería.",
                fontSize = 13.sp,
                color = CafeTextSecondary,
                modifier = Modifier.padding(top = 4.dp, bottom = 14.dp)
            )

            // --- BANNER DE ERROR GENERAL ---
            if (intentoGuardarConErrores) {
                Row(
                    verticalAlignment = Alignment.Top,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp)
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
                            text = "Revisa la información ingresada",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = CafeErrorRed
                        )
                        Text(
                            text = "Por favor corrige los campos marcados antes de continuar con el registro.",
                            fontSize = 12.sp,
                            color = CafeErrorRed
                        )
                    }
                }
            }

            // --- 1. NOMBRE COMPLETO * ---
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                EtiquetaAsterisco("Nombre completo")
                if (nombreValido && errorNombre == null) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = CafeTertiary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = nombreCompleto,
                onValueChange = {
                    nombreCompleto = it
                    errorNombre = null
                },
                placeholder = { Text("Ej. Sofía Elena Castro") },
                trailingIcon = { Icon(Icons.Outlined.Person, contentDescription = null, tint = CafeTextSecondary) },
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
            Text(
                text = errorNombre ?: "Nombre oficial para asignación de turnos y firmas de turno.",
                fontSize = 11.sp,
                color = if (errorNombre != null) CafeErrorRed else CafeTextSecondary,
                modifier = Modifier.padding(top = 4.dp, bottom = 14.dp)
            )

            // --- 2. CORREO ELECTRÓNICO * ---
            EtiquetaAsterisco("Correo electrónico")
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = correo,
                onValueChange = {
                    correo = it
                    errorCorreo = null
                },
                placeholder = { Text("correo@cafeorigen.com") },
                trailingIcon = {
                    if (errorCorreo != null) {
                        Icon(Icons.Rounded.Error, contentDescription = null, tint = CafeErrorRed)
                    }
                },
                isError = errorCorreo != null,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = CafeSurfaceWhite,
                    unfocusedContainerColor = CafeSurfaceWhite,
                    errorContainerColor = Color(0xFFFEF2F2)
                ),
                modifier = Modifier.fillMaxWidth()
            )
            if (errorCorreo != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 4.dp, bottom = 14.dp)
                ) {
                    Icon(Icons.Rounded.Warning, contentDescription = null, tint = CafeErrorRed, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(errorCorreo!!, fontSize = 12.sp, color = CafeErrorRed, fontWeight = FontWeight.SemiBold)
                }
            } else {
                Spacer(modifier = Modifier.height(14.dp))
            }

            // --- 3. TELÉFONO * (10 dígitos) ---
            Row(verticalAlignment = Alignment.CenterVertically) {
                EtiquetaAsterisco("Teléfono")
                Spacer(modifier = Modifier.width(4.dp))
                Text("(10 dígitos)", fontSize = 12.sp, color = CafeTextSecondary)
            }
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = telefono,
                onValueChange = { nuevo ->
                    if (nuevo.length <= 10 && nuevo.all { it.isDigit() }) {
                        telefono = nuevo
                        errorTelefono = null
                    }
                },
                placeholder = { Text("5512345678") },
                trailingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Smartphone,
                        contentDescription = null,
                        tint = if (errorTelefono != null) CafeErrorRed else CafeTextSecondary
                    )
                },
                isError = errorTelefono != null,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = CafeSurfaceWhite,
                    unfocusedContainerColor = CafeSurfaceWhite,
                    errorContainerColor = Color(0xFFFEF2F2)
                ),
                modifier = Modifier.fillMaxWidth()
            )
            if (errorTelefono != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 4.dp, bottom = 14.dp)
                ) {
                    Icon(Icons.Rounded.Error, contentDescription = null, tint = CafeErrorRed, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(errorTelefono!!, fontSize = 12.sp, color = CafeErrorRed, fontWeight = FontWeight.SemiBold)
                }
            } else {
                Spacer(modifier = Modifier.height(14.dp))
            }

            // --- 4. CONTRASEÑA * ---
            EtiquetaAsterisco(if (esEdicion) "Nueva contraseña (opcional)" else "Contraseña")
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = contrasena,
                onValueChange = {
                    contrasena = it
                    errorContrasena = null
                },
                placeholder = { Text("Mínimo 8 caracteres") },
                visualTransformation = if (mostrarContrasena) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { mostrarContrasena = !mostrarContrasena }) {
                        Icon(
                            imageVector = if (mostrarContrasena) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                            contentDescription = "Mostrar contraseña",
                            tint = if (errorContrasena != null) CafeErrorRed else CafeTextSecondary
                        )
                    }
                },
                isError = errorContrasena != null,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = CafeSurfaceWhite,
                    unfocusedContainerColor = CafeSurfaceWhite,
                    errorContainerColor = Color(0xFFFEF2F2)
                ),
                modifier = Modifier.fillMaxWidth()
            )
            if (errorContrasena != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 4.dp, bottom = 14.dp)
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = CafeErrorRed, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(errorContrasena!!, fontSize = 12.sp, color = CafeErrorRed, fontWeight = FontWeight.SemiBold)
                }
            } else {
                Spacer(modifier = Modifier.height(14.dp))
            }

            // --- 5. PUESTO * ---
            EtiquetaAsterisco("Puesto")
            Spacer(modifier = Modifier.height(6.dp))
            ExposedDropdownMenuBox(
                expanded = menuPuestoExpandido,
                onExpandedChange = { menuPuestoExpandido = !menuPuestoExpandido }
            ) {
                OutlinedTextField(
                    value = puesto,
                    onValueChange = {},
                    readOnly = true,
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = menuPuestoExpandido) },
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = CafeSurfaceWhite,
                        unfocusedContainerColor = CafeSurfaceWhite
                    ),
                    modifier = Modifier
                        .menuAnchor()
                        .fillMaxWidth()
                )
                ExposedDropdownMenu(
                    expanded = menuPuestoExpandido,
                    onDismissRequest = { menuPuestoExpandido = false }
                ) {
                    opcionesPuesto.forEach { opcion ->
                        DropdownMenuItem(
                            text = { Text(opcion) },
                            onClick = {
                                puesto = opcion
                                menuPuestoExpandido = false
                            }
                        )
                    }
                }
            }
            Text(
                text = "Determina los accesos al terminal de cobro y reportes.",
                fontSize = 11.sp,
                color = CafeTextSecondary,
                modifier = Modifier.padding(top = 4.dp, bottom = 14.dp)
            )

            // --- 6. ESTADO DE CUENTA * (Activo / Inactivo) ---
            EtiquetaAsterisco("Estado de cuenta")
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(CafeInputBg)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf("Activo", "Inactivo").forEach { opcion ->
                    val seleccionado = estadoCuenta == opcion
                    Surface(
                        onClick = { estadoCuenta = opcion },
                        shape = RoundedCornerShape(10.dp),
                        color = if (seleccionado) CafeSurfaceWhite else Color.Transparent,
                        shadowElevation = if (seleccionado) 1.dp else 0.dp,
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(vertical = 12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (opcion == "Activo") CafeTertiary else Color(0xFFD6CCC2)
                                    )
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (opcion == "Activo" && seleccionado) "Activo ✓" else opcion,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (seleccionado && opcion == "Activo") CafeTertiary
                                else if (seleccionado) CafeTextPrimary
                                else CafeTextSecondary
                            )
                        }
                    }
                }
            }
            Text(
                text = "Los colaboradores inactivos no pueden iniciar sesión en el POS.",
                fontSize = 11.sp,
                color = CafeTextSecondary,
                modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
            )

            // --- NOTA INFORMATIVA INFERIOR ---
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(CafeInputBg)
                    .padding(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Coffee,
                    contentDescription = null,
                    tint = CafeSecondary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Al completar el registro, la cuenta quedará lista para iniciar sesión en el punto de venta (recuerda compartir el código CAT- si usa otro teléfono).",
                    fontSize = 11.sp,
                    color = CafeTextSecondary
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // --- BOTÓN GUARDAR EMPLEADO ---
            Button(
                onClick = { scope.launch { validarYGuardar() } },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CafePrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (esEdicion) "Guardar cambios" else "Guardar empleado",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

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

@Composable
private fun EtiquetaAsterisco(texto: String) {
    Row {
        Text(
            text = texto,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = CafeTextPrimary
        )
        Text(
            text = " *",
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = CafeErrorRed
        )
    }
}