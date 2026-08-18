package com.mrgeecode.matatufaretracker.data.repository

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.tasks.await

class AuthRepository {
    private val firebaseAuth = FirebaseAuth.getInstance()

    val currentUserId: String?
        get() = firebaseAuth.currentUser?.uid

    fun signOut() {
        firebaseAuth.signOut()
    }

    suspend fun signInWithGoogle(context: Context): Result<String> {
        return try {
            val credentialManager = CredentialManager.create(context)

            // 1. Configure the Google ID option with your Web Client ID
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false) // Allows selecting any Google account on the device
                .setServerClientId("346773605707-qv7902stpo6msjtkhi3efr53kss7s0d4.apps.googleusercontent.com")
                .build()

            // 2. Build the request
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()

            // 3. Fetch credentials using Credential Manager
            val result = credentialManager.getCredential(
                context = context,
                request = request
            )

            // 4. Extract and authenticate with Firebase
            val credential = result.credential
            val googleIdTokenCredential = try {
                GoogleIdTokenCredential.createFrom(credential.data)
            } catch (e: Exception) {
                null
            }

            if (googleIdTokenCredential != null) {
                val googleToken = googleIdTokenCredential.idToken

                // Sign in to Firebase using the Google ID token
                val firebaseCredential = GoogleAuthProvider.getCredential(googleToken, null)
                firebaseAuth.signInWithCredential(firebaseCredential).await()

                Result.success("Sign-in successful")
            } else {
                Result.failure(Exception("Unexpected credential type."))
            }
        } catch (e: GetCredentialException) {
            Result.failure(e)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}