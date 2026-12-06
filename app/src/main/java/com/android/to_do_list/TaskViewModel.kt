package com.android.to_do_list

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.util.UUID

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class TaskViewModel(application: Application) : AndroidViewModel(application) {

    // SharedPreferences gives this app a private place to store its small task list.
    private val preferences =
        application.getSharedPreferences("todo_list", Context.MODE_PRIVATE)

    private val tasks = loadTasks()

    fun tasksForDate(scheduledDate: String): List<Task> {
        return tasks.filter { it.getScheduledDate() == scheduledDate }
    }



    //-----------Use to add task-----------
    fun addTask(title: String, scheduledDate: String, notes: String = ""): Boolean {
        val trimmedTitle = title.trim()

        // <-----USED FOR PREVENTING CHOOSE THE PREVIOUS DATE TO SAVE OR ADD TASK----

       val today = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date())
        if (trimmedTitle.isEmpty() || scheduledDate < today) return false

        tasks.add(
            Task(
                UUID.randomUUID().toString(),
                trimmedTitle,
                notes.trim(),
                scheduledDate,
                false
            )
        )
        saveTasks()
        return true
    }

    //-----------Update or edit the saved task-----------
    fun updateTask(id: String, title: String, notes: String): Boolean {
        val trimmedTitle = title.trim()
        if (trimmedTitle.isEmpty()) return false

        val index = tasks.indexOfFirst { it.getId() == id }
        if (index == -1) return false

        val currentTask = tasks[index]
        tasks[index] = Task(
            currentTask.getId(),
            trimmedTitle,
            notes.trim(),
            currentTask.getScheduledDate(),
            currentTask.isCompleted()
        )
        saveTasks()
        return true
    }

//---------delete the saved task button-----------
    fun deleteTask(id: String): Boolean {
        val removed = tasks.removeAll { it.getId() == id }
        if (removed) saveTasks()
        return removed
    }

    fun canCompleteTaskOn(scheduledDate: String): Boolean {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date())
        return scheduledDate <= today
    }


    fun setTaskCompleted(id: String, completed: Boolean) {
        val index = tasks.indexOfFirst { it.getId() == id }
        if (index == -1) return

        val currentTask = tasks[index]
        if (completed && !canCompleteTaskOn(currentTask.getScheduledDate())) return

        // Keep the task's ID, details, and date when its status changes.
        tasks[index] = Task(
            currentTask.getId(),
            currentTask.getTitle(),
            currentTask.getNotes(),
            currentTask.getScheduledDate(),
            completed
        )
        saveTasks()
    }
    private fun loadTasks(): MutableList<Task> {
        val savedText = preferences.getString("tasks", null) ?: return mutableListOf()

        val savedTasks = try {
            JSONArray(savedText)
        } catch (error: JSONException) {
            return mutableListOf()
        }

        val restoredTasks = mutableListOf<Task>()
        for (index in 0 until savedTasks.length()) {
            val item = savedTasks.optJSONObject(index) ?: continue
            val id = item.optString("id")
            val title = item.optString("title")
            val date = item.optString("scheduledDate")
            if (id.isBlank() || title.isBlank() || date.isBlank()) continue

            restoredTasks.add(
                Task(id, title, item.optString("notes"), date, item.optBoolean("completed"))
            )
        }
        return restoredTasks
    }

    private fun saveTasks() {
        // Turn each Task into a JSON object so it can be stored as text.
        val savedTasks = JSONArray()
        for (task in tasks) {
            savedTasks.put(
                JSONObject()
                    .put("id", task.getId())
                    .put("title", task.getTitle())
                    .put("notes", task.getNotes())
                    .put("scheduledDate", task.getScheduledDate())
                    .put("completed", task.isCompleted())
            )
        }
        preferences.edit().putString("tasks", savedTasks.toString()).apply()
    }

//----------RollOverHelper class related functions which reuse existing tasks list and saveTasks() method-----


    // 1. Check if we should show the Morning Roll-Over prompt right now

    fun shouldShowRollOverPrompt(): Boolean {
        return RollOverHelper.findOverdueTasks(tasks).isNotEmpty()
    }

    // 2. Get the list of unfinished tasks from previous dates
    fun getOverdueTasks(): List<Task> {
        return RollOverHelper.findOverdueTasks(tasks)
    }

    // 3. Move all overdue tasks to Today and save
    fun rollOverAllTasksToToday(): Int {
        val today = RollOverHelper.getTodayString()
        var movedCount = 0

        for (index in tasks.indices) {
            val currentTask = tasks[index]
            if (!currentTask.isCompleted() && currentTask.getScheduledDate() < today) {
                tasks[index] = Task(
                    currentTask.getId(),
                    currentTask.getTitle(),
                    currentTask.getNotes(),
                    today, // Updated to Today -> automatically unlocks completion!
                    false
                )
                movedCount++
            }
        }

        if (movedCount > 0) {
            saveTasks()
        }
        return movedCount
    }

    //--Method for use the calculateCurrentStreak method of RollOverHelper class
    fun getCurrentStreak(): Int {
        return RollOverHelper.calculateCurrentStreak(tasks)
    }

    // 4. Remember dismissal for today so the user isn't bothered repeatedly
    fun dismissRollOverForToday() {
        val today = RollOverHelper.getTodayString()
        preferences.edit().putString("last_rollover_dismissed", today).apply()
    }

}