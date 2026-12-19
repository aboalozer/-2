package com.alamer.bakery.domain.format

import java.text.NumberFormat
import java.util.Locale

/**
 * أدوات الأعداد — **أرقام غربية 0–9 دائماً** (`Locale.ENGLISH`) في كل العروض،
 * وأعداد صحيحة فقط (بلا float/double) للمبالغ والكميات.
 * مصدر الحقيقة الوحيد للتنسيق في التطبيق كله (قرار المالك: عملة «ريال»).
 */
object Numbers {

    private val westernFormat: ThreadLocal<NumberFormat> = ThreadLocal.withInitial {
        NumberFormat.getIntegerInstance(Locale.ENGLISH).apply { isGroupingUsed = true }
    }

    /** تنسيق عدد صحيح بأرقام غربية مع فواصل الآلاف: 1234567 → "1,234,567". */
    fun formatInt(value: Long): String = westernFormat.get()!!.format(value)

    /** عدد صحيح موجب (صفر مسموح) — الكميات والأسعار والمبالغ. */
    fun requireNonNegative(value: Long, field: String): Long {
        require(value >= 0) { "$field يجب أن يكون عدداً صحيحاً غير سالب (المدخل: $value)" }
        return value
    }

    /** عدد صحيح موجب صارم (أكثر من صفر). */
    fun requirePositive(value: Long, field: String): Long {
        require(value > 0) { "$field يجب أن يكون عدداً صحيحاً موجباً (المدخل: $value)" }
        return value
    }

    /** فرق بعلامة صريحة (موجب عجز/سالب زيادة) بأرقام غربية: -20 → "-20". */
    fun formatSigned(value: Long): String =
        if (value < 0) "-" + formatInt(-value) else formatInt(value)
}

/**
 * عملة money() — «ريال» كما اعتمد المالك (18 ديسمبر 2026).
 * المبلغ عدد صحيح غير سالب؛ الاتجاه (باقي له/عليه) يُعرض منفصلاً وليس بعلامة هنا (H6).
 */
object Money {
    const val CURRENCY_LABEL: String = "ريال"

    fun money(amount: Long): String {
        val safe = Numbers.requireNonNegative(amount, "المبلغ")
        return "${Numbers.formatInt(safe)} $CURRENCY_LABEL"
    }
}
