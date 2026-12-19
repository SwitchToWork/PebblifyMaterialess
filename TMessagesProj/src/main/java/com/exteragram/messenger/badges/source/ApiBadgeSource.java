package com.exteragram.messenger.badges.source;

import com.exteragram.messenger.api.dto.BadgeDTO;
import com.exteragram.messenger.api.model.ProfileStatus;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class ApiBadgeSource {

    private volatile ConcurrentHashMap<Long, BadgeInfo> cache = new ConcurrentHashMap<>();

    public BadgeDTO getBadge(long id, boolean isUser) {
        BadgeInfo info = cache.get(Long.valueOf(id));
        return info == null ? null : info.getBadge();
    }

    public boolean isDeveloper(long id) {
        BadgeInfo info = cache.get(Long.valueOf(id));
        return info != null && info.getStatus() == ProfileStatus.DEVELOPER;
    }

    public boolean canChangeBadge(long id) {
        BadgeInfo info = cache.get(Long.valueOf(id));
        return (info != null && info.getCanChangeBadge()) || isDeveloper(id);
    }

    public BadgeInfo getInfo(long id) {
        return cache.get(Long.valueOf(id));
    }

    public synchronized void put(long id, BadgeInfo info) {
        if (info == null) {
            cache.remove(Long.valueOf(id));
        } else {
            cache.put(Long.valueOf(id), info);
        }
    }

    public synchronized void replaceAll(Map<Long, BadgeInfo> badges) {
        cache = new ConcurrentHashMap<>(badges);
    }

    public synchronized void clear() {
        cache.clear();
    }
}
