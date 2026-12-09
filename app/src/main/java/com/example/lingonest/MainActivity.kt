package com.example.lingonest

import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.lingonest.data.seeder.CurriculumSeeder
import com.example.lingonest.databinding.ActivityMainBinding
import com.example.lingonest.ui.auth.LoginActivity
import com.example.lingonest.ui.group.GroupFragment
import com.example.lingonest.ui.home.HomeFragment
import com.example.lingonest.ui.profile.ProfileFragment
import com.example.lingonest.ui.speaking.SpeakingHubFragment
import com.example.lingonest.utils.applyBottomSystemBarPadding
import com.example.lingonest.utils.setStatusBarIconStyle
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (FirebaseAuth.getInstance().currentUser == null) {
            val intent = Intent(this, LoginActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            startActivity(intent)
            finish()
            return
        }

        enableEdgeToEdge()
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.bottomNav.applyBottomSystemBarPadding()

        lifecycleScope.launch(Dispatchers.IO) {
            try {
                CurriculumSeeder.seedIfEmpty()
                Log.d("Seeder", "Pemeriksaan & inisialisasi kurikulum awal selesai.")
            } catch (e: Exception) {
                Log.e("Seeder", "Gagal menjalankan CurriculumSeeder", e)
            }
        }

        setupBottomNavigation(savedInstanceState == null)
    }

    private fun setupBottomNavigation(isInitialLaunch: Boolean) {
        binding.bottomNav.setOnItemSelectedListener { item ->
            updateStatusBarForTab(item.itemId)
            val targetFragment: Fragment = when (item.itemId) {
                R.id.nav_home -> HomeFragment()
                R.id.nav_speaking -> SpeakingHubFragment()
                R.id.nav_group -> GroupFragment()
                R.id.nav_profile -> ProfileFragment()
                else -> HomeFragment()
            }
            replaceFragment(targetFragment)
            true
        }

        if (isInitialLaunch) {
            binding.bottomNav.selectedItemId = R.id.nav_home
            updateStatusBarForTab(R.id.nav_home)
        } else {
            updateStatusBarForTab(binding.bottomNav.selectedItemId)
        }
    }

    private fun updateStatusBarForTab(itemId: Int) {
        // Keempat tab utama (Home, Latihan Suara, Grup Belajar, Profil) memakai header Deep Navy (#112D4E).
        setStatusBarIconStyle(isLightBackground = false)
    }

    private fun replaceFragment(fragment: Fragment) {
        val current = supportFragmentManager.findFragmentById(R.id.fragmentContainer)
        if (current != null && current::class == fragment::class) return

        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .commit()
    }
}
