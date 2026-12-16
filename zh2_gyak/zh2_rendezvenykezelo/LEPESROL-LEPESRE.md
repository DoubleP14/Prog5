# Rendezvénykezelő ZH – lépésről lépésre, nulláról

A 2026.12.10-i ZH (`FELADAT.pdf`) megoldása **úgy, ahogy a következő ZH-n lesz**: csak a feladatlap és az `init-db.sql` van meg, minden mást te írsz.
Szabályok: **nincs Lombok, ModelMapper, MapStruct**; felület: **csak Angular**; Spring Boot 4.2, Java 25.

Minden lépés végén **ellenőrzés**: addig ne menj tovább, amíg az nem jó. A beadott változat azért bukott el, mert közben egyszer sem futott le a build (lásd `BEADOTT-HIBAK-JAVITAS.md`, ha megvan).

A kód ugyanaz, mint a `zh-backend` és a `zh-angular` mappában lévő megoldás. **Kipróbálva:** build adatbázis nélkül, az összes végpont (a hibás esetek is), `ng build`, `ng test`.

Kapcsolódó: [SEGEDLET.md](../SEGEDLET.md) (feladatonként, variációkkal) · [PARANCSOK.md](../PARANCSOK.md) (csak parancsok).

---

## Tartalom
0. [Az első 5 perc: mit olvasol ki a PDF-ből és az SQL-ből](#0-az-első-5-perc)
1. [Projekt létrehozása](#1-projekt-létrehozása)
2. [Docker compose](#2-docker-compose)
3. [application.yaml](#3-applicationyaml)
4. [Entitások](#4-entitások)
5. [Repositoryk](#5-repositoryk)
6. [DTO-k](#6-dto-k)
7. [Kivételek és service-ek](#7-kivételek-és-service-ek)
8. [Controllerek és hibakezelő](#8-controllerek-és-hibakezelő)
9. [Angular](#9-angular)
10. [Leadás](#10-leadás)

---

## 0. Az első 5 perc

Mielőtt egy sort írnál, válaszold meg ezt az öt kérdést:

| # | Kérdés | Honnan | Válasz |
|---|---|---|---|
| 1 | Kell-e `POSTGRES_DB`? | SQL eleje | **igen**: nincs `CREATE DATABASE`, a PDF 1. feladata megadja: `event_db` |
| 2 | **Ki a gazda?** | PDF 5. feladat **első mondata** | *„három új endpointot az **EventController**-be … az **EventService**-be”* → **`Event`** |
| 3 | Van `ON DELETE CASCADE`? Kell `mappedBy`? | SQL 19. sor + PDF 3. feladat | van a `participant_id`-n; a `deleteParticipant` kéri a törlést, de a cascade miatt az adatbázis maga törli a jelentkezéseket → **nem kell `mappedBy`** |
| 4 | Melyik porton fusson a backend? | **a PDF nem írja** | a valódi ZH-n a kiinduló Angular service `basePath`-ja mondta meg (**8081**). Nulláról: te választod, **csak a yaml és az Angular egyezzen** |
| 5 | Elrejtsük a lemondott rendezvényt? | PDF 3. és 5. feladat | **nem**: a `listAllEvents` „az összes”; csak az `upcoming` szűr; és az 5. feladat szerint a lemondottra való jelentkezés **kivétel** → tehát betölthetőnek kell lennie |

⚠️ **Az 5. kérdés volt a beadott változat egyik hibája:** a kurzusos ZH logikája lett átmásolva (`.filter(!cancelled)`), pedig ott a PDF kifejezetten kérte az elrejtést, itt nem.

**Az útvonalak egy részét a 7. (Angular) feladat adja meg:** `/api/events/upcoming`, `/api/events/{eventId}/participants`. Ezért olvasd végig a PDF-et a végéig.

---

## 1. Projekt létrehozása

IntelliJ → *File → New → Project… → Spring Boot*:

| Mező | Érték |
|---|---|
| Name | `zh-backend` |
| Create Git repository | **nincs pipa** |
| Type | **Maven** |
| Group / Artifact | `hu.mik.pte.prog5` / `eventplanner` → csomag: `hu.mik.pte.prog5.eventplanner` |
| JDK / Java | **25** |
| Packaging / Configuration | **Jar** / **YAML** |
| Spring Boot | **4.2.0** |
| Függőségek | **Spring Web, Spring Data JPA, Validation, PostgreSQL Driver, SpringDoc OpenAPI**. **Lombok nem** |

- Ha a Sync `ProjectUtils` hibát ír: `.mvn/wrapper/maven-wrapper.properties` → `3.10.3` helyett `3.10.2` (két helyen).
- Hozd létre a `docker` mappát, és **másold bele az `init-db.sql`-t** (még az első `docker compose up` előtt!).
- Csomagok: `entity`, `repository`, `dto`, `service`, `controller`.

Az Angular projektet **most indítsd el**, mert sokáig tölt (a két projekt egy közös mappában legyen):
```powershell
ng new zh-angular --style=css --ssr=false --skip-git
```

✅ A Sync zöld.

---

## 2. Docker compose

A PDF 1. feladata minden adatot megad. A fájl **a `pom.xml` mellé** kerül.

**`zh-backend/docker-compose.yml`**
```yaml
# 1. feladat. A projekt neve tartalmazza a Neptun-kodot (csak kisbetus lehet!)
name: zh-rendezveny-iekoo6

services:
  postgres:
    image: postgres:17
    restart: unless-stopped
    environment:
      POSTGRES_DB: event_db
      POSTGRES_USER: event_manager
      POSTGRES_PASSWORD: Event2026Secret!
    ports:
      # "kulso:belso"
      - "5436:5432"
    volumes:
      - ./docker/init-db.sql:/docker-entrypoint-initdb.d/init-db.sql:ro
      # Az adatok nevesitett volume-ban, igy a kontener ujrainditasa utan is megmaradnak
      - pgdata:/var/lib/postgresql/data

volumes:
  pgdata:
```

| Sor | Honnan | Figyelj |
|---|---|---|
| `name:` | PDF: Neptun-kóddal | **csak kisbetű**; ha már van ilyen nevű projekted, adj másikat (pl. `zh-rendezveny-gyak-iekoo6`), különben a régi kötetet kapod |
| `POSTGRES_DB` | PDF | **kell**, mert az SQL-ben nincs `CREATE DATABASE` |
| `postgres:17` + `/var/lib/postgresql/data` | | a 18-asnál `/var/lib/postgresql` lenne |
| `/docker-entrypoint-initdb.d/` | | ⚠️ a beadottban `dokcer-entrypoint-intidb.d` volt: **hiba nélkül** nem futott le az SQL |

```powershell
docker compose up -d
docker compose exec postgres psql -U event_manager -d event_db -c "\dt"
```
✅ Három tábla: `event`, `event_participant`, `participant`.

---

## 3. application.yaml

Cseréld le az egészet:

**`zh-backend/src/main/resources/application.yaml`**
```yaml
spring:
  application:
    name: eventplanner

  # 1. feladat: ugyanazok az adatok, mint a docker-compose.yml-ben
  datasource:
    url: jdbc:postgresql://localhost:5436/event_db
    username: event_manager
    password: Event2026Secret!

  jpa:
    # A tablakat az init-db.sql hozza letre, a Hibernate ne nyuljon hozzajuk
    hibernate:
      ddl-auto: none
    open-in-view: false
    # Ezek miatt fut le a "mvn clean package" tesztje elinditott adatbazis nelkul is
    properties:
      hibernate:
        dialect: org.hibernate.dialect.PostgreSQLDialect
        boot:
          allow_jdbc_metadata_access: false

# 6. feladat: a Swagger UI cime http://localhost:8081/docs
springdoc:
  swagger-ui:
    path: /docs

# Az Angular service (basePath) a 8081-es portot hivja
server:
  port: 8081
```

| Figyelj | Miért |
|---|---|
| `spring`, `springdoc`, `server` **a sor elején** | a beadottban a `springdoc` és a `server` a `spring` alatt volt → a port 8080 maradt |
| `open-in-view`, `properties` a `jpa:` alatt, a `hibernate:`-tel **egy vonalban** | a beadottban a `hibernate:` alatt voltak |
| **`properties`**, **`swagger-ui`** betűre | a beadottban `poperties` és `swagger_ui` → **a YAML nem jelez hibát**, csak nem működik |
| `dialect` + `allow_jdbc_metadata_access: false` | ettől fordul le **adatbázis nélkül** (a pontozás feltétele) |
| `server.port: 8081` | ugyanaz lesz az Angular `basePath`-jában |

✅ Három próba:
1. ▶ indítás → `Tomcat started on port 8081`;
2. http://localhost:8081/docs betölt;
3. **a build adatbázis nélkül:**
```powershell
docker compose stop
$env:JAVA_HOME = "$HOME\.jdks\temurin-25.0.5"
.\mvnw.cmd clean package
docker compose start
```
→ **BUILD SUCCESS**.

---

## 4. Entitások

| SQL | Java |
|---|---|
| `id BIGSERIAL` | `Long id` + `IDENTITY` |
| `start_date TIMESTAMP` | `LocalDateTime startDate` |
| `cancelled BOOLEAN NOT NULL`, alapérték nélkül | `Boolean cancelled = false` |
| `email … UNIQUE` | `@Column(unique = true)` |
| `event_participant` | N–M, a gazda az `Event` → `@ManyToMany` + `@JoinTable` |
| `ON DELETE CASCADE` | a `Participant`-ban **nincs** `mappedBy` |

**Kézzel írod:** a mezőket az annotációkkal és a `protected` üres konstruktort. **Alt+Inserttel generálod** (a kurzor az utolsó `}` elé):

| # | Alt+Insert → | `Event` | `Participant` |
|---|---|---|---|
| 1 | Constructor | `title`, `location`, `startDate`, `capacity` | `name`, `email`, `organization` |
| 2 | Getter and Setter | ugyanezek + `cancelled` | ugyanezek |
| 3 | Getter | `id`, `participants` | `id` |
| 4 | equals() and hashCode() | `id` | `id` |

A szabály: a konstruktorba a `Save…DTO` mezői kerülnek; az `id`-hoz és a halmazhoz nincs setter. Részletesen: [SEGEDLET 4.](../SEGEDLET.md#4-entitások).

**`zh-backend/src/main/java/hu/mik/pte/prog5/eventplanner/entity/Event.java`**
```java
package hu.mik.pte.prog5.eventplanner.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
public class Event {

    // BIGSERIAL oszlop: az adatbazis adja az erteket
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false)
    private String location;

    // Az oszlop neve start_date, a Spring a startDate-bol magatol ezt kepzi
    @Column(nullable = false)
    private LocalDateTime startDate;

    @Column(nullable = false)
    private Integer capacity;

    // Az oszlop NOT NULL es nincs adatbazis oldali default: uj rendezvenynel false
    @Column(nullable = false)
    private Boolean cancelled = false;

    // 5. feladat: az event_participant kapcsolotabla
    @ManyToMany
    @JoinTable(name = "event_participant",
            joinColumns = @JoinColumn(name = "event_id"),
            inverseJoinColumns = @JoinColumn(name = "participant_id"))
    private Set<Participant> participants = new HashSet<>();

    // A JPA-nak kell az ures konstruktor
    protected Event() {
    }

    public Event(String title, String location, LocalDateTime startDate, Integer capacity) {
        this.title = title;
        this.location = location;
        this.startDate = startDate;
        this.capacity = capacity;
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public LocalDateTime getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDateTime startDate) {
        this.startDate = startDate;
    }

    public Integer getCapacity() {
        return capacity;
    }

    public void setCapacity(Integer capacity) {
        this.capacity = capacity;
    }

    public Boolean getCancelled() {
        return cancelled;
    }

    public void setCancelled(Boolean cancelled) {
        this.cancelled = cancelled;
    }

    public Set<Participant> getParticipants() {
        return participants;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Event other && id != null && id.equals(other.getId());
    }

    @Override
    public int hashCode() {
        return Event.class.hashCode();
    }
}
```

**`zh-backend/src/main/java/hu/mik/pte/prog5/eventplanner/entity/Participant.java`**
```java
package hu.mik.pte.prog5.eventplanner.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

@Entity
public class Participant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String organization;

    // A JPA-nak kell az ures konstruktor
    protected Participant() {
    }

    public Participant(String name, String email, String organization) {
        this.name = name;
        this.email = email;
        this.organization = organization;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getOrganization() {
        return organization;
    }

    public void setOrganization(String organization) {
        this.organization = organization;
    }

    // A Set ez alapjan donti el, hogy a resztvevo mar benne van-e
    @Override
    public boolean equals(Object o) {
        return o instanceof Participant other && id != null && id.equals(other.getId());
    }

    @Override
    public int hashCode() {
        return Participant.class.hashCode();
    }
}
```

⚠️ **A beadottban:** nem volt konstruktor, a getterek `return null;`-t adtak (`Alt+Enter → Create method`), a `setCancelled` üres volt, és a `Participant.getId()` egy `static <U> U getId(Object o)` csonk volt.

✅
- *Ctrl+F* → `return null` → **0 találat**;
- ▶ indítás;
- mezőnév-próba: *Program arguments* `--spring.jpa.hibernate.ddl-auto=validate` → elindul (itt működik, mert `BIGSERIAL`). Utána vedd ki.

---

## 5. Repositoryk

A `findAll`, `findById`, `save`, `delete` készen jön. *„Az EventRepository-nak nem kell külön delete metódust tartalmaznia”*: a lemondást a service intézi.

**`zh-backend/src/main/java/hu/mik/pte/prog5/eventplanner/repository/EventRepository.java`**
```java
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
```

**`zh-backend/src/main/java/hu/mik/pte/prog5/eventplanner/repository/ParticipantRepository.java`**
```java
package hu.mik.pte.prog5.eventplanner.repository;

import hu.mik.pte.prog5.eventplanner.entity.Participant;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * 2. feladat. A JpaRepository adja: findAll, findById, save, delete.
 */
public interface ParticipantRepository extends JpaRepository<Participant, Long> {

    Optional<Participant> findByEmail(String email);
}
```

| A PDF mondata | A metódusnév része |
|---|---|
| *„nincsenek lemondva”* | `CancelledFalse` |
| *„és”* | `And` |
| *„a kezdési időpontjuk a paraméterként kapott időpontnál későbbi”* | `StartDateAfter(LocalDateTime time)` |
| *„kezdési időpont szerint növekvő”* | `OrderByStartDateAsc` |
| *„résztvevő e-mail-cím alapján”* | `Optional<Participant> findByEmail(String email)` |

A `LocalDateTime.now()` **nem itt**, hanem a service-ben lesz (*„a hívás pillanatánál későbbieket”*).

✅ ▶ indítás (elírt mezőnév: `No property '…' found`).

---

## 6. DTO-k

Mind `record`. Kifelé `…DTO` a `from()`-mal (ez váltja ki a mappert), befelé `Save…DTO` a validációval (`id` és `cancelled` nélkül).

**A különbség a kurzushoz képest:** az `EventDTO`-ban **benne van a `cancelled`**, mert a lemondott rendezvény is látszik.

| SQL | Annotáció |
|---|---|
| `VARCHAR(255) NOT NULL` | `@NotBlank` + `@Size(max = 255)` |
| `TIMESTAMP NOT NULL` | **`@NotNull`** (a `@NotBlank` csak szövegre jó) |
| `CHECK (capacity > 0)` | `@NotNull` + **`@Positive`** |
| e-mail | `@NotBlank` + `@Email` |

**`zh-backend/src/main/java/hu/mik/pte/prog5/eventplanner/dto/EventDTO.java`**
```java
package hu.mik.pte.prog5.eventplanner.dto;

import hu.mik.pte.prog5.eventplanner.entity.Event;

import java.time.LocalDateTime;

public record EventDTO(
        Long id,
        String title,
        String location,
        LocalDateTime startDate,
        Integer capacity,
        Boolean cancelled
) {

    // Entitas -> DTO, ugyanugy, mint a Gyak10 rest-demo BookDto.from metodusa
    public static EventDTO from(Event event) {
        return new EventDTO(event.getId(), event.getTitle(), event.getLocation(),
                event.getStartDate(), event.getCapacity(), event.getCancelled());
    }
}
```

**`zh-backend/src/main/java/hu/mik/pte/prog5/eventplanner/dto/SaveEventDTO.java`**
```java
package hu.mik.pte.prog5.eventplanner.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

// 6. feladat: a korlatok az init-db.sql oszlopait kovetik (NOT NULL, VARCHAR(255), capacity > 0)
public record SaveEventDTO(
        @Schema(description = "A rendezvény megnevezése", example = "Docker workshop")
        @NotBlank(message = "A megnevezés nem lehet üres.")
        @Size(max = 255, message = "A megnevezés legfeljebb 255 karakter lehet.")
        String title,

        @Schema(description = "A rendezvény helyszíne", example = "Pécs, PTE MIK")
        @NotBlank(message = "A helyszín nem lehet üres.")
        @Size(max = 255, message = "A helyszín legfeljebb 255 karakter lehet.")
        String location,

        @Schema(description = "A kezdés időpontja", example = "2027-09-10T17:00:00")
        @NotNull(message = "A kezdés időpontja kötelező.")
        LocalDateTime startDate,

        @Schema(description = "Férőhelyek száma", example = "30")
        @NotNull(message = "A kapacitás kötelező.")
        @Positive(message = "A kapacitásnak pozitívnak kell lennie.")
        Integer capacity
) {
}
```

**`zh-backend/src/main/java/hu/mik/pte/prog5/eventplanner/dto/ParticipantDTO.java`**
```java
package hu.mik.pte.prog5.eventplanner.dto;

import hu.mik.pte.prog5.eventplanner.entity.Participant;

public record ParticipantDTO(
        Long id,
        String name,
        String email,
        String organization
) {

    public static ParticipantDTO from(Participant participant) {
        return new ParticipantDTO(participant.getId(), participant.getName(),
                participant.getEmail(), participant.getOrganization());
    }
}
```

**`zh-backend/src/main/java/hu/mik/pte/prog5/eventplanner/dto/SaveParticipantDTO.java`**
```java
package hu.mik.pte.prog5.eventplanner.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SaveParticipantDTO(
        @Schema(description = "A résztvevő neve", example = "Kiss Márta")
        @NotBlank(message = "A név nem lehet üres.")
        @Size(max = 255, message = "A név legfeljebb 255 karakter lehet.")
        String name,

        @Schema(description = "A résztvevő egyedi e-mail-címe", example = "kiss.marta@example.com")
        @NotBlank(message = "Az e-mail-cím nem lehet üres.")
        @Email(message = "Érvénytelen e-mail-cím.")
        @Size(max = 255, message = "Az e-mail-cím legfeljebb 255 karakter lehet.")
        String email,

        @Schema(description = "A résztvevő szervezete", example = "PTE")
        @NotBlank(message = "A szervezet nem lehet üres.")
        @Size(max = 255, message = "A szervezet legfeljebb 255 karakter lehet.")
        String organization
) {
}
```

A `@Schema(example = …)` nem kötelező, de a Swagger jó mintaadattal tölti ki a kérést. A `LocalDateTime` JSON-formája: `"2027-09-10T17:00:00"`.

✅ *Build → Rebuild Project*.

---

## 7. Kivételek és service-ek

Két kivétel: **`NotFoundException`** (nincs ilyen → 404) és **`ConflictException`** (van, de most nem lehet → 409).

**`zh-backend/src/main/java/hu/mik/pte/prog5/eventplanner/service/NotFoundException.java`**
```java
package hu.mik.pte.prog5.eventplanner.service;

// Nem letezo rendezveny, resztvevo vagy jelentkezes -> 404 (ApiExceptionHandler)
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }
}
```

**`zh-backend/src/main/java/hu/mik/pte/prog5/eventplanner/service/ConflictException.java`**
```java
package hu.mik.pte.prog5.eventplanner.service;

// A keres ertelmes, de a jelenlegi allapottal utkozik (foglalt e-mail, betelt rendezveny...) -> 409
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
```

### A PDF szabályai és hol vannak

| A PDF (3. és 5. feladat) | Hol |
|---|---|
| *„Új rendezvény mentésekor … default értékként false”* | `createEvent`: `setCancelled(false)` |
| *„törlésekor a rekord ne törlődjön, hanem a cancelled … true”* | `cancelEvent` |
| *„a listUpcomingEvents a hívás pillanatánál későbbi”* | `LocalDateTime.now()` |
| a `listAllEvents` **nem** szűr | `findAll(Sort.by("id"))` |
| *„Az e-mail-cím egyedi … létrehozáskor … dobjon kivételt”* | `createParticipant`: `findByEmail(...).isPresent()` → 409 |
| (módosításnál sem veheti át más címét) | `updateParticipant`: a sajátját megtarthatja |
| *„update és törlés: ha nem létezik, dobjon kivételt”* | `getEvent`, `getParticipant` → 404 |
| *„jelentkezéskor és lejelentkezéskor ellenőrizze, hogy a rendezvény és a résztvevő is létezik”* | a két `get…` → 404 |
| *„le van mondva”*, *„már jelentkezett”*, *„elérte a capacity értékét”* | `registerParticipant`: három 409, **az `add` előtt** |
| résztvevő törlése | csak `delete`: a jelentkezéseit az adatbázis törli (`ON DELETE CASCADE`) |

**`zh-backend/src/main/java/hu/mik/pte/prog5/eventplanner/service/EventService.java`**
```java
package hu.mik.pte.prog5.eventplanner.service;

import hu.mik.pte.prog5.eventplanner.dto.EventDTO;
import hu.mik.pte.prog5.eventplanner.dto.ParticipantDTO;
import hu.mik.pte.prog5.eventplanner.dto.SaveEventDTO;
import hu.mik.pte.prog5.eventplanner.entity.Event;
import hu.mik.pte.prog5.eventplanner.entity.Participant;
import hu.mik.pte.prog5.eventplanner.repository.EventRepository;
import hu.mik.pte.prog5.eventplanner.repository.ParticipantRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

// 3. es 5. feladat
@Service
@Transactional(readOnly = true)
public class EventService {

    private final EventRepository eventRepository;
    private final ParticipantRepository participantRepository;

    public EventService(EventRepository eventRepository, ParticipantRepository participantRepository) {
        this.eventRepository = eventRepository;
        this.participantRepository = participantRepository;
    }

    // Minden rendezveny, a lemondottak is (a DTO cancelled mezoje mutatja)
    public List<EventDTO> listAllEvents() {
        return eventRepository.findAll(Sort.by("id")).stream()
                .map(EventDTO::from)
                .toList();
    }

    // Nem lemondott, a hivas pillanatanal kesobbi rendezvenyek
    public List<EventDTO> listUpcomingEvents() {
        return eventRepository.findByCancelledFalseAndStartDateAfterOrderByStartDateAsc(LocalDateTime.now()).stream()
                .map(EventDTO::from)
                .toList();
    }

    public EventDTO loadEvent(Long id) {
        return EventDTO.from(getEvent(id));
    }

    @Transactional
    public EventDTO createEvent(SaveEventDTO dto) {
        Event event = new Event(dto.title(), dto.location(), dto.startDate(), dto.capacity());
        event.setCancelled(false);
        return EventDTO.from(eventRepository.save(event));
    }

    @Transactional
    public EventDTO updateEvent(Long id, SaveEventDTO dto) {
        Event event = getEvent(id);
        event.setTitle(dto.title());
        event.setLocation(dto.location());
        event.setStartDate(dto.startDate());
        event.setCapacity(dto.capacity());
        return EventDTO.from(eventRepository.save(event));
    }

    // Nem torli a rekordot, csak lemondottra allitja
    @Transactional
    public void cancelEvent(Long id) {
        Event event = getEvent(id);
        event.setCancelled(true);
        eventRepository.save(event);
    }

    // ===== 5. feladat: jelentkezes =====

    public List<ParticipantDTO> listParticipants(Long eventId) {
        return getEvent(eventId).getParticipants().stream()
                .sorted(Comparator.comparing(Participant::getId))
                .map(ParticipantDTO::from)
                .toList();
    }

    @Transactional
    public void registerParticipant(Long eventId, Long participantId) {
        Event event = getEvent(eventId);
        Participant participant = getParticipant(participantId);

        if (event.getCancelled()) {
            throw new ConflictException("A rendezvény le van mondva: " + eventId);
        }
        if (event.getParticipants().contains(participant)) {
            throw new ConflictException("A résztvevő már jelentkezett erre a rendezvényre.");
        }
        if (event.getParticipants().size() >= event.getCapacity()) {
            throw new ConflictException("A rendezvény betelt.");
        }

        event.getParticipants().add(participant);
        eventRepository.save(event);
    }

    @Transactional
    public void unregisterParticipant(Long eventId, Long participantId) {
        Event event = getEvent(eventId);
        Participant participant = getParticipant(participantId);

        if (!event.getParticipants().remove(participant)) {
            throw new NotFoundException("A résztvevő nem jelentkezett erre a rendezvényre.");
        }
        eventRepository.save(event);
    }

    private Event getEvent(Long id) {
        return eventRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Nem létező rendezvény: " + id));
    }

    private Participant getParticipant(Long id) {
        return participantRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Nem létező résztvevő: " + id));
    }
}
```

**`zh-backend/src/main/java/hu/mik/pte/prog5/eventplanner/service/ParticipantService.java`**
```java
package hu.mik.pte.prog5.eventplanner.service;

import hu.mik.pte.prog5.eventplanner.dto.ParticipantDTO;
import hu.mik.pte.prog5.eventplanner.dto.SaveParticipantDTO;
import hu.mik.pte.prog5.eventplanner.entity.Participant;
import hu.mik.pte.prog5.eventplanner.repository.ParticipantRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

// 3. feladat
@Service
@Transactional(readOnly = true)
public class ParticipantService {

    private final ParticipantRepository participantRepository;

    public ParticipantService(ParticipantRepository participantRepository) {
        this.participantRepository = participantRepository;
    }

    public List<ParticipantDTO> listAllParticipants() {
        return participantRepository.findAll(Sort.by("id")).stream()
                .map(ParticipantDTO::from)
                .toList();
    }

    public ParticipantDTO loadParticipant(Long id) {
        return ParticipantDTO.from(getParticipant(id));
    }

    @Transactional
    public ParticipantDTO createParticipant(SaveParticipantDTO dto) {
        if (participantRepository.findByEmail(dto.email()).isPresent()) {
            throw new ConflictException("Már létezik résztvevő ezzel az e-mail-címmel: " + dto.email());
        }
        Participant participant = new Participant(dto.name(), dto.email(), dto.organization());
        return ParticipantDTO.from(participantRepository.save(participant));
    }

    @Transactional
    public ParticipantDTO updateParticipant(Long id, SaveParticipantDTO dto) {
        Participant participant = getParticipant(id);
        // A sajat e-mail-cimet megtarthatja, maset nem veheti at
        participantRepository.findByEmail(dto.email())
                .filter(other -> !other.getId().equals(id))
                .ifPresent(other -> {
                    throw new ConflictException("Már létezik résztvevő ezzel az e-mail-címmel: " + dto.email());
                });
        participant.setName(dto.name());
        participant.setEmail(dto.email());
        participant.setOrganization(dto.organization());
        return ParticipantDTO.from(participantRepository.save(participant));
    }

    // A jelentkezeseit az adatbazis torli: event_participant ... ON DELETE CASCADE
    @Transactional
    public void deleteParticipant(Long id) {
        participantRepository.delete(getParticipant(id));
    }

    private Participant getParticipant(Long id) {
        return participantRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Nem létező résztvevő: " + id));
    }
}
```

| Figyelj | Miért |
|---|---|
| **a konstruktorba repositoryk kerülnek** | a beadottban az `EventService` önmagát kérte → körkörös függőség, nem indult el |
| az `EventService` a `ParticipantRepository`-t kapja, nem a `ParticipantService`-t | a jelentkezéshez entitás kell, a service DTO-t ad |
| `getEvent` **nem** szűri a lemondottakat | különben a „le van mondva” 409 helyett 404 lenne |
| `@Transactional` a **`org.springframework.transaction.annotation`**-ből | osztályon `readOnly = true`, az író metódusokon külön `@Transactional` |
| `event.getParticipants().add(...)` | **a gazda oldalon**: csak ezt írja az adatbázisba a Hibernate |
| `remove(...)` visszatérési értéke | `false`, ha nem volt jelentkezve → 404 |

✅ ▶ indítás → `Started …`.

---

## 8. Controllerek és hibakezelő

A PDF az útvonalakat **a REST elveire** bízza, minden a `/api` alatt. A 7. feladat kettőt megad.

| Metódus | HTTP | Útvonal | Siker | Hiba |
|---|---|---|---|---|
| `listAllEvents` | GET | `/api/events` | 200 | |
| `listUpcomingEvents` | GET | `/api/events/upcoming` | 200 | |
| `loadEvent` | GET | `/api/events/{id}` | 200 | 404 |
| `createEvent` | POST | `/api/events` | **201** | 400 |
| `editEvent` | PUT | `/api/events/{id}` | 200 | 400, 404 |
| `cancelEvent` | DELETE | `/api/events/{id}` | **204** | 404 |
| `listParticipants` | GET | `/api/events/{eventId}/participants` | 200 | 404 |
| `registerParticipant` | **PUT** | `/api/events/{eventId}/participants/{participantId}` | 204 | 404, 409 |
| `unregisterParticipant` | DELETE | ugyanaz | 204 | 404 |
| résztvevők | GET / GET / POST / PUT / DELETE | `/api/participants`, `/api/participants/{id}` | | 400, 404, 409 |

**Az `/upcoming` nem ütközik a `/{id}`-vel:** a Spring a konkrét útvonalat részesíti előnyben. **PUT a jelentkezéshez:** az URL megnevezi a kapcsolatot (az órai `addGenre` is így volt); a POST is elfogadható.

**`zh-backend/src/main/java/hu/mik/pte/prog5/eventplanner/controller/ApiExceptionHandler.java`**
```java
package hu.mik.pte.prog5.eventplanner.controller;

import hu.mik.pte.prog5.eventplanner.service.ConflictException;
import hu.mik.pte.prog5.eventplanner.service.NotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;
import java.util.stream.Collectors;

// 6. feladat: a service kiveteleibol HTTP valasz lesz (Gyak10 rest-demo minta)
@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(NotFoundException.class)
    public ProblemDetail handleNotFound(NotFoundException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(ConflictException.class)
    public ProblemDetail handleConflict(ConflictException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
    }

    // A @Valid hibai mezonkent
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> errors = ex.getBindingResult().getFieldErrors().stream()
                .collect(Collectors.toMap(FieldError::getField, FieldError::getDefaultMessage, (first, second) -> first));
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Hibás adatok");
        problem.setProperty("errors", errors);
        return problem;
    }
}
```

**`zh-backend/src/main/java/hu/mik/pte/prog5/eventplanner/controller/EventController.java`**
```java
package hu.mik.pte.prog5.eventplanner.controller;

import hu.mik.pte.prog5.eventplanner.dto.EventDTO;
import hu.mik.pte.prog5.eventplanner.dto.ParticipantDTO;
import hu.mik.pte.prog5.eventplanner.dto.SaveEventDTO;
import hu.mik.pte.prog5.eventplanner.service.EventService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// 4., 5. es 6. feladat. A @CrossOrigin engedi, hogy az Angular (4200-as port) hivja a backendet.
@RestController
@RequestMapping("/api/events")
@CrossOrigin(origins = "http://localhost:4200")
@Tag(name = "Rendezvények", description = "Rendezvények kezelése és jelentkezés a rendezvényekre")
public class EventController {

    private final EventService eventService;

    public EventController(EventService eventService) {
        this.eventService = eventService;
    }

    @GetMapping
    @Operation(summary = "Összes rendezvény", description = "A lemondott rendezvényeket is visszaadja.")
    public List<EventDTO> listAllEvents() {
        return eventService.listAllEvents();
    }

    @GetMapping("/upcoming")
    @Operation(summary = "Közelgő rendezvények",
            description = "A nem lemondott, jövőbeli rendezvények kezdési időpont szerint növekvő sorrendben.")
    public List<EventDTO> listUpcomingEvents() {
        return eventService.listUpcomingEvents();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Egy rendezvény lekérdezése")
    @ApiResponse(responseCode = "200", description = "A rendezvény")
    @ApiResponse(responseCode = "404", description = "Nincs ilyen rendezvény")
    public EventDTO loadEvent(@PathVariable Long id) {
        return eventService.loadEvent(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Új rendezvény")
    @ApiResponse(responseCode = "201", description = "Létrehozva")
    @ApiResponse(responseCode = "400", description = "Hibás adatok")
    public EventDTO createEvent(@Valid @RequestBody SaveEventDTO dto) {
        return eventService.createEvent(dto);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Rendezvény módosítása")
    @ApiResponse(responseCode = "200", description = "Módosítva")
    @ApiResponse(responseCode = "400", description = "Hibás adatok")
    @ApiResponse(responseCode = "404", description = "Nincs ilyen rendezvény")
    public EventDTO editEvent(@PathVariable Long id, @Valid @RequestBody SaveEventDTO dto) {
        return eventService.updateEvent(id, dto);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Rendezvény lemondása", description = "A rekord megmarad, csak a cancelled értéke lesz true.")
    @ApiResponse(responseCode = "204", description = "Lemondva")
    @ApiResponse(responseCode = "404", description = "Nincs ilyen rendezvény")
    public void cancelEvent(@PathVariable Long id) {
        eventService.cancelEvent(id);
    }

    // ===== 5. feladat: jelentkezes =====

    @GetMapping("/{eventId}/participants")
    @Operation(summary = "Egy rendezvény résztvevői")
    @ApiResponse(responseCode = "200", description = "A jelentkezett résztvevők")
    @ApiResponse(responseCode = "404", description = "Nincs ilyen rendezvény")
    public List<ParticipantDTO> listParticipants(@PathVariable Long eventId) {
        return eventService.listParticipants(eventId);
    }

    @PutMapping("/{eventId}/participants/{participantId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Jelentkezés egy rendezvényre")
    @ApiResponse(responseCode = "204", description = "Sikeres jelentkezés")
    @ApiResponse(responseCode = "404", description = "Nincs ilyen rendezvény vagy résztvevő")
    @ApiResponse(responseCode = "409", description = "Lemondott vagy betelt rendezvény, vagy már jelentkezett")
    public void registerParticipant(@PathVariable Long eventId, @PathVariable Long participantId) {
        eventService.registerParticipant(eventId, participantId);
    }

    @DeleteMapping("/{eventId}/participants/{participantId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Lejelentkezés egy rendezvényről")
    @ApiResponse(responseCode = "204", description = "Jelentkezés törölve")
    @ApiResponse(responseCode = "404", description = "Nincs ilyen rendezvény, résztvevő vagy jelentkezés")
    public void unregisterParticipant(@PathVariable Long eventId, @PathVariable Long participantId) {
        eventService.unregisterParticipant(eventId, participantId);
    }
}
```

**`zh-backend/src/main/java/hu/mik/pte/prog5/eventplanner/controller/ParticipantController.java`**
```java
package hu.mik.pte.prog5.eventplanner.controller;

import hu.mik.pte.prog5.eventplanner.dto.ParticipantDTO;
import hu.mik.pte.prog5.eventplanner.dto.SaveParticipantDTO;
import hu.mik.pte.prog5.eventplanner.service.ParticipantService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// 4. es 6. feladat
@RestController
@RequestMapping("/api/participants")
@CrossOrigin(origins = "http://localhost:4200")
@Tag(name = "Résztvevők", description = "Résztvevők kezelése")
public class ParticipantController {

    private final ParticipantService participantService;

    public ParticipantController(ParticipantService participantService) {
        this.participantService = participantService;
    }

    @GetMapping
    @Operation(summary = "Összes résztvevő")
    public List<ParticipantDTO> listAllParticipants() {
        return participantService.listAllParticipants();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Egy résztvevő lekérdezése")
    @ApiResponse(responseCode = "200", description = "A résztvevő")
    @ApiResponse(responseCode = "404", description = "Nincs ilyen résztvevő")
    public ParticipantDTO loadParticipant(@PathVariable Long id) {
        return participantService.loadParticipant(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Új résztvevő")
    @ApiResponse(responseCode = "201", description = "Létrehozva")
    @ApiResponse(responseCode = "400", description = "Hibás adatok")
    @ApiResponse(responseCode = "409", description = "Az e-mail-cím már foglalt")
    public ParticipantDTO createParticipant(@Valid @RequestBody SaveParticipantDTO dto) {
        return participantService.createParticipant(dto);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Résztvevő módosítása")
    @ApiResponse(responseCode = "200", description = "Módosítva")
    @ApiResponse(responseCode = "400", description = "Hibás adatok")
    @ApiResponse(responseCode = "404", description = "Nincs ilyen résztvevő")
    @ApiResponse(responseCode = "409", description = "Az e-mail-cím már foglalt")
    public ParticipantDTO editParticipant(@PathVariable Long id, @Valid @RequestBody SaveParticipantDTO dto) {
        return participantService.updateParticipant(id, dto);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Résztvevő törlése", description = "A résztvevő jelentkezései is törlődnek.")
    @ApiResponse(responseCode = "204", description = "Törölve")
    @ApiResponse(responseCode = "404", description = "Nincs ilyen résztvevő")
    public void deleteParticipant(@PathVariable Long id) {
        participantService.deleteParticipant(id);
    }
}
```

### Mielőtt elindítod: a beadott változat hibái
- [ ] **`@RestController`** mindkét controlleren (a beadott `EventController`-ről hiányzott → minden 404)
- [ ] **`@Valid`** minden `@RequestBody` előtt, a PUT-nál is
- [ ] **`@Tag`** mindkét osztályon, **`@Operation`** minden metóduson (6. feladat)
- [ ] a `ParticipantController` **`SaveParticipantDTO`**-t kap (nem `ParticipantDTO`-t, mapperrel)
- [ ] `@CrossOrigin(origins = "http://localhost:4200")`

### ✅ Swagger (http://localhost:8081/docs)
Az `init-db.sql` tesztadatot is ad: a **3.** rendezvény betelt (kapacitás 2), a **4.** le van mondva, az **5.** már elmúlt, a **6.**-ra senki nem jelentkezett.

| # | Kérés | Elvárt |
|---|---|---|
| 1 | `GET /api/events` | 200, **mind a 6** (a 4. lemondott is) |
| 2 | `GET /api/events/upcoming` | **1, 2, 3, 6** (a 4. lemondott, az 5. elmúlt) |
| 3 | `GET /api/events/4` | **200** (a lemondott is betölthető) |
| 4 | `PUT /api/events/3/participants/2` | **409** (betelt) |
| 5 | `PUT /api/events/4/participants/2` | **409** (lemondott) |
| 6 | `PUT /api/events/6/participants/2`, majd ugyanez még egyszer | 204, majd **409** |
| 7 | `DELETE /api/events/6/participants/2`, majd ugyanez még egyszer | 204, majd **404** |
| 8 | `PUT /api/events/999/participants/1` | **404** |
| 9 | `POST /api/participants` a `kovacs.anna@example.com` címmel | **409** (foglalt) |
| 10 | `POST /api/events` `{"title": ""}` | **400**, mezőnkénti hibákkal |
| 11 | `DELETE /api/participants/1`, majd `GET /api/events/1/participants` | 204, és Kovács Anna **eltűnt** (cascade) |
| 12 | `DELETE /api/events/2`, majd `GET /api/events/2` | 204, majd 200 `"cancelled": true` |

---

## 9. Angular

A PDF 7. feladata: **header** (Neptun-kód + link), **lista** (`/api/events/upcoming`; oszlopok: azonosító, megnevezés, helyszín, kezdés időpontja, kapacitás), **résztvevők oldal** (`/events/:id/participants`; név, e-mail, szervezet; ha senki: **táblázat helyett szöveg**).

```powershell
cd zh-angular
ng g c header
ng g c events-page
ng g c participants-page
```
A `models` és a `services` mappát és fájljaikat kézzel hozod létre (*New → Directory / File*): `src/app/models/event.model.ts`, `src/app/models/participant.model.ts`, `src/app/services/event.service.ts`.

### Az alap

**`zh-angular/src/app/app.config.ts`**
```ts
import { ApplicationConfig, provideBrowserGlobalErrorListeners } from '@angular/core';
import { provideRouter } from '@angular/router';
import { provideHttpClient } from '@angular/common/http';

import { routes } from './app.routes';

export const appConfig: ApplicationConfig = {
  providers: [
    // Az eredeti provideZoneChangeDetection Zone.js-t igenyel, ami nincs a fuggosegek kozott
    // (NG0908, feher oldal). Az Angular 21 alapbol Zone.js nelkul mukodik.
    provideBrowserGlobalErrorListeners(),
    provideRouter(routes),
    provideHttpClient(),
  ],
};
```

⚠️ **`provideHttpClient()`** nélkül `NullInjectorError`; a generált **`provideZoneChangeDetection`**-nel fehér oldal (`NG0908`), pedig a build zöld. A beadottban ez maradt benne.

**`zh-angular/src/app/app.html`**
```html
<app-header />
<main>
  <router-outlet />
</main>
```

A generált ~340 soros kezdőlapot **töröld** (a beadottban bent maradt).

**`zh-angular/src/app/app.ts`**
```ts
import { Component } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { Header } from './header/header';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, Header],
  templateUrl: './app.html',
  styleUrl: './app.css'
})
export class App {}
```

**`zh-angular/src/app/app.routes.ts`**
```ts
import { Routes } from '@angular/router';
import { EventsPage } from './events-page/events-page';
import { ParticipantsPage } from './participants-page/participants-page';

export const routes: Routes = [
  { path: 'events', component: EventsPage },
  { path: 'events/:id/participants', component: ParticipantsPage },
  { path: '', redirectTo: 'events', pathMatch: 'full' },
];
```

⚠️ A beadottban csak az átirányítás volt meg, `events` útvonal nem → üres oldal.

### Modellek és service

A mezőnevek **a backend JSON-jéből** jönnek (`EventDTO`, `ParticipantDTO`):

**`zh-angular/src/app/models/event.model.ts`**
```ts
export interface EventDTO {
  id: number;
  title: string;
  location: string;
  startDate: string;
  capacity: number;
  cancelled: boolean;
}
```

**`zh-angular/src/app/models/participant.model.ts`**
```ts
export interface ParticipantDTO {
  id: number;
  name: string;
  email: string;
  organization: string;
}
```

**`zh-angular/src/app/services/event.service.ts`**
```ts
import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

import { EventDTO } from '../models/event.model';
import { ParticipantDTO } from '../models/participant.model';

@Injectable({
  providedIn: 'root'
})
export class EventService {

  private readonly http = inject(HttpClient);

  // Szükség esetén módosítsa a backend elérhetőségének megfelelően.
  private readonly basePath = 'http://localhost:8081/api';

  /**
   * A közelgő rendezvények lekérdezése.
   */
  getUpcomingEvents(): Observable<EventDTO[]> {
    return this.http.get<EventDTO[]>(`${this.basePath}/events/upcoming`);
  }

  /**
   * Egy rendezvény résztvevőinek lekérdezése.
   */
  getParticipants(eventId: number): Observable<ParticipantDTO[]> {
    return this.http.get<ParticipantDTO[]>(`${this.basePath}/events/${eventId}/participants`);
  }
}
```

⚠️ A `basePath` portja egyezzen a `server.port`-tal (**8081**). Az URL-ben **backtick**, nem aposztróf. A beadottban mindkét metódus `${basePath}/`-t hívott.

### Header

**`zh-angular/src/app/header/header.ts`**
```ts
import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'app-header',
  imports: [RouterLink],
  templateUrl: './header.html',
  styleUrl: './header.css',
})
export class Header {}
```

**`zh-angular/src/app/header/header.html`**
```html
<header>
  <span class="title">Rendezvénykezelő – IEKOO6</span>
  <nav>
    <a routerLink="/events">Rendezvények</a>
  </nav>
</header>
```

**`zh-angular/src/app/header/header.css`**
```css
header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 20px;
  background: #3f51b5;
  color: white;
}

.title {
  font-size: 1.3rem;
  font-weight: 600;
}

a {
  color: white;
}
```

### Rendezvénylista

**`zh-angular/src/app/events-page/events-page.ts`**
```ts
import { Component, inject, OnInit, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { EventDTO } from '../models/event.model';
import { EventService } from '../services/event.service';

@Component({
  selector: 'app-events-page',
  imports: [DatePipe, RouterLink],
  templateUrl: './events-page.html',
  styleUrl: './events-page.css',
})
export class EventsPage implements OnInit {

  private readonly eventService = inject(EventService);

  // null: még nem jött meg a válasz
  protected readonly events = signal<EventDTO[] | null>(null);
  protected readonly error = signal<string | null>(null);

  ngOnInit(): void {
    this.eventService.getUpcomingEvents().subscribe({
      next: (events) => this.events.set(events),
      error: () => this.error.set('Nem sikerült betölteni a rendezvényeket. Fut a backend?'),
    });
  }
}
```

**`zh-angular/src/app/events-page/events-page.html`**
```html
<h2>Közelgő rendezvények</h2>

@if (error()) {
  <p class="error">{{ error() }}</p>
}

@if (events(); as events) {
  <table>
    <thead>
    <tr>
      <th>Azonosító</th>
      <th>Megnevezés</th>
      <th>Helyszín</th>
      <th>Kezdés időpontja</th>
      <th>Kapacitás</th>
      <th></th>
    </tr>
    </thead>
    <tbody>
      @for (event of events; track event.id) {
        <tr>
          <td>{{ event.id }}</td>
          <td>{{ event.title }}</td>
          <td>{{ event.location }}</td>
          <td>{{ event.startDate | date: 'yyyy.MM.dd. HH:mm' }}</td>
          <td>{{ event.capacity }}</td>
          <td><a [routerLink]="['/events', event.id, 'participants']">Résztvevők</a></td>
        </tr>
      } @empty {
        <tr>
          <td colspan="6">Nincs közelgő rendezvény.</td>
        </tr>
      }
    </tbody>
  </table>
}
```

A dátum: `| date: 'yyyy.MM.dd. HH:mm'` (ehhez kell a `DatePipe` az `imports`-ba). A link: `[routerLink]="['/events', event.id, 'participants']"`.

### Résztvevők oldal

**`zh-angular/src/app/participants-page/participants-page.ts`**
```ts
import { Component, inject, OnInit, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { ParticipantDTO } from '../models/participant.model';
import { EventService } from '../services/event.service';

@Component({
  selector: 'app-participants-page',
  imports: [RouterLink],
  templateUrl: './participants-page.html',
  styleUrl: './participants-page.css',
})
export class ParticipantsPage implements OnInit {

  private readonly eventService = inject(EventService);
  private readonly route = inject(ActivatedRoute);

  // Az útvonal :id része (/events/:id/participants). Az URL-ben szöveg, ezért alakítjuk számmá.
  protected readonly eventId = Number(this.route.snapshot.paramMap.get('id'));

  protected readonly participants = signal<ParticipantDTO[] | null>(null);
  protected readonly error = signal<string | null>(null);

  ngOnInit(): void {
    this.eventService.getParticipants(this.eventId).subscribe({
      next: (participants) => this.participants.set(participants),
      error: () => this.error.set('Nem sikerült betölteni a résztvevőket.'),
    });
  }
}
```

**`zh-angular/src/app/participants-page/participants-page.html`**
```html
<p><a routerLink="/events">&larr; Vissza a rendezvényekhez</a></p>

<h2>A(z) {{ eventId }}. rendezvény résztvevői</h2>

@if (error()) {
  <p class="error">{{ error() }}</p>
}

@if (participants(); as participants) {
  @if (participants.length > 0) {
    <table>
      <thead>
      <tr>
        <th>Név</th>
        <th>E-mail-cím</th>
        <th>Szervezet</th>
      </tr>
      </thead>
      <tbody>
        @for (participant of participants; track participant.id) {
          <tr>
            <td>{{ participant.name }}</td>
            <td>{{ participant.email }}</td>
            <td>{{ participant.organization }}</td>
          </tr>
        }
      </tbody>
    </table>
  } @else {
    <p>Erre a rendezvényre még senki nem jelentkezett.</p>
  }
}
```

| Rész | Miért |
|---|---|
| `paramMap.get('id')` | az `'id'` az útvonal `:id` részének neve, a kettőnek egyeznie kell |
| `Number(...)` | az URL-ből szöveg jön |
| `@if (length > 0) … @else` | *„a táblázat **helyett**”*: a `@empty` a táblázaton belül írna, a fejléc megmaradna |

### Stílus (nem kötelező)

**`zh-angular/src/styles.css`**
```css
body {
  margin: 0;
  font-family: system-ui, sans-serif;
}

main {
  padding: 20px;
}

table {
  border-collapse: collapse;
}

th, td {
  text-align: left;
  padding: 8px 12px;
  border-bottom: 1px solid #d0d4dc;
}

.error {
  color: #c62828;
}
```

### Tesztek

Ahol `routerLink` vagy `ActivatedRoute` van: `provideRouter([])`; ahol a komponens a service-en át HTTP-t hív: `provideHttpClient(), provideHttpClientTesting()`. Az `app.spec.ts`-ben a „Hello” teszt helyett a Neptun-kódot keresd.

**`zh-angular/src/app/app.spec.ts`**
```ts
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { App } from './app';

describe('App', () => {
  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [App],
      providers: [provideRouter([])],
    }).compileComponents();
  });

  it('should create the app', () => {
    const fixture = TestBed.createComponent(App);
    expect(fixture.componentInstance).toBeTruthy();
  });

  it('should render the neptun code in the header', async () => {
    const fixture = TestBed.createComponent(App);
    await fixture.whenStable();
    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.querySelector('header')?.textContent).toContain('IEKOO6');
  });
});
```

**`zh-angular/src/app/header/header.spec.ts`**
```ts
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';

import { Header } from './header';

describe('Header', () => {
  let component: Header;
  let fixture: ComponentFixture<Header>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [Header],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();

    fixture = TestBed.createComponent(Header);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
```

**`zh-angular/src/app/events-page/events-page.spec.ts`**
```ts
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';

import { EventsPage } from './events-page';

describe('EventsPage', () => {
  let component: EventsPage;
  let fixture: ComponentFixture<EventsPage>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [EventsPage],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();

    fixture = TestBed.createComponent(EventsPage);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
```

**`zh-angular/src/app/participants-page/participants-page.spec.ts`**
```ts
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';

import { ParticipantsPage } from './participants-page';

describe('ParticipantsPage', () => {
  let component: ParticipantsPage;
  let fixture: ComponentFixture<ParticipantsPage>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ParticipantsPage],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();

    fixture = TestBed.createComponent(ParticipantsPage);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
```

### ✅ Ellenőrzés
```powershell
ng serve
```
http://localhost:4200, **F12 → Console**:

| # | Mit nézel | Elvárt |
|---|---|---|
| 1 | megnyitod | átirányít az `/events`-re, a headerben **IEKOO6**, a táblázatban az **1, 2, 3, 6** |
| 2 | az 1. sor „Résztvevők” linkje | Kovács Anna, Nagy Péter, Szabó Eszter |
| 3 | a 6. sor linkje | **táblázat nélkül**: „Erre a rendezvényre még senki nem jelentkezett.” |
| 4 | Console | nincs piros (CORS, `NG0908`, `NullInjectorError`) |

```powershell
ng build
ng test --watch=false
```

---

## 10. Leadás

A **PDF szerint**: egy zip, `zh2-IEKOO6.zip`, **`target` és `node_modules` nélkül**, és a backend **csak akkor ér pontot, ha `mvn clean package`-dzsel lefordul**.

```powershell
# 1. a build a vegleges kodon, adatbazis NELKUL
cd zh-backend
docker compose stop
$env:JAVA_HOME = "$HOME\.jdks\temurin-25.0.5"
.\mvnw.cmd clean package
cd ..

# 2. masolat a felesleges mappak nelkul (a ket projektet tartalmazo mappaban)
robocopy . ..\zh2-IEKOO6 /E /XD target node_modules .angular dist .git .idea

# 3. tomorites
Compress-Archive ..\zh2-IEKOO6\* ..\zh2-IEKOO6.zip
```
A zipben: `zh-backend` (a `docker-compose.yml`-lel és a `docker/init-db.sql`-lel) és `zh-angular`. A mérete **néhány száz KB**. A beadottban `.git` mappák is voltak benne.

### Utolsó ellenőrzőlista
- [ ] compose: kisbetűs név Neptun-kóddal, `POSTGRES_DB`, `docker-entrypoint-initdb.d`
- [ ] yaml: behúzás, `properties`, `swagger-ui`, port = `basePath`
- [ ] entitások: sehol `return null;`
- [ ] service-ek: a konstruktorban repositoryk; `getEvent` nem szűr; e-mail ellenőrzés; három 409
- [ ] controllerek: `@RestController`, `@Valid`, `@Tag`, `@Operation`, `@CrossOrigin`
- [ ] nincs ModelMapper, nincs Lombok, nincs „kurzus” az átmásolt szövegekben
- [ ] Angular: `app.config`, kitakarított `app.html`, útvonalak, F12 tiszta, `ng test` zöld
- [ ] **`docker compose stop` → `mvnw clean package` → BUILD SUCCESS**
