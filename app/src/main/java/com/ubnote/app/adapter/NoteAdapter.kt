package com.ubnote.app.adapter

import android.graphics.Paint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.ubnote.app.R
import com.ubnote.app.model.Note
import java.text.SimpleDateFormat
import java.util.Locale

class NoteAdapter(
    private val onEdit: (Note) -> Unit,
    private val onDelete: (Note) -> Unit,
    private val onToggleCheck: (String, Int) -> Unit,
    private val onSelectOption: (String, Int) -> Unit
) : ListAdapter<Note, NoteAdapter.NoteViewHolder>(NoteDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): NoteViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_note, parent, false)
        return NoteViewHolder(view)
    }

    override fun onBindViewHolder(holder: NoteViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class NoteViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvType: TextView = itemView.findViewById(R.id.tvType)
        private val tvTitle: TextView = itemView.findViewById(R.id.tvTitle)
        private val tvContent: TextView = itemView.findViewById(R.id.tvContent)
        private val checklistContainer: LinearLayout = itemView.findViewById(R.id.checklistContainer)
        private val optionsContainer: LinearLayout = itemView.findViewById(R.id.optionsContainer)
        private val tvTime: TextView = itemView.findViewById(R.id.tvTime)
        private val btnEdit: View = itemView.findViewById(R.id.btnEdit)
        private val btnDelete: View = itemView.findViewById(R.id.btnDelete)

        fun bind(note: Note) {
            // Type badge
            tvType.text = when (note.type) {
                "checklist" -> "☑️ CHECKLIST"
                "options" -> "🔘 OPTIONS"
                else -> "📝 TEXT"
            }

            // Title
            tvTitle.text = note.title

            // Hide all content types first
            tvContent.visibility = View.GONE
            checklistContainer.visibility = View.GONE
            optionsContainer.visibility = View.GONE

            when (note.type) {
                "text" -> {
                    tvContent.visibility = View.VISIBLE
                    tvContent.text = note.content
                }
                "checklist" -> {
                    checklistContainer.visibility = View.VISIBLE
                    checklistContainer.removeAllViews()
                    note.items.forEachIndexed { index, item ->
                        val row = LayoutInflater.from(itemView.context)
                            .inflate(R.layout.item_checklist_row, checklistContainer, false)
                        val checkbox = row.findViewById<CheckBox>(R.id.checkbox)
                        val tvText = row.findViewById<TextView>(R.id.tvItemText)

                        checkbox.isChecked = item.checked
                        tvText.text = item.text

                        if (item.checked) {
                            tvText.paintFlags = tvText.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
                            tvText.alpha = 0.5f
                        } else {
                            tvText.paintFlags = tvText.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
                            tvText.alpha = 1f
                        }

                        checkbox.setOnClickListener {
                            onToggleCheck(note.id, index)
                        }

                        checklistContainer.addView(row)
                    }
                }
                "options" -> {
                    optionsContainer.visibility = View.VISIBLE
                    optionsContainer.removeAllViews()

                    // Question
                    if (note.question.isNotEmpty()) {
                        val questionView = TextView(itemView.context).apply {
                            text = note.question
                            textSize = 13f
                            setTextColor(tvTitle.currentTextColor)
                            setPadding(0, 0, 0, 8)
                        }
                        optionsContainer.addView(questionView)
                    }

                    note.options.forEachIndexed { index, option ->
                        val row = LayoutInflater.from(itemView.context)
                            .inflate(R.layout.item_option_row, optionsContainer, false)
                        val radioBtn = row.findViewById<RadioButton>(R.id.radioBtn)
                        val tvText = row.findViewById<TextView>(R.id.tvOptionText)

                        radioBtn.isChecked = note.selectedOption == index
                        tvText.text = option.text

                        radioBtn.setOnClickListener {
                            onSelectOption(note.id, index)
                        }
                        row.setOnClickListener {
                            onSelectOption(note.id, index)
                        }

                        optionsContainer.addView(row)
                    }
                }
            }

            // Timestamp
            note.updated_at?.let { ts ->
                val sdf = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())
                tvTime.text = sdf.format(ts.toDate())
            } ?: run {
                tvTime.text = ""
            }

            // Actions
            btnEdit.setOnClickListener { onEdit(note) }
            btnDelete.setOnClickListener { onDelete(note) }
        }
    }

    class NoteDiffCallback : DiffUtil.ItemCallback<Note>() {
        override fun areItemsTheSame(oldItem: Note, newItem: Note): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: Note, newItem: Note): Boolean {
            return oldItem == newItem
        }
    }
}
