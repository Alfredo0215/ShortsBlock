package com.example.shortsblock

/**
 * Regla de detección de los Shorts (Fase 2). Función pura: no usa tipos de Android,
 * así que se prueba en el PC con datos reales (ver docs/senal-shorts.md).
 *
 * Si YouTube cambia su interfaz y la regla deja de funcionar, solo cambian este archivo y sus pruebas.
 */

// Id del RecyclerView del reproductor de Shorts. Nombre interno de YouTube: puede cambiar sin aviso.
const val ID_SENAL = "com.google.android.youtube:id/reel_recycler"

/**
 * Devuelve true si la ventana activa es el reproductor de Shorts.
 *
 * @param idsDeVista los `viewIdResourceName` de las vistas del árbol de la ventana activa.
 */
fun esShorts(idsDeVista: Collection<String>): Boolean = ID_SENAL in idsDeVista
