package com.emudroid

import android.content.Intent
import android.os.Bundle
import android.text.TextWatcher
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.recyclerview.widget.GridLayoutManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.emudroid.databinding.ActivityConsoleGamesBinding

class ConsoleGamesActivity : AppCompatActivity() {
    private lateinit var binding: ActivityConsoleGamesBinding
    private val repository by lazy { RomRepository(applicationContext) }
    private val scope = CoroutineScope(Job() + Dispatchers.Main.immediate)
    private lateinit var gameAdapter: GameAdapter
    private var console: Console = Consoles.all.first()
    private var allGames: List<RomFile> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityConsoleGamesBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        val consoleId = intent.getStringExtra("console_id") ?: ""
        console = Consoles.byId[consoleId] ?: Consoles.all.first()
        title = console.name

        binding.editSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                filter(s?.toString() ?: "")
            }
            override fun afterTextChanged(s: android.text.Editable?) {}
        })

        gameAdapter = GameAdapter(
            this,
            onGameClick = { game ->
                startActivity(Intent(this@ConsoleGamesActivity, GamePlayerActivity::class.java).apply {
                    putExtra("game_uri", game.uri)
                    putExtra("game_name", game.name)
                    putExtra("console_id", game.console.id)
                })
            },
            onSaveClick = { game ->
                startActivity(Intent(this@ConsoleGamesActivity, SavesActivity::class.java).apply {
                    putExtra("console_id", game.console.id)
                    putExtra("game_uri", game.uri)
                    putExtra("game_name", game.name)
                })
            }
        )
        binding.recyclerGames.adapter = gameAdapter
        binding.recyclerGames.layoutManager = GridLayoutManager(this, 2)

        binding.fabSaves.setOnClickListener {
            startActivity(Intent(this@ConsoleGamesActivity, SavesActivity::class.java).apply {
                putExtra("console_id", console.id)
                putExtra("game_uri", "")
                putExtra("game_name", "")
            })
        }

        loadGames()
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            finish()
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    private fun loadGames() {
        scope.launch {
            val grouped = withContext(Dispatchers.Default) { repository.scan() }
            allGames = grouped[console] ?: emptyList()
            filter(binding.editSearch.text?.toString() ?: "")
        }
    }

    private fun filter(query: String) {
        val filtered = if (query.isBlank()) allGames else allGames.filter { it.baseName.lowercase().contains(query.lowercase()) }
        gameAdapter.submit(filtered)
        val empty = filtered.isEmpty()
        binding.recyclerGames.visibility = if (empty) View.GONE else View.VISIBLE
        binding.emptyGames.visibility = if (empty) View.VISIBLE else View.GONE
        if (empty && allGames.isNotEmpty()) {
            Toast.makeText(this, R.string.no_games, Toast.LENGTH_SHORT).show()
        }
    }
}
