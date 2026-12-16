package org.enthusia.tags;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class PlayerTagData {
    private final Set<String> ownedTags = ConcurrentHashMap.newKeySet();
    // UI ownership can be optimistic. Never derive additional entitlements from an in-flight write.
    private final Set<String> persistedTags = ConcurrentHashMap.newKeySet();

    private volatile String selectedTag;
    private volatile boolean vanished;

    void confirm(String tag) { persistedTags.add(tag); }
    void forget(String tag) { persistedTags.remove(tag); }
    boolean ownsPersisted(String tag) { return persistedTags.contains(tag) && ownedTags.contains(tag); }

    public Set<String> getOwnedTags() {
        return ownedTags;
    }

    public String getSelectedTag() {
        return selectedTag;
    }

    public void setSelectedTag(String selectedTag) {
        this.selectedTag = selectedTag;
    }

    public boolean isVanished() {
        return vanished;
    }

    public void setVanished(boolean vanished) {
        this.vanished = vanished;
    }
}
