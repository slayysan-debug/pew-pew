package dev.android.dynamicisland.app;

import android.service.notification.NotificationListenerService;
import dev.android.dynamicisland.island.source.MediaSource;

public final class MediaAccess extends NotificationListenerService {
    @Override public void onListenerConnected() {
        if (MediaSource.retry != null) MediaSource.retry.run();
    }
}
