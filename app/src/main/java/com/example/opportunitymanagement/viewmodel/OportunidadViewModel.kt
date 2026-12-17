package com.example.opportunitymanagement.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.opportunitymanagement.data.local.OportunidadEntity
import com.example.opportunitymanagement.data.local.UsuarioEntity
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.opportunitymanagement.di.appContainer
import com.example.opportunitymanagement.data.repository.EventoRepository
import com.example.opportunitymanagement.data.repository.OportunidadRepository
import com.example.opportunitymanagement.data.repository.SeguimientoRepository
import com.example.opportunitymanagement.data.remote.mensajeParaUsuario
import com.example.opportunitymanagement.domain.usecase.ObservarSesionUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class OportunidadViewModel(
    private val repository: OportunidadRepository,
    private val validator: OportunidadValidator,
    // Usuario con sesión iniciada: será el responsable de las oportunidades nuevas.
    private val observarSesion: ObservarSesionUseCase,
    // Eventos para el desplegable "Evento" del formulario.
    eventoRepository: EventoRepository,
    // Historial de seguimiento de la oportunidad.
    private val seguimientoRepository: SeguimientoRepository,
    // Usuarios para el desplegable "Encargado" (se sincronizan con el servidor).
    usuarios: Flow<List<UsuarioEntity>> = emptyFlow(),
    // Trae del servidor el "Cambio de estado" que registra al guardar; en las pruebas no hace nada.
    private val sincronizar: suspend () -> Unit = {}
) : ViewModel() {

    private var observacionHistorial: Job? = null

    private val _uiState = MutableStateFlow(OportunidadUiState())
    val uiState: StateFlow<OportunidadUiState> = _uiState.asStateFlow()

    init {
        // Mantiene al día el desplegable si se crea o modifica un evento.
        viewModelScope.launch {
            eventoRepository.eventos
                .catch { _uiState.update { it.copy(mensaje = "No se pudieron cargar los eventos") } }
                .collect { lista -> _uiState.update { it.copy(eventos = lista) } }
        }
        viewModelScope.launch {
            usuarios
                .catch { _uiState.update { it.copy(mensaje = "No se pudieron cargar los usuarios") } }
                .collect { lista -> _uiState.update { it.copy(usuarios = lista) } }
        }
    }

    /** Encargado elegido en el desplegable; se puede cambiar al crear o al editar. */
    fun onResponsableChange(usuarioId: Long) {
        if (!puedeEditar) return
        _uiState.update { it.copy(responsableId = usuarioId, mensaje = null) }
    }

    /** Evento elegido en el desplegable (obligatorio para guardar). */
    fun onEventoChange(eventoId: Long?) {
        if (!puedeEditar) return
        _uiState.update { it.copy(eventoId = eventoId, eventoError = null, mensaje = null) }
    }

    private val puedeEditar: Boolean
        get() = _uiState.value.let { !it.guardando && !it.cargando && !it.cargaFallida }

    fun onNombreChange(value: String) {
        if (!puedeEditar) return
        _uiState.update { it.copy(nombre = value, nombreError = null, mensaje = null) }
    }

    fun onTipoChange(value: String) {
        if (!puedeEditar) return
        _uiState.update { it.copy(tipo = value, tipoError = null, mensaje = null) }
    }

    fun onDescripcionChange(value: String) {
        if (!puedeEditar) return
        _uiState.update { it.copy(descripcion = value, descripcionError = null, mensaje = null) }
    }

    fun onFuenteChange(value: String) {
        if (!puedeEditar) return
        _uiState.update { it.copy(fuente = value, fuenteError = null, mensaje = null) }
    }

    fun onPrioridadChange(value: String) {
        if (!puedeEditar) return
        _uiState.update { it.copy(prioridad = value, prioridadError = null, mensaje = null) }
    }

    fun onPotencialChange(value: String) {
        if (!puedeEditar) return
        _uiState.update { it.copy(potencial = value, potencialError = null, mensaje = null) }
    }

    fun onEstadoChange(value: String) {
        if (!puedeEditar) return
        _uiState.update { it.copy(estado = value, estadoError = null, mensaje = null) }
    }

    fun onObservacionesChange(value: String) {
        if (!puedeEditar) return
        _uiState.update { it.copy(observaciones = value, mensaje = null) }
    }

    fun onReferenciaGeograficaChange(value: String) {
        if (!puedeEditar) return
        _uiState.update { it.copy(referenciaGeografica = value, mensaje = null) }
    }

    fun cargar(id: Long) {
        val listas = _uiState.value
        _uiState.value = OportunidadUiState(eventos = listas.eventos, usuarios = listas.usuarios, id = id, cargando = id != 0L)
        if (id == 0L) {
            // Una oportunidad nueva parte a cargo del usuario de la sesión; se puede cambiar.
            viewModelScope.launch {
                val usuarioSesion = observarSesion().first()?.id
                _uiState.update { if (it.responsableId == null) it.copy(responsableId = usuarioSesion) else it }
            }
            return
        }

        viewModelScope.launch {
            try {
                val oportunidad = repository.buscar(id)

                if (oportunidad == null) {
                    _uiState.value = OportunidadUiState(eventos = _uiState.value.eventos,
                        usuarios = _uiState.value.usuarios,
                        id = id,
                        cargaFallida = true,
                        mensaje = "No existe una oportunidad con ese código"
                    )
                    return@launch
                }

                _uiState.value = OportunidadUiState(eventos = _uiState.value.eventos,
                    usuarios = _uiState.value.usuarios,
                    id = oportunidad.id,
                    nombre = oportunidad.nombre,
                    tipo = oportunidad.tipo,
                    descripcion = oportunidad.descripcion,
                    fuente = oportunidad.fuente,
                    prioridad = oportunidad.prioridad,
                    potencial = oportunidad.potencial,
                    estado = oportunidad.estado,
                    observaciones = oportunidad.observaciones,
                    referenciaGeografica = oportunidad.referenciaGeografica,
                    fechaDeteccion = oportunidad.fechaDeteccion,
                    responsableId = oportunidad.responsableId,
                    eventoId = oportunidad.eventoId,
                    estadoGuardado = oportunidad.estado
                )
                observarHistorial(oportunidad.id)
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                _uiState.update {
                    it.copy(
                        cargando = false,
                        cargaFallida = true,
                        mensaje = "No se pudo abrir el registro"
                    )
                }
            }
        }
    }

    private fun validateForm(): Boolean {
        val state = _uiState.value

        val nombreError = validator.nombreError(state.nombre)
        val tipoError = validator.tipoError(state.tipo)
        val descripcionError = validator.descripcionError(state.descripcion)
        val fuenteError = validator.fuenteError(state.fuente)
        val prioridadError = validator.prioridadError(state.prioridad)
        val potencialError = validator.potencialError(state.potencial)
        val estadoError = validator.estadoError(state.estado)
        val eventoError = validator.eventoError(state.eventoId)

        _uiState.update {
            it.copy(
                nombreError = nombreError,
                tipoError = tipoError,
                descripcionError = descripcionError,
                fuenteError = fuenteError,
                prioridadError = prioridadError,
                potencialError = potencialError,
                estadoError = estadoError,
                eventoError = eventoError
            )
        }

        return nombreError == null &&
                tipoError == null &&
                descripcionError == null &&
                fuenteError == null &&
                prioridadError == null &&
                potencialError == null &&
                estadoError == null &&
                eventoError == null
    }


    // El historial se actualiza solo al registrar una acción (Flow de Room).
    private fun observarHistorial(oportunidadId: Long) {
        observacionHistorial?.cancel()
        observacionHistorial = viewModelScope.launch {
            seguimientoRepository.historial(oportunidadId)
                .catch { _uiState.update { it.copy(mensaje = "No se pudo cargar el historial") } }
                .collect { lista -> _uiState.update { it.copy(historial = lista) } }
        }
    }

    fun guardar() {
        val estadoActual = _uiState.value
        if (!puedeEditar || estadoActual.guardadoExitosamente) return

        if (!validateForm()) return

        // Momento exacto del primer guardado; al editar se conserva la fecha cargada.
        val fechaDeteccion = estadoActual.fechaDeteccion ?: System.currentTimeMillis()

        // Bloquea un segundo toque antes de lanzar la corrutina.
        _uiState.update {
            it.copy(guardando = true, mensaje = null, fechaDeteccion = fechaDeteccion)
        }

        viewModelScope.launch {
            try {
                // Se guarda el encargado elegido en el formulario; si no hay ninguno
                // (una oportunidad antigua sin responsable), queda a cargo de quien la guarda.
                val usuarioSesion = observarSesion().first()?.id
                val responsableId = estadoActual.responsableId ?: usuarioSesion
                if (responsableId == null) {
                    _uiState.update {
                        it.copy(
                            guardando = false,
                            mensaje = "Tu sesión terminó. Vuelve a iniciar sesión."
                        )
                    }
                    return@launch
                }
                repository.guardar(
                    OportunidadEntity(
                        id = estadoActual.id,
                        nombre = estadoActual.nombre.trim(),
                        tipo = estadoActual.tipo,
                        descripcion = estadoActual.descripcion.trim(),
                        fuente = estadoActual.fuente.trim(),
                        prioridad = estadoActual.prioridad,
                        potencial = estadoActual.potencial,
                        estado = estadoActual.estado,
                        observaciones = estadoActual.observaciones.trim(),
                        fechaDeteccion = fechaDeteccion,
                        responsableId = responsableId,
                        referenciaGeografica = estadoActual.referenciaGeografica,
                        eventoId = estadoActual.eventoId
                    ),
                    // Autor del cambio de estado: el servidor lo registra en el historial.
                    usuarioId = usuarioSesion
                )
                // Si cambió el estado, se trae del servidor el registro "Cambio de estado".
                val estadoAnterior = estadoActual.estadoGuardado
                if (estadoActual.id != 0L && estadoAnterior != null && estadoAnterior != estadoActual.estado) {
                    sincronizarSinFallar()
                }
                _uiState.update { it.copy(guardando = false, guardadoExitosamente = true) }
            } catch (exception: CancellationException) {
                _uiState.update { it.copy(guardando = false) }
                throw exception
            } catch (exception: Exception) {
                _uiState.update {
                    it.copy(
                        guardando = false,
                        mensaje = exception.mensajeParaUsuario("No se pudo guardar. Inténtalo nuevamente.")
                    )
                }
            }
        }
    }

    /** Lo guardado ya está en el servidor: si la sincronización falla, se reintenta al abrir las listas. */
    private suspend fun sincronizarSinFallar() {
        try {
            sincronizar()
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            // Sin conexión: el historial se completará en la próxima sincronización.
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val container = appContainer()
                OportunidadViewModel(
                    container.oportunidadRepository,
                    OportunidadValidator(),
                    container.observarSesionUseCase,
                    container.eventoRepository,
                    container.seguimientoRepository,
                    container.usuarioRepository.usuarios,
                    sincronizar = container.sincronizacionRepository::sincronizar
                )
            }
        }
    }
}
