package hu.mik.pte.prog5.volunteer.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;

// "Valodi" implementacio: itt menne ki az e-mail. Most csak a naploba ir.
@Service("email")
public class EmailNotificationService implements NotificationService {

    private static final Logger log = LoggerFactory.getLogger(EmailNotificationService.class);

    @Override
    public void send(String message) {
        log.info("E-mail kuldese: {}", message);
    }

    @Override
    public List<String> sentMessages() {
        return List.of();
    }
}
