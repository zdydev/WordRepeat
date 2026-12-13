package local.wordrepeat.common

import local.wordrepeat.common.results.ApiResult
import local.wordrepeat.common.results.ErrorCodes
import local.wordrepeat.common.results.ErrorMessages
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ApiResultTest
{
    @Test
    fun Success_setsCodeZero()
    {
        val result = ApiResult.Success("screen")
        assertTrue(result.Succeeded)
        assertEquals(ErrorCodes.Success, result.ResultCode)
        assertEquals(ErrorMessages.Success, result.ResultMsg)
        assertEquals("screen", result.Data)
    }

    @Test
    fun Fail_keepsMessageAndClearsData()
    {
        val result = ApiResult.Fail<String>(ErrorCodes.NotFound, ErrorMessages.NotFound)
        assertFalse(result.Succeeded)
        assertEquals(ErrorCodes.NotFound, result.ResultCode)
        assertEquals(ErrorMessages.NotFound, result.ResultMsg)
        assertNull(result.Data)
    }

    @Test(expected = IllegalArgumentException::class)
    fun Fail_rejectsSuccessCode()
    {
        ApiResult.Fail<String>(ErrorCodes.Success, ErrorMessages.Success)
    }
}
