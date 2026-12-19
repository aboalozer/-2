package com.alamer.bakery.data.json

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PureKotlinJsonTest {

    @Test
    fun validatesAndFormatsAuditPayload() {
        val payload = """{"action":"update","table":"invoices","record_id":42,"approved":true,"note":"آجل"}"""
        assertTrue(PureKotlinJson.validate(payload) is JsonResult.Success)
        val formatted = (PureKotlinJson.format(payload) as JsonResult.Success).value
        assertEquals(payload, formatted)
    }

    @Test
    fun formatsNestedRequestPayloadPretty() {
        val payload = """{"request_id":"req-1","items":[{"id":1,"qty":2}],"metadata":null}"""
        val formatted = (PureKotlinJson.format(payload, pretty = true) as JsonResult.Success).value
        assertTrue(formatted.contains("\n"))
        assertTrue(formatted.contains("\"request_id\": \"req-1\""))
        assertTrue(PureKotlinJson.validate(formatted) is JsonResult.Success)
    }

    @Test
    fun rejectsMalformedJsonForAtomicTransactionPayloads() {
        val samples = listOf(
            """{"missing":""",
            """{"a":01}""",
            """[1,]""",
            """{"a":"unterminated}""",
            """true false""",
        )
        samples.forEach {
            assertTrue("must reject: $it", PureKotlinJson.validate(it) is JsonResult.Failure)
        }
    }

    @Test
    fun escapesAndUnescapesStrings() {
        val payload = """{"text":"line1\n\"quoted\"\\path","unicode":"مخبز العامر"}"""
        assertTrue(PureKotlinJson.validate(payload) is JsonResult.Success)
        val parsed = (PureKotlinJson.parse(payload) as JsonResult.Success).value as JsonValue.ObjectValue
        assertEquals("line1\n\"quoted\"\\path", (parsed.values["text"] as JsonValue.StringValue).value)
    }

    @Test
    fun supportsArraysBooleansNumbersAndNull() {
        val payload = """[1,-2,3.5e2,true,false,null,"x"]"""
        val parsed = (PureKotlinJson.parse(payload) as JsonResult.Success).value as JsonValue.ArrayValue
        assertEquals(7, parsed.values.size)
        assertTrue(parsed.values[5] is JsonValue.Null)
    }
}
