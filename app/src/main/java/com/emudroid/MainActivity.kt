package com.emudroid

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts.OpenDocumentTree
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.emudroid.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    private val repository by lazy { RomRepository(applicationContext) }
    private val scope = CoroutineScope(Job() + Dispatchers.Main.immediate)
    private val pickFolder = registerForActivityResult(OpenDocumentTree()) { uri ->
        uri?.let {
            contentResolver.takePersistableUriPermission(it, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            repository.selectFolder(it)
            loadHome()
        }
    }
    private lateinit var consoleAdapter: ConsoleAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.buttonChooseFolder.setOnClickListener { pickFolder.launch(null) }
        binding.fabChooseFolder.setOnClickListener { pickFolder.launch(null) }

        consoleAdapter = ConsoleAdapter(this) { console ->
            startActivity(Intent(this@MainActivity, ConsoleGamesActivity::class.java).apply {
                putExtra("console_id", console.id)
            })
        }
        binding.recyclerConsoles.adapter = consoleAdapter
        binding.recyclerConsoles.layoutManager = GridLayoutManager(this, 2)

        loadHome()
    }

    override fun onResume() {
        super.onResume()
        loadHome()
    }

    private fun loadHome() {
        val hasFolder = repository.folderUri != null
        binding.emptyState.visibility = if (hasFolder) View.GONE else View.VISIBLE
        binding.recyclerConsoles.visibility = if (hasFolder) View.VISIBLE else View.GONE
        binding.fabChooseFolder.text = if (hasFolder) getString(R.string.change_folder) else getString(R.string.choose_folder)
        if (!hasFolder) return

        scope.launch {
            val grouped = withContext(Dispatchers.Default) { repository.scan() }
            val items = grouped.map { ConsoleAdapter.Item(it.key, it.value.size) }
            consoleAdapter.submit(items)
            if (items.isEmpty()) {
                Toast.makeText(this@MainActivity, R.string.no_games, Toast.LENGTH_LONG).show()
            }
        }
    }
}
