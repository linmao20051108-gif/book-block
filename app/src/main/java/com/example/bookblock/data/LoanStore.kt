package com.example.bookblock.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/**
 * 本地 SQLite 存储。手写 SQLiteOpenHelper 而不是 Room：
 * 这个项目只有一张表，少一层 KSP/注解处理器就少一大块构建风险。
 */
class LoanStore(context: Context) : SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                title TEXT NOT NULL,
                library TEXT NOT NULL DEFAULT '',
                note TEXT NOT NULL DEFAULT '',
                borrowed_at INTEGER,
                due_at INTEGER NOT NULL,
                returned_at INTEGER,
                created_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX idx_loan_due ON $TABLE(due_at)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // v1 是首个版本，暂时没有迁移逻辑
    }

    fun all(): List<Loan> =
        readableDatabase.query(
            TABLE, null, null, null, null, null,
            "returned_at IS NOT NULL, due_at ASC"
        ).use { it.toLoans() }

    fun active(): List<Loan> =
        readableDatabase.query(
            TABLE, null, "returned_at IS NULL", null, null, null,
            "due_at ASC"
        ).use { it.toLoans() }

    fun get(id: Long): Loan? =
        readableDatabase.query(TABLE, null, "id = ?", arrayOf(id.toString()), null, null, null)            .use { if (it.moveToFirst()) it.toLoan() else null }

    fun insert(loan: Loan): Long {
        val values = loan.toValues(includeId = false)
        values.put("created_at", if (loan.createdAt == 0L) System.currentTimeMillis() else loan.createdAt)
        return writableDatabase.insert(TABLE, null, values)
    }

    fun update(loan: Loan) {
        writableDatabase.update(TABLE, loan.toValues(includeId = false), "id = ?", arrayOf(loan.id.toString()))
    }

    fun delete(id: Long) {
        writableDatabase.delete(TABLE, "id = ?", arrayOf(id.toString()))
    }

    fun markReturned(id: Long, returnedAt: Long) {
        val values = ContentValues().apply {
            put("returned_at", returnedAt)
        }
        writableDatabase.update(TABLE, values, "id = ?", arrayOf(id.toString()))
    }

    fun markActive(id: Long) {
        val values = ContentValues().apply {
            putNull("returned_at")
        }
        writableDatabase.update(TABLE, values, "id = ?", arrayOf(id.toString()))
    }

    /** 续借：到期日整体往后推 */
    fun rescheduleDue(id: Long, newDueAt: Long) {
        val values = ContentValues().apply {
            put("due_at", newDueAt)
        }
        writableDatabase.update(TABLE, values, "id = ?", arrayOf(id.toString()))
    }

    private fun Loan.toValues(includeId: Boolean): ContentValues = ContentValues().apply {
        if (includeId) put("id", id)
        put("title", title)
        put("library", library)
        put("note", note)
        if (borrowedAt == null) putNull("borrowed_at") else put("borrowed_at", borrowedAt)
        put("due_at", dueAt)
        if (returnedAt == null) putNull("returned_at") else put("returned_at", returnedAt)
        put("created_at", createdAt)
    }

    private fun Cursor.toLoans(): List<Loan> {
        val result = ArrayList<Loan>(count)
        while (moveToNext()) result.add(toLoan())
        return result
    }

    private fun Cursor.toLoan(): Loan = Loan(
        id = getLong(getColumnIndexOrThrow("id")),
        title = getString(getColumnIndexOrThrow("title")),
        library = getString(getColumnIndexOrThrow("library")) ?: "",
        note = getString(getColumnIndexOrThrow("note")) ?: "",
        borrowedAt = getColumnIndexOrThrow("borrowed_at").let { if (isNull(it)) null else getLong(it) },
        dueAt = getLong(getColumnIndexOrThrow("due_at")),
        returnedAt = getColumnIndexOrThrow("returned_at").let { if (isNull(it)) null else getLong(it) },
        createdAt = getLong(getColumnIndexOrThrow("created_at"))
    )

    private companion object {
        const val DB_NAME = "book_block.db"
        const val DB_VERSION = 1
        const val TABLE = "loan"
    }
}
