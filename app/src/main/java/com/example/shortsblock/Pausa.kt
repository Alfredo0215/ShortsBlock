package com.example.shortsblock

/**
 * Fase 5: la pausa se guarda como un solo dato, la hora de fin (pausadoHasta), en ms de
 * System.currentTimeMillis() (hora de pared). 0 = sin pausa.
 *
 * Se usa la hora de pared y no SystemClock.elapsedRealtime() porque esta vuelve a 0 al reiniciar
 * el teléfono: una pausa guardada con ese reloj podría durar días tras un reinicio.
 *
 * Este archivo no usa tipos de Android: estaEnPausa() se prueba con JUnit (PausaTest.kt).
 */

/** true si la pausa sigue vigente. Justo en la hora de fin ya NO está en pausa. */
fun estaEnPausa(ahoraMs: Long, pausadoHastaMs: Long): Boolean = ahoraMs < pausadoHastaMs

/** Nombre del archivo de SharedPreferences y clave donde se guarda pausadoHasta. */
const val PREFS_NOMBRE = "shortsblock"
const val CLAVE_PAUSADO_HASTA = "pausadoHasta"

/** Duración de la pausa y espera previa [Validar en Fase 6]: si se salta sin pensar, alargarlas. */
const val DURACION_PAUSA_MS = 15 * 60 * 1000L
const val ESPERA_PAUSA_MS = 10 * 1000L
