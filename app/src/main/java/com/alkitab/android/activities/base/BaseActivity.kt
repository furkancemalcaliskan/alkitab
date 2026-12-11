/*
 * (c) Faisal Khan. Created on 30/10/2021.
 */

package com.alkitab.android.activities.base

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import com.alkitab.android.activities.MainActivity

abstract class BaseActivity : AppCompatActivity() {
    override fun attachBaseContext(base: Context) {
        adjustFontScale(base)
        super.attachBaseContext(base)
    }

    @Suppress("DEPRECATION")
    private fun adjustFontScale(context: Context) {
        val resources = context.resources
        val configuration = resources.configuration
        if (configuration.fontScale != 1f) {
            configuration.fontScale = 1f
            val metrics = resources.displayMetrics
            val windowManager = context.getSystemService(WINDOW_SERVICE) as WindowManager
            windowManager.defaultDisplay.getMetrics(metrics)
            metrics.scaledDensity = configuration.fontScale * metrics.density
            resources.updateConfiguration(configuration, metrics)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()
        initCreate(savedInstanceState)
    }

    protected open fun initCreate(savedInstanceState: Bundle?) {
        onCreateContent(savedInstanceState)
    }

    protected abstract fun onCreateContent(savedInstanceState: Bundle?)

    fun launchMainActivity() {
        startActivity(Intent(this, MainActivity::class.java))
    }

    fun restartMainActivity() {
        val intent = Intent(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        startActivity(intent)
    }
}
