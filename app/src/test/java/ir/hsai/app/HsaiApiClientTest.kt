package ir.hsai.app

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HsaiApiClientTest {

    @Test
    fun sseParser_ignoresReasoningEvents() {
        val ev1 = SseEventParser.parse("reasoning", """{"text":"internal chain of thought"}""")
        assertTrue(ev1 is SseEventParser.Event.Ignored)

        val ev2 = SseEventParser.parse(null, """{"type":"reasoning","content":"secret"}""")
        assertTrue(ev2 is SseEventParser.Event.Ignored)
    }

    @Test
    fun sseParser_parsesStageDeltaCitationsAndDone() {
        val stage = SseEventParser.parse("stage", """{"label":"در حال جست‌وجو در قوانین"}""")
        assertEquals(SseEventParser.Event.Stage("در حال جست‌وجو در قوانین"), stage)

        val delta = SseEventParser.parse("delta", """{"delta":"سلام"}""")
        assertEquals(SseEventParser.Event.Delta("سلام"), delta)

        val cites = SseEventParser.parse(
            null,
            """{"citations":[{"article_number":"ماده ۴","law_name":"قانون موجر و مستأجر"}]}"""
        )
        assertTrue(cites is SseEventParser.Event.Citations)
        assertEquals(1, (cites as SseEventParser.Event.Citations).items.size)

        val done = SseEventParser.parse(null, "[DONE]")
        assertTrue(done is SseEventParser.Event.Done)
    }

    @Test
    fun errorParser_extractsNestedErrorMessageWithoutRawJson() {
        val obj = org.json.JSONObject("""{"ok":false,"error":{"code":"UNAUTHORIZED","message":"لطفاً ابتدا وارد حساب کاربری خود شوید."}}""")
        assertEquals("لطفاً ابتدا وارد حساب کاربری خود شوید.", ApiErrorParser.extract(obj, 401))
    }

    @Test
    fun documentDocxUrl_isFormattedProperly() {
        val client = HsaiApiClient()
        assertEquals("https://hsai.ir/api/v1/documents/42/docx", client.getDocumentDocxUrl("42"))
    }

    @Test
    fun liveApi_configEndpointRespondsOk() = runBlocking {
        val client = HsaiApiClient()
        val res = client.fetchConfig()
        assertTrue("Config failed: ${res.error}", res.ok)
        assertTrue(res.data != null)
        assertTrue(res.data!!.appName.isNotBlank())
        assertTrue(res.data!!.documentTypes.isNotEmpty())
    }

    @Test
    fun liveApi_billingPlansEndpointRespondsWithPlans() = runBlocking {
        val client = HsaiApiClient()
        val res = client.fetchBillingPlans()
        assertTrue("Plans failed: ${res.error}", res.ok)
        assertTrue("Expected non-empty plans", !res.data.isNullOrEmpty())
    }

    @Test
    fun liveApi_lawsSearchEndpointRespondsWithResults() = runBlocking {
        val client = HsaiApiClient()
        val res = client.searchLaws("اجاره")
        assertTrue("Laws search failed: ${res.error}", res.ok)
        assertTrue("Expected non-empty laws", !res.data.isNullOrEmpty())
    }
}
