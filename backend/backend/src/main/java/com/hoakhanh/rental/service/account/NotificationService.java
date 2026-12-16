package com.hoakhanh.rental.service.account;

import com.hoakhanh.rental.model.dto.account.NotificationDtos;
import com.hoakhanh.rental.model.entity.account.AppNotification;
import com.hoakhanh.rental.model.entity.account.Role;
import com.hoakhanh.rental.model.entity.account.User;
import com.hoakhanh.rental.model.repository.account.AppNotificationRepository;
import com.hoakhanh.rental.model.repository.account.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class NotificationService {

    private final AppNotificationRepository repository;
    private final UserRepository userRepository;
    private final CurrentUserService currentUser;

    public NotificationService(AppNotificationRepository repository,
                               UserRepository userRepository,
                               CurrentUserService currentUser) {
        this.repository = repository;
        this.userRepository = userRepository;
        this.currentUser = currentUser;
    }

    // Sinh thong bao cho mot nguoi dung, goi tu cac service nghiep vu khac.
    @Transactional
    public void notify(User user, String type, String title,
                       String body, String link) {
        if (user == null) return;
        AppNotification n = new AppNotification();
        n.setUser(user);
        n.setType(type);
        n.setTitle(title);
        n.setBody(body);
        n.setLink(link);
        repository.save(n);
    }

    @Transactional
    public void notifyAdmins(String type, String title,
                             String body, String link) {
        for (User admin : userRepository.findByRoleAndActiveTrue(Role.ADMIN)) {
            notify(admin, type, title, body, link);
        }
    }

    private NotificationDtos.Item toItem(AppNotification n) {
        return new NotificationDtos.Item(n.getId(), n.getType(),
                n.getTitle(), n.getBody(), n.getLink(),
                n.isRead(), n.getCreatedAt());
    }

    @Transactional(readOnly = true)
    public NotificationDtos.Inbox inbox(Jwt jwt) {
        User user = currentUser.requireUser(jwt);
        return new NotificationDtos.Inbox(
                repository.findByUser_IdOrderByCreatedAtDesc(user.getId())
                        .stream().map(this::toItem).toList(),
                repository.countByUser_IdAndReadFalse(user.getId()));
    }

    @Transactional(readOnly = true)
    public NotificationDtos.UnreadCount unreadCount(Jwt jwt) {
        User user = currentUser.requireUser(jwt);
        return new NotificationDtos.UnreadCount(
                repository.countByUser_IdAndReadFalse(user.getId()));
    }

    @Transactional
    public NotificationDtos.Item markRead(Long id, Jwt jwt) {
        User user = currentUser.requireUser(jwt);
        AppNotification n = repository.findByIdAndUser_Id(id, user.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Không tìm thấy thông báo"));
        n.setRead(true);
        return toItem(repository.save(n));
    }

    @Transactional
    public NotificationDtos.UnreadCount markAllRead(Jwt jwt) {
        User user = currentUser.requireUser(jwt);
        repository.markAllRead(user.getId());
        return new NotificationDtos.UnreadCount(
                repository.countByUser_IdAndReadFalse(user.getId()));
    }
}
