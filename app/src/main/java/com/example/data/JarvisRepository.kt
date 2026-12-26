package com.example.data

import kotlinx.coroutines.flow.Flow

class JarvisRepository(private val dao: JarvisDao) {
    val conversations: Flow<List<ConversationEntity>> = dao.observeConversations()
    val memories: Flow<List<MemoryEntity>> = dao.observeMemories()
    val documents: Flow<List<PdfDocumentEntity>> = dao.observeDocuments()
    val notes: Flow<List<NoteEntity>> = dao.observeNotes()
    val tasks: Flow<List<TaskEntity>> = dao.observeTasks()
    val reminders: Flow<List<ReminderEntity>> = dao.observeReminders()

    fun observeMessages(conversationId: Long): Flow<List<ChatMessageEntity>> =
        dao.observeMessages(conversationId)

    suspend fun getRecentMessages(conversationId: Long, limit: Int = 14): List<ChatMessageEntity> =
        dao.getRecentMessages(conversationId, limit).reversed()

    suspend fun createConversation(title: String, provider: String, model: String): Long =
        dao.insertConversation(ConversationEntity(title = title, providerUsed = provider, modelUsed = model))

    suspend fun updateConversationMeta(id: Long, title: String, provider: String, model: String) =
        dao.updateConversationMeta(id, title, provider, model, System.currentTimeMillis())

    suspend fun touchConversation(id: Long, provider: String, model: String) =
        dao.touchConversation(id, provider, model, System.currentTimeMillis())

    suspend fun deleteConversation(id: Long) = dao.deleteConversation(id)

    suspend fun addMessage(message: ChatMessageEntity): Long = dao.insertMessage(message)

    suspend fun getTopMemories(limit: Int = 20): List<MemoryEntity> = dao.getTopMemories(limit)
    suspend fun addMemory(category: String, content: String, importance: Int = 2): Long =
        dao.insertMemory(MemoryEntity(category = category, content = content.trim(), importance = importance))
    suspend fun updateMemory(memory: MemoryEntity) =
        dao.updateMemory(memory.copy(updatedAt = System.currentTimeMillis()))
    suspend fun deleteMemory(memory: MemoryEntity) = dao.deleteMemory(memory)

    suspend fun addDocument(doc: PdfDocumentEntity): Long = dao.insertDocument(doc)
    suspend fun updateDocumentSummary(id: Long, summary: String) = dao.updateDocumentSummary(id, summary)
    suspend fun deleteDocument(doc: PdfDocumentEntity) = dao.deleteDocument(doc)

    suspend fun addNote(title: String, body: String, category: String): Long =
        dao.insertNote(NoteEntity(title = title.trim(), body = body.trim(), category = category.trim().ifEmpty { "General" }))
    suspend fun updateNote(note: NoteEntity) =
        dao.updateNote(note.copy(updatedAt = System.currentTimeMillis()))
    suspend fun deleteNote(note: NoteEntity) = dao.deleteNote(note)

    suspend fun addTask(title: String, priority: String, dueDateMillis: Long? = null): Long =
        dao.insertTask(TaskEntity(title = title.trim(), priority = priority, dueDateMillis = dueDateMillis))
    suspend fun toggleTask(task: TaskEntity) = dao.updateTask(task.copy(isCompleted = !task.isCompleted))
    suspend fun deleteTask(task: TaskEntity) = dao.deleteTask(task)

    suspend fun addReminder(title: String, triggerAtMillis: Long): Long =
        dao.insertReminder(ReminderEntity(title = title.trim(), triggerAtMillis = triggerAtMillis))
    suspend fun markReminderTriggered(id: Long) = dao.markReminderTriggered(id)
    suspend fun deleteReminder(reminder: ReminderEntity) = dao.deleteReminder(reminder)
}
