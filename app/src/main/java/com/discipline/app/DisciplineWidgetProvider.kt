package com.discipline.app

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import org.json.JSONObject

class DisciplineWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        updateAll(context, appWidgetManager, appWidgetIds)
    }

    companion object {
        fun updateAll(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
            val prefs = context.getSharedPreferences("discipline_widget_prefs", Context.MODE_PRIVATE)
            val rawJson = prefs.getString("widget_json", null)

            var headerTitle = "Дисциплина"
            var statsLine = "И:0  Д:0  С:0"
            var tasksHeader = "ЗАДАЧИ"
            var tasksBody = "Нажмите, чтобы открыть задачи"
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

                    val tasksArr = obj.optJSONArray("activeTasks")
                    if (tasksArr != null && tasksArr.length() > 0) {
                        val sb = StringBuilder()
                        for (idx in 0 until tasksArr.length()) {
                            val item = tasksArr.getJSONObject(idx)
                            if (idx > 0) sb.append("\n")
                            sb.append("• ").append(item.optString("title"))
                              .append(" [").append(item.optString("diff")).append("]")
                        }
                        tasksBody = sb.toString()
                    } else {
                        tasksBody = "Все задачи выполнены"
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

            for (appWidgetId in appWidgetIds) {
                val views = RemoteViews(context.packageName, R.layout.widget_discipline)
                views.setTextViewText(R.id.widget_header_title, headerTitle)
                views.setTextViewText(R.id.widget_stats_line, statsLine)
                views.setTextViewText(R.id.widget_tasks_header, tasksHeader)
                views.setTextViewText(R.id.widget_tasks_body, tasksBody)
                views.setTextViewText(R.id.widget_habits_header, habitsHeader)
                views.setTextViewText(R.id.widget_habits_body, habitsBody)
                views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)
                manager.updateAppWidget(appWidgetId, views)
            }
        }
    }
}
