package local.wordrepeat.common.results

object ErrorCodes
{
    const val Success = 0
    const val UnknownError = 1000
    const val InvalidParameter = 1001
    const val NotFound = 1002
    const val Unauthorized = 1003
    const val Forbidden = 1004
    const val DatabaseError = 1005
    const val ValidationError = 1006
    const val BusinessError = 1007
    const val NetworkError = 1008
    const val TimeoutError = 1009
    const val FileError = 1010
    const val PermissionError = 1011
    const val ThirdPartyError = 1012
}
