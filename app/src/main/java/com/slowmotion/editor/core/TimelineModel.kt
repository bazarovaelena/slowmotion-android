package com.slowmotion.editor.core

/**
 * Platform-independent, non-destructive editing model.
 *
 * Times are stored in milliseconds. Media files are referenced by stable asset IDs,
 * never by Android Uri or Media3 objects, so this model can later move to KMP.
 */
const val CURRENT_PROJECT_SCHEMA_VERSION: Int = 1

enum class TrackKind {
    VIDEO,
    AUDIO,
    TEXT,
    OVERLAY
}

data class MediaAsset(
    val id: String,
    val displayName: String,
    val mimeType: String,
    val durationMs: Long,
    val width: Int? = null,
    val height: Int? = null
) {
    init {
        require(id.isNotBlank()) { "Asset id must not be blank" }
        require(durationMs >= 0L) { "Asset duration cannot be negative" }
    }
}

data class Clip(
    val id: String,
    val assetId: String,
    /** Position of this clip on its track. */
    val timelineStartMs: Long,
    /** In-point in the original media. */
    val sourceStartMs: Long,
    /** Exclusive out-point in the original media. */
    val sourceEndMs: Long,
    val playbackRate: Float = 1f,
    val enabled: Boolean = true
) {
    init {
        require(id.isNotBlank()) { "Clip id must not be blank" }
        require(assetId.isNotBlank()) { "Clip asset id must not be blank" }
        require(timelineStartMs >= 0L) { "Timeline start cannot be negative" }
        require(sourceStartMs >= 0L) { "Source start cannot be negative" }
        require(sourceEndMs > sourceStartMs) { "Clip must have a positive source duration" }
        require(playbackRate > 0f) { "Playback rate must be positive" }
    }

    val sourceDurationMs: Long
        get() = sourceEndMs - sourceStartMs

    val timelineDurationMs: Long
        get() = (sourceDurationMs / playbackRate).toLong().coerceAtLeast(1L)

    val timelineEndMs: Long
        get() = timelineStartMs + timelineDurationMs
}

data class Track(
    val id: String,
    val kind: TrackKind,
    val name: String,
    val clips: List<Clip>,
    val muted: Boolean = false,
    val visible: Boolean = true
) {
    init {
        require(id.isNotBlank()) { "Track id must not be blank" }
        require(clips.map { it.id }.distinct().size == clips.size) {
            "Clip ids must be unique within a track"
        }
    }
}

data class CanvasSettings(
    val width: Int = 1080,
    val height: Int = 1920,
    val frameRate: Int = 30
) {
    init {
        require(width > 0 && height > 0)
        require(frameRate in 1..120)
    }
}

data class EditProject(
    val id: String,
    val schemaVersion: Int = CURRENT_PROJECT_SCHEMA_VERSION,
    val name: String,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
    val canvas: CanvasSettings = CanvasSettings(),
    val assets: List<MediaAsset> = emptyList(),
    val tracks: List<Track> = emptyList()
) {
    init {
        require(id.isNotBlank())
        require(name.isNotBlank())
        require(schemaVersion > 0)
        require(assets.map { it.id }.distinct().size == assets.size) {
            "Asset ids must be unique"
        }
        require(tracks.map { it.id }.distinct().size == tracks.size) {
            "Track ids must be unique"
        }
        val assetIds = assets.map { it.id }.toSet()
        require(tracks.flatMap { it.clips }.all { it.assetId in assetIds }) {
            "Every clip must reference an asset in this project"
        }
    }
}

/** Editing operations return a new project and never modify source media. */
sealed interface EditCommand {
    data class TrimClip(
        val trackId: String,
        val clipId: String,
        val newSourceStartMs: Long,
        val newSourceEndMs: Long
    ) : EditCommand

    data class SplitClip(
        val trackId: String,
        val clipId: String,
        /** Split point in source-media milliseconds. */
        val sourcePositionMs: Long,
        val secondClipId: String
    ) : EditCommand

