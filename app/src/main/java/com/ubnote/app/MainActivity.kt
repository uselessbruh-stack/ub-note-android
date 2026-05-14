package com.ubnote.app

import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import android.view.View
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.google.firebase.auth.FirebaseAuth
import com.ubnote.app.adapter.NoteAdapter
import com.ubnote.app.databinding.ActivityMainBinding
import com.ubnote.app.dialog.AddEditNoteDialog
import com.ubnote.app.model.Note
import com.ubnote.app.viewmodel.NoteViewModel
import java.util.Calendar

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val viewModel: NoteViewModel by viewModels()
    private lateinit var noteAdapter: NoteAdapter
    private val auth = FirebaseAuth.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Check if user is authenticated with a real account
        if (!viewModel.isUserSignedIn()) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Load saved theme
        val prefs = getSharedPreferences("ub_note_prefs", MODE_PRIVATE)
        val isDark = prefs.getBoolean("dark_mode", isSystemDarkMode())
        applyTheme(isDark)

        setupGreeting()
        setupRecyclerView()
        setupListeners()
        setupObservers()

        // Start listening for notes
        viewModel.startListening()
    }

    private fun isSystemDarkMode(): Boolean {
        return (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    }

    private fun applyTheme(isDark: Boolean) {
        AppCompatDelegate.setDefaultNightMode(
            if (isDark) AppCompatDelegate.MODE_NIGHT_YES
            else AppCompatDelegate.MODE_NIGHT_NO
        )
    }

    private fun setupGreeting() {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val timeGreeting = when {
            hour < 12 -> getString(R.string.good_morning)
            hour < 17 -> getString(R.string.good_afternoon)
            else -> getString(R.string.good_evening)
        }

        // Set initial greeting, then fetch name from Firestore
        val fallbackName = auth.currentUser?.displayName?.takeIf { it.isNotBlank() }
            ?: auth.currentUser?.email?.substringBefore("@")
            ?: "User"
        binding.tvGreeting.text = "$timeGreeting, $fallbackName"

        // Fetch name from Firestore (more reliable)
        viewModel.getUserName { name ->
            runOnUiThread {
                val displayName = name?.takeIf { it.isNotBlank() } ?: fallbackName
                binding.tvGreeting.text = "$timeGreeting, $displayName"
            }
        }
    }

    private fun setupRecyclerView() {
        noteAdapter = NoteAdapter(
            onEdit = { note -> showEditDialog(note) },
            onDelete = { note -> showDeleteConfirmation(note) },
            onToggleCheck = { noteId, index ->
                val note = viewModel.notes.value?.find { it.id == noteId }
                if (note != null) {
                    viewModel.toggleChecklistItem(noteId, note.items, index)
                }
            },
            onSelectOption = { noteId, index ->
                viewModel.selectOption(noteId, index)
            }
        )

        binding.rvNotes.apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            adapter = noteAdapter
            setHasFixedSize(false)
        }
    }

    private fun setupListeners() {
        // FAB - Add Note
        binding.fabAddNote.setOnClickListener {
            val dialog = AddEditNoteDialog.newAddInstance { note ->
                viewModel.addNote(note) { success ->
                    runOnUiThread {
                        if (success) showSnackbar(getString(R.string.note_created))
                        else showSnackbar("Failed to create note")
                    }
                }
            }
            dialog.show(supportFragmentManager, "add_note")
        }

        // Theme toggle
        binding.btnThemeToggle.setOnClickListener {
            val isDark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
            val newDark = !isDark
            getSharedPreferences("ub_note_prefs", MODE_PRIVATE)
                .edit()
                .putBoolean("dark_mode", newDark)
                .apply()
            applyTheme(newDark)
        }

        // Logout button
        binding.btnLogout.setOnClickListener {
            MaterialAlertDialogBuilder(this)
                .setTitle(getString(R.string.logout))
                .setMessage("Are you sure you want to sign out?")
                .setNegativeButton(getString(R.string.cancel), null)
                .setPositiveButton(getString(R.string.logout)) { _, _ ->
                    auth.signOut()
                    // Clear remember me preference
                    getSharedPreferences("ub_note_prefs", MODE_PRIVATE)
                        .edit()
                        .putBoolean("remember_me", false)
                        .apply()
                    startActivity(Intent(this, LoginActivity::class.java))
                    finish()
                }
                .show()
        }
    }

    private fun setupObservers() {
        viewModel.notes.observe(this) { notes ->
            noteAdapter.submitList(notes)

            if (notes.isEmpty()) {
                binding.emptyState.visibility = View.VISIBLE
                binding.rvNotes.visibility = View.GONE
                binding.tvNotesCount.visibility = View.GONE
            } else {
                binding.emptyState.visibility = View.GONE
                binding.rvNotes.visibility = View.VISIBLE
                binding.tvNotesCount.visibility = View.VISIBLE
                binding.tvNotesCount.text = getString(R.string.your_notes, notes.size)
            }
        }
    }

    private fun showEditDialog(note: Note) {
        val dialog = AddEditNoteDialog.newEditInstance(note) { noteId, updates ->
            viewModel.updateNote(noteId, updates) { success ->
                runOnUiThread {
                    if (success) showSnackbar(getString(R.string.note_updated))
                    else showSnackbar("Failed to update note")
                }
            }
        }
        dialog.show(supportFragmentManager, "edit_note")
    }

    private fun showDeleteConfirmation(note: Note) {
        MaterialAlertDialogBuilder(this)
            .setTitle(getString(R.string.delete_confirm))
            .setMessage(getString(R.string.delete_confirm_msg))
            .setNegativeButton(getString(R.string.cancel), null)
            .setPositiveButton(getString(R.string.delete)) { _, _ ->
                viewModel.deleteNote(note.id) { success ->
                    runOnUiThread {
                        if (success) showSnackbar(getString(R.string.note_deleted))
                        else showSnackbar("Failed to delete note")
                    }
                }
            }
            .show()
    }

    private fun showSnackbar(message: String) {
        Snackbar.make(binding.root, message, Snackbar.LENGTH_SHORT)
            .setBackgroundTint(getColor(R.color.dark_bg_secondary))
            .setTextColor(getColor(R.color.dark_text_primary))
            .show()
    }

    override fun onDestroy() {
        super.onDestroy()
        viewModel.stopListening()
    }
}
