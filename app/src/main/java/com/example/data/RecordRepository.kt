package com.example.data

import kotlinx.coroutines.flow.Flow

class RecordRepository(private val recordDao: RecordDao) {

    val allRecords: Flow<List<RecordEntity>> = recordDao.getAllRecords()

    fun getRecordsByCategory(category: String): Flow<List<RecordEntity>> {
        return recordDao.getRecordsByCategory(category)
    }

    fun searchByCategoryAndNumber(category: String, query: String): Flow<List<RecordEntity>> {
        return recordDao.searchRecordsByCategoryAndNumber(category, query)
    }

    suspend fun insert(record: RecordEntity) {
        recordDao.insertRecord(record)
    }

    suspend fun update(record: RecordEntity) {
        recordDao.updateRecord(record)
    }

    suspend fun delete(record: RecordEntity) {
        recordDao.deleteRecord(record)
    }
}
