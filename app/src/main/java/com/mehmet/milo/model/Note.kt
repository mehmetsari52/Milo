package com.mehmet.milo.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "notes")
data class Note(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,

    val content: String,

    val notetimestamp: Long // Burada artık Long kullanıyoruz
)
