package com.slowdive.auth.domain.error

import android.content.Context
import com.google.gson.Gson
import com.slowdive.R
import com.slowdive.auth.domain.response.ApiError
import java.net.ConnectException
import java.net.SocketTimeoutException
import retrofit2.HttpException

class ErrorMapper(private val context: Context) {
    private val gson = Gson()
    
    fun getErrorMessage(error: Throwable): String {
        return when (error) {
            is ConnectException -> getMessageForErrorCode(AuthErrorCode.SERVER_UNAVAILABLE)
            is SocketTimeoutException -> getMessageForErrorCode(AuthErrorCode.CONNECTION_TIMEOUT)
            is HttpException -> getMessageFromHttpError(error)
            else -> getMessageForErrorCode(AuthErrorCode.UNKNOWN_ERROR)
        }
    }

    private fun getMessageFromHttpError(error: HttpException): String {
        return try {
            val errorBody = error.response()?.errorBody()?.string()
            val apiError = gson.fromJson(errorBody, ApiError::class.java)

            val errorCode = when (apiError.code) {
                "existing_username_or_email" -> AuthErrorCode.EXISTING_USERNAME_OR_EMAIL
                "bad_credentials" -> AuthErrorCode.BAD_CREDENTIALS
                else -> AuthErrorCode.fromHttpCode(error.code())
            }
            
            getMessageForErrorCode(errorCode)
        } catch (e: Exception) {
            getMessageForErrorCode(AuthErrorCode.fromHttpCode(error.code()))
        }
    }

    fun getMessageForErrorCode(errorCode: AuthErrorCode): String {
        val resourceId = when (errorCode) {
            AuthErrorCode.SERVER_UNAVAILABLE -> R.string.error_server_unavailable
            AuthErrorCode.CONNECTION_TIMEOUT -> R.string.error_connection_timeout
            AuthErrorCode.BAD_REQUEST -> R.string.error_bad_request
            AuthErrorCode.UNAUTHORIZED -> R.string.error_unauthorized
            AuthErrorCode.NOT_FOUND -> R.string.error_not_found
            AuthErrorCode.CONFLICT -> R.string.error_conflict
            AuthErrorCode.SERVER_ERROR -> R.string.error_server
            AuthErrorCode.EXISTING_USERNAME_OR_EMAIL -> R.string.existing_username_or_email
            AuthErrorCode.BAD_CREDENTIALS -> R.string.error_bad_credentials
            AuthErrorCode.INVALID_EMAIL_FORMAT -> R.string.error_invalid_email
            AuthErrorCode.INVALID_PASSWORD_FORMAT -> R.string.error_invalid_password
            AuthErrorCode.INVALID_USERNAME_FORMAT -> R.string.error_invalid_username
            AuthErrorCode.UNKNOWN_ERROR -> R.string.error_unknown
        }
        return context.getString(resourceId)
    }
} 