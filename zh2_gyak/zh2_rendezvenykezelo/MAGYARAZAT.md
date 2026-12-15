# Rendezvénykezelő ZH – megoldás és magyarázat

A feladat a `FELADAT.pdf`. A megoldás **csak órai eszközöket** használ: nincs Lombok, ModelMapper és MapStruct.

| Mappa | Tartalom |
|---|---|
| `zh-backend` | Spring Boot 4.2, Java 25, Spring Data JPA |
| `zh-angular` | Angular 21 |

Jelölés: 📄 = a feladatlap kéri · 🔍 = a kiinduló kódból vagy az `init-db.sql`-ből derül ki · ⚠️ = sehol nem írja, csak hibaüzenetből látszik

## Indítás

```powershell
# 1. terminál
cd zh-backend
docker compose up -d
$env:JAVA_HOME = "$HOME\.jdks\temurin-25.0.5"
.\mvnw.cmd spring-boot:run

# 2. terminál
cd zh-angular
npm install
npm start
```

IntelliJ-ben: *Project Structure → SDK* = **25**.

| Cím | Mi |
|---|---|
| http://localhost:8081/docs | Swagger |
| http://localhost:4200 | Angular felület |

---

## A kiinduló projekt rejtett hibái

Ezekre a feladatlap nem figyelmeztet, csak annyit ír, hogy „egészítse ki, illetve **javítsa ki**”.

| # | Hiba | Mit látsz | Javítás |
|---|---|---|---|
| 1 | A `SaveEventDTO`-ban két `Ł` betű (`capacityŁ`, `}Ł`) | nem fordul: `reached end of file while parsing` | töröld mindkettőt. Ha csak a végéről veszed ki, lefordul, de a mező neve `capacityŁ` marad, és a kapacitás mindig `null` |
| 2 | A compose a `./docker/init-db.sql`-t csatolja, de a zipben **nincs `docker` mappa** | az adatbázis üres, nincsenek táblák | hozd létre a `zh-backend/docker` mappát, és tedd bele a külön kapott `init-db.sql`-t, **még az első `up` előtt** |
| 3 | A két repository `class` | a Spring Data nem működik rajtuk | `interface ... extends JpaRepository` |
| 4 | A `pom.xml`-ben nincs adatbázis-technológia | nincs `JpaRepository` | `spring-boot-starter-data-jpa` |
| 5 | Az Angular service mindkét metódusa a `/api/` címet hívja | 404 | az útvonalak kitöltése |
| 6 | Az Angular 8081-et vár, a backend alapból 8080 | `ERR_CONNECTION_REFUSED` | `server.port: 8081` |
| 7 | Az `app.config.ts` `provideZoneChangeDetection`-t használ, de a Zone.js nincs telepítve | **teljesen fehér oldal**, a konzolban `NG0908`. A build és a tesztek közben zöldek! | `provideBrowserGlobalErrorListeners()` (így volt a Gyak11-ben) |

**A 2. hibánál vigyázz:** ha a fájl nélkül indítod el, a Docker `init-db.sql` nevű **mappát** hoz létre. Töröld, tedd oda a fájlt, majd `docker compose down -v` és újra `up -d`.

---

## 1. Docker compose

```yaml
name: zh-rendezveny-iekoo6        # csak kisbetű!
services:
  postgres:
    image: postgres:17
    environment:
      POSTGRES_DB: event_db
      POSTGRES_USER: event_manager
      POSTGRES_PASSWORD: Event2026Secret!
    ports:
      - "5436:5432"               # külső:belső
    volumes:
      - ./docker/init-db.sql:/docker-entrypoint-initdb.d/init-db.sql:ro
      - pgdata:/var/lib/postgresql/data
volumes:
  pgdata:
```

- **`POSTGRES_DB`** új a korábbi gyakorlókhoz képest. 🔍 Itt az `init-db.sql` nem hoz létre adatbázist, csak táblákat.
- **Az image `postgres:17`**, ezért a `/var/lib/postgresql/data` a jó útvonal. A 18-asnál lenne `/data` nélkül.
- **A legalsó `volumes: pgdata:`** nélkül hibát ad: `undefined volume pgdata`.
- ⚠️ **A projektnév minden ZH-nál legyen más.** Ha két mappában ugyanaz a `name`, a compose az egyik konténerét lecseréli a másikéval, és ugyanazt a kötetet használják.

Az `application.yaml`-ban ugyanezek az adatok, és két fontos sor:

```yaml
spring:
  jpa:
    hibernate:
      ddl-auto: none          # a táblákat az init-db.sql hozza létre
    properties:
      hibernate:
        dialect: org.hibernate.dialect.PostgreSQLDialect
        boot:
          allow_jdbc_metadata_access: false
```

