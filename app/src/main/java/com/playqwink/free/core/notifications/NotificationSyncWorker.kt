package com.playqwink.free.core.notifications

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import com.playqwink.free.core.prefs.UserPreferences
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.tasks.await

@HiltWorker
class NotificationSyncWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val auth: FirebaseAuth,
    private val db: FirebaseDatabase,
    private val prefs: UserPreferences,
    private val helper: LocalNotificationHelper
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        if (!prefs.state.value.notificationsEnabled) return Result.success()
        val uid = auth.currentUser?.uid ?: return Result.success()
        return try {
            val snap = db.getReference("notifications/users/$uid")
                .orderByChild("read")
                .equalTo(false)
                .limitToLast(5)
                .get()
                .await()
            snap.children.forEach { child ->
                val title = child.child("title").getValue(String::class.java).orEmpty()
                val body = child.child("body").getValue(String::class.java).orEmpty()
                val notified = child.child("notified").getValue(Boolean::class.java) ?: false
                if (!notified && title.isNotBlank()) {
                    helper.showNotification(child.key.hashCode(), title, body, true)
                    child.ref.child("notified").setValue(true)
                }
            }
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }
}
