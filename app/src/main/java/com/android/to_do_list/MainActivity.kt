package com.android.to_do_list

import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.progressindicator.LinearProgressIndicator
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

import com.google.android.material.checkbox.MaterialCheckBox
import com.google.android.material.button.MaterialButton

import android.app.DatePickerDialog
import java.util.Calendar

import android.content.res.ColorStateList
import android.graphics.Color
class MainActivity : AppCompatActivity() {

    private val taskViewModel: TaskViewModel by viewModels()

    private val finishWelcome = Runnable {
        showHomePage()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) !=
                android.content.pm.PackageManager.PERMISSION_GRANTED
            ) {
                requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 101)
            }
        }

    }

    override fun onStart() {
        super.onStart()
        // Replay the branded welcome when the app comes into view.
        setContentView(R.layout.activity_welcome)
        window.decorView.postDelayed(finishWelcome, 1_800L)
    }

    override fun onStop() {
        // Cancel the pending switch if the user leaves during the welcome.
        window.decorView.removeCallbacks(finishWelcome)
        super.onStop()
    }

    private fun showHomePage() {
        setContentView(R.layout.activity_main)
        showSelectedDay(Date())

        // Keep the page clear of Android's status bar and navigation area.
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(
                systemBars.left,
                systemBars.top,
                systemBars.right,
                systemBars.bottom
            )
            insets
        }

    // Wait until activity_main is fully attached before sliding up the BottomSheet
        window.decorView.post {
            if (!isFinishing && taskViewModel.shouldShowRollOverPrompt()) {
                showMorningRollOverSheet()
            }
        }


    }


    private fun attachQuickDayArrows(dateTextView: TextView) {
        // Prevent adding duplicate arrows when showSelectedDay runs again
        if (findViewById<View>(R.id.prev_day_arrow) != null) return

        val parent = dateTextView.parent as? android.view.ViewGroup ?: return
        val index = parent.indexOfChild(dateTextView)
        val density = resources.displayMetrics.density

        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = dateTextView.layoutParams
        }

        val prevArrow = com.google.android.material.button.MaterialButton(
            this,
            null,
            com.google.android.material.R.attr.materialButtonOutlinedStyle
        ).apply {
            id = R.id.prev_day_arrow
            text = "<"
            minWidth = (44 * density).toInt()
            minHeight = (40 * density).toInt()
            setPadding(0, 0, 0, 0)
            contentDescription = "Previous day"
        }

        val nextArrow = com.google.android.material.button.MaterialButton(
            this,
            null,
            com.google.android.material.R.attr.materialButtonOutlinedStyle
        ).apply {
            id = R.id.next_day_arrow
            text = ">"
            minWidth = (44 * density).toInt()
            minHeight = (40 * density).toInt()
            setPadding(0, 0, 0, 0)
            contentDescription = "Next day"
        }

        val dateParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            marginStart = (12 * density).toInt()
            marginEnd = (12 * density).toInt()
        }

        parent.removeView(dateTextView)
        row.addView(prevArrow)
        row.addView(dateTextView, dateParams)
        row.addView(nextArrow)
        parent.addView(row, index)
    }

    //------------Date Selection For The tasks-----------
    private fun showSelectedDay(selectedDate: Date) {
        val keyFormat = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT)
        val dateKey = keyFormat.format(selectedDate)
        val todayKey = keyFormat.format(Date())
        val isToday = dateKey == todayKey
        val isPastDate = dateKey < todayKey

        val streak = taskViewModel.getCurrentStreak()
        // 1. CHANGED .text TO ?.text SO IT NEVER CRASHES
        findViewById<TextView>(R.id.day_heading)?.text = when {
            isToday && streak > 0 -> "Today  🔥 $streak-Day Streak"
            isToday -> "Today"
            isPastDate -> "Past History"
            else -> "Upcoming"
        }

        val dateTextView = findViewById<TextView>(R.id.today_date)
        val formattedDate = SimpleDateFormat("dd/MM/yyyy", Locale.ROOT).format(selectedDate)
        dateTextView?.text = if (isToday && streak > 0 && findViewById<View>(R.id.day_heading) == null) {
            "$formattedDate  🔥 $streak-Day Streak"
        } else {
            formattedDate
        }

        if (dateTextView != null) {
            attachQuickDayArrows(dateTextView)
        }

        findViewById<View>(R.id.prev_day_arrow)?.setOnClickListener {
            showSelectedDay(shiftDateByDays(selectedDate, -1))
        }
        findViewById<View>(R.id.next_day_arrow)?.setOnClickListener {
            showSelectedDay(shiftDateByDays(selectedDate, 1))
        }

        findViewById<View>(R.id.choose_date_button)?.setOnClickListener {
            pickDate(selectedDate) { pickedDate ->
                showSelectedDay(pickedDate)
            }
        }

        findViewById<View>(R.id.back_to_today_button)?.apply {
            visibility = if (isToday) View.GONE else View.VISIBLE
            setOnClickListener { showSelectedDay(Date()) }
        }

        // Only show Add Task button on Today or Future dates.
        // 2. REMOVED THE DUPLICATE STREAK BLOCK FROM INSIDE HERE
        findViewById<View>(R.id.add_task_button)?.apply {
            visibility = if (isPastDate) View.GONE else View.VISIBLE
            setOnClickListener {
                showAddTaskSheet(dateKey)
            }
        }

        renderTasks(dateKey)
    }



    private fun pickDate(initialDate: Date, onDatePicked: (Date) -> Unit) {
        val initialDay = Calendar.getInstance().apply { time = initialDate }

        DatePickerDialog(
            this,
            { _, year, month, day ->
                val selectedDay = Calendar.getInstance().apply {
                    clear()
                    set(year, month, day, 12, 0)
                }
                onDatePicked(selectedDay.time)
            },
            initialDay.get(Calendar.YEAR),
            initialDay.get(Calendar.MONTH),
            initialDay.get(Calendar.DAY_OF_MONTH)
        ).show()
    }


    private fun shiftDateByDays(baseDate: Date, daysToAdd: Int): Date {
        return Calendar.getInstance().apply {
            time = baseDate
            add(Calendar.DAY_OF_YEAR, daysToAdd)
        }.time
    }

    private fun showMorningRollOverSheet() {
        val overdueTasks = taskViewModel.getOverdueTasks()
        if (overdueTasks.isEmpty()) return

        val dialog = BottomSheetDialog(this)
        val density = resources.displayMetrics.density
        val pad = (24 * density).toInt()

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
        }

        val heading = TextView(this).apply {
            text = "A fresh start! ☀️"
            setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_HeadlineSmall)
        }
        container.addView(heading)

        val subtitle = TextView(this).apply {
            val count = overdueTasks.size
            val word = if (count == 1) "task" else "tasks"
            text = "You have $count unfinished $word from earlier days. Move them to Today so you can complete them?"
            setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_BodyMedium)
            setPadding(0, (8 * density).toInt(), 0, (16 * density).toInt())
        }
        container.addView(subtitle)

        // Preview up to 3 overdue task titles
        overdueTasks.take(3).forEach { task ->
            val itemPreview = TextView(this).apply {
                text = "• ${task.getTitle()} (${task.getScheduledDate()})"
                setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_BodySmall)
                setPadding(0, (4 * density).toInt(), 0, (4 * density).toInt())
            }
            container.addView(itemPreview)
        }

        val moveButton = MaterialButton(this).apply {
            text = "Move All to Today"
            isAllCaps = false
            setTextColor(Color.WHITE)
            backgroundTintList = ColorStateList.valueOf(Color.parseColor("#166534"))
            minimumHeight = (48 * density).toInt()
            setOnClickListener {
                taskViewModel.rollOverAllTasksToToday()
                dialog.dismiss()
                showSelectedDay(Date())
            }
        }
        val moveParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            topMargin = (20 * density).toInt()
        }
        container.addView(moveButton, moveParams)

        val dismissButton = MaterialButton(
            this,
            null,
            com.google.android.material.R.attr.materialButtonOutlinedStyle
        ).apply {
            text = "Keep in Past Dates"
            isAllCaps = false
            minimumHeight = (48 * density).toInt()
            setOnClickListener {
                taskViewModel.dismissRollOverForToday()
                dialog.dismiss()
            }
        }
        val dismissParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            topMargin = (8 * density).toInt()
        }
        container.addView(dismissButton, dismissParams)

        dialog.setContentView(container)
        dialog.show()
    }

    private fun showAddTaskSheet(dateKey: String, existingTask: Task? = null) {
        val dialog = BottomSheetDialog(this)
        dialog.setContentView(R.layout.sheet_add_task)

        val heading = checkNotNull(dialog.findViewById<TextView>(R.id.task_sheet_heading))
        val titleInput = checkNotNull(dialog.findViewById<TextInputEditText>(R.id.task_title_input))
        val titleLayout = checkNotNull(dialog.findViewById<TextInputLayout>(R.id.task_title_layout))
        val notesInput = checkNotNull(dialog.findViewById<TextInputEditText>(R.id.task_notes_input))
        val saveButton = checkNotNull(dialog.findViewById<TextView>(R.id.save_task_button))

        // The same form opens blank for Add and prefilled for Edit.
        if (existingTask != null) {
            heading.text = "Edit task"
            titleInput.setText(existingTask.getTitle())
            notesInput.setText(existingTask.getNotes())
            saveButton.text = "Save changes"
        }

        dialog.setOnShowListener {
            // Give the form room to scroll when the keyboard opens.
            dialog.window?.setSoftInputMode(
                WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
            )
            titleInput.requestFocus()
            titleInput.setSelection(titleInput.text?.length ?: 0)
            titleInput.post {
                dialog.window?.let { sheetWindow ->
                    WindowCompat.getInsetsController(sheetWindow, titleInput)
                        .show(WindowInsetsCompat.Type.ime())
                }
            }
        }
        saveButton.setOnClickListener {
            val title = titleInput.text.toString()
            val notes = notesInput.text.toString()

            if (title.isBlank()) {
                titleLayout.error = "Enter a task title"
                return@setOnClickListener
            }

            val saved = if (existingTask == null) {
                taskViewModel.addTask(title, dateKey, notes)
            } else {
                taskViewModel.updateTask(existingTask.getId(), title, notes)
            }

            if (saved) {
                if (existingTask == null) {
                    val isToday = dateKey == RollOverHelper.getTodayString()
                    ComfortNotificationHelper.notifyTaskCreated(this, title.trim(), dateKey, isToday)
                }
                dialog.dismiss()
                renderTasks(dateKey)
            } else {
                titleLayout.error = "This task could not be saved"
            }
        }

        dialog.show()
    }



    private fun showFocusModeSheet(task: Task, dateKey: String) {
        val dialog = BottomSheetDialog(this)
        val density = resources.displayMetrics.density
        val pad = (24 * density).toInt()

        var selectedMinutes = 25
        var timeLeftMillis = selectedMinutes * 60 * 1000L
        var isRunning = false
        var timer: android.os.CountDownTimer? = null

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(pad, pad, pad, pad)
        }

        val badge = TextView(this).apply {
            text = "FOCUS SESSION 🌿"
            setTextColor(android.graphics.Color.parseColor("#166534"))
            setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_LabelLarge)
        }
        container.addView(badge)

        val taskHeading = TextView(this).apply {
            text = task.getTitle()
            gravity = Gravity.CENTER
            setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_TitleLarge)
            setPadding(0, (8 * density).toInt(), 0, (4 * density).toInt())
        }
        container.addView(taskHeading)

        if (task.getNotes().isNotBlank()) {
            val notesView = TextView(this).apply {
                text = task.getNotes()
                gravity = Gravity.CENTER
                alpha = 0.75f
                setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_BodyMedium)
            }
            container.addView(notesView)
        }

        val timerText = TextView(this).apply {
            text = "25:00"
            textSize = 52f
            gravity = Gravity.CENTER
            setTextColor(android.graphics.Color.parseColor("#166534"))
            setPadding(0, (16 * density).toInt(), 0, (12 * density).toInt())
        }
        container.addView(timerText)

        // Preset target time selector row (15m, 25m, 45m, 60m)
        val presetRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, (20 * density).toInt())
        }

        val presets = listOf(15, 25, 45, 60)
        val presetButtons = mutableListOf<com.google.android.material.button.MaterialButton>()

        fun updatePresetHighlight() {
            presetButtons.forEachIndexed { index, btn ->
                val isSelected = presets[index] == selectedMinutes
                if (isSelected) {
                    btn.backgroundTintList = android.content.res.ColorStateList.valueOf(
                        android.graphics.Color.parseColor("#166534")
                    )
                    btn.setTextColor(android.graphics.Color.WHITE)
                } else {
                    btn.backgroundTintList = android.content.res.ColorStateList.valueOf(
                        android.graphics.Color.TRANSPARENT
                    )
                    btn.setTextColor(android.graphics.Color.parseColor("#166534"))
                }
            }
        }

        for (mins in presets) {
            val presetBtn = com.google.android.material.button.MaterialButton(
                this,
                null,
                com.google.android.material.R.attr.materialButtonOutlinedStyle
            ).apply {
                text = "${mins}m"
                isAllCaps = false
                minWidth = 0
                minHeight = (40 * density).toInt()
                setOnClickListener {
                    if (!isRunning) {
                        selectedMinutes = mins
                        timeLeftMillis = mins * 60 * 1000L
                        timerText.text = String.format(Locale.ROOT, "%02d:00", mins)
                        updatePresetHighlight()
                    }
                }
            }
            presetButtons.add(presetBtn)
            val btnParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                marginStart = (4 * density).toInt()
                marginEnd = (4 * density).toInt()
            }
            presetRow.addView(presetBtn, btnParams)
        }
        updatePresetHighlight()
        container.addView(presetRow)

        fun formatTime(millis: Long): String {
            val totalSeconds = millis / 1000
            val minutes = totalSeconds / 60
            val seconds = totalSeconds % 60
            return String.format(Locale.ROOT, "%02d:%02d", minutes, seconds)
        }

        fun finishAndCelebrate() {
            window.decorView.performHapticFeedback(android.view.HapticFeedbackConstants.CONTEXT_CLICK)
            taskViewModel.setTaskCompleted(task.getId(), true)
            val updatedDayTasks = taskViewModel.tasksForDate(dateKey)
            ComfortNotificationHelper.notifyTaskCompletedWithSummary(
                this@MainActivity,
                task.getTitle(),
                updatedDayTasks
            )
            dialog.dismiss()
            renderTasks(dateKey)
        }

        val startPauseButton = com.google.android.material.button.MaterialButton(this).apply {
            text = "Start Focus"
            isAllCaps = false
            setTextColor(android.graphics.Color.WHITE)
            backgroundTintList = android.content.res.ColorStateList.valueOf(
                android.graphics.Color.parseColor("#166534")
            )
            minimumHeight = (48 * density).toInt()
        }

        startPauseButton.setOnClickListener {
            if (isRunning) {
                timer?.cancel()
                isRunning = false
                startPauseButton.text = "Resume Focus"
            } else {
                isRunning = true
                startPauseButton.text = "Pause"
                timer = object : android.os.CountDownTimer(timeLeftMillis, 1000L) {
                    override fun onTick(millisUntilFinished: Long) {
                        timeLeftMillis = millisUntilFinished
                        timerText.text = formatTime(millisUntilFinished)
                    }

                    override fun onFinish() {
                        isRunning = false
                        timerText.text = "00:00"
                        finishAndCelebrate()
                    }
                }.start()
            }
        }

        val startParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        container.addView(startPauseButton, startParams)

        val completeNowButton = com.google.android.material.button.MaterialButton(
            this,
            null,
            com.google.android.material.R.attr.materialButtonOutlinedStyle
        ).apply {
            text = "Finished Early — Mark Complete"
            isAllCaps = false
            minimumHeight = (48 * density).toInt()
            setOnClickListener {
                timer?.cancel()
                finishAndCelebrate()
            }
        }

        val completeParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            topMargin = (8 * density).toInt()
        }
        container.addView(completeNowButton, completeParams)

        // Safely cancel the countdown if the user closes the sheet early
        dialog.setOnDismissListener {
            timer?.cancel()
        }

        dialog.setContentView(container)
        dialog.show()
    }


    private fun renderTasks(dateKey: String) {
        val todayKey = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date())
        if (dateKey == todayKey) {
            val streak = taskViewModel.getCurrentStreak()
            val headingView = findViewById<TextView>(R.id.day_heading)
            if (headingView != null) {
                headingView.text = if (streak > 0) "Today  🔥 $streak-Day Streak" else "Today"
            } else {
                val formattedToday = SimpleDateFormat("dd/MM/yyyy", Locale.ROOT).format(Date())
                findViewById<TextView>(R.id.today_date)?.text =
                    if (streak > 0) "$formattedToday  🔥 $streak-Day Streak" else formattedToday
            }
        }

        val tasks = taskViewModel.tasksForDate(dateKey)
        val sections = findViewById<LinearLayout>(R.id.task_sections)
        val progressText = findViewById<TextView>(R.id.task_progress_text)
        val progressBar = findViewById<LinearProgressIndicator>(R.id.task_progress_bar)
        val hasTasks = tasks.isNotEmpty()
        val taskVisibility = if (hasTasks) View.VISIBLE else View.GONE

        findViewById<View>(R.id.empty_state).visibility =
            if (hasTasks) View.GONE else View.VISIBLE

        sections.visibility = taskVisibility
        progressText.visibility = taskVisibility
        progressBar.visibility = taskVisibility
        sections.removeAllViews()

        if (!hasTasks) return

        if (!taskViewModel.canCompleteTaskOn(dateKey)) {
            val message = TextView(this).apply {
                text = "You can mark tasks complete on their scheduled day."
                setTextAppearance(
                    com.google.android.material.R.style.TextAppearance_Material3_BodyMedium
                )
            }
            sections.addView(message)
        }

        val (completed, pending) = tasks.partition { it.isCompleted() }

        progressText.text = if (pending.isEmpty()) {
            "🎉 Congratulations! All ${tasks.size} tasks completed for this day!"
        } else {
            "✅ ${completed.size} Completed  •  ⏳ ${pending.size} Pending (Total: ${tasks.size})"
        }

        progressBar.max = tasks.size
        progressBar.progress = completed.size

        addTaskSection(sections, "Pending", pending, dateKey)
        addTaskSection(sections, "Completed", completed, dateKey)
    }

    private fun addTaskSection(
        container: LinearLayout,
        sectionTitle: String,
        tasks: List<Task>,
        dateKey: String
    ) {
        if (tasks.isEmpty()) return

        val density = resources.displayMetrics.density

        val heading = TextView(this).apply {
            text = sectionTitle
            setTextAppearance(
                com.google.android.material.R.style.TextAppearance_Material3_TitleMedium
            )
            setPadding(0, (12 * density).toInt(), 0, (4 * density).toInt())
        }
        container.addView(heading)

        for (task in tasks) {
            val title = task.getTitle()
            val notes = task.getNotes()

            // Outer vertical container for each task (Top: full-width checkbox, Bottom: buttons)
            val taskCard = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(0, (8 * density).toInt(), 0, (12 * density).toInt())
            }

            val isFutureLocked = !task.isCompleted() &&
                    !taskViewModel.canCompleteTaskOn(task.getScheduledDate())
            val timeCapsuleText = if (isFutureLocked) {
                RollOverHelper.getTimeCapsuleLabel(task.getScheduledDate())
            } else {
                ""
            }

            val displayText = buildString {
                append(title)
                if (notes.isNotBlank()) append("\n$notes")
                if (timeCapsuleText.isNotBlank()) append("\n$timeCapsuleText")
            }

            val checkbox = MaterialCheckBox(this).apply {
                text = displayText
                minHeight = (48 * density).toInt()

                // Visual Comfort: Strikethrough and soft fade when completed
                if (task.isCompleted()) {
                    paintFlags = paintFlags or android.graphics.Paint.STRIKE_THRU_TEXT_FLAG
                    alpha = 0.55f
                } else {
                    paintFlags = paintFlags and android.graphics.Paint.STRIKE_THRU_TEXT_FLAG.inv()
                    alpha = 1.0f
                }

                // Set the saved state before listening for user taps.
                isChecked = task.isCompleted()
                isEnabled = !isFutureLocked

                setOnCheckedChangeListener { view, checked ->
                    if (checked) {
                        view.performHapticFeedback(android.view.HapticFeedbackConstants.CONTEXT_CLICK)
                    }
                    taskViewModel.setTaskCompleted(task.getId(), checked)

                    if (checked) {
                        val updatedDayTasks = taskViewModel.tasksForDate(dateKey)
                        ComfortNotificationHelper.notifyTaskCompletedWithSummary(
                            this@MainActivity,
                            title,
                            updatedDayTasks
                        )
                    }
                    renderTasks(dateKey)
                }
            }

            // Full-width checkbox on row 1
            taskCard.addView(
                checkbox,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
            )

            // Action buttons row (Row 2, aligned cleanly with the checkbox text)
            val buttonRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.START
                setPadding((32 * density).toInt(), (4 * density).toInt(), 0, 0)
            }

            // Focus button ONLY appears on Today's pending tasks
            val isTodayTask = task.getScheduledDate() == RollOverHelper.getTodayString()
            if (!task.isCompleted() && isTodayTask) {
                val focusButton = com.google.android.material.button.MaterialButton(
                    this,
                    null,
                    com.google.android.material.R.attr.materialButtonOutlinedStyle
                ).apply {
                    text = "Focus"
                    isAllCaps = false
                    minHeight = (40 * density).toInt()
                    contentDescription = "Focus on task: $title"
                    setOnClickListener {
                        showFocusModeSheet(task, dateKey)
                    }
                }
                val focusLayout = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    marginEnd = (8 * density).toInt()
                }
                buttonRow.addView(focusButton, focusLayout)
            }

            val editButton = MaterialButton(this).apply {
                text = "Edit"
                isAllCaps = false
                setTextColor(android.graphics.Color.WHITE)
                backgroundTintList = android.content.res.ColorStateList.valueOf(
                    android.graphics.Color.parseColor("#166534")
                )
                minHeight = (40 * density).toInt()
                contentDescription = "Edit task: $title"
                setOnClickListener {
                    showAddTaskSheet(dateKey, task)
                }
            }
            val editLayout = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                marginEnd = (8 * density).toInt()
            }
            buttonRow.addView(editButton, editLayout)

            val deleteButton = com.google.android.material.button.MaterialButton(this).apply {
                text = "Delete"
                isAllCaps = false
                setTextColor(android.graphics.Color.WHITE)
                backgroundTintList = android.content.res.ColorStateList.valueOf(
                    android.graphics.Color.parseColor("#B91C1C")
                )
                minHeight = (40 * density).toInt()
                contentDescription = "Delete task: $title"
                setOnClickListener {
                    com.google.android.material.dialog.MaterialAlertDialogBuilder(this@MainActivity)
                        .setTitle("Delete task?")
                        .setMessage("Are you sure you want to delete \"$title\"?")
                        .setNegativeButton("Cancel", null)
                        .setPositiveButton("Delete") { _, _ ->
                            taskViewModel.deleteTask(task.getId())
                            renderTasks(dateKey)
                        }
                        .show()
                }
            }
            buttonRow.addView(
                deleteButton,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
            )

            taskCard.addView(buttonRow)
            container.addView(taskCard)
        }
    }




}