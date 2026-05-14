package com.ubnote.app.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.ServerTimestamp

data class Note(
    @DocumentId
    var id: String = "",
    var userId: String = "",
    var type: String = "text", // "text", "checklist", "options"
    var title: String = "",
    var content: String = "", // for text type
    var items: List<ChecklistItem> = emptyList(), // for checklist type
    var question: String = "", // for options type
    var options: List<OptionItem> = emptyList(), // for options type
    var selectedOption: Int? = null,
    @ServerTimestamp
    var created_at: Timestamp? = null,
    @ServerTimestamp
    var updated_at: Timestamp? = null
)

data class ChecklistItem(
    var text: String = "",
    var checked: Boolean = false
)

data class OptionItem(
    var text: String = ""
)
