package com.example.alarmacomunitariazaror.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.alarmacomunitariazaror.model.RolUsuario
import com.example.alarmacomunitariazaror.ui.screens.HistorialScreen
import com.example.alarmacomunitariazaror.ui.screens.LoginScreen
import com.example.alarmacomunitariazaror.ui.screens.PerfilScreen
import com.example.alarmacomunitariazaror.ui.screens.RecuperarClaveScreen
import com.example.alarmacomunitariazaror.ui.screens.RegistroScreen
import com.example.alarmacomunitariazaror.ui.screens.VecinosScreen
import com.example.alarmacomunitariazaror.ui.components.PermisoRedLocal
import com.example.alarmacomunitariazaror.viewmodel.AlarmaViewModel
import com.example.alarmacomunitariazaror.viewmodel.AuthViewModel

@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    val authViewModel: AuthViewModel = viewModel(factory = AuthViewModel.Factory)
    val alarmaViewModel: AlarmaViewModel = viewModel(factory = AlarmaViewModel.Factory)

    Column(Modifier.fillMaxSize()) {
        PermisoRedLocal()
        NavHost(
            navController = navController,
            modifier = Modifier.weight(1f),
            startDestination = Screen.Login.route
        ) {
            composable(Screen.Login.route) {
                LoginScreen(
                    viewModel = authViewModel,
                    onIrARegistro = {
                        navController.navigate(Screen.Registro.route) {
                            launchSingleTop = true
                        }
                    },
                    onIrARecuperarClave = {
                        navController.navigate(Screen.RecuperarClave.route) {
                            launchSingleTop = true
                        }
                    },
                    onLoginExitoso = {
                        navController.navigate(Screen.Panel.route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                inclusive = true
                            }
                            launchSingleTop = true
                        }
                    }
                )
            }

            composable(Screen.RecuperarClave.route) {
                val recuperar by authViewModel.recuperar.collectAsState()
                // Al salir de la pantalla se limpia el estado para que no reaparezca el mensaje anterior
                DisposableEffect(Unit) { onDispose { authViewModel.recuperarConsumido() } }
                PantallaSecundaria(
                    titulo = Screen.RecuperarClave.titulo,
                    onVolver = { navController.popBackStack() }
                ) {
                    RecuperarClaveScreen(
                        cargando = recuperar.cargando,
                        mensajeExito = recuperar.mensajeExito,
                        mensajeError = recuperar.mensajeError,
                        onRecuperar = authViewModel::recuperarClave,
                        onVolver = { navController.popBackStack() }
                    )
                }
            }

            composable(Screen.Registro.route) {
                val registro by authViewModel.registro.collectAsState()
                RegistroScreen(
                    viewModel = authViewModel,
                    rolSeleccionado = registro.rol,
                    onRolChange = authViewModel::onRegRol,
                    onRegistrado = { navController.popBackStack() },
                    onVolver = { navController.popBackStack() }
                )
            }

            composable(Screen.Panel.route) {
                val rolActual by authViewModel.rol.collectAsState()
                PanelRoute(
                    rolUsuario = rolActual,
                    authViewModel = authViewModel,
                    alarmaViewModel = alarmaViewModel,
                    onIrAHistorial = {
                        navController.navigate(Screen.Historial.route) { launchSingleTop = true }
                    },
                    onIrAVecinos = {
                        navController.navigate(Screen.Vecinos.route) { launchSingleTop = true }
                    },
                    onIrAPerfil = {
                        navController.navigate(Screen.Perfil.route) { launchSingleTop = true }
                    },
                    onCerrarSesion = {
                        navController.navigate(Screen.Login.route) {
                            popUpTo(navController.graph.id) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                )
            }

            composable(Screen.Perfil.route) {
                val usuario by authViewModel.usuario.collectAsState()
                val perfil by authViewModel.perfil.collectAsState()
                DisposableEffect(Unit) { onDispose { authViewModel.perfilConsumido() } }
                PantallaSecundaria(
                    titulo = Screen.Perfil.titulo,
                    onVolver = { navController.popBackStack() }
                ) {
                    PerfilScreen(
                        nombreInicial = usuario?.nombre ?: "Vecino demo",
                        correo = usuario?.correo ?: "vecino@zaror.cl",
                        direccionInicial = usuario?.direccion ?: "Población Zaror",
                        rol = usuario?.rol ?: RolUsuario.VECINO.name,
                        cargando = perfil.cargando,
                        mensajeExito = perfil.mensajeExito,
                        mensajeError = perfil.mensajeError,
                        onGuardar = authViewModel::actualizarPerfil
                    )
                }
            }

            composable(Screen.Historial.route) {
                val alertas by alarmaViewModel.alertas.collectAsState()
                val remoto by alarmaViewModel.remoto.collectAsState()
                val usuario by authViewModel.usuario.collectAsState()
                val rolActual by authViewModel.rol.collectAsState()
                // Al abrir el historial se sincroniza con ms-alertas
                LaunchedEffect(Unit) { alarmaViewModel.refrescarAlertas() }
                PantallaSecundaria(
                    titulo = Screen.Historial.titulo,
                    onVolver = { navController.popBackStack() }
                ) {
                    HistorialScreen(
                        alertas = alertas,
                        refrescando = remoto.refrescando,
                        mensaje = remoto.mensaje,
                        rolUsuario = rolActual,
                        usuarioActual = usuario?.nombre.orEmpty(),
                        onRefrescar = alarmaViewModel::refrescarAlertas,
                        onAtender = alarmaViewModel::marcarAtendida,
                        onEditar = alarmaViewModel::editarDescripcion,
                        onEliminar = alarmaViewModel::eliminarAlerta
                    )
                }
            }

            composable(Screen.Vecinos.route) {
                val vecinos by alarmaViewModel.vecinos.collectAsState()
                val usuario by authViewModel.usuario.collectAsState()
                val rolActual by authViewModel.rol.collectAsState()
                LaunchedEffect(Unit) { alarmaViewModel.cargarVecinos() }
                PantallaSecundaria(
                    titulo = Screen.Vecinos.titulo,
                    onVolver = { navController.popBackStack() }
                ) {
                    VecinosScreen(
                        estado = vecinos,
                        puedeGestionarRoles = rolActual.puedeGestionarRoles,
                        onCambiarRol = { vecino, nuevoRol ->
                            alarmaViewModel.cambiarRolVecino(vecino, nuevoRol, usuario)
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PantallaSecundaria(
    titulo: String,
    onVolver: () -> Unit,
    contenido: @Composable () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(titulo) },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver"
                        )
                    }
                }
            )
        }
    ) { padding ->
        Box(Modifier.padding(padding)) {
            contenido()
        }
    }
}
