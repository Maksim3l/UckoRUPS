package si.uckoquiz.app.games.matfab

import org.godotengine.godot.Godot
import org.godotengine.godot.plugin.GodotPlugin
import org.godotengine.godot.plugin.UsedByGodot

/**
 * The `MatfabHost` engine singleton that Matfab's LevelApi calls (see the Matfab wiki, "Level API").
 * Godot calls these on its render thread.
 */
class MatfabHostPlugin(godot: Godot, private val listener: Listener) : GodotPlugin(godot) {

    interface Listener {
        fun onLevelStarted(levelId: String)
        fun onLevelCompleted(levelId: String, seconds: Int)
        fun onLevelClosed(levelId: String, completed: Boolean, delivered: Int, required: Int, seconds: Int)
        fun onLevelRefused(levelId: String, reason: String)
    }

    override fun getPluginName(): String = NAME

    @UsedByGodot
    fun onLevelStarted(levelId: String) = listener.onLevelStarted(levelId)

    @UsedByGodot
    fun onLevelCompleted(levelId: String, seconds: Int) = listener.onLevelCompleted(levelId, seconds)

    @UsedByGodot
    fun onLevelClosed(levelId: String, completed: Boolean, delivered: Int, required: Int, seconds: Int) =
        listener.onLevelClosed(levelId, completed, delivered, required, seconds)

    @UsedByGodot
    fun onLevelRefused(levelId: String, reason: String) = listener.onLevelRefused(levelId, reason)

    companion object {
        const val NAME = "MatfabHost"

        /** The Level API version these callbacks follow; MatfabActivity passes it as `--matfab-api`. */
        const val API_VERSION = 1
    }
}
