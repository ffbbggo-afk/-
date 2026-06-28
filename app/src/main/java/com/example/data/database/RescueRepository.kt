package com.example.data.database

import kotlinx.coroutines.flow.Flow

class RescueRepository(private val rescueDao: RescueDao) {
    val allLogs: Flow<List<RescueLog>> = rescueDao.getAllLogs()
    val favoriteLogs: Flow<List<RescueLog>> = rescueDao.getFavoriteLogs()

    suspend fun insert(log: RescueLog): Long {
        return rescueDao.insertLog(log)
    }

    suspend fun update(log: RescueLog) {
        rescueDao.updateLog(log)
    }

    suspend fun deleteById(id: Int) {
        rescueDao.deleteLogById(id)
    }

    suspend fun deleteAll() {
        rescueDao.deleteAllLogs()
    }
}
