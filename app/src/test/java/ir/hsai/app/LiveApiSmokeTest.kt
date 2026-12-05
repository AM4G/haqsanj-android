package ir.hsai.app

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Assume
import org.junit.Before
import org.junit.Test

class LiveApiSmokeTest {

    @Before
    fun requireLiveFlag() {
        Assume.assumeTrue(
            "Skipping live API smoke test (pass -PrunLiveApiTests=true to enable)",
            System.getProperty("hsai.runLiveApiTests") == "true"
        )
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
