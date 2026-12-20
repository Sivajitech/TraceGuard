package com.traceguard.data.auth

import android.content.Context
import com.amplifyframework.auth.cognito.AWSCognitoAuthPlugin
import com.amplifyframework.core.Amplify
import com.amplifyframework.core.configuration.AmplifyOutputs
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CognitoAuthInitializer @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val status: AmplifyAuthSdkStatus,
) {
    fun initialize() {
        val outputsResourceId = context.resources.getIdentifier(
            "amplify_outputs",
            "raw",
            context.packageName,
        )
        if (outputsResourceId == 0) {
            status.markUnavailable("Cognito is not configured. Add amplify_outputs.json; see android/README.md.")
            return
        }

        try {
            Amplify.addPlugin(AWSCognitoAuthPlugin())
            Amplify.configure(AmplifyOutputs(outputsResourceId), context)
            status.markConfigured()
        } catch (_: com.amplifyframework.AmplifyException) {
            status.markUnavailable("Cognito could not initialize. Check amplify_outputs.json.")
        }
    }
}
