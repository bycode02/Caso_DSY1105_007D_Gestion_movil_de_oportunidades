package com.example.opportunitymanagement.viewmodel

import com.example.opportunitymanagement.data.local.EventoConOrganizacion
import com.example.opportunitymanagement.data.local.SeguimientoConDetalle
import com.example.opportunitymanagement.data.local.UsuarioEntity

data class OportunidadUiState(
    val id: Long = 0,
    val nombre: String = "",
    val tipo: String = "",
    val descripcion: String = "",
    val fuente: String = "",
    val prioridad: String = "",
    val potencial: String = "",
    val estado: String = "Evento identificado",
    val observaciones: String = "",
    val referenciaGeografica: String = "",
    val fechaDeteccion: Long? = null,
    // Encargado (responsable) elegido. Si queda null, al guardar se asigna al usuario de la sesión.
    val responsableId: Long? = null,
    // Usuarios para el desplegable "Encargado".
    val usuarios: List<UsuarioEntity> = emptyList(),
    // Evento asociado (opcional) y opciones del desplegable de eventos.
    val eventoId: Long? = null,
    val eventos: List<EventoConOrganizacion> = emptyList(),
    // Historial de acciones y cambios de estado (solo al editar).
    val historial: List<SeguimientoConDetalle> = emptyList(),
    // Estado con que se cargó la oportunidad: si cambia al guardar, queda en el historial.
    val estadoGuardado: String? = null,
    val eliminando: Boolean = false,

    val nombreError: String? = null,
    val tipoError: String? = null,
    val descripcionError: String? = null,
    val fuenteError: String? = null,
    val prioridadError: String? = null,
    val potencialError: String? = null,
    val estadoError: String? = null,
    val eventoError: String? = null,


    val cargando: Boolean = false,
    val guardando: Boolean = false,
    val guardadoExitosamente: Boolean = false,
    val mensaje: String? = null,
    val eliminadoExitosamente: Boolean = false,
    val cargaFallida: Boolean = false
)
