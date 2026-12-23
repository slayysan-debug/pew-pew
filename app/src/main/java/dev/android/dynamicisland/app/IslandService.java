package dev.android.dynamicisland.app;

import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.AccessibilityEvent;
import dev.android.dynamicisland.island.IslandController;

public final class IslandService extends AccessibilityService {
    @Override protected void onServiceConnected() {
        Lyrics.attach(this);
        IslandController.init(this, getClassLoader());
    }
    @Override public void onAccessibilityEvent(AccessibilityEvent e) {}
    @Override public void onInterrupt() {}
    @Override public boolean onUnbind(android.content.Intent i) { Lyrics.detach(); return false; }
}
