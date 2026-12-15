package com.smartexpense.tracker

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "users", indices = [Index(value = ["email"], unique = true)])
data class User(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String, val email: String, val salt: String, val hash: String
)

@Entity(tableName = "transactions", indices = [Index("userId")])
data class Txn(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long, val amount: Double, val isExpense: Boolean,
    val category: String, val note: String, val date: Long
)

@Entity(tableName = "budgets", indices = [Index(value = ["userId", "category", "month"], unique = true)])
data class Budget(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long, val category: String, val month: String, val amountLimit: Double
)

@Dao interface UserDao {
    @Insert suspend fun insert(u: User): Long
    @Query("SELECT * FROM users WHERE email=:e LIMIT 1") suspend fun byEmail(e: String): User?
    @Query("SELECT * FROM users WHERE id=:id") fun observe(id: Long): Flow<User?>
}

@Dao interface TxnDao {
    @Insert suspend fun insert(t: Txn): Long
    @Query("DELETE FROM transactions WHERE id=:id AND userId=:u") suspend fun delete(id: Long, u: Long)
    @Query("SELECT * FROM transactions WHERE userId=:u ORDER BY date DESC, id DESC") fun observeAll(u: Long): Flow<List<Txn>>
    @Query("SELECT COALESCE(SUM(amount),0) FROM transactions WHERE userId=:u AND isExpense=1 AND category=:c AND date>=:from AND date<:to")
    suspend fun spent(u: Long, c: String, from: Long, to: Long): Double
}

@Dao interface BudgetDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(b: Budget)
    @Query("DELETE FROM budgets WHERE id=:id AND userId=:u") suspend fun delete(id: Long, u: Long)
    @Query("SELECT * FROM budgets WHERE userId=:u AND month=:m ORDER BY category") fun observe(u: Long, m: String): Flow<List<Budget>>
    @Query("SELECT * FROM budgets WHERE userId=:u AND category=:c AND month=:m LIMIT 1") suspend fun find(u: Long, c: String, m: String): Budget?
}

@Database(entities = [User::class, Txn::class, Budget::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun users(): UserDao
    abstract fun txns(): TxnDao
    abstract fun budgets(): BudgetDao
    companion object {
        @Volatile private var inst: AppDatabase? = null
        fun get(c: Context): AppDatabase = inst ?: synchronized(this) {
            inst ?: Room.databaseBuilder(c.applicationContext, AppDatabase::class.java, "expense.db").build().also { inst = it }
        }
    }
}
