package com.alamer.bakery.domain.session

/**
 * نموذج الصلاحيات الهيكلي — القائمة الجانبية والتنقل «واعيان بالصلاحيات» به.
 * الربط الكامل بقاعدة البيانات وصلاحيات كل عملية يُنفَّذ في M8؛
 * هنا البنية فقط (بلا منطق مالي).
 */
data class SessionPermissions(
    val isOwner: Boolean,
    val granted: Set<String>,
) {
    fun can(key: String): Boolean = isOwner || key in granted

    companion object {
        const val VIEW_REPORTS = "view_reports"
        const val MANAGE_USERS = "manage_users"
        const val MANAGE_BACKUP = "manage_backup"
        const val VIEW_AUDIT = "view_audit"
        const val EDIT_INVOICES = "edit_invoices"
        const val APPROVE_STOCKTAKE = "approve_stocktake"

        /** جلسة المالك — الهيكل فقط؛ تُستبدل بجلسة حقيقية عند M8. */
        val OWNER = SessionPermissions(isOwner = true, granted = emptySet())
    }
}
