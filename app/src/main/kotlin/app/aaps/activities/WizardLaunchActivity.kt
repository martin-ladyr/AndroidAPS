package app.aaps.activities

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import androidx.appcompat.app.AppCompatActivity
import app.aaps.ComposeMainActivity
import java.util.UUID

/**
 * Trampoline that lets whitelisted external apps (10BE CarbCam) prefill the
 * Compose Bolus Wizard without exposing any other screen.
 *
 * Flow:
 *   CarbCam -> WizardLaunchActivity (caller whitelist + bounds check + single-use ticket)
 *   -> ComposeMainActivity (consumes ticket, checks lock/protection, URL-encodes notes)
 *   -> AppRoute.WizardDialog.createRoute(carbs, notes)
 *
 * The user always confirms in the native wizard; this activity never queues insulin.
 */
class WizardLaunchActivity : AppCompatActivity() {

    data class Prefill(val carbs: Int, val notes: String, val expiresAt: Long) {
        fun expired(): Boolean = SystemClock.elapsedRealtime() >= expiresAt
    }

    companion object {
        const val EXTRA_CARBS = "carbs"
        const val EXTRA_NOTES = "notes"
        const val EXTRA_TICKET = "carbcam_prefill_ticket"

        private const val ACTION_OPEN = "info.nightscout.androidaps.action.OPEN_BOLUS_WIZARD"
        private const val TTL_MS = 60_000L

        private val ALLOWED_CALLERS = setOf(
            "de.be10.carbcam",
            "de.be10.carbcam.debug",
            "de.be10.carbcam-debug",
        )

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

        if (savedInstanceState != null || intent.action != ACTION_OPEN) {
            finish()
            return
        }

        val caller = callingPackage
            ?: (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) launchedFromPackage else null)
            ?: referrer?.host
        if (caller !in ALLOWED_CALLERS) {
            finish()
            return
        }

        val carbs = intent.getIntExtra(EXTRA_CARBS, 0)
        if (carbs !in 1..80) {
            finish()
            return
        }

        val notes = intent.getStringExtra(EXTRA_NOTES)?.take(200).orEmpty()
        val ticket = stage(carbs, notes)

        startActivity(Intent(this, ComposeMainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra(EXTRA_TICKET, ticket)
        })
        finish()
    }
}
