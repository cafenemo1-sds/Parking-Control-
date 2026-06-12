package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface RecordDao {
    @Query("SELECT * FROM parking_records ORDER BY id DESC")
    fun getAllRecords(): Flow<List<RecordEntity>>

    @Query("SELECT * FROM parking_records WHERE category = :category ORDER BY id DESC")
    fun getRecordsByCategory(category: String): Flow<List<RecordEntity>>

    @Query("SELECT * FROM parking_records WHERE category = :category AND number = :number")
    suspend fun getRecordByCategoryAndExactNumber(category: String, number: String): List<RecordEntity>

    @Query("SELECT * FROM parking_records WHERE category = :category AND number LIKE '%' || :query || '%'")
    fun searchRecordsByCategoryAndNumber(category: String, query: String): Flow<List<RecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecord(record: RecordEntity): Long

    @Update
    suspend fun updateRecord(record: RecordEntity)

    @Delete
    suspend fun deleteRecord(record: RecordEntity)
}
