package si.uckoquiz.app.games.matfab

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Process
import android.util.Log
import androidx.activity.result.contract.ActivityResultContract
import org.godotengine.godot.Godot
import org.godotengine.godot.GodotActivity
import org.godotengine.godot.plugin.GodotPlugin

/**
 * Runs one Matfab level through the Godot library. Matfab's exported project is in the APK assets
 * (app/build.gradle.kts exports it from the Matfab repository at build time); this file only asks for a level.
 *
 * The activity runs in its own process (`:matfab` in the manifest): Godot starts once per process, and
 * GodotActivity's own quit kills the process and removes the task, which would take Učko down with it.
 */
class MatfabActivity : GodotActivity(), MatfabHostPlugin.Listener {

    private val levelId: String by lazy { intent.getStringExtra(EXTRA_LEVEL).orEmpty() }

    @Volatile private var completedSeconds = -1

    override fun getCommandLine(): MutableList<String> = (
        super.getCommandLine() + listOf(
            "--",
            "--matfab-level=$levelId",
            "--matfab-api=${MatfabHostPlugin.API_VERSION}",
            "--matfab-exit-label=$EXIT_LABEL",
        )
    ).toMutableList()

    override fun getHostPlugins(engine: Godot): Set<GodotPlugin> = setOf(MatfabHostPlugin(engine, this))

    // A run that started and then ended without onLevelClosed (Matfab crashed) still counts as played, with nothing delivered.
    override fun onLevelStarted(levelId: String) =
        publish(MatfabOutcome(completed = false, delivered = 0, required = 0, seconds = 0))

    override fun onLevelCompleted(levelId: String, seconds: Int) {
        completedSeconds = seconds
    }

    // The time to complete the level is the one that counts, not the time spent on the complete screen.
    override fun onLevelClosed(levelId: String, completed: Boolean, delivered: Int, required: Int, seconds: Int) =
        publish(MatfabOutcome(completed, delivered, required, if (completedSeconds >= 0) completedSeconds else seconds))

    override fun onLevelRefused(levelId: String, reason: String) {
        Log.w(TAG, "Matfab refused level '$levelId': $reason")
        publish(MatfabOutcome(completed = false, delivered = 0, required = 0, seconds = 0, refused = reason))
    }

    // setResult is synchronized, so the render thread can call it directly.
    private fun publish(outcome: MatfabOutcome) {
        Log.i(TAG, "Level '$levelId': $outcome")
        setResult(
            Activity.RESULT_OK,
            Intent()
                .putExtra(EXTRA_COMPLETED, outcome.completed)
                .putExtra(EXTRA_DELIVERED, outcome.delivered)
                .putExtra(EXTRA_REQUIRED, outcome.required)
                .putExtra(EXTRA_SECONDS, outcome.seconds)
                .putExtra(EXTRA_REFUSED, outcome.refused),
        )
    }

    // Matfab quits after it reports the outcome; finishing only this activity returns to the lesson.
    override fun onGodotForceQuit(instance: Godot) {
        runOnUiThread { finish() }
    }

    override fun onDestroy() {
        super.onDestroy()
        // Godot cannot start again in the same process, so the :matfab process ends with the level.
        if (isFinishing) Process.killProcess(Process.myPid())
    }

    companion object {
        private const val TAG = "Matfab"
        private const val EXIT_LABEL = "Nazaj v Chadko"

        const val EXTRA_LEVEL = "matfab_level"
        const val EXTRA_COMPLETED = "matfab_completed"
        const val EXTRA_DELIVERED = "matfab_delivered"
        const val EXTRA_REQUIRED = "matfab_required"
        const val EXTRA_SECONDS = "matfab_seconds"
        const val EXTRA_REFUSED = "matfab_refused"

        /** Matfab's exported project is in the APK only when the build found the Matfab repository. */
        fun isBundled(context: Context): Boolean =
            context.assets.list("")?.contains("project.binary") == true
    }
}

/**
 * What a Matfab run handed back: whether the level was completed and how many of its goal numbers were delivered.
 * [refused] is Matfab's reason for not running the level (`level_not_found`, `api_version`), or [NO_ANSWER]
 * when Matfab closed without reporting anything.
 */
data class MatfabOutcome(
    val completed: Boolean,
    val delivered: Int,
    val required: Int,
    val seconds: Int,
    val refused: String? = null,
) {
    companion object {
        const val NO_ANSWER = "no_answer"
    }
}

/** Starts [MatfabActivity] for one level id, as `--matfab-level=<id>`. */
class RunMatfabLevel : ActivityResultContract<String, MatfabOutcome>() {
    override fun createIntent(context: Context, input: String): Intent =
        Intent(context, MatfabActivity::class.java).putExtra(MatfabActivity.EXTRA_LEVEL, input)

    override fun parseResult(resultCode: Int, intent: Intent?): MatfabOutcome {
        if (resultCode != Activity.RESULT_OK || intent == null) {
            return MatfabOutcome(completed = false, delivered = 0, required = 0, seconds = 0, refused = MatfabOutcome.NO_ANSWER)
        }
        return MatfabOutcome(
            completed = intent.getBooleanExtra(MatfabActivity.EXTRA_COMPLETED, false),
            delivered = intent.getIntExtra(MatfabActivity.EXTRA_DELIVERED, 0),
            required = intent.getIntExtra(MatfabActivity.EXTRA_REQUIRED, 0),
            seconds = intent.getIntExtra(MatfabActivity.EXTRA_SECONDS, 0),
            refused = intent.getStringExtra(MatfabActivity.EXTRA_REFUSED),
        )
    }
}
