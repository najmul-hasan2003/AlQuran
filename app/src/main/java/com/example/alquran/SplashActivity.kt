package com.example.alquran

import android.content.Intent
import android.os.Bundle
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import com.example.alquran.databinding.ActivitySplashBinding
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class SplashActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySplashBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)

        binding = ActivitySplashBinding.inflate(layoutInflater)
        setContentView(binding.root)

        startSplashAnimation()
    }

    private fun startSplashAnimation() {
        // Initial values for smooth entry animation
        binding.logoContainer.alpha = 0f
        binding.logoContainer.scaleX = 0.65f
        binding.logoContainer.scaleY = 0.65f

        binding.bismillahText.alpha = 0f
        binding.bismillahText.translationY = 30f

        binding.appName.alpha = 0f
        binding.appName.translationY = 25f

        binding.appSubtitle.alpha = 0f
        binding.appSubtitle.translationY = 25f

        binding.editionText.alpha = 0f
        binding.editionText.translationY = 25f

        binding.footerText.alpha = 0f

        // Logo pop-in animation
        binding.logoContainer.animate()
            .alpha(1f)
            .scaleX(1f)
            .scaleY(1f)
            .setDuration(950)
            .setInterpolator(OvershootInterpolator(1.1f))
            .start()

        // Bismillah slide-up animation
        binding.bismillahText.animate()
            .alpha(1f)
            .translationY(0f)
            .setStartDelay(300)
            .setDuration(700)
            .setInterpolator(DecelerateInterpolator())
            .start()

        // App name animation
        binding.appName.animate()
            .alpha(1f)
            .translationY(0f)
            .setStartDelay(450)
            .setDuration(700)
            .setInterpolator(DecelerateInterpolator())
            .start()

        // Bangla title animation
        binding.appSubtitle.animate()
            .alpha(1f)
            .translationY(0f)
            .setStartDelay(600)
            .setDuration(700)
            .setInterpolator(DecelerateInterpolator())
            .start()

        // Edition / Subtitle animation
        binding.editionText.animate()
            .alpha(1f)
            .translationY(0f)
            .setStartDelay(750)
            .setDuration(700)
            .setInterpolator(DecelerateInterpolator())
            .start()

        // Footer fade in
        binding.footerText.animate()
            .alpha(1f)
            .setStartDelay(950)
            .setDuration(600)
            .start()

        // Navigate to MainActivity after delay
        lifecycleScope.launch {
            delay(2400)

            startActivity(
                Intent(
                    this@SplashActivity,
                    MainActivity::class.java
                )
            )

            finish()

            overridePendingTransition(
                android.R.anim.fade_in,
                android.R.anim.fade_out
            )
        }
    }
}