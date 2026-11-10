package app.what.foundation.auth.sso

import android.accounts.AccountManager
import android.app.Service
import android.content.Intent
import android.os.IBinder

class WhatAuthenticatorService : Service() {
    private var authenticator: WhatAccountAuthenticator? = null

    override fun onCreate() {
        super.onCreate()
        authenticator = WhatAccountAuthenticator(applicationContext)
    }

    override fun onBind(intent: Intent?): IBinder? {
        return if (intent?.action == AccountManager.ACTION_AUTHENTICATOR_INTENT) {
            authenticator?.iBinder
        } else {
            null
        }
    }
}
