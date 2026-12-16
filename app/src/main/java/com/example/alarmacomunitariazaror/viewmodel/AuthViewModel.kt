package com.example.alarmacomunitariazaror.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.lifecycle.viewModelScope
import com.example.alarmacomunitariazaror.data.repository.AlarmaRepository
import com.example.alarmacomunitariazaror.data.repository.RepositorioAlarma
import com.example.alarmacomunitariazaror.data.repository.ResultadoAuth
import com.example.alarmacomunitariazaror.model.LoginUiState
import com.example.alarmacomunitariazaror.model.PerfilUiState
import com.example.alarmacomunitariazaror.model.RecuperarClaveUiState
import com.example.alarmacomunitariazaror.model.RolUsuario
import com.example.alarmacomunitariazaror.model.rolUsuario
import com.example.alarmacomunitariazaror.model.RegistroErrores
import com.example.alarmacomunitariazaror.model.RegistroUiState
import com.example.alarmacomunitariazaror.model.Usuario
import com.example.alarmacomunitariazaror.util.ValidadorFormulario
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// El repositorio se recibe por constructor; la fábrica lo conecta con Android.
class AuthViewModel(private val repo: RepositorioAlarma) : ViewModel() {

    // Patrón _privado / público: solo el ViewModel modifica; la UI solo lee.
    private val _registro = MutableStateFlow(RegistroUiState())
    val registro: StateFlow<RegistroUiState> = _registro.asStateFlow()

    private val _login = MutableStateFlow(LoginUiState())
    val login: StateFlow<LoginUiState> = _login.asStateFlow()

    // Usuario con sesión iniciada (null = nadie ha entrado)
    private val _usuario = MutableStateFlow<Usuario?>(null)
    val usuario: StateFlow<Usuario?> = _usuario.asStateFlow()

    // Rol de la sesion actual. La UI lo usa para mostrar u ocultar acciones sin tener logica de negocio.
    // Se actualiza junto con la sesion en fijarUsuario (no usa viewModelScope para no depender de Dispatchers.Main al crearse).
    private val _rol = MutableStateFlow(RolUsuario.VECINO)
    val rol: StateFlow<RolUsuario> = _rol.asStateFlow()

    private fun fijarUsuario(u: Usuario?) {
        _usuario.value = u
        _rol.value = u?.rolUsuario ?: RolUsuario.VECINO
    }

    private val _perfil = MutableStateFlow(PerfilUiState())
    val perfil: StateFlow<PerfilUiState> = _perfil.asStateFlow()

    private val _recuperar = MutableStateFlow(RecuperarClaveUiState())
    val recuperar: StateFlow<RecuperarClaveUiState> = _recuperar.asStateFlow()

    // ---------- Permisos segun el rol (la regla vive en RolUsuario; aqui solo se consulta) ----------
    fun puedeActivarAlarmas(): Boolean = rol.value.puedeActivarAlarmas
    fun puedeMarcarAtendida(): Boolean = rol.value.puedeMarcarAtendida
    fun puedeGestionarRoles(): Boolean = rol.value.puedeGestionarRoles
    fun puedeModificarAlerta(autorAlerta: String): Boolean =
        rol.value.puedeModificarAlerta(autorAlerta, _usuario.value?.nombre.orEmpty())

    // ---------- Cambios de campos del REGISTRO ----------
    // Cada función guarda el valor nuevo y limpia el error de ese campo mientras se escribe.
    fun onRegNombre(v: String) = _registro.update { it.copy(nombre = v, errores = it.errores.copy(nombre = null)) }
    fun onRegCorreo(v: String) = _registro.update { it.copy(correo = v, errores = it.errores.copy(correo = null)) }
    fun onRegClave(v: String) = _registro.update { it.copy(clave = v, errores = it.errores.copy(clave = null)) }
    fun onRegConfirmar(v: String) = _registro.update { it.copy(confirmarClave = v, errores = it.errores.copy(confirmar = null)) }
    fun onRegDireccion(v: String) = _registro.update { it.copy(direccion = v, errores = it.errores.copy(direccion = null)) }
    fun onRegRol(v: RolUsuario) = _registro.update { it.copy(rol = v) }
    fun onRegTerminos(v: Boolean) = _registro.update { it.copy(aceptaTerminos = v, errores = it.errores.copy(terminos = null)) }

    fun registrar() {
        val s = _registro.value
        // 1) Validar TODOS los campos con el validador central
        val errores = RegistroErrores(
            nombre = ValidadorFormulario.nombre(s.nombre),
            correo = ValidadorFormulario.correo(s.correo),
            clave = ValidadorFormulario.clave(s.clave),
            confirmar = ValidadorFormulario.confirmarClave(s.clave, s.confirmarClave),
            direccion = ValidadorFormulario.direccion(s.direccion),
            terminos = if (!s.aceptaTerminos) "Debes aceptar los términos" else null
        )
        _registro.update { it.copy(errores = errores) }
        if (errores.hayErrores()) return // si hay errores, se detiene aquí

        // 2) Registrar en ms-usuarios (o solo en Room si no hay conexión) dentro de una corrutina
        viewModelScope.launch {
            _registro.update { it.copy(cargando = true, errorGeneral = null) }
            val resultado = repo.registrarUsuario(s.nombre, s.correo, s.clave, s.direccion, s.rol)
            _registro.update {
                when (resultado) {
                    is ResultadoAuth.Exito -> it.copy(cargando = false, registroExitoso = true)
                    ResultadoAuth.CorreoDuplicado -> it.copy(
                        cargando = false,
                        errores = it.errores.copy(correo = "Este correo ya está registrado")
                    )
                    is ResultadoAuth.Error -> it.copy(cargando = false, errorGeneral = resultado.mensaje)
                    ResultadoAuth.CredencialesInvalidas -> it.copy(cargando = false)
                }
            }
        }
    }

