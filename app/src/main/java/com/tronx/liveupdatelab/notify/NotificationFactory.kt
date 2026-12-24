package com.tronx.liveupdatelab.notify

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.drawable.Icon
import android.widget.RemoteViews
import com.tronx.liveupdatelab.MainActivity
import com.tronx.liveupdatelab.R
import com.tronx.liveupdatelab.data.ResultsLog
import com.tronx.liveupdatelab.model.ChronometerMode
import com.tronx.liveupdatelab.model.ExtraStyle
import com.tronx.liveupdatelab.model.LabParams
import com.tronx.liveupdatelab.model.PresetJson

/**
 * Builds a platform [Notification] from any [LabParams].
 * Call uses title as the person name. An empty metric list uses title and text.
 */
object NotificationFactory {
    const val NOTIFICATION_ID = 1001
    private const val CHANNEL_ID = "lab"
    private val copySeq = java.util.concurrent.atomic.AtomicInteger(0)

    data class ActiveItem(
        val notificationId: Int,
        val label: String,
        val template: String,
        val promoted: Boolean,
        val canUpdate: Boolean,
    )

    data class PostStatus(
        val promoted: Boolean?,
        val error: String?,
    )

    fun post(context: Context, params: LabParams): PostStatus = post(context, params, NOTIFICATION_ID)

    fun post(
        context: Context,
        params: LabParams,
        notificationId: Int,
        extra: ExtraStyle = ExtraStyle.None,
        actionLabels: List<String>? = null,
        logId: String = "form",
    ): PostStatus {
        val status = deliver(context, params, notificationId, extra, actionLabels, logId, chronoAnchor = 0L)
        ResultsLog.record(context, logId, params, extra, status.promoted)
        if (status.error == null) {
            LabAnimator.onPosted(context, params, notificationId, extra, actionLabels, logId)
        }
        return status
    }

    /** Re-posts an in-memory animation frame. Same id, no results row, no new animation job. */
    fun repost(
        context: Context,
        params: LabParams,
        notificationId: Int,
        extra: ExtraStyle,
        actionLabels: List<String>?,
        logId: String,
        chronoAnchor: Long,
    ): PostStatus = deliver(context, params, notificationId, extra, actionLabels, logId, chronoAnchor)

    private fun deliver(
        context: Context,
        params: LabParams,
        notificationId: Int,
        extra: ExtraStyle,
        actionLabels: List<String>?,
        logId: String,
        chronoAnchor: Long,
    ): PostStatus {
        val manager = context.getSystemService(NotificationManager::class.java)
        return try {
            ensureChannel(manager)
            manager.notify(notificationId, build(context, params, extra, actionLabels, chronoAnchor))
            val active = manager.activeNotifications.firstOrNull { it.id == notificationId }
            val promoted = active?.let { status ->
                (status.notification.flags and Notification.FLAG_PROMOTED_ONGOING) != 0
            }
            logPost(logId, params, promoted)
            PostStatus(promoted = promoted, error = null)
        } catch (error: Throwable) {
            logPost(logId, params, null)
            PostStatus(promoted = null, error = error.message ?: error.javaClass.simpleName)
        }
    }

    fun notificationIdFor(scenarioId: String): Int {
        val raw = scenarioId.hashCode() and 0x7fffffff
        return when (raw) {
            0, NOTIFICATION_ID -> NOTIFICATION_ID + 1
            else -> raw
        }
    }

    /** A new form id that is not the shared update-existing id. */
    fun newCopyId(): Int {
        while (true) {
            val n = copySeq.incrementAndGet()
            val raw = "form-copy-$n".hashCode() and 0x7fffffff
            if (raw != 0 && raw != NOTIFICATION_ID) return raw
        }
    }

    fun activeItems(context: Context): List<ActiveItem> {
        val manager = context.getSystemService(NotificationManager::class.java)
        return manager.activeNotifications.map { status ->
            val known = LabAnimator.tracked(status.id)
            ActiveItem(
                notificationId = status.id,
                label = known?.logId ?: status.id.toString(),
                template = known?.params?.kind?.name ?: "—",
                promoted = (status.notification.flags and Notification.FLAG_PROMOTED_ONGOING) != 0,
                canUpdate = known != null,
            )
        }.sortedBy { it.notificationId }
    }

    fun updateActive(context: Context, notificationId: Int): PostStatus? {
        val known = LabAnimator.tracked(notificationId) ?: return null
        return post(
            context,
            known.params,
            notificationId,
            known.extra,
            known.actionLabels,
            known.logId,
        )
    }

    fun cancel(context: Context, notificationId: Int) {
        LabAnimator.forget(notificationId)
        context.getSystemService(NotificationManager::class.java).cancel(notificationId)
    }

    fun cancelAll(context: Context) {
        LabAnimator.stopAll()
        context.getSystemService(NotificationManager::class.java).cancelAll()
    }

