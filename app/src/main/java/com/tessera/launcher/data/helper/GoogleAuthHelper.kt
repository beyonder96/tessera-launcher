package com.tessera.launcher.data.helper

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.tessera.launcher.BuildConfig

data class GoogleSignInCredential(
    val idToken: String,
    val email: String,
    val displayName: String?,
    val givenName: String?,
    val avatarUrl: String?
)

sealed interface GoogleSignInOutcome {
    data class Success(val credential: GoogleSignInCredential) : GoogleSignInOutcome
    data object Cancelled : GoogleSignInOutcome
    data class Unavailable(val reason: String) : GoogleSignInOutcome
    data class Error(val message: String) : GoogleSignInOutcome
}

/**
 * Integração nativa "Entrar com o Google" sem Firebase SDK via AndroidX Credential Manager.
 * Exige `BuildConfig.GOOGLE_WEB_CLIENT_ID` (OAuth 2.0 Web Client ID do Google Cloud Console).
 */
object GoogleAuthHelper {

    fun isConfigured(): Boolean = BuildConfig.GOOGLE_WEB_CLIENT_ID.isNotBlank()

    suspend fun requestGoogleSignIn(activityContext: Context): GoogleSignInOutcome {
        val webClientId = BuildConfig.GOOGLE_WEB_CLIENT_ID.trim()
        if (webClientId.isBlank()) {
            return GoogleSignInOutcome.Unavailable(
                "Login com Google aguardando configuração de Client ID nesta compilação."
            )
        }

        return try {
            val credentialManager = CredentialManager.create(activityContext)
            val googleOption = GetSignInWithGoogleOption.Builder(webClientId).build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleOption)
                .build()

            val response = credentialManager.getCredential(
                request = request,
                context = activityContext
            )

            val credential = response.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleId = GoogleIdTokenCredential.createFrom(credential.data)
                GoogleSignInOutcome.Success(
                    GoogleSignInCredential(
                        idToken = googleId.idToken,
                        email = googleId.id.trim().lowercase(),
                        displayName = googleId.displayName?.trim(),
                        givenName = googleId.givenName?.trim(),
                        avatarUrl = googleId.profilePictureUri?.toString()
                    )
                )
            } else {
                GoogleSignInOutcome.Error("Credencial retornada não é uma conta Google válida.")
            }
        } catch (_: GetCredentialCancellationException) {
            GoogleSignInOutcome.Cancelled
        } catch (_: NoCredentialException) {
            GoogleSignInOutcome.Unavailable(
                "Nenhuma conta Google disponível neste aparelho. Você pode continuar sem conta ou usar seu e-mail."
            )
        } catch (e: GoogleIdTokenParsingException) {
            GoogleSignInOutcome.Error(e.localizedMessage ?: "Falha ao ler token da conta Google.")
        } catch (e: GetCredentialException) {
            GoogleSignInOutcome.Error(
                e.localizedMessage ?: "Serviços do Google indisponíveis no momento. Tente novamente ou use sem conta."
            )
        } catch (t: Throwable) {
            if (t is kotlinx.coroutines.CancellationException) throw t
            GoogleSignInOutcome.Error(t.localizedMessage ?: "Erro inesperado ao conectar conta Google.")
        }
    }
}
