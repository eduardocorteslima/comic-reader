package com.comicreader.ui.library

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.comicreader.R
import com.comicreader.databinding.ActivityLibraryBinding
import com.comicreader.ui.reader.ReaderActivity
import com.comicreader.viewmodel.LibraryViewModel
import kotlinx.coroutines.launch

class LibraryActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLibraryBinding
    private val viewModel: LibraryViewModel by viewModels()
    private lateinit var adapter: ComicListAdapter

    private val openFileLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let { openComic(it) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLibraryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)

        adapter = ComicListAdapter(
            onItemClick = { entity ->
                openComic(Uri.parse(entity.uri))
            },
            onItemLongClick = { entity ->
                viewModel.deleteComic(entity.uri)
            }
        )

        binding.recyclerView.apply {
            layoutManager = LinearLayoutManager(this@LibraryActivity)
            adapter = this@LibraryActivity.adapter
        }

        binding.fabOpenFile.setOnClickListener {
            openFileLauncher.launch(arrayOf(
                "application/pdf",
                "application/zip",
                "application/x-cbz",
                "application/x-cbr",
                "application/x-rar-compressed",
                "*/*"
            ))
        }

        lifecycleScope.launch {
            viewModel.comics.collect { comics ->
                adapter.submitList(comics)
                binding.emptyView.visibility = if (comics.isEmpty()) {
                    android.view.View.VISIBLE
                } else {
                    android.view.View.GONE
                }
            }
        }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_library, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_open_file -> {
                openFileLauncher.launch(arrayOf("*/*"))
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun openComic(uri: Uri) {
        // Persist permission
        try {
            contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        } catch (e: Exception) {
            // Not all URIs support persistable permissions
        }

        viewModel.openComic(uri) { entity ->
            val intent = Intent(this, ReaderActivity::class.java).apply {
                putExtra(ReaderActivity.EXTRA_URI, uri.toString())
                putExtra(ReaderActivity.EXTRA_INITIAL_PAGE, entity.lastPage)
                putExtra(ReaderActivity.EXTRA_TITLE, entity.title)
            }
            startActivity(intent)
        }
    }
}