    fun canPostPromoted(context: Context): Boolean {
        return context.getSystemService(NotificationManager::class.java).canPostPromotedNotifications()
    }

    fun build(
        context: Context,
        params: LabParams,
        extra: ExtraStyle = ExtraStyle.None,
        actionLabels: List<String>? = null,
        chronoAnchor: Long = 0L,
    ): Notification {
        val builder = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat)
            .setContentTitle(titled(params.title, params.role))
            .setContentText(params.text)
            .setOngoing(params.ongoing)
            .setRequestPromotedOngoing(params.requestPromotedOngoing)
            .setOnlyAlertOnce(true)
            .setColor(params.color)
            .setContentIntent(openApp(context, 1))
        if (params.subText.isNotEmpty()) {
            builder.setSubText(params.subText)
        }
        if (params.largeIcon) {
            builder.setLargeIcon(Icon.createWithResource(context, R.drawable.photo_car))
        }
        if (params.shortCriticalText.isNotEmpty()) {
            builder.setShortCriticalText(params.shortCriticalText)
        }
        applyChronometer(builder, params.chronometer, chronoAnchor)
        repeat(params.actionCount.coerceIn(0, 3)) { index ->
            val label = actionLabels?.getOrNull(index) ?: "Action ${index + 1}"
            builder.addAction(action(context, index, label))
        }
        when (params) {
            is LabParams.Standard -> Unit
            is LabParams.BigText -> {
                val style = Notification.BigTextStyle()
                    .bigText(params.bigText.ifEmpty { params.text.ifEmpty { params.title } })
                if (params.bigContentTitle.isNotEmpty()) style.setBigContentTitle(params.bigContentTitle)
                if (params.summaryText.isNotEmpty()) style.setSummaryText(params.summaryText)
                builder.setStyle(style)
            }
            is LabParams.Call -> {
                builder.setCategory(Notification.CATEGORY_CALL)
                builder.setStyle(callStyle(context, params))
            }
            is LabParams.Progress -> {
                builder.setCategory(Notification.CATEGORY_PROGRESS)
                builder.setStyle(progressStyle(context, params))
            }
            is LabParams.Metric -> builder.setStyle(metricStyle(params))
        }
        when (extra) {
            ExtraStyle.None -> Unit
            ExtraStyle.BigPicture -> builder.setStyle(bigPicture(params))
            ExtraStyle.Media -> builder.setStyle(Notification.MediaStyle())
            ExtraStyle.Messaging -> builder.setStyle(messaging(params))
            ExtraStyle.CustomView -> {
                val views = RemoteViews(context.packageName, R.layout.notification_custom)
                views.setTextViewText(R.id.custom_title, params.title.ifEmpty { "Custom view" })
                builder.setCustomContentView(views)
                builder.setCustomBigContentView(views)
            }
            ExtraStyle.GroupSummary -> builder.setGroup("lab-must-not").setGroupSummary(true)
        }
        return builder.build()
    }

    private fun ensureChannel(manager: NotificationManager) {
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Live updates",
            NotificationManager.IMPORTANCE_HIGH,
        )
        channel.lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        channel.setSound(null, null)
        channel.enableVibration(false)
        manager.createNotificationChannel(channel)
    }

    private fun applyChronometer(builder: Notification.Builder, mode: ChronometerMode, anchor: Long) {
        val now = if (anchor > 0L) anchor else System.currentTimeMillis()
        when (mode) {
            ChronometerMode.Off -> builder.setShowWhen(false)
            ChronometerMode.CountUp -> builder
                .setWhen(now - 5 * 60_000L)
                .setShowWhen(true)
                .setUsesChronometer(true)
                .setChronometerCountDown(false)
            ChronometerMode.CountDown -> builder
                .setWhen(now + 15 * 60_000L)
                .setShowWhen(true)
                .setUsesChronometer(true)
                .setChronometerCountDown(true)
        }
    }

    private fun action(context: Context, index: Int, label: String): Notification.Action {
        val icon = Icon.createWithResource(context, R.drawable.ic_stat)
        return Notification.Action.Builder(icon, label, openApp(context, 10 + index))
            .build()
    }

    private fun openApp(context: Context, requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java)
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun callStyle(context: Context, params: LabParams): Notification.CallStyle {
        val name = params.title.ifBlank { "Caller" }
        val person = android.app.Person.Builder().setName(name).apply {
            if (params.callerAvatar) setIcon(Icon.createWithResource(context, R.drawable.photo_person))
        }.build()
        val answer = openApp(context, 31)
        val decline = openApp(context, 32)
        val hangUp = openApp(context, 30)
        val style = when (params.callType) {
            "incoming" -> Notification.CallStyle.forIncomingCall(person, decline, answer)
            "screening" -> Notification.CallStyle.forScreeningCall(person, hangUp, answer)
            else -> Notification.CallStyle.forOngoingCall(person, hangUp)
        }
        if (params.verificationText.isNotEmpty()) style.setVerificationText(params.verificationText)
        return style
    }

    private fun progressStyle(context: Context, params: LabParams): Notification.ProgressStyle {
        val style = Notification.ProgressStyle()
            .setProgress(params.progress.coerceAtLeast(0))
            .setProgressIndeterminate(params.indeterminate)
            .setStyledByProgress(params.styledByProgress)
        val icon = Icon.createWithResource(context, R.drawable.ic_stat)
        if (params.trackerIcon) {
            style.setProgressTrackerIcon(Icon.createWithResource(context, R.drawable.ic_tracker_car))
        }
        if (params.startIcon) style.setProgressStartIcon(icon)
        if (params.endIcon) style.setProgressEndIcon(icon)
        val semantic = semantic(params.role)
        val segments = params.segments.ifEmpty { listOf(com.tronx.liveupdatelab.model.SegmentSpec(length = 100, color = 0)) }
        for (segment in segments) {
            val built = Notification.ProgressStyle.Segment(segment.length.coerceAtLeast(1))
            if (segment.color != 0) {
                built.setColor(segment.color)
            } else if (semantic != null) {
                built.setSemanticStyle(semantic)
            }
            style.addProgressSegment(built)
        }
        for (point in params.points) {
            val built = Notification.ProgressStyle.Point(point.position.coerceAtLeast(1))
            if (point.color != 0) {
                built.setColor(point.color)
            } else if (semantic != null) {
                built.setSemanticStyle(semantic)
            }
            style.addProgressPoint(built)
        }
        return style
    }

    private fun metricStyle(params: LabParams): Notification.MetricStyle {
        val style = Notification.MetricStyle()
        val semantic = semantic(params.role)
        val metrics = params.metrics.ifEmpty {
            listOf(
                com.tronx.liveupdatelab.model.MetricSpec(
                    label = params.title.ifBlank { "Value" },
                    value = params.text.ifBlank { "0" },
                    critical = true,
                ),
            )
        }.take(3)
        metrics.forEach { metric ->
            val value = Notification.Metric.FixedText(metric.value.ifEmpty { "0" }, metric.unit.ifBlank { null })
            val label = metric.label.ifBlank { "Value" }
            val metricRole = semantic(metric.role) ?: semantic
            val built = if (metricRole != null) {
                Notification.Metric(value, label, metricRole)
            } else {
                Notification.Metric(value, label)
            }
            style.addMetric(built)
        }
        val critical = metrics.indexOfFirst { it.critical }
        style.setCriticalMetric(
            if (critical >= 0) critical else Notification.MetricStyle.METRIC_INDEX_NONE,
        )
        return style
    }

    private fun titled(text: String, role: String): CharSequence {
        val style = semantic(role) ?: return text
        if (text.isEmpty()) return text
        val spanned = android.text.SpannableString(text)
        spanned.setSpan(
            Notification.createSemanticStyleAnnotation(style),
            0,
            text.length,
            android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
        )
        return spanned
    }

    private fun semantic(role: String): Int? = when (role.lowercase()) {
        "info" -> Notification.SEMANTIC_STYLE_INFO
        "safe" -> Notification.SEMANTIC_STYLE_SAFE
        "caution" -> Notification.SEMANTIC_STYLE_CAUTION
        "danger" -> Notification.SEMANTIC_STYLE_DANGER
        else -> null
    }

    private fun logPost(logId: String, params: LabParams, promoted: Boolean?) {
        val paramsJson = runCatching { PresetJson.encodeParams(params) }.getOrDefault("{}")
        val promotedJson = promoted?.toString() ?: "null"
        android.util.Log.i(
            "LULab",
            "{\"id\":${quote(logId)},\"template\":${quote(params.kind.name)},\"params\":$paramsJson,\"promoted\":$promotedJson}",
        )
    }

    private fun quote(value: String): String = buildString {
        append('"')
        value.forEach { char ->
            when (char) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                else -> append(char)
            }
        }
        append('"')
    }

    private fun bigPicture(params: LabParams): Notification.BigPictureStyle {
        val bitmap = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(if (params.color != 0) params.color else android.graphics.Color.BLUE)
        return Notification.BigPictureStyle().bigPicture(bitmap)
    }

    private fun messaging(params: LabParams): Notification.MessagingStyle {
        val user = android.app.Person.Builder().setName("Me").build()
        val sender = android.app.Person.Builder().setName(params.title.ifBlank { "Alex" }).build()
        return Notification.MessagingStyle(user)
            .addMessage(params.text.ifEmpty { "Hello" }, System.currentTimeMillis(), sender)
    }
}
