package hu.mik.pte.prog5.eventplanner.repository;

import hu.mik.pte.prog5.eventplanner.entity.Event;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 2. feladat. A JpaRepository adja: findAll, findById, save.
 * Kulon torles nem kell, a lemondas csak a cancelled flaget allitja (EventService).
 */
public interface EventRepository extends JpaRepository<Event, Long> {

    // where cancelled = false and start_date > ? order by start_date
    List<Event> findByCancelledFalseAndStartDateAfterOrderByStartDateAsc(LocalDateTime time);
}
