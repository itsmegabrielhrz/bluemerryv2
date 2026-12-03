package id.my.bluemerry.nativeapp.util

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential

data class GoogleSignInOutcome(
    val ok: Boolean,
    val idToken: String = "",
    val error: String = ""
)

object GoogleAuthHelper {

    suspend fun requestGoogleIdToken(context: Context, webClientId: String): GoogleSignInOutcome {
        val cleanId = webClientId.trim()
        if (cleanId.isBlank()) {
            return GoogleSignInOutcome(
                ok = false,
                error = "Google Web Client ID belum diatur. Ketuk 'Server' di bawah lalu isi Google Web Client ID (sama dengan Admin Panel)."
            )
        }
        return try {
            val credentialManager = CredentialManager.create(context)
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setAutoSelectEnabled(false)
                .setServerClientId(cleanId)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()
            val result = credentialManager.getCredential(
                request = request,
                context = context
            )
            val cred = result.credential
            if (cred is CustomCredential && cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val googleCred = GoogleIdTokenCredential.createFrom(cred.data)
                if (googleCred.idToken.isNotBlank()) {
                    GoogleSignInOutcome(ok = true, idToken = googleCred.idToken)
                } else {
                    GoogleSignInOutcome(ok = false, error = "Token Google kosong.")
                }
            } else {
                GoogleSignInOutcome(ok = false, error = "Tipe kredensial Google tidak dikenali.")
            }
        } catch (_: GetCredentialCancellationException) {
            GoogleSignInOutcome(ok = false, error = "Masuk dengan Google dibatalkan.")
        } catch (_: NoCredentialException) {
            GoogleSignInOutcome(
                ok = false,
                error = "Akun Google tidak tersedia atau SHA-1 APK belum terdaftar di Google Cloud Console."
            )
        } catch (e: GetCredentialException) {
            GoogleSignInOutcome(ok = false, error = "Google Sign-In gagal: ${e.errorMessage ?: e.message ?: "Periksa Client ID"}")
        } catch (e: Throwable) {
            GoogleSignInOutcome(ok = false, error = "Google Sign-In error: ${e.message ?: "Tidak diketahui"}")
        }
    }
}
