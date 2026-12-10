package com.finova.service;

import com.finova.dto.Responses.*;
import com.finova.enums.NotificationType;

public interface NotificationService {
    void notifyUser(Long userId, NotificationType type, String title, String message, boolean sendEmail);
    void notifyManagers(NotificationType type, String title, String message);
    NotificationListResponse list(Long userId, int page, int size);
    void markRead(Long userId, Long notificationId);
    void markAllRead(Long userId);
}
