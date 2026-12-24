package com.tronx.liveupdatelab.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class ChronometerMode {
    Off,
    CountUp,
    CountDown,
}

enum class TemplateKind {
    Standard,
    BigText,
    Call,
    Progress,
    Metric,
}

/**
 * One data class per template. Shared fields live here so a preset, the form,
 * and adb extras all read the same properties.
 */
@Serializable
sealed class LabParams {
    abstract val title: String
    abstract val text: String
    abstract val subText: String
    abstract val shortCriticalText: String
    abstract val ongoing: Boolean
    abstract val requestPromotedOngoing: Boolean
    abstract val color: Int
    abstract val actionCount: Int
    abstract val chronometer: ChronometerMode
    abstract val progress: Int
    abstract val role: String
    abstract val segments: List<SegmentSpec>
    abstract val points: List<PointSpec>
    abstract val metrics: List<MetricSpec>
    abstract val animate: AnimateSpec
    abstract val indeterminate: Boolean
    abstract val trackerIcon: Boolean
    abstract val styledByProgress: Boolean
    abstract val largeIcon: Boolean
    abstract val bigText: String
    abstract val bigContentTitle: String
    abstract val summaryText: String
    abstract val callType: String
    abstract val callerAvatar: Boolean
    abstract val verificationText: String
    abstract val startIcon: Boolean
    abstract val endIcon: Boolean

    abstract val kind: TemplateKind

    @Serializable
    @SerialName("Standard")
    data class Standard(
        override val title: String = DEFAULT_TITLE,
        override val text: String = DEFAULT_TEXT,
        override val subText: String = "",
        override val shortCriticalText: String = "",
        override val ongoing: Boolean = true,
        override val requestPromotedOngoing: Boolean = true,
        override val color: Int = DEFAULT_COLOR,
        override val actionCount: Int = 0,
        override val chronometer: ChronometerMode = ChronometerMode.Off,
        override val progress: Int = 50,
        override val role: String = "",
        override val segments: List<SegmentSpec> = emptyList(),
        override val points: List<PointSpec> = emptyList(),
        override val metrics: List<MetricSpec> = emptyList(),
        override val animate: AnimateSpec = AnimateSpec(),
        override val indeterminate: Boolean = false,
        override val trackerIcon: Boolean = false,
        override val styledByProgress: Boolean = false,
        override val largeIcon: Boolean = false,
        override val bigText: String = "",
        override val bigContentTitle: String = "",
        override val summaryText: String = "",
        override val callType: String = "ongoing",
        override val callerAvatar: Boolean = false,
        override val verificationText: String = "",
        override val startIcon: Boolean = false,
        override val endIcon: Boolean = false,
    ) : LabParams() {
        override val kind: TemplateKind = TemplateKind.Standard
    }

    @Serializable
    @SerialName("BigText")
    data class BigText(
        override val title: String = DEFAULT_TITLE,
        override val text: String = DEFAULT_TEXT,
        override val subText: String = "",
        override val shortCriticalText: String = "",
        override val ongoing: Boolean = true,
        override val requestPromotedOngoing: Boolean = true,
        override val color: Int = DEFAULT_COLOR,
        override val actionCount: Int = 0,
        override val chronometer: ChronometerMode = ChronometerMode.Off,
        override val progress: Int = 50,
        override val role: String = "",
        override val segments: List<SegmentSpec> = emptyList(),
        override val points: List<PointSpec> = emptyList(),
        override val metrics: List<MetricSpec> = emptyList(),
        override val animate: AnimateSpec = AnimateSpec(),
        override val indeterminate: Boolean = false,
        override val trackerIcon: Boolean = false,
        override val styledByProgress: Boolean = false,
        override val largeIcon: Boolean = false,
        override val bigText: String = "",
        override val bigContentTitle: String = "",
        override val summaryText: String = "",
        override val callType: String = "ongoing",
        override val callerAvatar: Boolean = false,
        override val verificationText: String = "",
        override val startIcon: Boolean = false,
        override val endIcon: Boolean = false,
    ) : LabParams() {
        override val kind: TemplateKind = TemplateKind.BigText
    }

