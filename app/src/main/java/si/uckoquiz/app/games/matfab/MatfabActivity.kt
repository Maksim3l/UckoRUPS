package si.uckoquiz.app.games.matfab

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Process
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

    @Volatile private var completed = false
    @Volatile private var seconds = 0

    override fun getCommandLine(): MutableList<String> =
        (super.getCommandLine() + listOf("--", "--matfab-level=$levelId")).toMutableList()

    override fun getHostPlugins(engine: Godot): Set<GodotPlugin> = setOf(MatfabHostPlugin(engine, this))

    override fun onLevelCompleted(levelId: String, seconds: Int) {
        completed = true
        this.seconds = seconds
        publishResult(notFound = false)
    }

    override fun onLevelClosed(levelId: String, completed: Boolean) {
        this.completed = this.completed || completed
        publishResult(notFound = false)
    }

    override fun onLevelNotFound(levelId: String) = publishResult(notFound = true)

    // setResult is synchronized, so the render thread can call it directly.
    private fun publishResult(notFound: Boolean) {
        setResult(
            Activity.RESULT_OK,
            Intent()
                .putExtra(EXTRA_COMPLETED, completed)
                .putExtra(EXTRA_SECONDS, seconds)
                .putExtra(EXTRA_NOT_FOUND, notFound),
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
        const val EXTRA_LEVEL = "matfab_level"
        const val EXTRA_COMPLETED = "matfab_completed"
        const val EXTRA_SECONDS = "matfab_seconds"
        const val EXTRA_NOT_FOUND = "matfab_not_found"

        /** Matfab's exported project is in the APK only when the build found the Matfab repository. */
        fun isBundled(context: Context): Boolean =
            context.assets.list("")?.contains("project.binary") == true
    }
}

/** What a Matfab run handed back. */
data class MatfabOutcome(val completed: Boolean, val seconds: Int, val levelFound: Boolean = true)

/** Starts [MatfabActivity] for one level id, as `--matfab-level=<id>`. */
class RunMatfabLevel : ActivityResultContract<String, MatfabOutcome>() {
    override fun createIntent(context: Context, input: String): Intent =
        Intent(context, MatfabActivity::class.java).putExtra(MatfabActivity.EXTRA_LEVEL, input)

    override fun parseResult(resultCode: Int, intent: Intent?): MatfabOutcome = MatfabOutcome(
        completed = resultCode == Activity.RESULT_OK && intent?.getBooleanExtra(MatfabActivity.EXTRA_COMPLETED, false) == true,
        seconds = intent?.getIntExtra(MatfabActivity.EXTRA_SECONDS, 0) ?: 0,
        levelFound = intent?.getBooleanExtra(MatfabActivity.EXTRA_NOT_FOUND, false) != true,
    )
}
