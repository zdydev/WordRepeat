package local.wordrepeat.common.results

class ApiResult<T>
{
    var ResultCode: Int = ErrorCodes.Success
    val Succeeded: Boolean
        get()
        {
            return ResultCode == ErrorCodes.Success
        }
    var ResultMsg: String = ErrorMessages.Success
    var Data: T? = null
    var ResultExtras: Any? = null
    var Timestamp: Long = System.currentTimeMillis()

    companion object
    {
        fun <T> Success(data: T, msg: String = ErrorMessages.Success): ApiResult<T>
        {
            val result = ApiResult<T>()
            result.ResultCode = ErrorCodes.Success
            result.ResultMsg = msg
            result.Data = data
            result.Timestamp = System.currentTimeMillis()
            return result
        }

        fun <T> Fail(code: Int, msg: String, extras: Any? = null): ApiResult<T>
        {
            if (code == ErrorCodes.Success)
            {
                throw IllegalArgumentException("code")
            }
            val result = ApiResult<T>()
            result.ResultCode = code
            result.ResultMsg = msg
            result.ResultExtras = extras
            result.Timestamp = System.currentTimeMillis()
            return result
        }
    }
}