    @Serializable
    @SerialName("Call")
    data class Call(
        override val title: String = DEFAULT_TITLE,
        override val text: String = DEFAULT_TEXT,
        override val subText: String = "",
        override val shortCriticalText: String = "",
        override val ongoing: Boolean = true,
        override val requestPromotedOngoing: Boolean = true,
        override val color: Int = DEFAULT_COLOR,
        override val actionCount: Int = 0,
        override val chronometer: ChronometerMode = ChronometerMode.Off,
        override val progress: Int = 50,
        override val role: String = "",
        override val segments: List<SegmentSpec> = emptyList(),
        override val points: List<PointSpec> = emptyList(),
        override val metrics: List<MetricSpec> = emptyList(),
        override val animate: AnimateSpec = AnimateSpec(),
        override val indeterminate: Boolean = false,
        override val trackerIcon: Boolean = false,
        override val styledByProgress: Boolean = false,
        override val largeIcon: Boolean = false,
        override val bigText: String = "",
        override val bigContentTitle: String = "",
        override val summaryText: String = "",
        override val callType: String = "ongoing",
        override val callerAvatar: Boolean = false,
        override val verificationText: String = "",
        override val startIcon: Boolean = false,
        override val endIcon: Boolean = false,
    ) : LabParams() {
        override val kind: TemplateKind = TemplateKind.Call
    }

    @Serializable
    @SerialName("Progress")
    data class Progress(
        override val title: String = DEFAULT_TITLE,
        override val text: String = DEFAULT_TEXT,
        override val subText: String = "",
        override val shortCriticalText: String = "",
        override val ongoing: Boolean = true,
        override val requestPromotedOngoing: Boolean = true,
        override val color: Int = DEFAULT_COLOR,
        override val actionCount: Int = 0,
        override val chronometer: ChronometerMode = ChronometerMode.Off,
        override val progress: Int = 50,
        override val role: String = "",
        override val segments: List<SegmentSpec> = emptyList(),
        override val points: List<PointSpec> = emptyList(),
        override val metrics: List<MetricSpec> = emptyList(),
        override val animate: AnimateSpec = AnimateSpec(),
        override val indeterminate: Boolean = false,
        override val trackerIcon: Boolean = false,
        override val styledByProgress: Boolean = false,
        override val largeIcon: Boolean = false,
        override val bigText: String = "",
        override val bigContentTitle: String = "",
        override val summaryText: String = "",
        override val callType: String = "ongoing",
        override val callerAvatar: Boolean = false,
        override val verificationText: String = "",
        override val startIcon: Boolean = false,
        override val endIcon: Boolean = false,
    ) : LabParams() {
        override val kind: TemplateKind = TemplateKind.Progress
    }

    @Serializable
    @SerialName("Metric")
    data class Metric(
        override val title: String = DEFAULT_TITLE,
        override val text: String = DEFAULT_TEXT,
        override val subText: String = "",
        override val shortCriticalText: String = "",
        override val ongoing: Boolean = true,
        override val requestPromotedOngoing: Boolean = true,
        override val color: Int = DEFAULT_COLOR,
        override val actionCount: Int = 0,
        override val chronometer: ChronometerMode = ChronometerMode.Off,
        override val progress: Int = 50,
        override val role: String = "",
        override val segments: List<SegmentSpec> = emptyList(),
        override val points: List<PointSpec> = emptyList(),
        override val metrics: List<MetricSpec> = emptyList(),
        override val animate: AnimateSpec = AnimateSpec(),
        override val indeterminate: Boolean = false,
        override val trackerIcon: Boolean = false,
        override val styledByProgress: Boolean = false,
        override val largeIcon: Boolean = false,
        override val bigText: String = "",
        override val bigContentTitle: String = "",
        override val summaryText: String = "",
        override val callType: String = "ongoing",
        override val callerAvatar: Boolean = false,
        override val verificationText: String = "",
        override val startIcon: Boolean = false,
        override val endIcon: Boolean = false,
    ) : LabParams() {
        override val kind: TemplateKind = TemplateKind.Metric
    }

    fun edited(
        title: String = this.title,
        text: String = this.text,
        subText: String = this.subText,
        shortCriticalText: String = this.shortCriticalText,
        ongoing: Boolean = this.ongoing,
        requestPromotedOngoing: Boolean = this.requestPromotedOngoing,
        color: Int = this.color,
        actionCount: Int = this.actionCount,
        chronometer: ChronometerMode = this.chronometer,
        progress: Int = this.progress,
        role: String = this.role,
        segments: List<SegmentSpec> = this.segments,
        points: List<PointSpec> = this.points,
        metrics: List<MetricSpec> = this.metrics,
        animate: AnimateSpec = this.animate,
        indeterminate: Boolean = this.indeterminate,
        trackerIcon: Boolean = this.trackerIcon,
        styledByProgress: Boolean = this.styledByProgress,
        largeIcon: Boolean = this.largeIcon,
        bigText: String = this.bigText,
        bigContentTitle: String = this.bigContentTitle,
        summaryText: String = this.summaryText,
        callType: String = this.callType,
        callerAvatar: Boolean = this.callerAvatar,
        verificationText: String = this.verificationText,
        startIcon: Boolean = this.startIcon,
        endIcon: Boolean = this.endIcon,
    ): LabParams = copyInto(
        kind, title, text, subText, shortCriticalText, ongoing, requestPromotedOngoing,
        color, actionCount, chronometer, progress, role, segments, points, metrics, animate,
        indeterminate, trackerIcon, styledByProgress,
        largeIcon, bigText, bigContentTitle, summaryText, callType, callerAvatar, verificationText,
        startIcon, endIcon,
    )

