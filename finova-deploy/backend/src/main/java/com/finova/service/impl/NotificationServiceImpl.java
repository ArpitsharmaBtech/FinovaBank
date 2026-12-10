package com.finova.service.impl;

import com.finova.dto.Responses.*;
import com.finova.entity.Notification;
import com.finova.enums.NotificationType;
import com.finova.enums.Role;
import com.finova.exception.BusinessException;
import com.finova.repository.NotificationRepository;
import com.finova.repository.UserRepository;
import com.finova.service.NotificationService;
import com.finova.service.EmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {
    private final NotificationRepository repo;
    private final UserRepository userRepo;
    private final EmailService emailService;

    @Override
    @Transactional
    public void notifyUser(Long userId, NotificationType type, String title, String message, boolean sendEmail) {
        repo.save(Notification.builder().userId(userId).title(title).message(message).notificationType(type).readFlag(false).build());
        if (sendEmail) {
            userRepo.findById(userId).ifPresent(u -> sendAfterCommit(u.getEmail(), title, message));
        }
    }

    @Override
    @Transactional
    public void notifyManagers(NotificationType type, String title, String message) {
        userRepo.findByRole(Role.BANK_MANAGER).forEach(m ->
                repo.save(Notification.builder().userId(m.getId()).title(title).message(message).notificationType(type).readFlag(false).build()));
    }

    @Override
    @Transactional(readOnly = true)
    public NotificationListResponse list(Long userId, int page, int size) {
        Page<Notification> p = repo.findByUserIdOrderByCreatedAtDescIdDesc(userId, PageRequest.of(page, size));
        var content = p.getContent().stream().map(n -> new NotificationDto(n.getId(), n.getTitle(), n.getMessage(),
                n.getNotificationType(), n.isReadFlag(), n.getCreatedAt())).toList();
        return new NotificationListResponse(content, p.getNumber(), p.getSize(), p.getTotalElements(), p.getTotalPages(),
                repo.countByUserIdAndReadFlagFalse(userId));
    }

    @Override
    @Transactional
    public void markRead(Long userId, Long notificationId) {
        Notification n = repo.findByIdAndUserId(notificationId, userId).orElseThrow(() -> BusinessException.notFound("Notification not found"));
        n.setReadFlag(true);
    }

    @Override
    @Transactional
    public void markAllRead(Long userId) { repo.markAllRead(userId); }

    private void sendAfterCommit(String to, String title, String text) {
        // Sample/placeholder addresses never receive real mail
        if (to == null || to.toLowerCase().endsWith("@example.com")) { log.debug("Skipping email to placeholder address {}", to); return; }
        // Sent in the background so banking requests are never slowed down by the mail server
        Runnable task = () -> java.util.concurrent.CompletableFuture.runAsync(() -> {
            try { emailService.send(to, "Finova: " + title, text + "\n\n- Finova Digital Banking"); }
            catch (Exception e) { log.warn("Email delivery failed to {}: {}", to, e.getMessage()); }
        });
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override public void afterCommit() { task.run(); }
            });
        } else {
            task.run();
        }
    }
}
