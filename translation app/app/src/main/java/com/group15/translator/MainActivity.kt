package com.group15.translator

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.setupWithNavController
import com.group15.translator.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // 邊到邊顯示：頂部讓出狀態列；鍵盤彈出時隱藏底部導覽並把空間讓給內容
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
            val imeVisible = ime.bottom > 0
            v.updatePadding(top = bars.top, bottom = if (imeVisible) ime.bottom else bars.bottom)
            binding.bottomNav.isVisible = !imeVisible
            insets
        }

        binding.bottomNav.isItemActiveIndicatorEnabled = false
        val host = supportFragmentManager.findFragmentById(binding.navHost.id) as NavHostFragment
        binding.bottomNav.setupWithNavController(host.navController)
    }
}