⚠️ **A `dialect` és az `allow_jdbc_metadata_access` nélkül a `mvn clean package` elbukik, ha nem fut az adatbázis.** Kipróbáltam: `Unable to determine Dialect without JDBC metadata`, `BUILD FAILURE`. A javító gépén ez 0 pont.

## 2. Entitások és repositoryk

**Lombok nélkül kézzel kell megírni** (IntelliJ: *Alt+Insert → Constructor / Getter and Setter*):

| Mi | Miért |
|---|---|
| `protected Event() {}` | a JPA-nak kötelező az üres konstruktor |
| `public Event(title, location, ...)` | ezzel hozunk létre újat a service-ben |
| getterek mindenhez, setterek az `id` kivételével | az id-t az adatbázis adja |
| `equals`/`hashCode` az id alapján (órai minta) | a `participants` halmaz `contains` és `remove` művelete ezt használja |

Amit az `init-db.sql`-ből olvasol ki:

| SQL | Java |
|---|---|
| `BIGSERIAL PRIMARY KEY` | `@Id @GeneratedValue(strategy = GenerationType.IDENTITY)` |
| `start_date TIMESTAMP` | `LocalDateTime startDate` (a Spring a nevet magától átalakítja) |
| `cancelled BOOLEAN NOT NULL`, default nélkül | `private Boolean cancelled = false;` |
| `capacity ... CHECK (capacity > 0)` | `@Positive` a DTO-n |
| `email ... UNIQUE` | ellenőrzés a service-ben |
| kapcsolótábla két idegen kulccsal | `@ManyToMany` + `@JoinTable` |
| `participant_id ... ON DELETE CASCADE` | **a résztvevő törlésekor az adatbázis a jelentkezéseit is törli**, nem kell kézzel kivenni a rendezvényekből, és nem kell `mappedBy` sem |

A két külön kért lekérdezés, a metódus nevéből:

```java
List<Event> findByCancelledFalseAndStartDateAfterOrderByStartDateAsc(LocalDateTime time);
//  where cancelled = false  and  start_date > :time  order by start_date asc

Optional<Participant> findByEmail(String email);
```

## 3. Service-ek

**Átalakítás mapper nélkül**, az órai `from()` mintával:

```java
// entitás -> DTO, a DTO-ban
public static EventDTO from(Event event) {
    return new EventDTO(event.getId(), event.getTitle(), ...);
}
// használat
eventRepository.findAll(Sort.by("id")).stream().map(EventDTO::from).toList();

// DTO -> entitás: konstruktorral (új) vagy setterekkel (módosítás)
new Event(dto.title(), dto.location(), dto.startDate(), dto.capacity());
```

A `record` mezőit `dto.title()` formában éred el, nem `getTitle()`-lel.

| Szabály | Hol |
|---|---|
| 📄 új rendezvénynél `cancelled = false` | `createEvent` |
| 📄 a lemondás nem töröl | `cancelEvent`: `setCancelled(true)` |
| 📄 a hívás pillanatánál későbbiek | `listUpcomingEvents`: `LocalDateTime.now()` |
| 📄 foglalt e-mail → kivétel | `createParticipant`: `findByEmail(...).isPresent()` |
| 📄 nem létező id → kivétel | `getEvent`, `getParticipant`: `orElseThrow` |
| ⚠️ módosításnál se lehessen más e-mailjét megadni | `updateParticipant`: a saját címét megtarthatja |

**A `listAllEvents` a lemondottakat is visszaadja.** Ez eltér a kurzusos ZH-tól: ott az archivált kurzus el volt rejtve, itt a feladat „összes”-t kér, és a DTO-ban benne van a `cancelled`.

**Két kivétel:** `NotFoundException` (nincs ilyen) és `ConflictException` (van, de most nem lehet). Így két különböző HTTP-kódot kapnak.

## 4–5. Controllerek és jelentkezés

📄 Az útvonalakat és a HTTP-metódusokat neked kell kitalálni.

| Metódus | HTTP | Útvonal | Siker | Hiba |
|---|---|---|---|---|
| `listAllEvents` | GET | `/api/events` | 200 | |
| `listUpcomingEvents` | GET | `/api/events/upcoming` | 200 | |
| `loadEvent` | GET | `/api/events/{id}` | 200 | 404 |
| `createEvent` | POST | `/api/events` | 201 | 400 |
| `editEvent` | PUT | `/api/events/{id}` | 200 | 400, 404 |
| `cancelEvent` | DELETE | `/api/events/{id}` | 204 | 404 |
| `listParticipants` | GET | `/api/events/{eventId}/participants` | 200 | 404 |
| `registerParticipant` | PUT | `/api/events/{eventId}/participants/{participantId}` | 204 | 404, 409 |
| `unregisterParticipant` | DELETE | ugyanaz | 204 | 404 |