    companion object {
        const val DEFAULT_TITLE = "Driver arriving"
        const val DEFAULT_TEXT = "2 min away"
        const val COLOR_NONE = 0
        const val COLOR_BLUE = 0xFF1565C0.toInt()
        const val COLOR_GREEN = 0xFF2E7D32.toInt()
        const val COLOR_ORANGE = 0xFFEF6C00.toInt()
        const val COLOR_RED = 0xFFC62828.toInt()
        const val DEFAULT_COLOR = COLOR_BLUE

        fun of(kind: TemplateKind): LabParams = copyInto(kind)

        private fun copyInto(
            kind: TemplateKind,
            title: String = DEFAULT_TITLE,
            text: String = DEFAULT_TEXT,
            subText: String = "",
            shortCriticalText: String = "",
            ongoing: Boolean = true,
            requestPromotedOngoing: Boolean = true,
            color: Int = DEFAULT_COLOR,
            actionCount: Int = 0,
            chronometer: ChronometerMode = ChronometerMode.Off,
            progress: Int = 50,
            role: String = "",
            segments: List<SegmentSpec> = emptyList(),
            points: List<PointSpec> = emptyList(),
            metrics: List<MetricSpec> = emptyList(),
            animate: AnimateSpec = AnimateSpec(),
            indeterminate: Boolean = false,
            trackerIcon: Boolean = false,
            styledByProgress: Boolean = false,
            largeIcon: Boolean = false,
            bigText: String = "",
            bigContentTitle: String = "",
            summaryText: String = "",
            callType: String = "ongoing",
            callerAvatar: Boolean = false,
            verificationText: String = "",
            startIcon: Boolean = false,
            endIcon: Boolean = false,
        ): LabParams = when (kind) {
            TemplateKind.Standard -> Standard(
                title, text, subText, shortCriticalText, ongoing, requestPromotedOngoing, color, actionCount, chronometer,
                progress, role, segments, points, metrics, animate,
                indeterminate, trackerIcon, styledByProgress,
                largeIcon, bigText, bigContentTitle, summaryText, callType, callerAvatar,
                verificationText, startIcon, endIcon,
            )
            TemplateKind.BigText -> BigText(
                title, text, subText, shortCriticalText, ongoing, requestPromotedOngoing, color, actionCount, chronometer,
                progress, role, segments, points, metrics, animate,
                indeterminate, trackerIcon, styledByProgress,
                largeIcon, bigText, bigContentTitle, summaryText, callType, callerAvatar,
                verificationText, startIcon, endIcon,
            )
            TemplateKind.Call -> Call(
                title, text, subText, shortCriticalText, ongoing, requestPromotedOngoing, color, actionCount, chronometer,
                progress, role, segments, points, metrics, animate,
                indeterminate, trackerIcon, styledByProgress,
                largeIcon, bigText, bigContentTitle, summaryText, callType, callerAvatar,
                verificationText, startIcon, endIcon,
            )
            TemplateKind.Progress -> Progress(
                title, text, subText, shortCriticalText, ongoing, requestPromotedOngoing, color, actionCount, chronometer,
                progress, role, segments, points, metrics, animate,
                indeterminate, trackerIcon, styledByProgress,
                largeIcon, bigText, bigContentTitle, summaryText, callType, callerAvatar,
                verificationText, startIcon, endIcon,
            )
            TemplateKind.Metric -> Metric(
                title, text, subText, shortCriticalText, ongoing, requestPromotedOngoing, color, actionCount, chronometer,
                progress, role, segments, points, metrics, animate,
                indeterminate, trackerIcon, styledByProgress,
                largeIcon, bigText, bigContentTitle, summaryText, callType, callerAvatar,
                verificationText, startIcon, endIcon,
            )
        }
    }
}
