package com.comicreader.ui.reader

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.comicreader.R
import com.comicreader.databinding.ItemPageBinding
import java.io.File

sealed class PageItem {
    data class ImagePage(val file: File) : PageItem()
    data class PdfPage(val pageIndex: Int, val uri: Uri) : PageItem()
}

class PageAdapter : ListAdapter<PageItem, PageAdapter.PageViewHolder>(DIFF_CALLBACK) {

    private var pdfRenderer: PdfRenderer? = null
    private var appContext: Context? = null

    fun setPdfUri(uri: Uri, context: Context) {
        appContext = context.applicationContext
        pdfRenderer?.close()
        pdfRenderer = null
        try {
            val pfd = context.contentResolver.openFileDescriptor(uri, "r") ?: return
            val renderer = PdfRenderer(pfd)
            pdfRenderer = renderer
            val pages = (0 until renderer.pageCount).map { PageItem.PdfPage(it, uri) }
            submitList(pages)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun submitFileList(files: List<File>) {
        submitList(files.map { PageItem.ImagePage(it) })
    }

    inner class PageViewHolder(val binding: ItemPageBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: PageItem) {
            when (item) {
                is PageItem.ImagePage -> bindImage(item.file)
                is PageItem.PdfPage -> bindPdf(item)
            }
        }

        private fun bindImage(file: File) {
            binding.photoView.load(file) {
                crossfade(false)
                placeholder(R.drawable.ic_page_loading)
                error(R.drawable.ic_page_error)
            }
        }

        private fun bindPdf(item: PageItem.PdfPage) {
            val renderer = pdfRenderer ?: return
            try {
                val page = renderer.openPage(item.pageIndex)
                val width = binding.photoView.width.takeIf { it > 0 } ?: 1080
                val height = (width * page.height / page.width.toFloat()).toInt()
                val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                bitmap.eraseColor(Color.WHITE)
                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                page.close()
                binding.photoView.setImageBitmap(bitmap)
            } catch (e: Exception) {
                binding.photoView.setImageResource(R.drawable.ic_page_error)
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PageViewHolder {
        val binding = ItemPageBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return PageViewHolder(binding)
    }

    override fun onBindViewHolder(holder: PageViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    override fun onViewRecycled(holder: PageViewHolder) {
        super.onViewRecycled(holder)
        (holder.binding.photoView as? ZoomableImageView)?.setImageDrawable(null)
    }

    override fun onDetachedFromRecyclerView(recyclerView: RecyclerView) {
        super.onDetachedFromRecyclerView(recyclerView)
        pdfRenderer?.close()
        pdfRenderer = null
    }

    companion object {
        private val DIFF_CALLBACK = object : DiffUtil.ItemCallback<PageItem>() {
            override fun areItemsTheSame(oldItem: PageItem, newItem: PageItem): Boolean {
                return when {
                    oldItem is PageItem.ImagePage && newItem is PageItem.ImagePage ->
                        oldItem.file.absolutePath == newItem.file.absolutePath
                    oldItem is PageItem.PdfPage && newItem is PageItem.PdfPage ->
                        oldItem.pageIndex == newItem.pageIndex
                    else -> false
                }
            }

            override fun areContentsTheSame(oldItem: PageItem, newItem: PageItem) =
                areItemsTheSame(oldItem, newItem)
        }
    }
}
