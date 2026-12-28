package app.aaps.activities

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import androidx.appcompat.app.AppCompatActivity
import app.aaps.BuildConfig
import app.aaps.ComposeMainActivity
import java.util.UUID

/**
 * Experimental CarbCam bridge, based on the 10BE AAPS 4.0.1 patch of 2026-12-27.
 * Only declared in fullDebug. Reject unverifiable caller identity rather than trusting referrer.
 * This only stages a native wizard prefill; it does not write treatments or invoke the pump.
 * The launch ticket is matched against process-local state, expires, and is consumed once.
 */
class WizardLaunchActivity : AppCompatActivity() {

    data class Prefill(val carbs: Int, val notes: String, val expiresAt: Long) {
        fun expired(): Boolean = SystemClock.elapsedRealtime() >= expiresAt
    }

    companion object {
        const val EXTRA_TICKET = "carbcam_prefill_ticket"
        private const val ACTION_OPEN = "info.nightscout.androidaps.action.OPEN_BOLUS_WIZARD"
        private const val ALLOWED_CALLER = "de.be10.carbcam"
        private const val TTL_MS = 15_000L
        private var pending: Pair<String, Prefill>? = null

        @Synchronized
        private fun stage(carbs: Int, notes: String): String {
            val ticket = UUID.randomUUID().toString()
            pending = ticket to Prefill(carbs, notes, SystemClock.elapsedRealtime() + TTL_MS)
            return ticket
        }

        @Synchronized
        fun consume(ticket: String): Prefill? {
            val entry = pending ?: return null
            if (entry.second.expired()) {
                pending = null
                return null
            }
            if (entry.first != ticket) return null
            pending = null
            return entry.second
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!BuildConfig.DEBUG || savedInstanceState != null || intent.action != ACTION_OPEN) {
            finish()
            return
        }

        // Android may return null unless CarbCam shares its actual caller identity.
        // Do NOT replace this with referrer or any caller-supplied extras.
        val caller = callingPackage ?: if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            launchedFromPackage
        } else null
        if (caller != ALLOWED_CALLER) {
            finish()
            return
        }

        val carbs = intent.getIntExtra("carbs", 0)
        if (carbs !in 1..80) {
            finish()
            return
        }
        val notes = intent.getStringExtra("notes")?.take(180).orEmpty()
        val ticket = stage(carbs, "CarbCam: $notes")

        startActivity(Intent(this, ComposeMainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra(EXTRA_TICKET, ticket)
        })
        finish()
    }
}
