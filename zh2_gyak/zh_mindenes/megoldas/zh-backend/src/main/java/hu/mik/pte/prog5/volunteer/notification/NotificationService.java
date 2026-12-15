package hu.mik.pte.prog5.volunteer.notification;

import java.util.List;

// 10. feladat: ket implementacio van, a ProjectService nev szerint valaszt kozuluk
public interface NotificationService {

    void send(String message);

    List<String> sentMessages();
}
