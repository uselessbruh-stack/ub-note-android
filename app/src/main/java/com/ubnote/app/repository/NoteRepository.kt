package com.ubnote.app.repository

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.userProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.ubnote.app.model.ChecklistItem
import com.ubnote.app.model.Note
import com.ubnote.app.model.OptionItem

class NoteRepository {

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private val notesCollection = db.collection("notes")

    private val _notes = MutableLiveData<List<Note>>()
    val notes: LiveData<List<Note>> = _notes

    private val _userId = MutableLiveData<String?>()
    val userId: LiveData<String?> = _userId

    private var listenerRegistration: ListenerRegistration? = null

    init {
        _userId.value = auth.currentUser?.uid
    }

    /**
     * Returns true only if the user is signed in with a "real" account (not anonymous).
     */
    fun isUserSignedIn(): Boolean {
        val user = auth.currentUser
        return user != null && !user.isAnonymous
    }

    fun signInWithEmail(email: String, password: String, onComplete: (Boolean, String?) -> Unit) {
        auth.signInWithEmailAndPassword(email, password)
            .addOnSuccessListener { result ->
                _userId.value = result.user?.uid
                onComplete(true, null)
            }
            .addOnFailureListener { exception ->
                onComplete(false, exception.message)
            }
    }

    fun signUpWithEmail(email: String, password: String, name: String = "", onComplete: (Boolean, String?) -> Unit) {
        auth.createUserWithEmailAndPassword(email, password)
            .addOnSuccessListener { result ->
                _userId.value = result.user?.uid
                val user = result.user
                if (user != null && name.isNotBlank()) {
                    // Update Firebase Auth profile
                    val profileUpdates = userProfileChangeRequest {
                        displayName = name.trim()
                    }
                    user.updateProfile(profileUpdates).addOnCompleteListener {
                        // Also save to Firestore users collection
                        val userData = hashMapOf<String, Any>(
                            "name" to name.trim(),
                            "email" to email.trim(),
                            "createdAt" to com.google.firebase.firestore.FieldValue.serverTimestamp()
                        )
                        db.collection("users").document(user.uid)
                            .set(userData)
                            .addOnCompleteListener {
                                onComplete(true, null)
                            }
                    }
                } else {
                    onComplete(true, null)
                }
            }
            .addOnFailureListener { exception ->
                onComplete(false, exception.message)
            }
    }

    fun getUserName(onComplete: (String?) -> Unit) {
        val uid = auth.currentUser?.uid ?: return onComplete(null)
        db.collection("users").document(uid).get()
            .addOnSuccessListener { doc ->
                onComplete(doc.getString("name"))
            }
            .addOnFailureListener {
                // Fall back to Firebase Auth displayName
                onComplete(auth.currentUser?.displayName)
            }
    }

    fun signOut() {
        auth.signOut()
        _userId.value = null
        _notes.value = emptyList()
        stopListening()
    }

    fun startListening() {
        val uid = auth.currentUser?.uid ?: return

        listenerRegistration?.remove()

        listenerRegistration = notesCollection
            .whereEqualTo("userId", uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    return@addSnapshotListener
                }

                val notesList = snapshot?.documents?.mapNotNull { doc ->
                    try {
                        val note = Note(
                            id = doc.id,
                            userId = doc.getString("userId") ?: "",
                            type = doc.getString("type") ?: "text",
                            title = doc.getString("title") ?: "",
                            content = doc.getString("content") ?: "",
                            question = doc.getString("question") ?: "",
                            selectedOption = doc.getLong("selectedOption")?.toInt(),
                            created_at = doc.getTimestamp("created_at"),
                            updated_at = doc.getTimestamp("updated_at")
                        )

                        @Suppress("UNCHECKED_CAST")
                        val itemsList = doc.get("items") as? List<Map<String, Any>>
                        if (itemsList != null) {
                            note.items = itemsList.map { item ->
                                ChecklistItem(
                                    text = item["text"] as? String ?: "",
                                    checked = item["checked"] as? Boolean ?: false
                                )
                            }
                        }

                        @Suppress("UNCHECKED_CAST")
                        val optionsList = doc.get("options") as? List<Map<String, Any>>
                        if (optionsList != null) {
                            note.options = optionsList.map { opt ->
                                OptionItem(text = opt["text"] as? String ?: "")
                            }
                        }

                        note
                    } catch (e: Exception) {
                        null
                    }
                }?.sortedBy {
                    it.created_at?.toDate()?.time ?: 0L
                } ?: emptyList()

                _notes.postValue(notesList)
            }
    }

    fun stopListening() {
        listenerRegistration?.remove()
        listenerRegistration = null
    }

    fun addNote(note: Note, onComplete: (Boolean) -> Unit) {
        val uid = auth.currentUser?.uid ?: return onComplete(false)

        val data = hashMapOf<String, Any?>(
            "userId" to uid,
            "type" to note.type,
            "title" to note.title,
            "created_at" to com.google.firebase.firestore.FieldValue.serverTimestamp(),
            "updated_at" to com.google.firebase.firestore.FieldValue.serverTimestamp()
        )

        when (note.type) {
            "text" -> data["content"] = note.content
            "checklist" -> data["items"] = note.items.map {
                hashMapOf("text" to it.text, "checked" to it.checked)
            }
            "options" -> {
                data["question"] = note.question
                data["options"] = note.options.map { hashMapOf("text" to it.text) }
                data["selectedOption"] = null
            }
        }

        notesCollection.add(data)
            .addOnSuccessListener { onComplete(true) }
            .addOnFailureListener { onComplete(false) }
    }

    fun updateNote(noteId: String, updates: Map<String, Any?>, onComplete: (Boolean) -> Unit) {
        val data = updates.toMutableMap()
        // Removed updating updated_at here to prevent reshuffling on every small toggle
        // data["updated_at"] = com.google.firebase.firestore.FieldValue.serverTimestamp()

        notesCollection.document(noteId)
            .update(data.filterValues { it != null } as Map<String, Any>)
            .addOnSuccessListener { onComplete(true) }
            .addOnFailureListener { onComplete(false) }
    }

    fun deleteNote(noteId: String, onComplete: (Boolean) -> Unit) {
        notesCollection.document(noteId)
            .delete()
            .addOnSuccessListener { onComplete(true) }
            .addOnFailureListener { onComplete(false) }
    }

    fun toggleChecklistItem(noteId: String, items: List<ChecklistItem>, index: Int) {
        val updatedItems = items.toMutableList()
        updatedItems[index] = updatedItems[index].copy(checked = !updatedItems[index].checked)

        val data = mapOf<String, Any>(
            "items" to updatedItems.map { hashMapOf("text" to it.text, "checked" to it.checked) }
        )
        updateNote(noteId, data) {}
    }

    fun selectOption(noteId: String, index: Int) {
        updateNote(noteId, mapOf("selectedOption" to index)) {}
    }
}
