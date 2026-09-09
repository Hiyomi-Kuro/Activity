package com.kaori.activity

import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.os.Process
import android.text.InputType
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    companion object {
        private const val PREFS_NAME = "target_activity"
        private const val KEY_PACKAGE = "package_name"
        private const val KEY_ACTIVITY = "activity_name"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
        val packageName = prefs.getString(KEY_PACKAGE, null)
        val activityName = prefs.getString(KEY_ACTIVITY, null)

        if (!packageName.isNullOrBlank() && !activityName.isNullOrBlank()) {
            launchTarget(packageName, activityName, saveAfterSuccess = false)
            return
        }

        showSetupScreen()
    }

    private fun showSetupScreen() {
        val density = resources.displayMetrics.density

        fun dp(value: Int): Int = (value * density).toInt()

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(32), dp(24), dp(24))
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        val title = TextView(this).apply {
            text = "设置目标 Activity"
            textSize = 24f
        }

        val description = TextView(this).apply {
            text = "此设置只能保存一次。保存成功后，以后打开本应用会直接启动指定 Activity。"
            textSize = 15f
            setPadding(0, dp(12), 0, dp(20))
        }

        val packageInput = EditText(this).apply {
            hint = "应用包名，例如 com.example.app"
            inputType = InputType.TYPE_CLASS_TEXT
            isSingleLine = true
        }

        val activityInput = EditText(this).apply {
            hint = "Activity，例如 com.example.app.MainActivity 或 .MainActivity"
            inputType = InputType.TYPE_CLASS_TEXT
            isSingleLine = true
        }

        val saveButton = Button(this).apply {
            text = "启动并永久保存"
            setOnClickListener {
                val pkg = packageInput.text.toString().trim()
                val activity = activityInput.text.toString().trim()

                if (pkg.isBlank() || activity.isBlank()) {
                    Toast.makeText(
                        this@MainActivity,
                        "包名和 Activity 都不能为空",
                        Toast.LENGTH_SHORT
                    ).show()
                    return@setOnClickListener
                }

                launchTarget(pkg, activity, saveAfterSuccess = true)
            }
        }

        container.addView(title)
        container.addView(description)
        container.addView(packageInput)
        container.addView(activityInput)
        container.addView(saveButton)

        setContentView(container)
    }

    private fun launchTarget(
        packageName: String,
        activityName: String,
        saveAfterSuccess: Boolean
    ) {
        val normalizedActivity =
            if (activityName.startsWith(".")) packageName + activityName
            else activityName

        try {
            val intent = Intent().apply {
                component = ComponentName(packageName, normalizedActivity)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }

            startActivity(intent)

            if (saveAfterSuccess) {
                getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                    .edit()
                    .putString(KEY_PACKAGE, packageName)
                    .putString(KEY_ACTIVITY, normalizedActivity)
                    .commit()

                Toast.makeText(
                    this,
                    "目标 Activity 已永久保存",
                    Toast.LENGTH_SHORT
                ).show()
            }
            finishAndRemoveTask()
            Process.killProcess(Process.myPid())
        } catch (e: Exception) {
            Toast.makeText(
                this,
                "无法启动：${e.javaClass.simpleName}: ${e.message ?: "未知错误"}",
                Toast.LENGTH_LONG
            ).show()

            if (!saveAfterSuccess) {
                finish()
            }
        }
    }
}
