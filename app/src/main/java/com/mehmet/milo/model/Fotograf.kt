// Fotograf.kt
package com.mehmet.milo.model

data class Fotograf(

    val tarih: String,
    val not: String,
    val yuz: String = "",    // default değer
    val url: String
)
