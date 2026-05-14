package com.ubnote.app.dialog

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageButton
import android.widget.LinearLayout
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.Chip
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.ubnote.app.R
import com.ubnote.app.model.ChecklistItem
import com.ubnote.app.model.Note
import com.ubnote.app.model.OptionItem

class AddEditNoteDialog : BottomSheetDialogFragment() {

    private var note: Note? = null
    private var isEditMode = false
    private var onSave: ((Note) -> Unit)? = null
    private var onUpdate: ((String, Map<String, Any?>) -> Unit)? = null

    companion object {
        fun newAddInstance(onSave: (Note) -> Unit): AddEditNoteDialog {
            return AddEditNoteDialog().apply {
                this.onSave = onSave
                this.isEditMode = false
            }
        }

        fun newEditInstance(note: Note, onUpdate: (String, Map<String, Any?>) -> Unit): AddEditNoteDialog {
            return AddEditNoteDialog().apply {
                this.note = note
                this.onUpdate = onUpdate
                this.isEditMode = true
            }
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        return inflater.inflate(R.layout.dialog_add_edit_note, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val tvDialogTitle = view.findViewById<android.widget.TextView>(R.id.tvDialogTitle)
        val etTitle = view.findViewById<TextInputEditText>(R.id.etTitle)
        val chipText = view.findViewById<Chip>(R.id.chipText)
        val chipChecklist = view.findViewById<Chip>(R.id.chipChecklist)
        val chipOptions = view.findViewById<Chip>(R.id.chipOptions)
        val chipGroupType = view.findViewById<com.google.android.material.chip.ChipGroup>(R.id.chipGroupType)
        val tilContent = view.findViewById<TextInputLayout>(R.id.tilContent)
        val etContent = view.findViewById<TextInputEditText>(R.id.etContent)
        val checklistInputContainer = view.findViewById<LinearLayout>(R.id.checklistInputContainer)
        val checklistItemsLayout = view.findViewById<LinearLayout>(R.id.checklistItemsLayout)
        val btnAddChecklistItem = view.findViewById<MaterialButton>(R.id.btnAddChecklistItem)
        val optionsInputContainer = view.findViewById<LinearLayout>(R.id.optionsInputContainer)
        val etQuestion = view.findViewById<TextInputEditText>(R.id.etQuestion)
        val optionItemsLayout = view.findViewById<LinearLayout>(R.id.optionItemsLayout)
        val btnAddOption = view.findViewById<MaterialButton>(R.id.btnAddOption)
        val btnCancel = view.findViewById<MaterialButton>(R.id.btnCancel)
        val btnSave = view.findViewById<MaterialButton>(R.id.btnSave)

        var currentType = "text"

        fun addEditableRow(container: LinearLayout, text: String = ""): View {
            val row = LayoutInflater.from(requireContext())
                .inflate(R.layout.item_editable_row, container, false)
            val et = row.findViewById<EditText>(R.id.etItemText)
            val btnRemove = row.findViewById<ImageButton>(R.id.btnRemove)
            et.setText(text)
            btnRemove.setOnClickListener {
                if (container.childCount > 1) {
                    container.removeView(row)
                }
            }
            container.addView(row)
            return row
        }

        fun showFieldsForType(type: String) {
            currentType = type
            tilContent.visibility = if (type == "text") View.VISIBLE else View.GONE
            checklistInputContainer.visibility = if (type == "checklist") View.VISIBLE else View.GONE
            optionsInputContainer.visibility = if (type == "options") View.VISIBLE else View.GONE
        }

        // Type chip listeners
        chipGroupType.setOnCheckedStateChangeListener { _, checkedIds ->
            when {
                checkedIds.contains(R.id.chipText) -> showFieldsForType("text")
                checkedIds.contains(R.id.chipChecklist) -> showFieldsForType("checklist")
                checkedIds.contains(R.id.chipOptions) -> showFieldsForType("options")
            }
        }

        // Add item buttons
        btnAddChecklistItem.setOnClickListener { addEditableRow(checklistItemsLayout) }
        btnAddOption.setOnClickListener { addEditableRow(optionItemsLayout) }

        // Pre-populate for edit mode
        if (isEditMode && note != null) {
            val n = note!!
            tvDialogTitle.text = getString(R.string.edit_note)
            etTitle.setText(n.title)
            currentType = n.type

            // Disable type switching in edit mode
            chipGroupType.visibility = View.GONE

            when (n.type) {
                "text" -> {
                    showFieldsForType("text")
                    etContent.setText(n.content)
                }
                "checklist" -> {
                    showFieldsForType("checklist")
                    n.items.forEach { item ->
                        addEditableRow(checklistItemsLayout, item.text)
                    }
                }
                "options" -> {
                    showFieldsForType("options")
                    etQuestion.setText(n.question)
                    n.options.forEach { opt ->
                        addEditableRow(optionItemsLayout, opt.text)
                    }
                }
            }
        } else {
            // Add default rows for new note
            addEditableRow(checklistItemsLayout)
            addEditableRow(optionItemsLayout)
            addEditableRow(optionItemsLayout)
        }

        // Cancel
        btnCancel.setOnClickListener { dismiss() }

        // Save
        btnSave.setOnClickListener {
            val title = etTitle.text?.toString()?.trim() ?: ""
            if (title.isEmpty()) {
                etTitle.error = "Title required"
                return@setOnClickListener
            }

            if (isEditMode && note != null) {
                val updates = mutableMapOf<String, Any?>("title" to title)

                when (note!!.type) {
                    "text" -> {
                        updates["content"] = etContent.text?.toString()?.trim() ?: ""
                    }
                    "checklist" -> {
                        val items = mutableListOf<Map<String, Any>>()
                        for (i in 0 until checklistItemsLayout.childCount) {
                            val row = checklistItemsLayout.getChildAt(i)
                            val text = row.findViewById<EditText>(R.id.etItemText).text?.toString()?.trim() ?: ""
                            if (text.isNotEmpty()) {
                                val wasChecked = if (i < note!!.items.size) note!!.items[i].checked else false
                                items.add(hashMapOf("text" to text, "checked" to wasChecked))
                            }
                        }
                        updates["items"] = items
                    }
                    "options" -> {
                        updates["question"] = etQuestion.text?.toString()?.trim() ?: ""
                        val opts = mutableListOf<Map<String, String>>()
                        for (i in 0 until optionItemsLayout.childCount) {
                            val row = optionItemsLayout.getChildAt(i)
                            val text = row.findViewById<EditText>(R.id.etItemText).text?.toString()?.trim() ?: ""
                            if (text.isNotEmpty()) {
                                opts.add(hashMapOf("text" to text))
                            }
                        }
                        updates["options"] = opts
                    }
                }

                onUpdate?.invoke(note!!.id, updates)
            } else {
                val newNote = Note(type = currentType, title = title)

                when (currentType) {
                    "text" -> {
                        val content = etContent.text?.toString()?.trim() ?: ""
                        if (content.isEmpty()) {
                            etContent.error = "Content required"
                            return@setOnClickListener
                        }
                        newNote.content = content
                    }
                    "checklist" -> {
                        val items = mutableListOf<ChecklistItem>()
                        for (i in 0 until checklistItemsLayout.childCount) {
                            val row = checklistItemsLayout.getChildAt(i)
                            val text = row.findViewById<EditText>(R.id.etItemText).text?.toString()?.trim() ?: ""
                            if (text.isNotEmpty()) {
                                items.add(ChecklistItem(text = text))
                            }
                        }
                        if (items.isEmpty()) return@setOnClickListener
                        newNote.items = items
                    }
                    "options" -> {
                        val question = etQuestion.text?.toString()?.trim() ?: ""
                        if (question.isEmpty()) {
                            etQuestion.error = "Question required"
                            return@setOnClickListener
                        }
                        val opts = mutableListOf<OptionItem>()
                        for (i in 0 until optionItemsLayout.childCount) {
                            val row = optionItemsLayout.getChildAt(i)
                            val text = row.findViewById<EditText>(R.id.etItemText).text?.toString()?.trim() ?: ""
                            if (text.isNotEmpty()) {
                                opts.add(OptionItem(text = text))
                            }
                        }
                        if (opts.size < 2) return@setOnClickListener
                        newNote.question = question
                        newNote.options = opts
                    }
                }

                onSave?.invoke(newNote)
            }

            dismiss()
        }
    }

    override fun getTheme(): Int = R.style.Theme_UBNote_BottomSheet
}
