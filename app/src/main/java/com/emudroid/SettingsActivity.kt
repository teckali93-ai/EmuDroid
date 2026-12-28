package com.emudroid

import android.content.Intent
import android.os.Bundle
import android.view.MenuItem
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.emudroid.databinding.ActivitySettingsBinding

class SettingsActivity : AppCompatActivity() {
    private val repository by lazy { RomRepository(applicationContext) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.textVersion.text = "EmuDroid 1.0.0 — APK 32 bits (armeabi-v7a)"

        binding.buttonChangeFolder.setOnClickListener {
            startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP))
            finish()
        }
        binding.buttonClearFolder.setOnClickListener {
            repository.clearFolder()
            Toast.makeText(this, R.string.deleted_ok, Toast.LENGTH_SHORT).show()
            finish()
        }
        binding.buttonAbout.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle(getString(R.string.about))
                .setMessage(getString(R.string.about_text))
                .setPositiveButton(getString(R.string.close)) { _, _ -> }
                .show()
        }
    }

    override fun onOptionsItemSelected(item: android.view.MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            finish()
            return true
        }
        return super.onOptionsItemSelected(item)
    }
}
