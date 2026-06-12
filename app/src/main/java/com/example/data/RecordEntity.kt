package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "parking_records")
data class RecordEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val category: String, // "Aparcamiento", "Local", "Mantenimiento"
    val number: String, // String ID/Number to search for
    val registrationType: String, // "Propietario", "Inquilino", "En Mantenimiento"
    val fullName: String,
    val phoneNumber: String,
    val email: String,
    val securityKey: Boolean, // Sí / No
    val remoteControlType: String, // "1", "2" or "3"
    val ttLockModes: String, // Comma separated: "Aplicación", "Llave magnética", "Huella dactilar", "Contraseña"
    val ttLockActive: Boolean // Sí / No
)
