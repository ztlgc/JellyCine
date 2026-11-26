package com.jellycine.app.discord

import com.jellycine.shared.R
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.browser.customtabs.CustomTabsIntent
import androidx.lifecycle.lifecycleScope
import com.jellycine.app.access.NightAccessPolicy
import com.jellycine.app.ui.activity.JellyCineActivity
import java.time.ZonedDateTime
import com.jellycine.player.discord.DiscordRpcManager
import kotlinx.coroutines.launch

class DiscordAuthActivity : ComponentActivity() {

    private var hasResumedOnce = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (redirectDuringNight()) return

        if (handleCallbackIfPresent(intent)) return

        if (savedInstanceState == null) {
            openAuthFlow()
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (redirectDuringNight()) return
        handleCallbackIfPresent(intent)
    }

    override fun onResume() {
        super.onResume()
        if (isFinishing || redirectDuringNight()) return
        if (hasResumedOnce) {
            if (intent?.data?.scheme != "jellycine") {
                finish()
            }
        }
        hasResumedOnce = true
    }

    private fun redirectDuringNight(): Boolean {
        if (!NightAccessPolicy.isRestricted(ZonedDateTime.now())) return false
        startActivity(Intent(this, JellyCineActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        })
        finish()
        return true
    }

    private fun handleCallbackIfPresent(intent: android.content.Intent?): Boolean {
        val uri = intent?.data ?: return false
        if (uri.scheme != "jellycine") return false
        val code = uri.getQueryParameter("code")
        if (code != null) {
            val manager = DiscordRpcManager.getInstance(this)
            lifecycleScope.launch {
                manager.exchangeCodeForToken(code)
                finish()
            }
        } else {
            finish()
        }
        return true
    }

    private fun openAuthFlow() {
        val manager = DiscordRpcManager.getInstance(this)
        val authUrl = manager.getAuthorizationUrl()
        val uri = Uri.parse(authUrl)
        try {
            CustomTabsIntent.Builder()
                .setShowTitle(true)
                .build()
                .launchUrl(this, uri)
        } catch (_: ActivityNotFoundException) {
            try {
                startActivity(Intent(Intent.ACTION_VIEW, uri))
            } catch (_: ActivityNotFoundException) {
                Toast.makeText(this, getString(R.string.ui_no_browser_available), Toast.LENGTH_SHORT).show()
                finish()
            }
        }
    }
}
