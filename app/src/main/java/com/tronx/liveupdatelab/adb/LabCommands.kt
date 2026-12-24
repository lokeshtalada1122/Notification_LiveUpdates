package com.tronx.liveupdatelab.adb

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import com.tronx.liveupdatelab.LabApp
import com.tronx.liveupdatelab.data.paramsOrNull
import com.tronx.liveupdatelab.gen.GenMode
import com.tronx.liveupdatelab.gen.ScenarioCatalog
import com.tronx.liveupdatelab.model.ExtrasMapper
import com.tronx.liveupdatelab.model.LabParams
import com.tronx.liveupdatelab.model.Scenario
import com.tronx.liveupdatelab.model.TemplateKind
import com.tronx.liveupdatelab.notify.LabAnimator
import com.tronx.liveupdatelab.notify.NotificationFactory
import kotlinx.coroutines.runBlocking

object LabCommands {
    const val ACTION_POST = "com.tronx.liveupdatelab.POST"
    const val ACTION_RUN = "com.tronx.liveupdatelab.RUN"
    const val ACTION_CANCEL_ALL = "com.tronx.liveupdatelab.CANCEL_ALL"
    const val ACTION_ANIMATE = "com.tronx.liveupdatelab.ANIMATE"

    private val commandKeys = setOf("id", "ids", "preset", "mode", "template", "on")

    fun handle(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val extras = intent.extras
        when (action) {
            ACTION_CANCEL_ALL -> NotificationFactory.cancelAll(context)
            ACTION_POST -> post(context, extras)
            ACTION_RUN -> run(context, extras)
            ACTION_ANIMATE -> animate(context, extras)
            else -> Log.i(TAG, "ignored action $action")
        }
    }

    private fun post(context: Context, extras: Bundle?) {
        val many = extras?.getString("ids").orEmpty()
            .split(',')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        if (many.isNotEmpty()) {
            var posted = 0
            for (key in many) {
                val found = findScenario(key)?.let { Found(it.params, it.id, it.extra, it.actionLabels) }
                    ?: loadPreset(context, key)
                if (found == null) {
                    Log.i(TAG, "nothing to post id=$key")
                    continue
                }
                postFound(context, extras, found)
                posted++
            }
            if (posted == 0) Log.i(TAG, "nothing to post ids=${many.joinToString(",")}")
            return
        }
        val id = extras?.getString("id")
        val preset = extras?.getString("preset")
        val base = when {
            !id.isNullOrBlank() -> findScenario(id)?.let { Found(it.params, it.id, it.extra, it.actionLabels) }
            !preset.isNullOrBlank() -> loadPreset(context, preset)
            else -> null
        }
        if (base == null) {
            Log.i(TAG, "nothing to post id=$id preset=$preset")
            return
        }
        postFound(context, extras, base)
    }

    private fun postFound(context: Context, extras: Bundle?, base: Found) {
        val mapped = ExtrasMapper.apply(base.params, scalarExtras(extras))
        mapped.ignored.forEach { key -> Log.i(TAG, "ignored extra $key") }
        NotificationFactory.post(
            context,
            mapped.params,
            NotificationFactory.notificationIdFor(base.logId),
            base.extra,
            base.actionLabels,
            base.logId,
        )
    }

    private fun run(context: Context, extras: Bundle?) {
        val mode = parseMode(extras?.getString("mode").orEmpty())
        val template = parseTemplate(extras?.getString("template").orEmpty())
        if (mode == null || template == null) {
            Log.i(TAG, "ignored run mode=${extras?.getString("mode")} template=${extras?.getString("template")}")
            return
        }
        val scenarios = ScenarioCatalog.list(template, mode)
        Log.i(TAG, "run ${template.name} ${mode.name} count=${scenarios.size}")
        for (scenario in scenarios) {
            NotificationFactory.post(
                context,
                scenario.params,
                NotificationFactory.notificationIdFor(scenario.id),
                scenario.extra,
                scenario.actionLabels,
                scenario.id,
            )
        }
    }

    private fun animate(context: Context, extras: Bundle?) {
        val id = extras?.getString("id").orEmpty()
        if (id.isBlank()) {
            Log.i(TAG, "animate missing id")
            return
        }
        val on = extras?.getBoolean("on") == true
        if (!on) {
            Log.i(TAG, if (LabAnimator.stop(id)) "animate off $id" else "animate off, nothing for $id")
            return
        }
        if (LabAnimator.find(id) == null) {
            val found = findScenario(id)?.let { Found(it.params, it.id, it.extra, it.actionLabels) }
                ?: loadPreset(context, id)
            if (found == null) {
                Log.i(TAG, "animate unknown id $id")
                return
            }
            NotificationFactory.post(
                context,
                found.params,
                NotificationFactory.notificationIdFor(found.logId),
                found.extra,
                found.actionLabels,
                found.logId,
            )
        }
        Log.i(TAG, if (LabAnimator.play(context, id)) "animate on $id" else "animate on failed $id")
    }

    private fun findScenario(id: String): Scenario? {
        for (template in TemplateKind.entries) {
            for (mode in GenMode.entries) {
                ScenarioCatalog.list(template, mode).find { it.id == id }?.let { return it }
            }
        }
        return ScenarioCatalog.mustNot().find { it.id == id }
    }

    private fun loadPreset(context: Context, name: String): Found? {
        val app = context.applicationContext as? LabApp ?: return null
        val entity = runBlocking { app.database.presets().byName(name) } ?: return null
        val params = entity.paramsOrNull() ?: return null
        return Found(params, name, com.tronx.liveupdatelab.model.ExtraStyle.None, null)
    }

    @Suppress("DEPRECATION")
    private fun scalarExtras(extras: Bundle?): Map<String, Any?> {
        if (extras == null) return emptyMap()
        return extras.keySet()
            .filter { it !in commandKeys }
            .associateWith { key -> extras.get(key) }
    }

    private fun parseMode(raw: String): GenMode? = when (raw.trim().lowercase()) {
        "each" -> GenMode.Each
        "pairwise" -> GenMode.Pairwise
        "edge" -> GenMode.Edge
        else -> null
    }

    private fun parseTemplate(raw: String): TemplateKind? {
        val key = raw.trim()
        return TemplateKind.entries.find { it.name.equals(key, ignoreCase = true) }
            ?: TemplateKind.entries.find { ScenarioCatalog.prefix(it).equals(key, ignoreCase = true) }
    }

    private data class Found(
        val params: LabParams,
        val logId: String,
        val extra: com.tronx.liveupdatelab.model.ExtraStyle,
        val actionLabels: List<String>?,
    )

    private const val TAG = "LULab"
}
