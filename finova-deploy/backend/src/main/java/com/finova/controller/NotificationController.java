package com.finova.controller;

import com.finova.dto.Responses.*;
import com.finova.security.AuthUser;
import com.finova.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {
    private final NotificationService notificationService;

    @GetMapping
    public NotificationListResponse list(@AuthenticationPrincipal AuthUser user,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "10") int size) {
        return notificationService.list(user.id(), Math.max(page, 0), Math.min(Math.max(size, 1), 100));
    }

    @PutMapping("/{id}/read")
    public MessageResponse markRead(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        notificationService.markRead(user.id(), id);
        return new MessageResponse("Marked as read");
    }

    @PutMapping("/read-all")
    public MessageResponse markAllRead(@AuthenticationPrincipal AuthUser user) {
        notificationService.markAllRead(user.id());
        return new MessageResponse("All notifications marked as read");
    }
}
