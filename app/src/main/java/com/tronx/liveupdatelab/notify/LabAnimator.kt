package com.tronx.liveupdatelab.notify

import android.content.Context
import com.tronx.liveupdatelab.model.AnimateMath
import com.tronx.liveupdatelab.model.ChronometerMode
import com.tronx.liveupdatelab.model.ExtraStyle
import com.tronx.liveupdatelab.model.LabParams
import com.tronx.liveupdatelab.model.TemplateKind
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
/**
 * In-process notification updates. Jobs die with the process; [stopAll] runs from Cancel all.
 * A custom [com.tronx.liveupdatelab.model.AnimateSpec] uses its own interval and fields.
 * Otherwise the global schedule steps progress every 2s, keeps a countdown, and raises metric readings every 3s.
 */
object LabAnimator {
    private const val TICK_MS = 1_000L
    private const val PROGRESS_MS = 2_000L
    private const val METRIC_MS = 3_000L
    private const val GLOBAL_STEP = 10

    data class Tracked(
        val params: LabParams,
        val notificationId: Int,
        val extra: ExtraStyle,
        val actionLabels: List<String>?,
        val logId: String,
        val textBase: String,
        val chronoAnchor: Long,
        val tick: Int = 0,
    )

    private data class Running(val job: Job, val custom: Boolean)

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val posted = ConcurrentHashMap<Int, Tracked>()
    private val jobs = ConcurrentHashMap<Int, Running>()
    private val stopped = ConcurrentHashMap.newKeySet<Int>()
    private val life = AtomicInteger(0)

    val globalOn = MutableStateFlow(false)
    private val runningIds = MutableStateFlow<Set<Int>>(emptySet())
    val animating: StateFlow<Set<Int>> = runningIds

    private fun publishRunning() {
        runningIds.value = jobs.keys.toSet()
    }

    fun onPosted(
        context: Context,
        params: LabParams,
        notificationId: Int,
        extra: ExtraStyle,
        actionLabels: List<String>?,
        logId: String,
    ) {
        val app = context.applicationContext
        val previous = posted[notificationId]
        val tracked = Tracked(
            params = params,
            notificationId = notificationId,
            extra = extra,
            actionLabels = actionLabels,
            logId = logId,
            textBase = params.text,
            chronoAnchor = previous?.chronoAnchor ?: System.currentTimeMillis(),
        )
        posted[notificationId] = tracked
        lastContext = app
        stopped.remove(notificationId)
        when {
            params.animate.enabled -> start(app, tracked, custom = true)
            globalOn.value -> start(app, tracked, custom = false)
            else -> {
                jobs.remove(notificationId)?.job?.cancel()
                publishRunning()
            }
        }
    }

    fun setGlobal(context: Context, on: Boolean) {
        lastContext = context.applicationContext
        globalOn.value = on
        if (!on) {
            jobs.entries.toList().forEach { (id, running) ->
                if (!running.custom) {
                    running.job.cancel()
                    jobs.remove(id)
                }
            }
            publishRunning()
            return
        }
        stopped.clear()
        val app = context.applicationContext
        posted.values.forEach { tracked ->
            if (jobs[tracked.notificationId]?.custom == true) return@forEach
            start(app, tracked, custom = tracked.params.animate.enabled)
        }
        publishRunning()
    }

    fun play(context: Context, logId: String): Boolean {
        val tracked = find(logId) ?: return false
        stopped.remove(tracked.notificationId)
        start(context.applicationContext, tracked, custom = tracked.params.animate.enabled)
        return true
    }

    fun stop(logId: String): Boolean {
        val tracked = find(logId) ?: return false
        stopped.add(tracked.notificationId)
        jobs.remove(tracked.notificationId)?.job?.cancel()
        publishRunning()
        return true
    }

    fun setCardAnimating(context: Context, notificationId: Int, on: Boolean) {
        val tracked = posted[notificationId] ?: return
        if (!on) {
            stopped.add(notificationId)
            jobs.remove(notificationId)?.job?.cancel()
            publishRunning()
            return
        }
        stopped.remove(notificationId)
        start(context.applicationContext, tracked, custom = tracked.params.animate.enabled)
    }

    fun stopAll() {
        life.incrementAndGet()
        globalOn.value = false
        jobs.values.forEach { it.job.cancel() }
        jobs.clear()
        posted.clear()
        stopped.clear()
        lastContext = null
        publishRunning()
    }

    fun find(logId: String): Tracked? = posted.values.find { it.logId == logId }

    fun tracked(notificationId: Int): Tracked? = posted[notificationId]

    /** Stops animation for one id and drops its stored params. Does not cancel the notification. */
    fun forget(notificationId: Int) {
        stopped.add(notificationId)
        jobs.remove(notificationId)?.job?.cancel()
        posted.remove(notificationId)
        publishRunning()
    }

    private var lastContext: Context? = null

    private fun start(context: Context, tracked: Tracked, custom: Boolean) {
        lastContext = context.applicationContext
        val id = tracked.notificationId
        val lifeAtStart = life.get()
        jobs.remove(id)?.job?.cancel()
        val app = context.applicationContext
        val job = scope.launch {
            val mine = this.coroutineContext[Job]
            var current = posted[id] ?: tracked
            var elapsed = 0L
            val interval = current.params.animate.intervalMs.coerceAtLeast(500L)
            while (isActive && life.get() == lifeAtStart) {
                delay(if (custom) interval else TICK_MS)
                if (life.get() != lifeAtStart || jobs[id]?.job !== mine) return@launch
                if (custom) {
                    current = advanceCustom(current)
                    posted[id] = current
                    NotificationFactory.repost(
                        app, current.params, id, current.extra, current.actionLabels, current.logId, current.chronoAnchor,
                    )
                } else {
                    elapsed += TICK_MS
                    val progressTick = elapsed % PROGRESS_MS == 0L
                    val metricTick = elapsed % METRIC_MS == 0L
                    if (!progressTick && !metricTick) continue
                    current = advanceGlobal(current, progressTick, metricTick)
                    posted[id] = current
                    NotificationFactory.repost(
                        app, current.params, id, current.extra, current.actionLabels, current.logId, current.chronoAnchor,
                    )
                }
            }
        }
        jobs[id] = Running(job, custom && tracked.params.animate.enabled)
        publishRunning()
    }

    private fun advanceGlobal(tracked: Tracked, progressTick: Boolean, metricTick: Boolean): Tracked {
        var params = tracked.params
        if (progressTick) {
            if (params.kind == TemplateKind.Progress) {
                params = params.edited(progress = AnimateMath.nextProgress(params.progress, GLOBAL_STEP))
            }
            params = params.edited(chronometer = ChronometerMode.CountDown)
        }
        if (metricTick && params.kind == TemplateKind.Metric) {
            params = params.edited(
                metrics = AnimateMath.stepMetrics(params.metrics, params.title, params.text),
            )
        }
        return tracked.copy(params = params)
    }

    private fun advanceCustom(tracked: Tracked): Tracked {
        val spec = tracked.params.animate
        val tick = tracked.tick + 1
        var params = tracked.params
        if (spec.progress) {
            params = params.edited(progress = AnimateMath.nextProgress(params.progress, spec.step))
        }
        if (spec.chronometer) {
            params = params.edited(chronometer = ChronometerMode.CountDown)
        }
        if (spec.metrics) {
            params = params.edited(
                metrics = AnimateMath.stepMetrics(params.metrics, params.title, params.text),
            )
        }
        if (spec.text) {
            params = params.edited(text = AnimateMath.nextText(tracked.textBase, tick))
        }
        return tracked.copy(params = params, tick = tick)
    }
}