    // La pantalla llama a esto después de navegar, para limpiar el formulario
    fun registroConsumido() { _registro.value = RegistroUiState() }

    // ---------- LOGIN ----------
    fun onLoginCorreo(v: String) = _login.update { it.copy(correo = v, errorCorreo = null, errorGeneral = null) }
    fun onLoginClave(v: String) = _login.update { it.copy(clave = v, errorClave = null, errorGeneral = null) }

    fun iniciarSesion() {
        val s = _login.value
        val errCorreo = ValidadorFormulario.correo(s.correo)
        val errClave = if (s.clave.isBlank()) "Ingresa tu contraseña" else null
        if (errCorreo != null || errClave != null) {
            _login.update { it.copy(errorCorreo = errCorreo, errorClave = errClave) }
            return
        }
        viewModelScope.launch {
            _login.update { it.copy(cargando = true, errorGeneral = null) }
            when (val r = repo.iniciarSesion(s.correo, s.clave)) {
                is ResultadoAuth.Exito -> {
                    fijarUsuario(r.usuario)                              // guarda la sesión
                    _login.update { it.copy(cargando = false, sesionIniciada = true) }
                }
                is ResultadoAuth.Error ->
                    _login.update { it.copy(cargando = false, errorGeneral = r.mensaje) }
                else ->
                    _login.update { it.copy(cargando = false, errorGeneral = "Correo o contraseña incorrectos") }
            }
        }
    }

    fun loginConsumido() { _login.value = LoginUiState() }

    fun cerrarSesion() {
        fijarUsuario(null)
        _login.value = LoginUiState()
        _perfil.value = PerfilUiState()
    }

    // ---------- PERFIL ----------
    // Valida, envia PUT /api/usuarios/{id} y deja la sesion con los datos nuevos.
    fun actualizarPerfil(nombre: String, direccion: String) {
        val actual = _usuario.value
        if (actual == null) {
            _perfil.update { it.copy(mensajeError = "No hay una sesión iniciada") }
            return
        }
        val error = ValidadorFormulario.nombre(nombre) ?: ValidadorFormulario.direccion(direccion)
        if (error != null) {
            _perfil.update { it.copy(mensajeError = error, mensajeExito = null) }
            return
        }
        viewModelScope.launch {
            _perfil.update { PerfilUiState(cargando = true) }
            when (val r = repo.actualizarPerfil(actual, nombre, direccion)) {
                is ResultadoAuth.Exito -> {
                    fijarUsuario(r.usuario)
                    val aviso = if (r.enLinea) "Perfil actualizado" else "Perfil actualizado solo en este teléfono"
                    _perfil.value = PerfilUiState(mensajeExito = aviso)
                }
                is ResultadoAuth.Error -> _perfil.value = PerfilUiState(mensajeError = r.mensaje)
                else -> _perfil.value = PerfilUiState(mensajeError = "No se pudo actualizar el perfil")
            }
        }
    }

    fun perfilConsumido() { _perfil.value = PerfilUiState() }

    // ---------- RECUPERAR CLAVE ----------
    fun recuperarClave(correo: String, direccion: String, nuevaClave: String) {
        val error = ValidadorFormulario.correo(correo)
            ?: ValidadorFormulario.direccion(direccion)
            ?: ValidadorFormulario.clave(nuevaClave)
        if (error != null) {
            _recuperar.value = RecuperarClaveUiState(mensajeError = error)
            return
        }
        viewModelScope.launch {
            _recuperar.value = RecuperarClaveUiState(cargando = true)
            _recuperar.value = when (val r = repo.recuperarClave(correo, direccion, nuevaClave)) {
                is ResultadoAuth.Exito -> RecuperarClaveUiState(
                    recuperada = true,
                    mensajeExito = "Contraseña actualizada. Ya puedes iniciar sesión con la nueva clave"
                )
                ResultadoAuth.CredencialesInvalidas -> RecuperarClaveUiState(
                    mensajeError = "La dirección no coincide con la registrada para ese correo"
                )
                is ResultadoAuth.Error -> RecuperarClaveUiState(mensajeError = r.mensaje)
                ResultadoAuth.CorreoDuplicado -> RecuperarClaveUiState(mensajeError = "No se pudo recuperar la clave")
            }
        }
    }

    fun recuperarConsumido() { _recuperar.value = RecuperarClaveUiState() }

    companion object {
        val Factory = viewModelFactory {
            initializer { AuthViewModel(AlarmaRepository.crear(checkNotNull(this[APPLICATION_KEY]))) }
        }
    }
}
