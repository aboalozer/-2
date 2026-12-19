package com.alamer.bakery.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * أيقونات التطبيق مضمّنة (بلا مكتبات خارجية — التزاماً بيئة الذاكرة المحدودة).
 * أشكال هندسية بسيطة بأسلوب خطوط حديث، تُلوَّن عبر tint في Icon().
 */
object AppIcons {

    private fun icon(name: String, block: PathBuilder.() -> Unit): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(fill = SolidColor(Color(0xFFB9C4B9)), stroke = null) { block() }
        }.build()

    /** ثلاث خطوط — القائمة. */
    val Menu = icon("Menu") {
        moveTo(4f, 6f); lineTo(20f, 6f); lineTo(20f, 8f); lineTo(4f, 8f); close()
        moveTo(4f, 11f); lineTo(20f, 11f); lineTo(20f, 13f); lineTo(4f, 13f); close()
        moveTo(4f, 16f); lineTo(20f, 16f); lineTo(20f, 18f); lineTo(4f, 18f); close()
    }

    /** منزل — الرئيسية. */
    val Home = icon("Home") {
        moveTo(12f, 3f); lineTo(21f, 11f); lineTo(18f, 11f); lineTo(18f, 20f)
        lineTo(14f, 20f); lineTo(14f, 14f); lineTo(10f, 14f); lineTo(10f, 20f)
        lineTo(6f, 20f); lineTo(6f, 11f); lineTo(3f, 11f); close()
    }

    /** عملة — البيع. */
    val Sale = icon("Sale") {
        moveTo(12f, 2f); curveTo(6.5f, 2f, 2f, 6.5f, 2f, 12f); curveTo(2f, 17.5f, 6.5f, 22f, 12f, 22f)
        curveTo(17.5f, 22f, 22f, 17.5f, 22f, 12f); curveTo(22f, 6.5f, 17.5f, 2f, 12f, 2f); close()
        moveTo(12f, 6f); lineTo(13.5f, 6f); lineTo(13.5f, 8.2f); lineTo(15f, 8.2f); lineTo(15f, 9.8f)
        lineTo(13.5f, 9.8f); lineTo(13.5f, 15.5f); curveTo(13.5f, 16.6f, 14.2f, 17f, 15f, 17f)
        lineTo(15f, 18f); lineTo(9f, 18f); lineTo(9f, 17f); curveTo(10.6f, 16.8f, 11.4f, 16f, 11.4f, 14.6f)
        lineTo(11.4f, 9.8f); lineTo(9.6f, 9.8f); lineTo(9.6f, 8.2f); lineTo(11.4f, 8.2f); close()
    }

    /** قبعة طباخ — الإنتاج. */
    val Production = icon("Production") {
        moveTo(7f, 20f); lineTo(17f, 20f); lineTo(17f, 16f); curveTo(19.8f, 15f, 21f, 12.6f, 21f, 10.4f)
        curveTo(21f, 7.4f, 18.7f, 5f, 15.8f, 5f); curveTo(15f, 3.3f, 13.6f, 2f, 12f, 2f)
        curveTo(10.4f, 2f, 9f, 3.3f, 8.2f, 5f); curveTo(5.3f, 5f, 3f, 7.4f, 3f, 10.4f)
        curveTo(3f, 12.6f, 4.2f, 15f, 7f, 16f); close()
        moveTo(8.6f, 17.6f); lineTo(15.4f, 17.6f); lineTo(15.4f, 16.2f); curveTo(13.9f, 16.8f, 10.1f, 16.8f, 8.6f, 16.2f); close()
    }

    /** صندوق — المخزن. */
    val Inventory = icon("Inventory") {
        moveTo(3f, 7f); lineTo(12f, 3f); lineTo(21f, 7f); lineTo(21f, 17f); lineTo(12f, 21f); lineTo(3f, 17f); close()
        moveTo(12f, 5.2f); lineTo(5.2f, 8.3f); lineTo(8.7f, 10.1f); lineTo(12f, 8.4f); close()
        moveTo(12f, 8.4f); lineTo(15.3f, 10.1f); lineTo(18.8f, 8.3f); lineTo(12f, 5.2f); close()
    }

    /** متجر — الفروع. */
    val Branch = icon("Branch") {
        moveTo(4f, 4f); lineTo(20f, 4f); lineTo(21f, 9f); curveTo(21f, 10.7f, 19.7f, 12f, 18f, 12f)
        curveTo(16.9f, 12f, 15.9f, 11.4f, 15.4f, 10.4f); curveTo(14.9f, 11.4f, 13.9f, 12f, 12.8f, 12f)
        curveTo(11.7f, 12f, 10.7f, 11.4f, 10.2f, 10.4f); curveTo(9.7f, 11.4f, 8.7f, 12f, 7.6f, 12f)
        curveTo(6.5f, 12f, 5.5f, 11.4f, 5f, 10.4f); curveTo(4.5f, 11.4f, 3.5f, 12f, 2.4f, 12f)
        curveTo(2.1f, 12f, 1.9f, 11.9f, 1.7f, 11.8f); close()
        moveTo(5f, 6f); lineTo(5f, 8.2f); curveTo(5f, 8.7f, 5.4f, 9f, 5.9f, 9f)
        curveTo(6.3f, 9f, 6.7f, 8.7f, 6.7f, 8.2f); lineTo(6.7f, 6f); close()
        moveTo(5f, 13.2f); lineTo(5f, 20f); lineTo(10f, 20f); lineTo(10f, 15f); lineTo(14f, 15f)
        lineTo(14f, 20f); lineTo(19f, 20f); lineTo(19f, 13.2f); close()
    }

    /** شخص — العملاء. */
    val Customer = icon("Customer") {
        moveTo(12f, 2f); curveTo(9.2f, 2f, 7f, 4.2f, 7f, 7f); curveTo(7f, 9.8f, 9.2f, 12f, 12f, 12f)
        curveTo(14.8f, 12f, 17f, 9.8f, 17f, 7f); curveTo(17f, 4.2f, 14.8f, 2f, 12f, 2f); close()
        moveTo(4f, 21f); curveTo(4f, 16.6f, 7.6f, 14f, 12f, 14f); curveTo(16.4f, 14f, 20f, 16.6f, 20f, 21f); close()
    }

    /** مجداف/عامل — العمال. */
    val Worker = icon("Worker") {
        moveTo(12f, 2f); curveTo(8.1f, 2f, 5f, 5.1f, 5f, 9f); lineTo(5f, 11f); lineTo(19f, 11f); lineTo(19f, 9f)
        curveTo(19f, 5.1f, 15.9f, 2f, 12f, 2f); close()
        moveTo(3f, 13f); lineTo(21f, 13f); lineTo(21f, 15.5f); lineTo(3f, 15.5f); close()
        moveTo(6f, 17.5f); lineTo(18f, 17.5f); lineTo(18f, 20.5f); curveTo(18f, 21.3f, 17.3f, 22f, 16.5f, 22f)
        lineTo(7.5f, 22f); curveTo(6.7f, 22f, 6f, 21.3f, 6f, 20.5f); close()
    }

    /** ميزان — إجمالي الحساب. */
    val Balance = icon("Balance") {
        moveTo(11f, 2f); lineTo(13f, 2f); lineTo(13f, 4.2f); lineTo(19f, 6f); lineTo(19f, 8.2f)
        lineTo(16.6f, 8.2f); curveTo(17.6f, 10.4f, 19f, 13.6f, 19.9f, 16f); lineTo(17.9f, 16f)
        curveTo(17.2f, 14f, 16.1f, 11.4f, 15.3f, 9.6f); lineTo(6.7f, 9.6f)
        curveTo(5.9f, 11.4f, 4.8f, 14f, 4.1f, 16f); lineTo(2.1f, 16f)
        curveTo(3f, 13.6f, 4.4f, 10.4f, 5.4f, 8.2f); lineTo(3f, 8.2f); lineTo(3f, 6f); lineTo(9f, 6f); close()
        moveTo(8.2f, 18f); lineTo(13.8f, 18f); lineTo(13.8f, 20f); lineTo(8.2f, 20f); close()
    }

    /** وثيقة — التقارير. */
    val Report = icon("Report") {
        moveTo(6f, 2f); lineTo(14f, 2f); lineTo(18f, 6f); lineTo(18f, 22f); lineTo(6f, 22f); close()
        moveTo(13.4f, 4.5f); lineTo(13.4f, 7f); lineTo(15.9f, 7f); close()
        moveTo(8.5f, 11f); lineTo(15.5f, 11f); lineTo(15.5f, 12.6f); lineTo(8.5f, 12.6f); close()
        moveTo(8.5f, 14.6f); lineTo(15.5f, 14.6f); lineTo(15.5f, 16.2f); lineTo(8.5f, 16.2f); close()
        moveTo(8.5f, 18.2f); lineTo(13f, 18.2f); lineTo(13f, 19.8f); lineTo(8.5f, 19.8f); close()
    }

    /** منزلقون — الإعدادات. */
    val Settings = icon("Settings") {
        moveTo(3f, 6f); lineTo(21f, 6f); lineTo(21f, 8.4f); lineTo(3f, 8.4f); close()
        moveTo(3f, 10.8f); lineTo(21f, 10.8f); lineTo(21f, 13.2f); lineTo(3f, 13.2f); close()
        moveTo(3f, 15.6f); lineTo(21f, 15.6f); lineTo(21f, 18f); lineTo(3f, 18f); close()
        moveTo(7f, 3.8f); lineTo(10f, 3.8f); lineTo(10f, 10.6f); lineTo(7f, 10.6f); close()
        moveTo(14f, 8.6f); lineTo(17f, 8.6f); lineTo(17f, 15.4f); lineTo(14f, 15.4f); close()
        moveTo(9f, 13.4f); lineTo(12f, 13.4f); lineTo(12f, 20.2f); lineTo(9f, 20.2f); close()
    }

    /** سهم لأعلى في درج — النسخ الاحتياطي. */
    val Backup = icon("Backup") {
        moveTo(12f, 3f); lineTo(17f, 9f); lineTo(14f, 9f); lineTo(14f, 15f); lineTo(10f, 15f)
        lineTo(10f, 9f); lineTo(7f, 9f); close()
        moveTo(4f, 17f); lineTo(20f, 17f); lineTo(20f, 21f); lineTo(4f, 21f); close()
    }

    /** شخص + ترس — المستخدمون والصلاحيات. */
    val ManageUsers = icon("ManageUsers") {
        moveTo(10f, 2f); curveTo(7.2f, 2f, 5f, 4.2f, 5f, 7f); curveTo(5f, 9.8f, 7.2f, 12f, 10f, 12f)
        curveTo(12.8f, 12f, 15f, 9.8f, 15f, 7f); curveTo(15f, 4.2f, 12.8f, 2f, 10f, 2f); close()
        moveTo(2f, 21f); curveTo(2f, 16.6f, 5.6f, 14f, 10f, 14f); curveTo(11.3f, 14f, 12.5f, 14.2f, 13.6f, 14.6f)
        lineTo(12.5f, 17f); lineTo(14.4f, 18.5f); lineTo(16.9f, 17.7f); lineTo(17.6f, 20f)
        curveTo(19.4f, 19f, 21f, 16.7f, 21.4f, 14.3f); curveTo(21.8f, 16.9f, 21.6f, 19.1f, 21f, 21f); close()
        moveTo(18.4f, 2.2f); curveTo(19.8f, 2.6f, 21f, 3.8f, 21.4f, 5.2f)
        lineTo(23f, 5.2f); lineTo(23f, 7f); lineTo(21.5f, 7f); curveTo(21f, 8.4f, 19.8f, 9.6f, 18.4f, 10f)
        lineTo(18.4f, 11.6f); lineTo(16.6f, 11.6f); lineTo(16.6f, 10f); curveTo(15.2f, 9.6f, 14f, 8.4f, 13.6f, 7f)
        lineTo(12f, 7f); lineTo(12f, 5.2f); lineTo(13.6f, 5.2f); curveTo(14f, 3.8f, 15.2f, 2.6f, 16.6f, 2.2f); close()
    }

    /** ساعة — سجل التدقيق. */
    val History = icon("History") {
        moveTo(12f, 2f); curveTo(6.5f, 2f, 2f, 6.5f, 2f, 12f); curveTo(2f, 17.5f, 6.5f, 22f, 12f, 22f)
        curveTo(17.5f, 22f, 22f, 17.5f, 22f, 12f); curveTo(22f, 6.5f, 17.5f, 2f, 12f, 2f); close()
        moveTo(12f, 5.5f); lineTo(13.2f, 5.5f); lineTo(13.2f, 11.2f); lineTo(17.2f, 13.6f); lineTo(16.4f, 15f)
        lineTo(11.5f, 12.1f); lineTo(11.5f, 5.5f); close()
    }
}
