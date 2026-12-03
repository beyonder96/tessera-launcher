package com.tessera.launcher

import com.tessera.launcher.data.helper.PaymentServiceClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GoogleAuthClientParsingTest {

    @Test
    fun `parseGoogleAuthResponse extracts profile and restores Pro license when active`() {
        val json = """
            {
              "authenticated": true,
              "status": "approved",
              "isProActive": true,
              "activePlanId": "pro_lifetime",
              "licensedEmail": "usuario@gmail.com",
              "licenseToken": "eyJhbGciOiJFUzI1NiJ9.payload.sig",
              "activatedAt": 1733210000000,
              "expiresAt": 0,
              "user": {
                "sub": "1092837465",
                "email": "usuario@gmail.com",
                "displayName": "Maria Silva",
                "givenName": "Maria",
                "avatarUrl": "https://lh3.googleusercontent.com/a/example"
              },
              "message": "Conta Google conectada e assinatura Pro restaurada!"
            }
        """.trimIndent()

        val parsed = PaymentServiceClient.parseGoogleAuthResponse(json)
        assertEquals("1092837465", parsed.user.sub)
        assertEquals("usuario@gmail.com", parsed.user.email)
        assertEquals("Maria Silva", parsed.user.displayName)
        assertEquals("Maria", parsed.user.givenName)
        assertNotNull(parsed.licenseInfo)
        assertTrue(parsed.licenseInfo!!.isProActive)
        assertEquals("pro_lifetime", parsed.licenseInfo!!.activePlanId)
        assertEquals("eyJhbGciOiJFUzI1NiJ9.payload.sig", parsed.licenseInfo!!.licenseToken)
    }

    @Test
    fun `parseGoogleAuthResponse extracts profile cleanly in trial mode without license`() {
        val json = """
            {
              "authenticated": true,
              "status": "authenticated_trial",
              "isProActive": false,
              "user": {
                "sub": "99887766",
                "email": "novo@gmail.com",
                "displayName": "João",
                "givenName": "João"
              },
              "message": "Conta Google conectada. Avaliação Pro de 72h disponível."
            }
        """.trimIndent()

        val parsed = PaymentServiceClient.parseGoogleAuthResponse(json)
        assertEquals("novo@gmail.com", parsed.user.email)
        assertEquals("João", parsed.user.givenName)
        assertNull(parsed.licenseInfo)
    }
}
