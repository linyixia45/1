package com.example.myapplication

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getDatabase(application)
    private val dao = db.transactionDao()
    
    val transactions: Flow<List<Transaction>> = dao.getAll()
    
    fun addTransaction(transaction: Transaction) = viewModelScope.launch {
        dao.insert(transaction)
    }
    
    fun addTransactions(transactions: List<Transaction>) = viewModelScope.launch {
        dao.insertAll(transactions)
    }
    
    fun deleteTransaction(transaction: Transaction) = viewModelScope.launch {
        dao.delete(transaction)
    }
}
