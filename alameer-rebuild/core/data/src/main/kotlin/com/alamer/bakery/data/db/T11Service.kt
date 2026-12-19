package com.alamer.bakery.data.db

import com.alamer.bakery.data.db.entity.CreateRequestResultsEntity
import com.alamer.bakery.data.db.entity.ExpensesEntity
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * تنفيذ قاعدة منع التكرار T11:
 * كل عملية إنشاء مالية/مخزنية تُنفَّذ داخل **معاملة ذرية واحدة** مع `request_id` فريد،
 * وتُسجَّل النتيجة في `create_request_results`. إعادة نفس الطلب تُعيد المرجع الأول
 * ولا تُنشئ سجلاً ثانياً (اختبارات T11Test).
 *
 * حماية مزدوجة: فهرس فريد جزئي على `request_id` في جداول الإنشاء يمنع التكرار
 * حتى لو حاول مسار آخر تجاوز هذه الطبقة.
 */
class T11Service(private val db: AppDatabase) {

    data class CreateResult(val entityId: Long, val replayed: Boolean)

    fun createExpense(requestId: String, expense: ExpensesEntity): CreateResult =
        create("expenses", requestId) { db.expenseDao().insert(expense) }

    fun create(entityType: String, requestId: String, insert: () -> Long): CreateResult {
        require(requestId.isNotBlank()) { "request_id مطلوب (T11)" }
        var out: CreateResult? = null
        db.runInTransaction {
            val existing = db.createRequestDao().find(requestId)
            out = if (existing != null) {
                CreateResult(entityId = existing.entityId.toLong(), replayed = true)
            } else {
                val id = insert()
                db.createRequestDao().insert(
                    CreateRequestResultsEntity(
                        requestId = requestId,
                        entityType = entityType,
                        entityId = id.toString(),
                        createdAt = nowLocal(),
                    )
                )
                CreateResult(entityId = id, replayed = false)
            }
        }
        return out!!
    }

    companion object {
        private val FMT: DateTimeFormatter =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss", Locale.ENGLISH)

        /** وقت محلي بأرقام غربية دائماً (قرار الأرقام 0–9). */
        fun nowLocal(): String = LocalDateTime.now().format(FMT)
    }
}
