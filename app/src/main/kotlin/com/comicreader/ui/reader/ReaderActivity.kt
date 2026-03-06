package com.comicreader.ui.reader

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.GestureDetector
import android.view.Menu
import android.view.MenuItem
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import androidx.viewpager2.widget.ViewPager2
import com.comicreader.R
import com.comicreader.databinding.ActivityReaderBinding
import com.comicreader.util.ArchiveType
import com.comicreader.viewmodel.ReaderState
import com.comicreader.viewmodel.ReaderViewModel
import kotlinx.coroutines.launch

class ReaderActivity : AppCompatActivity() {

    private lateinit var binding: ActivityReaderBinding
    private val viewModel: ReaderViewModel by viewModels()
    private lateinit var pagesAdapter: PageAdapter
    private var isUiVisible = false
    private var lastLoadedUri: Uri? = null

    companion object {
        const val EXTRA_URI = "extra_uri"
        const val EXTRA_INITIAL_PAGE = "extra_initial_page"
        const val EXTRA_TITLE = "extra_title"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityReaderBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        setupImmersiveMode()
        setupViewPager()
        setupGestures()

        val uriString = intent.getStringExtra(EXTRA_URI) ?: intent.data?.toString()
        val initialPage = intent.getIntExtra(EXTRA_INITIAL_PAGE, 0)
        val title = intent.getStringExtra(EXTRA_TITLE)

        if (title != null) supportActionBar?.title = title

        if (uriString != null) {
            val uri = Uri.parse(uriString)
            lastLoadedUri = uri
            if (uri.scheme == "content") {
                try {
                    contentResolver.takePersistableUriPermission(
                        uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (_: Exception) {}
            }
            viewModel.loadComic(uri, initialPage)
        } else {
            finish()
        }

        observeState()
    }

    private fun observeState() {
        lifecycleScope.launch {
            viewModel.state.collect { state ->
                applyState(state)
            }
        }
    }

    private fun applyState(state: ReaderState) {
        when {
            state.isLoading -> {
                binding.progressIndicator.visibility = View.VISIBLE
                binding.viewPager.visibility = View.GONE
                binding.errorView.visibility = View.GONE
            }
            state.error != null -> {
                binding.progressIndicator.visibility = View.GONE
                binding.viewPager.visibility = View.GONE
                binding.errorView.visibility = View.VISIBLE
                binding.errorText.text = state.error
            }
            else -> {
                binding.progressIndicator.visibility = View.GONE
                binding.errorView.visibility = View.GONE
                binding.viewPager.visibility = View.VISIBLE

                if (state.title.isNotEmpty()) supportActionBar?.title = state.title

                if (state.archiveType == ArchiveType.PDF) {
                    val uri = state.uri ?: return
                    if (pagesAdapter.itemCount == 0) {
                        pagesAdapter.setPdfUri(uri, this)
                    }
                } else if (state.pages.isNotEmpty()) {
                    if (pagesAdapter.itemCount != state.pages.size) {
                        pagesAdapter.submitFileList(state.pages)
                    }
                    val target = state.currentPage.coerceIn(0, state.pages.size - 1)
                    if (binding.viewPager.currentItem != target) {
                        binding.viewPager.setCurrentItem(target, false)
                    }
                }

                updatePageIndicator(state.currentPage, state.totalPages)
            }
        }

        val orientation = if (state.isVerticalMode) {
            ViewPager2.ORIENTATION_VERTICAL
        } else {
            ViewPager2.ORIENTATION_HORIZONTAL
        }
        if (binding.viewPager.orientation != orientation) {
            binding.viewPager.orientation = orientation
        }
    }

    private fun setupViewPager() {
        pagesAdapter = PageAdapter()
        binding.viewPager.adapter = pagesAdapter
        binding.viewPager.offscreenPageLimit = 2

        binding.viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                viewModel.onPageChanged(position)
                val total = viewModel.state.value.totalPages
                updatePageIndicator(position, total)
            }
        })
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun setupGestures() {
        val gestureDetector = GestureDetector(this,
            object : GestureDetector.SimpleOnGestureListener() {
                override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
                    val width = binding.viewPager.width
                    when {
                        e.x < width * 0.25f -> goToPreviousPage()
                        e.x > width * 0.75f -> goToNextPage()
                        else -> toggleUiVisibility()
                    }
                    return true
                }
            })

        binding.viewPager.setOnTouchListener { _, event ->
            gestureDetector.onTouchEvent(event)
            false
        }
    }

    private fun goToNextPage() {
        val next = binding.viewPager.currentItem + 1
        if (next < pagesAdapter.itemCount) binding.viewPager.setCurrentItem(next, true)
    }

    private fun goToPreviousPage() {
        val prev = binding.viewPager.currentItem - 1
        if (prev >= 0) binding.viewPager.setCurrentItem(prev, true)
    }

    private fun toggleUiVisibility() {
        if (isUiVisible) hideSystemUi() else showSystemUi()
    }

    private fun setupImmersiveMode() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        hideSystemUi()
    }

    private fun hideSystemUi() {
        isUiVisible = false
        val controller = WindowInsetsControllerCompat(window, binding.root)
        controller.hide(WindowInsetsCompat.Type.systemBars())
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        binding.toolbar.visibility = View.GONE
        binding.pageIndicator.visibility = View.GONE
    }

    private fun showSystemUi() {
        isUiVisible = true
        val controller = WindowInsetsControllerCompat(window, binding.root)
        controller.show(WindowInsetsCompat.Type.systemBars())
        binding.toolbar.visibility = View.VISIBLE
        binding.pageIndicator.visibility = View.VISIBLE
    }

    private fun updatePageIndicator(current: Int, total: Int) {
        if (total > 0) binding.pageIndicator.text = "${current + 1} / $total"
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_reader, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                onBackPressedDispatcher.onBackPressed()
                true
            }
            R.id.action_toggle_direction -> {
                viewModel.toggleReadingMode()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        viewModel.clearCache()
    }
}
