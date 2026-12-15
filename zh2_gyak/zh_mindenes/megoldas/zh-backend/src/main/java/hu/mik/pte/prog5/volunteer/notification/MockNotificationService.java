package hu.mik.pte.prog5.volunteer.notification;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

// Teszt implementacio: nem kuld semmit, csak megjegyzi az uzeneteket, igy lekerdezhetok
@Service("mock")
public class MockNotificationService implements NotificationService {

    private final List<String> messages = new ArrayList<>();

    @Override
    public synchronized void send(String message) {
        messages.add(message);
    }

    @Override
    public synchronized List<String> sentMessages() {
        return List.copyOf(messages);
    }
}
