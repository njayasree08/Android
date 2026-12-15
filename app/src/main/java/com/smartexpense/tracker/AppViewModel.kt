package com.smartexpense.tracker

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModel(private val app: Application) : AndroidViewModel(app) {
    private val db = AppDatabase.get(app)
    private val prefs = app.getSharedPreferences("session", 0)

    val userId = MutableStateFlow(prefs.getLong("uid", -1L))
    val user = userId.flatMapLatest { if (it < 0) flowOf(null) else db.users().observe(it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val txns = userId.flatMapLatest { db.txns().observeAll(it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val budgets = userId.flatMapLatest { db.budgets().observe(it, monthKey()) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private fun setSession(id: Long) { prefs.edit().putLong("uid", id).apply(); userId.value = id }
    fun logout() = setSession(-1L)

    fun register(name: String, email: String, pw: String, done: (String?) -> Unit) = viewModelScope.launch {
        val e = email.trim().lowercase()
        val err = when {
            name.isBlank() -> "Enter your name"
            !Security.emailValid(e) -> "Enter a valid email"
            else -> Security.passwordError(pw)
        }
        if (err != null) return@launch done(err)
        try {
            val id = withContext(Dispatchers.IO) {
                val salt = Security.newSalt()
                db.users().insert(User(name = name.trim(), email = e, salt = salt, hash = Security.hash(pw, salt)))
            }
            setSession(id); done(null)
        } catch (ex: Exception) { done("This email is already registered") }
    }

    fun login(email: String, pw: String, done: (String?) -> Unit) = viewModelScope.launch {
        val u = withContext(Dispatchers.IO) {
            db.users().byEmail(email.trim().lowercase())?.takeIf { Security.verify(pw, it.salt, it.hash) }
        }
        if (u == null) done("Invalid email or password") else { setSession(u.id); done(null) }
    }

    fun addTxn(amount: Double, isExpense: Boolean, category: String, note: String, date: Long) = viewModelScope.launch {
        val uid = userId.value
        withContext(Dispatchers.IO) {
            db.txns().insert(Txn(userId = uid, amount = amount, isExpense = isExpense, category = category, note = note.trim(), date = date))
            if (isExpense) checkBudget(uid, category)
        }
    }

    private suspend fun checkBudget(uid: Long, cat: String) {
        val b = db.budgets().find(uid, cat, monthKey()) ?: return
        val spent = db.txns().spent(uid, cat, monthStart(), monthStart(1))
        val pct = spent / b.amountLimit
        when {
            pct >= 1.0 -> Notifier.alert(app, cat.hashCode(), "Budget exceeded: $cat", "Spent ${money(spent)} of ${money(b.amountLimit)}")
            pct >= 0.8 -> Notifier.alert(app, cat.hashCode(), "Nearing budget: $cat", "${(pct * 100).toInt()}% of ${money(b.amountLimit)} used")
        }
    }

    fun deleteTxn(id: Long) = viewModelScope.launch(Dispatchers.IO) { db.txns().delete(id, userId.value) }
    fun setBudget(cat: String, limit: Double) = viewModelScope.launch(Dispatchers.IO) {
        db.budgets().upsert(Budget(userId = userId.value, category = cat, month = monthKey(), amountLimit = limit))
    }
    fun deleteBudget(id: Long) = viewModelScope.launch(Dispatchers.IO) { db.budgets().delete(id, userId.value) }
}
