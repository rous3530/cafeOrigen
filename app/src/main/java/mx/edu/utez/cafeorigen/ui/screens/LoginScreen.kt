package mx.edu.utez.cafeorigen.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import mx.edu.utez.cafeorigen.data.CafeOrigenDatabase
import mx.edu.utez.cafeorigen.data.entities.UsuarioEntity
import mx.edu.utez.cafeorigen.ui.theme.*

// Roles definidos en el DFR
enum class RolUsuario {
    ADMINISTRADOR,
    EMPLEADO
}

@Composable
fun LoginScreen(
    onLoginSuccess: (UsuarioEntity) -> Unit = {},
    onCancelClick: () -> Unit = {},
    onIrAMenuCliente: () -> Unit = {}
) {
    var correo by remember { mutableStateOf("") }
    var contrasena by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    // Estados de mensajes según RF 2.1 y RF 3.1
    var mensajeError by remember { mutableStateOf<String?>(null) }
    var errorCorreoFaltante by remember { mutableStateOf(false) }
    var errorPasswordFaltante by remember { mutableStateOf(false) }
    var mostrarDialogoOlvido by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val dao = remember { CafeOrigenDatabase.getDatabase(context).cafeDao() }

    // Lógica de validación según DFR (RF 2.1 / RF 3.1)
    fun validarEIniciarSesion() {
        mensajeError = null
        errorCorreoFaltante = false
        errorPasswordFaltante = false

        val correoLimpio = correo.trim()

        // 1. Validar campos obligatorios (RF 2.1 y RF 3.1)
        if (correoLimpio.isEmpty() && contrasena.isEmpty()) {
            errorCorreoFaltante = true
            errorPasswordFaltante = true
            mensajeError = "Ingresa tu correo electrónico y contraseña."
            return
        }
        if (correoLimpio.isEmpty()) {
            errorCorreoFaltante = true
            mensajeError = "El campo Correo electrónico es obligatorio."
            return
        }
        if (contrasena.isEmpty()) {
            errorPasswordFaltante = true
            mensajeError = "El campo Contraseña es obligatorio."
            return
        }

        // 2. Validación real contra la base de datos local (Room / SQLite)
        scope.launch {
            val usuario = dao.buscarUsuarioPorCorreo(correoLimpio)
            val hashIngresado = CafeOrigenDatabase.cifrarPassword(contrasena)

            if (usuario == null || usuario.contrasenaHash != hashIngresado) {
                // Regla de negocio: no indicar cuál de los dos datos falló (RF 2.1 / RF 3.1)
                mensajeError = "Los datos ingresados son incorrectos"
            } else if (usuario.estado != "Activo") {
                // Regla de negocio: impedir acceso a cuentas inactivas (RF 2.1 / RF 3.1)
                mensajeError = "Tu cuenta está inactiva. Comunícate con el administrador."
            } else {
                onLoginSuccess(usuario)
            }
        }
    }

    // Botón Cancelar: limpia campos y regresa a la pantalla principal de acceso
    fun limpiarYCancelar() {
        correo = ""
        contrasena = ""
        mensajeError = null
        errorCorreoFaltante = false
        errorPasswordFaltante = false
        onCancelClick()
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = CafeNeutralBg
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            // --- LOGO SUPERIOR CON SELLO ÁMBAR ---
            Box(
                contentAlignment = Alignment.BottomEnd,
                modifier = Modifier.size(92.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(Color(0xFFEBE4DC))
                        .padding(8.dp)
                        .clip(CircleShape)
                        .background(CafePrimary)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalCafe,
                        contentDescription = "Logo Café Origen",
                        tint = Color.White,
                        modifier = Modifier.size(38.dp)
                    )
                }

                // Insignia circular naranja/ámbar
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(CafeSecondary)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Verified,
                        contentDescription = null,
                        tint = CafePrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // --- TÍTULO Y SUBTÍTULO ---
            Text(
                text = "Café Origen",
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                color = CafePrimary
            )
            Text(
                text = "PORTAL DE ACCESO",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.5.sp,
                color = CafeSecondary,
                modifier = Modifier.padding(top = 2.dp)
            )
            Text(
                text = "Punto de Venta y Administración",
                fontSize = 13.sp,
                color = CafeTextSecondary,
                modifier = Modifier.padding(top = 2.dp, bottom = 18.dp)
            )

            // --- ACCESO PÚBLICO PARA CLIENTES (RF 1.1) ---
            OutlinedButton(
                onClick = onIrAMenuCliente,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.5.dp, CafePrimary),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = CafeSurfaceWhite,
                    contentColor = CafePrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.RestaurantMenu,
                    contentDescription = null,
                    tint = CafeSecondary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Soy Cliente • Ver Menú y Ordenar",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // --- TARJETA BLANCA PRINCIPAL (ACCESO PERSONAL) ---
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = CafeSurfaceWhite),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(22.dp)
                ) {
                    // Encabezado de la tarjeta
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(bottom = 18.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LockPerson,
                            contentDescription = null,
                            tint = CafeSecondary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Ingresa tus credenciales\nautorizadas",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            lineHeight = 22.sp,
                            color = CafeTextPrimary
                        )
                    }

                    // --- CAMPO: CORREO ELECTRÓNICO * ---
                    EtiquetaCampoObligatorio(texto = "Correo electrónico")
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = correo,
                        onValueChange = {
                            correo = it
                            if (errorCorreoFaltante) errorCorreoFaltante = false
                        },
                        placeholder = {
                            Text(
                                text = "ejemplo@cafeorigen.com",
                                color = Color(0xFFA3988E),
                                fontSize = 14.sp
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Email,
                                contentDescription = null,
                                tint = CafeTextSecondary
                            )
                        },
                        isError = errorCorreoFaltante,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = CafeInputBg,
                            unfocusedContainerColor = CafeInputBg,
                            errorContainerColor = Color(0xFFFEF2F2),
                            focusedBorderColor = CafePrimary,
                            unfocusedBorderColor = Color.Transparent,
                            errorBorderColor = CafeErrorRed
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // --- CAMPO: CONTRASEÑA * + ENLACE ---
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        EtiquetaCampoObligatorio(texto = "Contraseña")
                        Text(
                            text = "¿Olvidaste tu clave?",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = CafeSecondary,
                            modifier = Modifier.clickable { mostrarDialogoOlvido = true }
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = contrasena,
                        onValueChange = {
                            contrasena = it
                            if (errorPasswordFaltante) errorPasswordFaltante = false
                        },
                        placeholder = {
                            Text(
                                text = "••••••••••••",
                                color = Color(0xFFA3988E),
                                fontSize = 14.sp
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.VpnKey,
                                contentDescription = null,
                                tint = CafeTextSecondary
                            )
                        },
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    imageVector = if (passwordVisible)
                                        Icons.Outlined.VisibilityOff
                                    else
                                        Icons.Outlined.Visibility,
                                    contentDescription = if (passwordVisible) "Ocultar contraseña" else "Mostrar contraseña",
                                    tint = CafeTextSecondary
                                )
                            }
                        },
                        visualTransformation = if (passwordVisible)
                            VisualTransformation.None
                        else
                            PasswordVisualTransformation(),
                        isError = errorPasswordFaltante,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = CafeInputBg,
                            unfocusedContainerColor = CafeInputBg,
                            errorContainerColor = Color(0xFFFEF2F2),
                            focusedBorderColor = CafePrimary,
                            unfocusedBorderColor = Color.Transparent,
                            errorBorderColor = CafeErrorRed
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    // --- BANNER DE ERROR SI EXISTE ---
                    if (mensajeError != null) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFFFEF2F2))
                                .padding(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = CafeErrorRed,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = mensajeError!!,
                                color = CafeErrorRed,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // --- CAJA INFORMATIVA DE REDIRECCIÓN POR ROL ---
                    Row(
                        verticalAlignment = Alignment.Top,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(CafeInputBg)
                            .padding(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = CafeSecondary,
                            modifier = Modifier
                                .size(20.dp)
                                .padding(top = 2.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = buildAnnotatedString {
                                append("El sistema redirigirá automáticamente a ")
                                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = CafeTextPrimary)) {
                                    append("Administración")
                                }
                                append(" o ")
                                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = CafeTextPrimary)) {
                                    append("POS")
                                }
                                append(" según tus permisos.")
                            },
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            color = CafeTextSecondary
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // --- BOTÓN PRIMARIO: INICIAR SESIÓN ---
                    Button(
                        onClick = { validarEIniciarSesion() },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CafePrimary,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Login,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Iniciar sesión",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // --- BOTÓN SECUNDARIO: CANCELAR ---
                    Button(
                        onClick = { limpiarYCancelar() },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CafeInputBg,
                            contentColor = CafeTextPrimary
                        ),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Cancelar",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))
            Spacer(modifier = Modifier.height(24.dp))

            // --- PIE DE PÁGINA ---
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.VerifiedUser,
                    contentDescription = null,
                    tint = CafeTextSecondary,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Café Origen POS v1.0 • Acceso seguro",
                    fontSize = 12.sp,
                    color = CafeTextSecondary
                )
            }
            Text(
                text = "Estación Central de Tueste & Barra",
                fontSize = 11.sp,
                color = Color(0xFF9E9288),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }

    // Diálogo informativo por si tocan "¿Olvidaste tu clave?"
    if (mostrarDialogoOlvido) {
        AlertDialog(
            onDismissRequest = { mostrarDialogoOlvido = false },
            title = { Text("Recuperación de acceso", fontWeight = FontWeight.Bold) },
            text = {
                Text("Por seguridad, solicita al Administrador de la cafetería que restablezca tu contraseña desde el módulo de Empleados.")
            },
            confirmButton = {
                TextButton(onClick = { mostrarDialogoOlvido = false }) {
                    Text("Entendido", color = CafePrimary, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

// Componente reutilizable para campos obligatorios con asterisco rojo (*) según RNF
@Composable
fun EtiquetaCampoObligatorio(texto: String) {
    Text(
        text = buildAnnotatedString {
            withStyle(SpanStyle(color = CafeTextPrimary, fontWeight = FontWeight.SemiBold)) {
                append("$texto ")
            }
            withStyle(SpanStyle(color = CafeErrorRed, fontWeight = FontWeight.Bold)) {
                append("*")
            }
        },
        fontSize = 14.sp
    )
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun LoginScreenPreview() {
    LoginScreen()
}