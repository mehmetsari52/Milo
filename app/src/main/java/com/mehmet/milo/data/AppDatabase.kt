package com.mehmet.milo.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.mehmet.milo.model.Note

@Database(
    entities = [
        Note::class,
        AriciTakvim::class,
        EuroKuru::class,
        Gelirler::class,
        Giderler::class,
        KovanKayit::class,

        Kovan::class,
        Cita::class,


    ],
    version = 4, // DB versiyonunu arttır (mevcut projende son versiyon ne ise ona göre güncelle)
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun noteDao(): NoteDao
    abstract fun ariciTakvimDao(): AriciTakvimDao
    abstract fun euroKuruDao(): EuroKuruDao
    abstract fun gelirlerDao(): GelirlerDao
    abstract fun giderlerDao(): GiderlerDao
    abstract fun kovanKayitDao(): KovanKayitDao
    abstract fun citaDao(): CitaDao   // ✅ yeni DAO eklendi
    abstract fun kovanDao(): KovanDao   // ✅ yeni DAO eklendi

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "vizzbees_database"
                )
                    .fallbackToDestructiveMigration() // dev aşamasında schema değişikliklerini sıfırlar
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
