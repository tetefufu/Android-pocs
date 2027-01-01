package dev.pocs.spend

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal

// The two "real format" tests follow real alerts, with card numbers and balances replaced.
// The other texts are made up.
class ParserTest {
    @Test fun purchase() {
        val s = Parser.parse("Purchase of AED 45.50 at Example Cafe on 01/01 using card ending 1234.")!!
        assertEquals("AED", s.currency)
        assertEquals(BigDecimal("45.50"), s.value)
        assertEquals("Example Cafe", s.description)
    }

    @Test fun amountBeforeCurrencyWithThousands() {
        val s = Parser.parse("You spent 1,250.00 AED at Example Store. Available balance AED 9,000.00")!!
        assertEquals(BigDecimal("1250.00"), s.value)
        assertEquals("Example Store", s.description)
    }

    @Test fun skipsBalanceBeforeAmount() {
        val s = Parser.parse("Balance: AED 500.00. You paid AED 20 to Example Taxi")!!
        assertEquals(BigDecimal("20"), s.value)
    }

    @Test fun ignoresNonSpend() {
        assertNull(Parser.parse("Your transaction of AED 10 was declined"))
        assertNull(Parser.parse("AED 5,000 credited to your account"))
        assertNull(Parser.parse("123456 is your OTP for a payment of AED 10"))
        assertNull(Parser.parse("Your statement balance is AED 100"))
    }

    @Test fun realFormatSentence() {
        val s = Parser.parse(
            "AED 226.32 is charged on your Credit card 400000******0000 from S G COMMUNITY MANAGEME on 01/01. " +
                "Combined Avail.Bal is AED 1000.00."
        )!!
        assertEquals(BigDecimal("226.32"), s.value)
        assertEquals("S G COMMUNITY MANAGEME", s.description)
    }

    @Test fun realFormatLabelled() {
        val text = "Credit Card Purchase\nCard Ending: 0000\nAt: AMAZONUFR DI, Dubai\nAmount: AED 58.00\n" +
            "Date: 25/12/2026, 09:08\nAvailable Limit: AED 1,000.00"
        val s = Parser.parse(text)!!
        assertEquals("AED", s.currency)
        assertEquals(BigDecimal("58.00"), s.value)
        assertEquals("AMAZONUFR DI, Dubai", s.description)
        assertEquals(false, "0000\n" in Parser.mask(text))
    }

    @Test fun realFormatTransfer() {
        val s = Parser.parse(
            "WioPersonal\nYour local transfer of AED 1,000 to Interactive Brokers LLC from your account " +
                "number 00XXXX0000 was processed."
        )!!
        assertEquals(BigDecimal("1000"), s.value)
        assertEquals("Transfer: Interactive Brokers LLC", s.description)
    }

    @Test fun findsSmsSender() {
        assertEquals("Wio", Parser.bankIn("WioPersonal"))
        assertNull(Parser.bankIn("Wioletta"))
    }

    @Test fun masksNumbers() {
        assertEquals("card ending #### ref ####", Parser.mask("card ending 1234 ref 123456789"))
    }

    @Test fun findsBank() {
        assertEquals("Wio", Parser.bankIn("Wio Personal"))
        assertEquals("RAKBANK", Parser.bankIn("RAKBANK"))
        assertNull(Parser.bankIn("Messages"))
    }
}
