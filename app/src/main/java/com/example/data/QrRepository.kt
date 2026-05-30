package com.example.data

import kotlinx.coroutines.flow.Flow

class QrRepository(private val historyDao: HistoryDao) {
    val allHistory: Flow<List<HistoryEntity>> = historyDao.getAllHistory()

    suspend fun addHistory(item: HistoryEntity) {
        historyDao.insertAndPrune(item)
    }

    suspend fun clearHistory() {
        historyDao.clearHistory()
    }
}
