package com.ubnote.app.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.ViewModel
import com.ubnote.app.model.ChecklistItem
import com.ubnote.app.model.Note
import com.ubnote.app.repository.NoteRepository

class NoteViewModel : ViewModel() {

    private val repository = NoteRepository()

    val notes: LiveData<List<Note>> = repository.notes
    val userId: LiveData<String?> = repository.userId

    fun isUserSignedIn(): Boolean = repository.isUserSignedIn()

    fun signInWithEmail(email: String, password: String, onComplete: (Boolean, String?) -> Unit) {
        repository.signInWithEmail(email, password, onComplete)
    }

    fun signUpWithEmail(email: String, password: String, name: String = "", onComplete: (Boolean, String?) -> Unit) {
        repository.signUpWithEmail(email, password, name, onComplete)
    }

    fun getUserName(onComplete: (String?) -> Unit) {
        repository.getUserName(onComplete)
    }

    fun signOut() {
        repository.signOut()
    }

    fun startListening() {
        repository.startListening()
    }

    fun stopListening() {
        repository.stopListening()
    }

    fun addNote(note: Note, onComplete: (Boolean) -> Unit) {
        repository.addNote(note, onComplete)
    }

    fun updateNote(noteId: String, updates: Map<String, Any?>, onComplete: (Boolean) -> Unit) {
        repository.updateNote(noteId, updates, onComplete)
    }

    fun deleteNote(noteId: String, onComplete: (Boolean) -> Unit) {
        repository.deleteNote(noteId, onComplete)
    }

    fun toggleChecklistItem(noteId: String, items: List<ChecklistItem>, index: Int) {
        repository.toggleChecklistItem(noteId, items, index)
    }

    fun selectOption(noteId: String, index: Int) {
        repository.selectOption(noteId, index)
    }

    override fun onCleared() {
        super.onCleared()
        repository.stopListening()
    }
}
