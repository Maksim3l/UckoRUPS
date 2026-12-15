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
        fun onLevelCompleted(levelId: String, seconds: Int)
        fun onLevelClosed(levelId: String, completed: Boolean)
        fun onLevelNotFound(levelId: String)
    }

    override fun getPluginName(): String = NAME

    @UsedByGodot
    fun onLevelStarted(levelId: String) = Unit

    @UsedByGodot
    fun onLevelCompleted(levelId: String, seconds: Int) = listener.onLevelCompleted(levelId, seconds)

    @UsedByGodot
    fun onLevelClosed(levelId: String, completed: Boolean) = listener.onLevelClosed(levelId, completed)

    @UsedByGodot
    fun onLevelNotFound(levelId: String) = listener.onLevelNotFound(levelId)

    companion object {
        const val NAME = "MatfabHost"
    }
}
