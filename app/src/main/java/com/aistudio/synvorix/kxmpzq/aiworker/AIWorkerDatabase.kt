package com.aistudio.synvorix.kxmpzq.aiworker

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Entity(tableName = "ai_worker_tasks")
data class TaskEntity(
    @PrimaryKey val id: String,
    val taskName: String,
    val clientName: String,
    val status: String,
    val clientMessage: String,
    val deadline: Long,
    val paymentAmount: Double,
    val platform: String = "Fiverr",
    val taskType: String = WorkerTaskType.CONTENT.name,
    val generatedOutput: String = "",
    val thumbnailPath: String = "",
    val lastStatusNote: String = "",
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun toDomain(): AITask = AITask(
        id = id,
        taskName = taskName,
        clientName = clientName,
        status = runCatching { TaskStatus.valueOf(status) }.getOrDefault(TaskStatus.ACTIVE),
        clientMessage = clientMessage,
        deadline = deadline,
        paymentAmount = paymentAmount,
        platform = platform,
        taskType = taskType,
        generatedOutput = generatedOutput,
        thumbnailPath = thumbnailPath,
        lastStatusNote = lastStatusNote
    )

    companion object {
        fun fromDomain(task: AITask): TaskEntity = TaskEntity(
            id = task.id,
            taskName = task.taskName,
            clientName = task.clientName,
            status = task.status.name,
            clientMessage = task.clientMessage,
            deadline = task.deadline,
            paymentAmount = task.paymentAmount,
            platform = task.platform,
            taskType = task.taskType,
            generatedOutput = task.generatedOutput,
            thumbnailPath = task.thumbnailPath,
            lastStatusNote = task.lastStatusNote,
            updatedAt = System.currentTimeMillis()
        )
    }
}

@Entity(tableName = "ai_worker_messages")
data class ClientMessageEntity(
    @PrimaryKey val id: String,
    val taskId: String,
    val sender: String,
    val message: String,
    val isFromAi: Boolean,
    val timestamp: Long
) {
    fun toDomain(): ClientMessage = ClientMessage(
        id = id,
        sender = sender,
        message = message,
        timestamp = timestamp,
        taskId = taskId,
        isFromAi = isFromAi
    )

    companion object {
        fun fromDomain(msg: ClientMessage): ClientMessageEntity = ClientMessageEntity(
            id = msg.id,
            taskId = msg.taskId,
            sender = msg.sender,
            message = msg.message,
            isFromAi = msg.isFromAi,
            timestamp = msg.timestamp
        )
    }
}

@Entity(tableName = "ai_worker_payments")
data class PaymentEntity(
    @PrimaryKey val id: String,
    val taskId: String,
    val amount: Double,
    val status: String,
    val timestamp: Long
) {
    fun toDomain(): PaymentRecord = PaymentRecord(
        taskId = taskId,
        amount = amount,
        status = status,
        timestamp = timestamp
    )

    companion object {
        fun fromDomain(record: PaymentRecord): PaymentEntity = PaymentEntity(
            id = "${record.taskId}_${record.timestamp}",
            taskId = record.taskId,
            amount = record.amount,
            status = record.status,
            timestamp = record.timestamp
        )
    }
}

@Dao
interface TaskDao {
    @Query("SELECT * FROM ai_worker_tasks ORDER BY updatedAt DESC")
    fun observeAllTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM ai_worker_tasks ORDER BY updatedAt DESC")
    suspend fun getAllTasksOnce(): List<TaskEntity>

    @Query("SELECT * FROM ai_worker_tasks WHERE id = :taskId LIMIT 1")
    suspend fun getTaskById(taskId: String): TaskEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTask(task: TaskEntity)

    @Query("UPDATE ai_worker_tasks SET status = :status, lastStatusNote = :note, updatedAt = :updatedAt WHERE id = :taskId")
    suspend fun updateTaskStatus(taskId: String, status: String, note: String, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM ai_worker_tasks WHERE id = :taskId")
    suspend fun deleteTaskById(taskId: String)
}

@Dao
interface ClientMessageDao {
    @Query("SELECT * FROM ai_worker_messages ORDER BY timestamp DESC LIMIT 100")
    fun observeRecentMessages(): Flow<List<ClientMessageEntity>>

    @Query("SELECT * FROM ai_worker_messages WHERE taskId = :taskId ORDER BY timestamp ASC")
    fun observeMessagesForTask(taskId: String): Flow<List<ClientMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ClientMessageEntity)
}

@Dao
interface PaymentDao {
    @Query("SELECT * FROM ai_worker_payments ORDER BY timestamp DESC")
    fun observeAllPayments(): Flow<List<PaymentEntity>>

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM ai_worker_payments WHERE status = 'VERIFIED_PAID'")
    fun observeVerifiedEarningsSum(): Flow<Double>

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM ai_worker_payments WHERE status = 'VERIFIED_PAID'")
    suspend fun getVerifiedEarningsSumOnce(): Double

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayment(payment: PaymentEntity)
}

@Database(
    entities = [
        TaskEntity::class,
        ClientMessageEntity::class,
        PaymentEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AIWorkerDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
    abstract fun clientMessageDao(): ClientMessageDao
    abstract fun paymentDao(): PaymentDao

    companion object {
        @Volatile
        private var INSTANCE: AIWorkerDatabase? = null

        fun getInstance(context: Context): AIWorkerDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AIWorkerDatabase::class.java,
                    "alex_ai_worker.db"
                ).fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

/**
 * Repository layer abstracting Room DAOs from AIWorkerEngine and AIWorkerViewModel.
 */
class AIWorkerRepository(private val db: AIWorkerDatabase) {
    private val taskDao = db.taskDao()
    private val messageDao = db.clientMessageDao()
    private val paymentDao = db.paymentDao()

    val tasksFlow: Flow<List<AITask>> = taskDao.observeAllTasks().map { list ->
        list.map { it.toDomain() }
    }

    val recentMessagesFlow: Flow<List<ClientMessage>> = messageDao.observeRecentMessages().map { list ->
        list.map { it.toDomain() }
    }

    val verifiedEarningsFlow: Flow<Double> = paymentDao.observeVerifiedEarningsSum()

    suspend fun getAllTasksOnce(): List<AITask> = taskDao.getAllTasksOnce().map { it.toDomain() }

    suspend fun getTaskById(taskId: String): AITask? = taskDao.getTaskById(taskId)?.toDomain()

    suspend fun upsertTask(task: AITask) = taskDao.upsertTask(TaskEntity.fromDomain(task))

    suspend fun updateStatus(taskId: String, status: TaskStatus, note: String) {
        taskDao.updateTaskStatus(taskId, status.name, note)
    }

    suspend fun deleteTask(taskId: String) = taskDao.deleteTaskById(taskId)

    suspend fun addMessage(message: ClientMessage) {
        messageDao.insertMessage(ClientMessageEntity.fromDomain(message))
    }

    suspend fun recordPayment(record: PaymentRecord) {
        paymentDao.insertPayment(PaymentEntity.fromDomain(record))
    }

    suspend fun getVerifiedEarningsOnce(): Double = paymentDao.getVerifiedEarningsSumOnce()
}