A résztvevők ugyanígy az `/api/participants` alatt.

- **Az `/upcoming` és a `/participants` útvonal nem szabadon választható:** 🔍 a 7. feladat szövege megadja őket. **Ezért olvasd végig a feladatlapot, mielőtt elkezded.**
- **Az `/upcoming` nem ütközik a `/{id}`-vel:** a Spring a konkrét útvonalat részesíti előnyben.
- **PUT a jelentkezéshez:** az URL pontosan megnevezi a kapcsolatot. Az órai `addGenre` is így működik. A POST is elfogadható.

A jelentkezés ellenőrzései, ebben a sorrendben:

```java
Event event = getEvent(eventId);                                        // 404
Participant participant = getParticipant(participantId);                // 404
if (event.getCancelled())                                  ...          // 409
if (event.getParticipants().contains(participant))         ...          // 409
if (event.getParticipants().size() >= event.getCapacity()) ...          // 409
event.getParticipants().add(participant);
```

🔍 Az `init-db.sql` tesztadatot is ad ezekhez: a 3. rendezvény betelt, a 4. le van mondva, a 6.-ra senki nem jelentkezett.

## 6. Dokumentáció, validáció, hibakezelés

- **Dokumentáció:** `@Tag` mindkét controlleren, `@Operation` minden metóduson. Az `@ApiResponse` extra.
- **Validáció:** `@NotBlank`, `@NotNull`, `@Positive`, `@Email` a `Save...DTO`-k mezőin, és **`@Valid`** a controllerben. `@Valid` nélkül semmi nem fut le.
- **Hibakezelés:** `ApiExceptionHandler`, az órai `rest-demo` mintájára: 404, 409, 400.

A feladatlap a validáció és a hibakezelés részleteit nem írja le, csak a feladat címében szerepelnek.

## 7. Angular

```powershell
npx ng generate component header
npx ng generate component events-page
npx ng generate component participants-page
```

| Fájl | Feladata |
|---|---|
| `app.config.ts` | a 7. rejtett hiba javítása |
| `app.routes.ts` | `events`, `events/:id/participants`, `''` → átirányítás |
| `services/event.service.ts` | a két útvonal kitöltése |
| `header/` | Neptun-kód, `routerLink="/events"` |
| `events-page/` | táblázat, soronként link: `[routerLink]="['/events', event.id, 'participants']"` |
| `participants-page/` | az id kiolvasása az URL-ből, táblázat vagy szöveg |

**Az azonosító kiolvasása az útvonalból:**

```ts
private readonly route = inject(ActivatedRoute);
protected readonly eventId = Number(this.route.snapshot.paramMap.get('id'));
```

A `'id'` az útvonalban lévő `:id` neve.

**Táblázat helyett szöveg, ha üres** (📄): itt az `@empty` nem elég, mert az a táblázaton belül van.

```html
@if (participants(); as participants) {
  @if (participants.length > 0) { <table>...</table> }
  @else { <p>Erre a rendezvényre még senki nem jelentkezett.</p> }
}
```

A signal kezdőértéke `null`, nem `[]`, így betöltés közben nem villan fel a „senki nem jelentkezett”.

**Dátum:** `{{ event.startDate | date: 'yyyy.MM.dd. HH:mm' }}`, ehhez a `DatePipe` kell az `imports`-ba.

**Tesztek:** a generált `*.spec.ts` fájlok `HttpClient` és router nélkül elbuknak, ezért kerültek beléjük a `provideRouter([])`, `provideHttpClient()` és `provideHttpClientTesting()` sorok.

---

## Mit próbáltam ki?

| Mit | Eredmény |
|---|---|
| `mvn clean package` futó adatbázis nélkül | sikeres |
| Minden végpont, hibás esetekkel: rossz adat, nem létező id, foglalt e-mail, betelt, lemondott, ismételt jelentkezés | 400 / 404 / 409, ahogy a táblázatban |
| Jelentkezett résztvevő törlése | 204, a jelentkezése is eltűnt |
| Angular böngészőben: lista, résztvevők, üres rendezvény, nem létező rendezvény | működik |
| `ng build`, `ng test` | sikeres, 5/5 |

## Leadás

1. `mvnw clean package` leállított adatbázissal
2. `target` és `node_modules` törlése
3. `zh2-IEKOO6.zip`, benne a két projekttel
