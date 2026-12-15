package hu.mik.pte.prog5.volunteer.controller;

import hu.mik.pte.prog5.volunteer.notification.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/notifications")
@Tag(name = "Értesítések", description = "A kiküldött értesítések (csak admin)")
public class NotificationController {

    private final NotificationService notificationService;

    // Ugyanaz a "mock" bean, amit a ProjectService kap, ezert latszanak benne az ertesitesei
    public NotificationController(@Qualifier("mock") NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Kiküldött értesítések")
    public List<String> listNotifications() {
        return notificationService.sentMessages();
    }
}
