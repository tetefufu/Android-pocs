package dev.pocs.spend

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal

// Made-up texts: none of these are confirmed bank formats.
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

    @Test fun masksNumbers() {
        assertEquals("card ending #### ref ####", Parser.mask("card ending 1234 ref 123456789"))
    }

    @Test fun findsBank() {
        assertEquals("Wio", Parser.bankIn("Wio Personal"))
        assertEquals("RAKBANK", Parser.bankIn("RAKBANK"))
        assertNull(Parser.bankIn("Messages"))
    }
}
