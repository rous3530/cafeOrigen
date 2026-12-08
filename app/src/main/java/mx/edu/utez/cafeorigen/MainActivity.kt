package mx.edu.utez.cafeorigen

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import mx.edu.utez.cafeorigen.data.CafeOrigenDatabase
import mx.edu.utez.cafeorigen.data.entities.ProductoEntity
import mx.edu.utez.cafeorigen.data.entities.UsuarioEntity
import mx.edu.utez.cafeorigen.ui.screens.LoginScreen
import mx.edu.utez.cafeorigen.ui.screens.admin.AdminHomeScreen
import mx.edu.utez.cafeorigen.ui.screens.admin.RegistrarEmpleadoScreen
import mx.edu.utez.cafeorigen.ui.screens.admin.RegistrarProductoScreen
import mx.edu.utez.cafeorigen.ui.screens.cliente.ClienteMenuScreen
import mx.edu.utez.cafeorigen.ui.screens.empleado.EmpleadoHomeScreen
import mx.edu.utez.cafeorigen.ui.theme.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppThemeState.cargar(this)

        setContent {
            CafeOrigenTheme {
                val context = LocalContext.current
                var usuarioLogueado by remember { mutableStateOf<UsuarioEntity?>(null) }
                var viendoMenuCliente by remember { mutableStateOf(false) }

                // Estados de navegación para formularios de Administrador
                var mostrandoFormEmpleado by remember { mutableStateOf(false) }
                var empleadoAEditar by remember { mutableStateOf<UsuarioEntity?>(null) }

                var mostrandoFormProducto by remember { mutableStateOf(false) }
                var productoAEditar by remember { mutableStateOf<ProductoEntity?>(null) }

                var mostrarPanelAccesibilidad by remember { mutableStateOf(false) }

                LaunchedEffect(Unit) {
                    withContext(Dispatchers.IO) {
                        CafeOrigenDatabase.getDatabase(context).openHelper.writableDatabase
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    when {
                        viendoMenuCliente -> {
                            ClienteMenuScreen(
                                onVolverInicio = { viendoMenuCliente = false }
                            )
                        }
                        usuarioLogueado == null -> {
                            LoginScreen(
                                onLoginSuccess = { usuarioAutenticado ->
                                    usuarioLogueado = usuarioAutenticado
                                },
                                onCancelClick = {
                                    Toast.makeText(this@MainActivity, "Campos limpios", Toast.LENGTH_SHORT).show()
                                },
                                onIrAMenuCliente = {
                                    viendoMenuCliente = true
                                }
                            )
                        }
                        usuarioLogueado?.rol == "ADMINISTRADOR" -> {
                            when {
                                mostrandoFormEmpleado -> {
                                    RegistrarEmpleadoScreen(
                                        empleadoEditar = empleadoAEditar,
                                        onVolver = {
                                            mostrandoFormEmpleado = false
                                            empleadoAEditar = null
                                        }
                                    )
                                }
                                mostrandoFormProducto -> {
                                    RegistrarProductoScreen(
                                        productoEditar = productoAEditar,
                                        onVolver = {
                                            mostrandoFormProducto = false
                                            productoAEditar = null
                                        }
                                    )
                                }
                                else -> {
                                    AdminHomeScreen(
                                        usuarioActual = usuarioLogueado!!,
                                        onCerrarSesion = {
                                            mostrandoFormEmpleado = false
                                            empleadoAEditar = null
                                            mostrandoFormProducto = false
                                            productoAEditar = null
                                            usuarioLogueado = null
                                        },
                                        onIrARegistrarEmpleado = {
                                            empleadoAEditar = null
                                            mostrandoFormEmpleado = true
                                        },
                                        onIrAEditarEmpleado = { emp ->
                                            empleadoAEditar = emp
                                            mostrandoFormEmpleado = true
                                        },
                                        onIrARegistrarProducto = {
                                            productoAEditar = null
                                            mostrandoFormProducto = true
                                        },
                                        onIrAEditarProducto = { prod ->
                                            productoAEditar = prod
                                            mostrandoFormProducto = true
                                        }
                                    )
                                }
                            }
                        }
                        else -> {
                            EmpleadoHomeScreen(
                                empleadoActual = usuarioLogueado!!,
                                onCerrarSesion = { usuarioLogueado = null }
                            )
                        }
                    }

                    // Botón flotante compacto de Accesibilidad (Modo Oscuro / Modo Daltónico)
                    SmallFloatingActionButton(
                        onClick = { mostrarPanelAccesibilidad = true },
                        shape = CircleShape,
                        containerColor = CafePrimary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 14.dp, bottom = 86.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Contrast,
                            contentDescription = "Accesibilidad visual",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Diálogo rápido para alternar Modo Oscuro y Modo Daltónico
                if (mostrarPanelAccesibilidad) {
                    AlertDialog(
                        onDismissRequest = { mostrarPanelAccesibilidad = false },
                        title = {
                            Text(
                                text = "Accesibilidad y Apariencia",
                                fontWeight = FontWeight.Bold,
                                color = CafePrimary
                            )
                        },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                // Switch Modo Oscuro
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.DarkMode, contentDescription = null, tint = CafeSecondary)
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text("Modo oscuro", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                            Text("Reduce fatiga visual en ambientes con poca luz", fontSize = 11.sp, color = CafeTextSecondary)
                                        }
                                    }
                                    Switch(
                                        checked = AppThemeState.modoOscuro,
                                        onCheckedChange = { AppThemeState.cambiarModoOscuro(context, it) }
                                    )
                                }

                                HorizontalDivider()

                                // Switch Modo Daltónico
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.Visibility, contentDescription = null, tint = CafeTertiary)
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text("Modo daltónico", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                            Text("Paleta accesible Azul/Naranja de alto contraste", fontSize = 11.sp, color = CafeTextSecondary)
                                        }
                                    }
                                    Switch(
                                        checked = AppThemeState.modoDaltonico,
                                        onCheckedChange = { AppThemeState.cambiarModoDaltonico(context, it) }
                                    )
                                }
                            }
                        },
                        confirmButton = {
                            Button(
                                onClick = { mostrarPanelAccesibilidad = false },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = CafePrimary)
                            ) {
                                Text("Aplicar")
                            }
                        }
                    )
                }
            }
        }
    }
}