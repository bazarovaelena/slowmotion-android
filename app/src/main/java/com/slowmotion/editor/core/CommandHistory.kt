package com.slowmotion.editor.core

/**
 * In-memory command history for non-destructive project edits.
 *
 * The history stores immutable project snapshots. This keeps Undo/Redo deterministic
 * while persistence and UI integration are developed independently.
 */
class CommandHistory(
    initialProject: EditProject,
    private val maxHistory: Int = 100
) {
    init {
        require(maxHistory > 0) { "History limit must be positive" }
    }

    var currentProject: EditProject = initialProject
        private set

    private val undoStack = ArrayDeque<EditProject>()
    private val redoStack = ArrayDeque<EditProject>()

    val canUndo: Boolean
        get() = undoStack.isNotEmpty()

    val canRedo: Boolean
        get() = redoStack.isNotEmpty()

    fun execute(command: EditCommand): EditResult {
        return when (val result = TimelineEditor.apply(currentProject, command)) {
            is EditResult.Failure -> result
            is EditResult.Success -> {
                undoStack.addLast(currentProject)
                while (undoStack.size > maxHistory) undoStack.removeFirst()
                currentProject = result.project
                redoStack.clear()
                result
            }
        }
    }

    fun undo(): EditProject? {
        if (undoStack.isEmpty()) return null
        redoStack.addLast(currentProject)
        currentProject = undoStack.removeLast()
        return currentProject
    }

    fun redo(): EditProject? {
        if (redoStack.isEmpty()) return null
        undoStack.addLast(currentProject)
        while (undoStack.size > maxHistory) undoStack.removeFirst()
        currentProject = redoStack.removeLast()
        return currentProject
    }

    /** Replace the working project after loading or creating a project. */
    fun reset(project: EditProject) {
        currentProject = project
        undoStack.clear()
        redoStack.clear()
    }
}
