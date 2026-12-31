package com.masroofy.domain.notifications

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BankNotificationParserTest {

    @Test
    fun `extractAmount_fromArabicIndic_digitsConverted`() {
        val parser = BankNotificationParser

        assertEquals("50", parser.extractAmount("تم إنفاق ٥٠ دينار"))
        assertEquals("100", parser.extractAmount("المبلغ ١٠٠ ريال"))
        assertEquals("200", parser.extractAmount("المبلغ 200 دولار"))
        assertEquals("1250.50", parser.extractAmount("تم خصم 1,250.50 شيكل"))
        assertEquals("45.5", parser.extractAmount("تم دفع ٤٥٫٥ دولار"))
        assertNull(parser.extractAmount("لا يوجد مبلغ"))
        assertNull(parser.extractAmount(""))
    }

    @Test
    fun `extractDescription_fromArabicText`() {
        val desc = BankNotificationParser.extractDescription("تم تحويل مبلغ ٥٠٠ ريال من المصدر")
        assertTrue(desc?.contains("ريال") == true)
        assertEquals("Salary received", BankNotificationParser.extractDescription("Salary received"))
    }

    @Test
    fun `isBankPalestine_identifiesBankPalestineNotifications`() {
        assertTrue(BankNotificationParser.isBankPalestine("بنك فلسطين: تم خصم مبلغ"))
        assertTrue(BankNotificationParser.isBankPalestine("Bank of Palestine: debited 50 ILS"))
        assertFalse(BankNotificationParser.isBankPalestine("PalPay notification"))
        assertFalse(BankNotificationParser.isBankPalestine("Random notification"))
    }

    @Test
    fun `isPalPay_identifiesPalPayNotifications`() {
        assertFalse(BankNotificationParser.isPalPay("بنك فلسطين notification"))
        assertTrue(BankNotificationParser.isPalPay("بال باي: تم دفع مبلغ"))
        assertTrue(BankNotificationParser.isPalPay("PalPay: payment of 25 ILS"))
        assertFalse(BankNotificationParser.isPalPay("Random notification"))
    }

    @Test
    fun `parse_realPalPayNotification_englishName`() {
        val tx = BankNotificationParser.parse(
            title = "الدفع لصديق",
            body = "تحويل دفع لصديق: Ahmed Habib Habib Habib, بمبلغ ILS 5.00",
            packageName = "com.pcnc.wallet",
        )
        assertNotNull(tx)
        assertEquals("pal_pay", tx?.source)
        assertEquals("expense", tx?.type)
        assertEquals(5.0, tx!!.amount.toDouble(), 0.001)
        assertEquals("ILS", tx.currency)
    }

    @Test
    fun `parse_realBopNotification_arabicName`() {
        val tx = BankNotificationParser.parse(
            title = "الدفع لصديق",
            body = "تحويل دفع لصديق: أحمد هاني حماد حبيب, بمبلغ ILS 5.00",
            packageName = "com.pcnc.bop",
        )
        assertNotNull(tx)
        assertEquals("bank_palestine", tx?.source)
        assertEquals("expense", tx?.type)
        assertEquals(5.0, tx!!.amount.toDouble(), 0.001)
        assertEquals("ILS", tx.currency)
    }

    @Test
    fun `parse_realNotificationWithBidiMarksAndNewline`() {
        val tx = BankNotificationParser.parse(
            title = "\u200Fالدفع لصديق\u200E",
            body = "\u202Bتحويل دفع لصديق: أحمد هاني حماد حبيب, بمبلغ\n\u200EILS 5.00\u200E\u202C",
            packageName = "com.pcnc.bop",
        )
        assertNotNull(tx)
        assertEquals("bank_palestine", tx?.source)
        assertEquals("expense", tx?.type)
        assertEquals(5.0, tx!!.amount.toDouble(), 0.001)
        assertEquals("ILS", tx.currency)
    }

    @Test
    fun `parse_currencyBeforeAmount_usdAndJod`() {
        val usd = BankNotificationParser.parse(
            title = "دفع لتاجر",
            body = "تم الدفع بمبلغ USD 12.50",
            packageName = "com.pcnc.wallet",
        )
        assertNotNull(usd)
        assertEquals("expense", usd?.type)
        assertEquals(12.5, usd!!.amount.toDouble(), 0.001)
        assertEquals("USD", usd.currency)

        val jod = BankNotificationParser.parse(
            title = "شحن رصيد",
            body = "تم شحن رصيد بمبلغ JOD 20",
            packageName = "com.pcnc.bop",
        )
        assertNotNull(jod)
        assertEquals("expense", jod?.type)
        assertEquals(20.0, jod!!.amount.toDouble(), 0.001)
        assertEquals("JOD", jod.currency)
    }

    @Test
    fun `parse_realBopTransferToBeneficiary_mixedEnglishAndArabic`() {
        val tx = BankNotificationParser.parse(
            title = "Transfer To Beneficiary",
            body = "موبايل: تحويل بنكي: أحمد هاني حماد حبيب, بمبلغ\nILS 5.00",
            packageName = "com.pcnc.bop",
        )
        assertNotNull(tx)
        assertEquals("bank_palestine", tx?.source)
        assertEquals("expense", tx?.type)
        assertEquals(5.0, tx!!.amount.toDouble(), 0.001)
        assertEquals("ILS", tx.currency)
        assertEquals("أحمد هاني حماد حبيب", tx.description)
    }

    @Test
    fun `parse_realBopTransferToBeneficiary_arabicEquivalent`() {
        val tx = BankNotificationParser.parse(
            title = "تحويل لمستفيد",
            body = "تحويل إلى مستفيد: Mohammad Ali, بمبلغ ILS 25.00",
            packageName = "com.pcnc.bop",
        )
        assertNotNull(tx)
        assertEquals("bank_palestine", tx?.source)
        assertEquals("expense", tx?.type)
        assertEquals(25.0, tx!!.amount.toDouble(), 0.001)
        assertEquals("ILS", tx.currency)
        assertEquals("Mohammad Ali", tx.description)
    }

    @Test
    fun `parse_englishOnlyPaidAndReceivedNotifications`() {
        val paid = BankNotificationParser.parse(
            title = "Payment",
            body = "Paid USD 12.50 at Coffee Shop",
            packageName = "com.pcnc.wallet",
        )
        assertNotNull(paid)
        assertEquals("pal_pay", paid?.source)
        assertEquals("expense", paid?.type)
        assertEquals(12.5, paid!!.amount.toDouble(), 0.001)
        assertEquals("USD", paid.currency)

        val received = BankNotificationParser.parse(
            title = "Incoming",
            body = "You received 150.00 ILS",
            packageName = "com.pcnc.bop",
        )
        assertNotNull(received)
        assertEquals("bank_palestine", received?.source)
        assertEquals("income", received?.type)
        assertEquals(150.0, received!!.amount.toDouble(), 0.001)
        assertEquals("ILS", received.currency)
    }

    @Test
    fun `parse_arabicIndicDigitsWithArabicDecimalSeparator`() {
        val tx = BankNotificationParser.parse(
            title = "دفع لتاجر",
            body = "تم الدفع بمبلغ ٥٠٫٢٥ شيكل",
            packageName = "com.pcnc.bop",
        )
        assertNotNull(tx)
        assertEquals("bank_palestine", tx?.source)
        assertEquals("expense", tx?.type)
        assertEquals(50.25, tx!!.amount.toDouble(), 0.001)
        assertEquals("ILS", tx.currency)
    }

    @Test
    fun `parse_incomingNotification_classifiedAsIncome`() {
        val tx = BankNotificationParser.parse(
            title = "استلام مبلغ",
            body = "استلام مبلغ ILS 100.00",
            packageName = "com.pcnc.wallet",
        )
        assertNotNull(tx)
        assertEquals("pal_pay", tx?.source)
        assertEquals("income", tx?.type)
        assertEquals(100.0, tx!!.amount.toDouble(), 0.001)
        assertEquals("ILS", tx.currency)
    }

    @Test
    fun `parseTransaction_bopDebitIls`() {
        val tx = BankNotificationParser.parseTransaction("بنك فلسطين: تم خصم 120.50 شيكل شراء من سوبرماركت")
        assertNotNull(tx)
        assertEquals("bank_palestine", tx?.source)
        assertEquals("expense", tx?.type)
        assertEquals("120.50", tx?.amount)
        assertEquals("ILS", tx?.currency)
    }

    @Test
    fun `parseTransaction_bopCreditUsd`() {
        val tx = BankNotificationParser.parseTransaction("بنك فلسطين: تم إيداع مبلغ 500 دولار حوالة واردة")
        assertNotNull(tx)
        assertEquals("bank_palestine", tx?.source)
        assertEquals("income", tx?.type)
        assertEquals("500", tx?.amount)
        assertEquals("USD", tx?.currency)
    }

    @Test
    fun `parseTransaction_palPayDebitIlsAndCreditUsd`() {
        val debit = BankNotificationParser.parseTransaction("بال باي: تم دفع 45.00 شيكل")
        assertNotNull(debit)
        assertEquals("pal_pay", debit?.source)
        assertEquals("expense", debit?.type)
        assertEquals("45.00", debit?.amount)
        assertEquals("ILS", debit?.currency)

        val credit = BankNotificationParser.parseTransaction("PalPay: received 80 USD deposit")
        assertNotNull(credit)
        assertEquals("pal_pay", credit?.source)
        assertEquals("income", credit?.type)
        assertEquals("80", credit?.amount)
        assertEquals("USD", credit?.currency)
    }

    @Test
    fun `parseTransaction_ignoresOtpVerificationAndPromoMessages`() {
        assertNull(BankNotificationParser.parseTransaction("بنك فلسطين: رمز التحقق الخاص بك هو 482910"))
        assertNull(BankNotificationParser.parseTransaction("Bank of Palestine OTP: 938211"))
        assertNull(BankNotificationParser.parseTransaction("بال باي: كود التفعيل 551234"))
        assertNull(BankNotificationParser.parseTransaction("PalPay verification code: 771122"))
        assertNull(BankNotificationParser.parseTransaction("بنك فلسطين: لا تشارك كلمة مرور حسابك 1234"))
        assertNull(BankNotificationParser.parseTransaction("بال باي: عرض خاص خصم حصري 50%"))
        assertNull(
            BankNotificationParser.parse(
                title = "رمز التحقق",
                body = "Your OTP code is 482910",
                packageName = "com.pcnc.bop",
            )
        )
    }

    @Test
    fun `parseTransaction_ignoresUnrelatedOrMissingAmount`() {
        assertNull(BankNotificationParser.parseTransaction("رسالة واتساب: وصلت البيت الساعة 5"))
        assertNull(BankNotificationParser.parseTransaction("بنك فلسطين: شكراً لاستخدامك التطبيق"))
        assertNull(BankNotificationParser.parseTransaction(""))
        assertNull(BankNotificationParser.parseTransaction(null))
    }

    @Test
    fun `parseTransaction_handlesArabicIndicDigitsAndJod`() {
        val tx = BankNotificationParser.parseTransaction("بنك فلسطين: تم إنفاق ٥٠ دينار")
        assertNotNull(tx)
        assertEquals("bank_palestine", tx?.source)
        assertEquals("expense", tx?.type)
        assertEquals("50", tx?.amount)
        assertEquals("JOD", tx?.currency)
    }
}
