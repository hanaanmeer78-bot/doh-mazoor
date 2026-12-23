package com.dohmazoor.app.auth

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class PhoneEmailUser(
    val countryCode: String,
    val phoneNo: String,
    val jwt: String
) {
    val fullPhone: String
        get() {
            val cc = countryCode.trim().let { if (it.startsWith("+")) it else "+$it" }
            return "$cc${phoneNo.filter(Char::isDigit)}"
        }
}

/**
 * Exchanges the Phone.Email access_token for the verified mobile number using the
 * official public client endpoint `POST https://eapi.phone.email/getuser`.
 */
object PhoneEmailHelper {

    private const val GET_USER_URL = "https://eapi.phone.email/getuser"

    suspend fun fetchVerifiedPhone(
        accessToken: String,
        clientId: String
    ): Result<PhoneEmailUser> = withContext(Dispatchers.IO) {
        runCatching {
            val formBody = "access_token=${URLEncoder.encode(accessToken, "UTF-8")}" +
                "&client_id=${URLEncoder.encode(clientId, "UTF-8")}"
            val conn = (URL(GET_USER_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15_000
                readTimeout = 15_000
                doOutput = true
                setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
            }
            try {
                conn.outputStream.use { it.write(formBody.toByteArray(Charsets.UTF_8)) }
                val code = conn.responseCode
                val body = (if (code in 200..299) conn.inputStream else conn.errorStream)
                    ?.bufferedReader()
                    ?.use { it.readText() }
                    .orEmpty()
                if (code !in 200..299) {
                    error("Phone verification server error ($code).")
                }
                val json = JSONObject(body)
                if (json.optInt("status", 0) != 200) {
                    error(json.optString("message").ifBlank { "Could not verify phone number." })
                }
                val cc = json.optString("country_code").ifBlank { "+91" }
                val phone = json.optString("phone_no").filter(Char::isDigit)
                if (phone.length < 7) error("Invalid phone number returned.")
                PhoneEmailUser(
                    countryCode = cc,
                    phoneNo = phone,
                    jwt = json.optString("ph_email_jwt")
                )
            } finally {
                conn.disconnect()
            }
        }
    }
}
