package com.comicreader.ui.library

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import coil.load
import coil.transform.RoundedCornersTransformation
import com.comicreader.R
import com.comicreader.data.db.ComicEntity
import com.comicreader.databinding.ItemComicBinding
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

class ComicListAdapter(
    private val onItemClick: (ComicEntity) -> Unit,
    private val onItemLongClick: (ComicEntity) -> Unit
) : ListAdapter<ComicEntity, ComicListAdapter.ViewHolder>(DIFF_CALLBACK) {

    inner class ViewHolder(private val binding: ItemComicBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(entity: ComicEntity) {
            binding.textTitle.text = entity.title
            binding.textProgress.text = if (entity.totalPages > 0) {
                "Page ${entity.lastPage + 1} / ${entity.totalPages}"
            } else {
                "Last opened: ${formatDate(entity.lastOpenedDate)}"
            }

            if (entity.totalPages > 0) {
                binding.progressBar.visibility = android.view.View.VISIBLE
                binding.progressBar.max = entity.totalPages
                binding.progressBar.progress = entity.lastPage + 1
            } else {
                binding.progressBar.visibility = android.view.View.GONE
            }

            val thumbnailFile = entity.thumbnailPath?.let { File(it) }
            if (thumbnailFile != null && thumbnailFile.exists()) {
                binding.imageThumbnail.load(thumbnailFile) {
                    crossfade(true)
                    placeholder(R.drawable.ic_comic_placeholder)
                    error(R.drawable.ic_comic_placeholder)
                    transformations(RoundedCornersTransformation(8f))
                }
            } else {
                binding.imageThumbnail.setImageResource(R.drawable.ic_comic_placeholder)
            }

            binding.root.setOnClickListener { onItemClick(entity) }
            binding.root.setOnLongClickListener {
                onItemLongClick(entity)
                true
            }
        }

        private fun formatDate(timestamp: Long): String {
            val sdf = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
            return sdf.format(Date(timestamp))
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemComicBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    companion object {
        private val DIFF_CALLBACK = object : DiffUtil.ItemCallback<ComicEntity>() {
            override fun areItemsTheSame(oldItem: ComicEntity, newItem: ComicEntity) =
                oldItem.uri == newItem.uri

            override fun areContentsTheSame(oldItem: ComicEntity, newItem: ComicEntity) =
                oldItem == newItem
        }
    }
}
