package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "qr_history")
data class HistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val type: String,          // TEXT, URL, WIFI, EMAIL, PHONE, WHATSAPP, CONTACT
    val content: String,       // The raw QR encoded string
    val timestamp: Long = System.currentTimeMillis(),
    val fgColor: String = "#000000",
    val bgColor: String = "#FFFFFF",
    val size: Int = 256,
    val margin: Boolean = true,
    val errorCorrection: String = "M"
)
