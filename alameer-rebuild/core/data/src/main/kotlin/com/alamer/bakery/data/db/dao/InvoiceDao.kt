package com.alamer.bakery.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.alamer.bakery.data.db.entity.InvoiceLinesEntity
import com.alamer.bakery.data.db.entity.InvoicesEntity

@Dao
interface InvoiceDao {
    @Insert
    fun insertInvoice(invoice: InvoicesEntity): Long

    @Insert
    fun insertLine(line: InvoiceLinesEntity): Long

    @Query("SELECT * FROM invoices WHERE id = :id")
    fun findById(id: Long): InvoicesEntity?

    @Query("SELECT * FROM invoices WHERE status='active' ORDER BY invoice_date DESC,id DESC")
    fun listAll(): List<InvoicesEntity>

    @Query("SELECT * FROM invoices WHERE status='active' ORDER BY invoice_date DESC,id DESC LIMIT :limit OFFSET :offset")
    fun page(limit: Int, offset: Int): List<InvoicesEntity>

    @Query("SELECT * FROM invoice_lines WHERE invoice_id=:invoiceId ORDER BY line_no")
    fun lines(invoiceId: Long): List<InvoiceLinesEntity>
}
