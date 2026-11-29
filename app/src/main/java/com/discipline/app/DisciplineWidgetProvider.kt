package com.discipline.app

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.view.View
import android.widget.RemoteViews
import org.json.JSONArray
import org.json.JSONObject

class DisciplineWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        updateAll(context, appWidgetManager, appWidgetIds)
    }

    companion object {
        private fun difficultyColor(diff: String): Int {
            return when (diff) {
                "hard" -> Color.parseColor("#fb7185")
                "medium" -> Color.parseColor("#fbbf24")
                else -> Color.parseColor("#34d399")
            }
        }

        fun updateAll(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
            val prefs = context.getSharedPreferences("discipline_widget_prefs", Context.MODE_PRIVATE)
            val rawJson = prefs.getString("widget_json", null)

            var headerTitle = "Дисциплина"
            var statsLine = "И:0  Д:0  С:0"
            var tasksHeader = "ЗАДАЧИ"
            var tasksEmptyText = "Нажмите, чтобы открыть задачи"
            var tasksArr: JSONArray? = null
            var habitsHeader = "ПРИВЫЧКИ"
            var habitsBody = "Нажмите, чтобы отметить привычки"

            if (rawJson != null) {
                try {
                    val obj = JSONObject(rawJson)
                    val name = obj.optString("name", "Дисциплина")
                    headerTitle = if (name.isNotBlank()) name else "Дисциплина"

                    val stats = obj.optJSONObject("stats")
                    if (stats != null) {
                        val i = stats.optInt("intellect", 0)
                        val d = stats.optInt("discipline", 0)
                        val s = stats.optInt("sport", 0)
                        statsLine = "И:$i  Д:$d  С:$s"
                    }

                    val tDone = obj.optInt("tasksDone", 0)
                    val tTotal = obj.optInt("tasksTotal", 0)
                    tasksHeader = "ЗАДАЧИ ($tDone/$tTotal)"
                    tasksArr = obj.optJSONArray("activeTasks")
                    if (tasksArr == null || tasksArr.length() == 0) {
                        tasksEmptyText = "Все задачи выполнены"
                    }

                    val hDone = obj.optInt("habitsDone", 0)
                    val hTotal = obj.optInt("habitsTotal", 0)
                    habitsHeader = "ПРИВЫЧКИ ($hDone/$hTotal)"

                    val habitsArr = obj.optJSONArray("habits")
                    if (habitsArr != null && habitsArr.length() > 0) {
                        val sb = StringBuilder()
                        for (idx in 0 until habitsArr.length()) {
                            val item = habitsArr.getJSONObject(idx)
                            if (idx > 0) sb.append("\n")
                            val mark = if (item.optBoolean("done", false)) "✓" else "○"
                            val streak = item.optInt("streak", 0)
                            sb.append("$mark ").append(item.optString("title"))
                              .append(" (${streak}д)")
                        }
                        habitsBody = sb.toString()
                    } else {
                        habitsBody = "Привычек пока нет"
                    }
                } catch (_: Exception) {}
            }

            val intent = Intent(context, MainActivity::class.java)
            val pendingIntent = PendingIntent.getActivity(
                context, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val rowIds = intArrayOf(R.id.widget_task_row_0, R.id.widget_task_row_1, R.id.widget_task_row_2, R.id.widget_task_row_3)
            val dotIds = intArrayOf(R.id.widget_task_dot_0, R.id.widget_task_dot_1, R.id.widget_task_dot_2, R.id.widget_task_dot_3)
            val textIds = intArrayOf(R.id.widget_task_text_0, R.id.widget_task_text_1, R.id.widget_task_text_2, R.id.widget_task_text_3)

            for (appWidgetId in appWidgetIds) {
                val views = RemoteViews(context.packageName, R.layout.widget_discipline)
                views.setTextViewText(R.id.widget_header_title, headerTitle)
                views.setTextViewText(R.id.widget_stats_line, statsLine)
                views.setTextViewText(R.id.widget_tasks_header, tasksHeader)
                views.setTextViewText(R.id.widget_habits_header, habitsHeader)
                views.setTextViewText(R.id.widget_habits_body, habitsBody)

                val count = tasksArr?.length() ?: 0
                if (count > 0) {
                    views.setViewVisibility(R.id.widget_tasks_empty, View.GONE)
                    for (idx in 0 until 4) {
                        if (idx < count) {
                            val item = tasksArr!!.getJSONObject(idx)
                            views.setViewVisibility(rowIds[idx], View.VISIBLE)
                            views.setTextColor(dotIds[idx], difficultyColor(item.optString("difficulty", "easy")))
                            views.setTextViewText(textIds[idx], item.optString("title"))
                        } else {
                            views.setViewVisibility(rowIds[idx], View.GONE)
                        }
                    }
                } else {
                    views.setViewVisibility(R.id.widget_tasks_empty, View.VISIBLE)
                    views.setTextViewText(R.id.widget_tasks_empty, tasksEmptyText)
                    for (idx in 0 until 4) {
                        views.setViewVisibility(rowIds[idx], View.GONE)
                    }
                }

                views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)
                manager.updateAppWidget(appWidgetId, views)
            }
        }
    }
}
