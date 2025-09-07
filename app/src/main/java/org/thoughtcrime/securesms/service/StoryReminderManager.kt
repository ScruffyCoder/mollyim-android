package org.thoughtcrime.securesms.service

import android.app.Application
import android.content.Context
import android.content.Intent
import androidx.annotation.WorkerThread
import org.signal.core.util.logging.Log
import org.thoughtcrime.securesms.database.SignalDatabase
import org.thoughtcrime.securesms.dependencies.AppDependencies
import org.thoughtcrime.securesms.stories.Stories
import java.util.concurrent.TimeUnit

/**
 * Add recurring reminder when there exists at least one story received that has not been viewed.
 * Source: ExpiringStoriesManager
 */
class StoryReminderManager(
  val application: Application
) : TimedEventManager<StoryReminderManager.Event>(application, "StoryReminderManager") {

  companion object {
    private val TAG = Log.tag(StoryReminderManager::class.java)

    private val STORY_REMINDER_INTERVAL = TimeUnit.HOURS.toMillis(2)
  }

  private val mmsDatabase = SignalDatabase.messages

  init {
    scheduleIfNecessary()
  }

  @WorkerThread
  override fun getNextClosestEvent(): Event? {
    return Event(STORY_REMINDER_INTERVAL)
  }

  @WorkerThread
  override fun executeEvent(event: Event) {
    if (!Stories.isFeatureEnabled()) {
      // If Stories are disabled, just return.
      // Probably should be enabling/disabling the event itself instead, but at least it's a simple task that runs occasionally.
      return
    }

    // Do a SQL EXISTS query to find at least one unread Story received from another user.
    val remind = mmsDatabase.existsUnreadIncomingStories()
    if (remind) {
      // Have UI show a notification reminding them they have unread stories.
      // Clicking the notification should navigate them to the Stories tab.
      Log.d(TAG, "The user has unread stories.")

      // TODO: Call foreground service to display notification to the user.
    }
  }

  @WorkerThread
  override fun getDelayForEvent(event: Event): Long = event.delay

  @WorkerThread
  override fun scheduleAlarm(application: Application, event: Event, delay: Long) {
    setAlarm(application, delay, StoryReminderAlarm::class.java)
  }

  data class Event(val delay: Long)

  class StoryReminderAlarm : ExportedBroadcastReceiver() {

    companion object {
      private val TAG = Log.tag(StoryReminderAlarm::class.java)
    }

    override fun onReceiveUnlock(context: Context?, intent: Intent?) {
      Log.d(TAG, "onReceive()")
      AppDependencies.storyReminderManager.scheduleIfNecessary()
    }
  }
}
