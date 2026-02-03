package com.example.myapplication

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.io.File

class TransactionDataManager(private val context: Context) {

    companion object {
        private const val FILE_NAME = "transactions.json"
        private const val BACKUP_FILE_NAME = "transactions_backup.json"
    }

    private val gson = Gson()
    private val file = File(context.filesDir, FILE_NAME)
    private val backupFile = File(context.filesDir, BACKUP_FILE_NAME)

    fun saveTransactions(transactions: List<Transaction>): Boolean {
        return try {
            // 先备份现有数据
            if (file.exists()) {
                file.copyTo(backupFile, overwrite = true)
            }

            val json = gson.toJson(transactions)
            file.writeText(json)
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun loadTransactions(): List<Transaction> {
        return try {
            if (!file.exists()) {
                return emptyList()
            }

            val json = file.readText()
            if (json.isEmpty()) {
                return emptyList()
            }

            val type = object : TypeToken<List<Transaction>>() {}.type
            gson.fromJson(json, type) ?: emptyList()
        } catch (e: Exception) {
            e.printStackTrace()
            // 如果加载失败，尝试从备份恢复
            restoreFromBackup()
        }
    }

    private fun restoreFromBackup(): List<Transaction> {
        return try {
            if (!backupFile.exists()) {
                return emptyList()
            }

            val json = backupFile.readText()
            if (json.isEmpty()) {
                return emptyList()
            }

            val type = object : TypeToken<List<Transaction>>() {}.type
            gson.fromJson(json, type) ?: emptyList()
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    fun exportTransactions(): String? {
        return try {
            if (!file.exists()) {
                return null
            }

            file.readText()
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun importTransactions(json: String): Boolean {
        return try {
            val type = object : TypeToken<List<Transaction>>() {}.type
            val imported = gson.fromJson<List<Transaction>>(json, type) ?: return false

            saveTransactions(imported)
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun clearTransactions(): Boolean {
        return try {
            if (file.exists()) {
                file.delete()
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun getBackupFile(): File? {
        return if (backupFile.exists()) backupFile else null
    }
}