    data class MoveClip(
        val trackId: String,
        val clipId: String,
        val newTimelineStartMs: Long
    ) : EditCommand

    data class DeleteClip(
        val trackId: String,
        val clipId: String
    ) : EditCommand
}

sealed interface EditResult {
    data class Success(val project: EditProject) : EditResult
    data class Failure(val reason: String) : EditResult
}

object TimelineEditor {
    fun apply(project: EditProject, command: EditCommand): EditResult {
        val trackIndex = when (command) {
            is EditCommand.TrimClip -> project.tracks.indexOfFirst { it.id == command.trackId }
            is EditCommand.SplitClip -> project.tracks.indexOfFirst { it.id == command.trackId }
            is EditCommand.MoveClip -> project.tracks.indexOfFirst { it.id == command.trackId }
            is EditCommand.DeleteClip -> project.tracks.indexOfFirst { it.id == command.trackId }
        }
        if (trackIndex < 0) return EditResult.Failure("Track not found")

        val track = project.tracks[trackIndex]
        val clipIndex = when (command) {
            is EditCommand.TrimClip -> track.clips.indexOfFirst { it.id == command.clipId }
            is EditCommand.SplitClip -> track.clips.indexOfFirst { it.id == command.clipId }
            is EditCommand.MoveClip -> track.clips.indexOfFirst { it.id == command.clipId }
            is EditCommand.DeleteClip -> track.clips.indexOfFirst { it.id == command.clipId }
        }
        if (clipIndex < 0) return EditResult.Failure("Clip not found")

        val oldClip = track.clips[clipIndex]
        val updatedClips = when (command) {
            is EditCommand.TrimClip -> {
                val assetDuration = project.assets.firstOrNull { it.id == oldClip.assetId }?.durationMs
                if (command.newSourceStartMs < 0L ||
                    command.newSourceEndMs <= command.newSourceStartMs ||
                    (assetDuration != null && command.newSourceEndMs > assetDuration)
                ) {
                    return EditResult.Failure("Invalid trim range")
                }
                track.clips.toMutableList().apply {
                    this[clipIndex] = oldClip.copy(
                        sourceStartMs = command.newSourceStartMs,
                        sourceEndMs = command.newSourceEndMs
                    )
                }
            }

            is EditCommand.SplitClip -> {
                if (command.sourcePositionMs <= oldClip.sourceStartMs ||
                    command.sourcePositionMs >= oldClip.sourceEndMs
                ) return EditResult.Failure("Split point must be inside the clip")
                if (track.clips.any { it.id == command.secondClipId }) {
                    return EditResult.Failure("Second clip id already exists")
                }
                val first = oldClip.copy(sourceEndMs = command.sourcePositionMs)
                val second = oldClip.copy(
                    id = command.secondClipId,
                    timelineStartMs = oldClip.timelineStartMs + first.timelineDurationMs,
                    sourceStartMs = command.sourcePositionMs
                )
                track.clips.toMutableList().apply {
                    this[clipIndex] = first
                    add(clipIndex + 1, second)
                }
            }

            is EditCommand.MoveClip -> {
                if (command.newTimelineStartMs < 0L) {
                    return EditResult.Failure("Timeline position cannot be negative")
                }
                track.clips.toMutableList().apply {
                    this[clipIndex] = oldClip.copy(timelineStartMs = command.newTimelineStartMs)
                }
            }

            is EditCommand.DeleteClip -> track.clips.toMutableList().apply {
                removeAt(clipIndex)
            }
        }

        val updatedTrack = track.copy(clips = updatedClips)
        val updatedTracks = project.tracks.toMutableList().apply {
            this[trackIndex] = updatedTrack
        }
        return EditResult.Success(
            project.copy(
                updatedAtEpochMs = System.currentTimeMillis(),
                tracks = updatedTracks
            )
        )
    }
}
