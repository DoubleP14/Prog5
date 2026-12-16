# Univerzális segédlet a ZH2-höz – feladatonként

Amit a ZH-n kapsz: **a feladatlap (PDF) és az `init-db.sql`**. Minden mást te írsz.
Tilos: **Lombok, ModelMapper, MapStruct**. Felület: **csak Angular**. Spring Boot 4.2, Java 25.

Ez a segédlet a ZH **feladatainak sorrendjében** halad. Minden feladatnál:

| Jel | Jelentése |
|---|---|
| 🟢 **1:1** | szó szerint másolható, legfeljebb a `<…>` értékeket cseréled |
| 🟡 **minta** | a szerkezet ugyanaz, a neveket és mezőket a feladatból cseréled |
| 🔀 **variációk** | ami eddig változott a ZH-k között, és melyikben |
| ⚠️ **figyelj** | itt szoktak pontok elveszni |
| ✅ **ellenőrzés** | mielőtt továbbmész |

**Honnan jönnek a variációk:** a három ZH2 (**K** = kurzus, **A** = autókereskedés, **R** = rendezvénykezelő, ez volt a 12.10-i valódi ZH), és az első ZH (**Z1**), ha a pótban az is előjön. Az összes működő, kipróbált megoldás a `zh2_gyak` mappában van.

> **Őszintén:** ez a variáció-lista abból áll, amit eddig láttunk. Egy új ZH hozhat újat is. Ilyenkor a [0. pont döntési listája](#0-a-zh-előtt-és-az-első-5-perc) és a minták szerkezete akkor is segít.

---

## Tartalom
0. [A ZH előtt és az első 5 perc](#0-a-zh-előtt-és-az-első-5-perc)
1. [Projekt létrehozása](#1-projekt-létrehozása)
2. [Docker compose](#2-docker-compose)
3. [application.yaml](#3-applicationyaml)
4. [Entitások](#4-entitások)
5. [Repositoryk](#5-repositoryk)
6. [DTO-k](#6-dto-k)
7. [Service-ek](#7-service-ek)
8. [Controllerek és hibakezelő](#8-controllerek-és-hibakezelő)
9. [Kapcsolatok (5. feladat)](#9-kapcsolatok-5-feladat)
10. [Dokumentáció és validáció (6. feladat)](#10-dokumentáció-és-validáció-6-feladat)
11. [Angular (7. feladat)](#11-angular-7-feladat)
12. [Bónuszok és ZH1-es részek](#12-bónuszok-és-zh1-es-részek)
13. [Leadás](#13-leadás)
14. [Ha valami nem megy](#14-ha-valami-nem-megy)

---

## 0. A ZH előtt és az első 5 perc

### A ZH előtt (egyszer)
- Docker Desktop, JDK 25, IntelliJ, Node + `npm install -g @angular/cli@21`.
- Előző nap: egy próbaprojektben `mvnw clean package`, `npm install`, `docker pull postgres:17` (gyorsítótár).

### Az első 5 perc: olvasd végig a PDF-et és az SQL-t, és válaszold meg ezeket

| # | Kérdés | Honnan | Döntés |
|---|---|---|---|
| 1 | Kell-e `POSTGRES_DB`? | SQL | van `CREATE DATABASE` → **nem**; nincs → **igen** |
| 2 | Adatbázis neve | SQL / PDF | a `CREATE DATABASE` neve, vagy amit a PDF megad |
| 3 | Postgres verzió | PDF | 17 → volume `/var/lib/postgresql/data`; 18 → `/var/lib/postgresql` |
| 4 | Portok | PDF | DB: külső port a compose-ba; backend: amit az Angular vár (`server.port`) |
| 5 | Entitások és mezők | SQL + PDF | táblánként egy osztály |
| 6 | Kapcsolat típusa | SQL | csak két idegen kulcsos tábla → **N–M**; idegen kulcs a gyerekben → **1–N** |
| 7 | **Ki a gazda?** | PDF | melyik **controllerbe és service-be** kéri a kapcsolat végpontjait |
| 8 | Van-e `ON DELETE CASCADE`? | SQL | |
| 9 | Kéri-e a nem-gazda törlését? | PDF | ha igen, és nincs cascade → **`mappedBy` + kivétel a gazdából** |
| 10 | „Ne törölje, csak …” | PDF | melyik flag lesz `true`, és elrejtsük-e a listából |
| 11 | Külön lekérdezések | PDF 2. feladat | metódusnevek |
| 12 | Kivételes szabályok | PDF 3. és 5. | 404 / 409 |
| 13 | Pontos útvonalak | PDF 4., 5. **és 7.** | az Angular rész sokszor megadja a backend útvonalát |

---

## 1. Projekt létrehozása

🟢 **1:1** – IntelliJ → *New Project → Spring Boot*:

| Mező | Érték |
|---|---|
| Name | `zh-backend` |
| Location | új, üres mappa |
| Create Git repository | **nincs pipa** |
| Language / **Type** | Java / **Maven** (az alapértelmezés néha Gradle!) |
| Group | `hu.mik.pte.prog5` |
| Artifact / Package | pl. `zh` / `hu.mik.pte.prog5.zh` |
| JDK / Java | **25** |
| Packaging / Configuration | **Jar** / **YAML** |
| Spring Boot | **4.2.0** (ne SNAPSHOT) |
| Függőségek | **Spring Web, Spring Data JPA, Validation, PostgreSQL Driver, SpringDoc OpenAPI** (+ *Spring Security*, ha kérik). **Lombok NEM** |

Csomagok a főosztály mellé: `entity`, `repository`, `dto`, `service`, `controller`.

⚠️ **Ha a Sync `ProjectUtils` hibát ír:** `.mvn/wrapper/maven-wrapper.properties` → `3.10.3` helyett `3.10.2` (két helyen).

✅ Sync zöld, *Rebuild* hibátlan.

🟢 **Angular** (indítsd el most, hogy töltsön a háttérben):
```powershell
ng new zh-angular --style=css --ssr=false --skip-git
```
Ha AI-eszközről kérdez: *None*.

---

## 2. Docker compose

🟢 **1:1** – `docker-compose.yml` a `pom.xml` mellé, az `init-db.sql` a `docker` mappába (**előbb az SQL, aztán az első `up`!**):
```yaml
name: <projekt>-iekoo6

services:
  postgres:
    image: postgres:17
    environment:
      POSTGRES_DB: <adatbazis>          # CSAK ha az SQL-ben NINCS "CREATE DATABASE"
      POSTGRES_USER: <felhasznalo>
      POSTGRES_PASSWORD: <jelszo>
    ports:
      - "<kulso>:5432"
    volumes:
      - ./docker/init-db.sql:/docker-entrypoint-initdb.d/init-db.sql:ro
      - pgdata:/var/lib/postgresql/data

volumes:
  pgdata:
```

🔀 **Variációk**

| | K | A | R |
|---|---|---|---|
| `CREATE DATABASE` az SQL-ben | **van** → nincs `POSTGRES_DB` | nincs → kell | nincs → kell |
| Postgres verzió | 18 (régi) / 17 (új) | 17 | 17 |
| SQL helye | `develop/` mappa (régi) | Liquibase volt (régi) | `docker/` mappa |

⚠️ **Figyelj**
- **A projektnév csak kisbetűs**, és benne kell lennie a Neptun-kódnak (különben 0 pont).
- **Minden projektednek más név**, különben a Docker lecseréli a másik konténerét.
- **`POSTGRES_DB` + `CREATE DATABASE` együtt:** a konténer leáll (`database "…" already exists`).
- **`docker-entrypoint-initdb.d` elírva:** nincs hiba, csak nincsenek táblák.
- **Ha más portot kell használnod:** `- "5440:5432"   # elvart: "5435:5432"`.
- Ha módosítasz: `docker compose down -v`, majd `up -d` (az SQL csak üres kötetnél fut le).

✅
```powershell
docker compose up -d
docker compose exec postgres psql -U <felhasznalo> -d <adatbazis> -c "\dt"
```
Minden tábla ott van.

---

## 3. application.yaml

🟢 **1:1**
```yaml
spring:
  application:
    name: zh-backend
  datasource:
    url: jdbc:postgresql://localhost:<kulso>/<adatbazis>
    username: <felhasznalo>
    password: <jelszo>
  jpa:
    hibernate:
      ddl-auto: none
    open-in-view: false
    properties:
      hibernate:
        dialect: org.hibernate.dialect.PostgreSQLDialect
        boot:
          allow_jdbc_metadata_access: false

springdoc:
  swagger-ui:
    path: /docs

server:
  port: <backend port>
```

🔀 **Variációk:** a backend portja K: 8082 · A: 8084 · R: 8081 (az Angular service-ben lévő `basePath` dönti el).

⚠️ **Figyelj**
- A **`dialect` + `allow_jdbc_metadata_access`** nélkül **adatbázis nélkül nem buildel → 0 pont**.
- `spring`, `springdoc`, `server` a sor elején. A `jpa` alatt `hibernate`, `open-in-view` és `properties` egy vonalban. **A YAML-ban az elírt kulcs nem ad hibát.**
- A 8080 a gépeden foglalt.

✅ ▶ elindul (`Tomcat started on port …`), a `/docs` betölt, **és** `docker compose stop` + `.\mvnw.cmd clean package` → BUILD SUCCESS.

---

## 4. Entitások

🟡 **Minta** (minden entitásra ugyanaz):
```java
@Entity
@Table(name = "<tabla>")                       // csak ha a tabla neve nem egyezik (pl. car_dealer)
public class <Osztaly> {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private Boolean archived = false;          // NOT NULL boolean -> MINDIG kezdoertek

    protected <Osztaly>() {                     // a JPA-nak kotelezo
    }

    public <Osztaly>(String name) {             // id NELKUL
        this.name = name;
    }

    // Alt+Insert: Getter (mind), Setter (id es kapcsolatok NELKUL)
}
```

| SQL | Java |
|---|---|
| `BIGSERIAL` / `SERIAL` | `Long id` + `IDENTITY` |
| `VARCHAR NOT NULL` | `String` |
| `INTEGER` / `BOOLEAN` | `Integer` / `Boolean` |
| `TIMESTAMP` / `DATE` | `LocalDateTime` / `LocalDate` |
| `start_date` | `startDate` (magától átalakul) |

### Mit írsz kézzel, és mit generálsz Alt+Inserttel?

**Kézzel:** `package`, importok, `@Entity`, a mezők az annotációikkal (kezdőértékkel: `= false`, `= new HashSet<>()`), és a **`protected` üres konstruktor**. A kurzor az utolsó `}` elé, majd **mindig ez a négy lépés**:

| # | Alt+Insert → | Mit jelölj ki |
|---|---|---|
| 1 | **Constructor** | a `Save…DTO` mezői: **`id`, flag és halmaz nélkül** |
| 2 | **Getter and Setter** | ugyanezek **+ a flag** (`cancelled`, `archived`) |
| 3 | **Getter** | `id` + a kapcsolat-halmaz (setter nélkül) |
| 4 | **equals() and hashCode()** | *IntelliJ default* → **csak az `id`** |

Példa (`Event`): 1. `title`, `location`, `startDate`, `capacity` · 2. ugyanezek + `cancelled` · 3. `id`, `participants` · 4. `id`.

**A szabály mezőnként:**

| Mező | Konstruktorba? | Getter? | Setter? | Miért |
|---|---|---|---|---|
| **`id`** | ❌ | ✅ | ❌ | az **adatbázis adja** (`IDENTITY`). Olvasni kell, beállítani soha |
| **rendes adatmező** (`title`, `name`, `email`…) | ✅ | ✅ | ✅ | ezt adja meg a felhasználó létrehozáskor, és ezt módosítja szerkesztéskor |
| **állapot-flag kezdőértékkel** (`cancelled`, `archived`) | ❌ | ✅ | ✅ | létrehozáskor mindig `false` (a mező kezdőértéke), később a service állítja `true`-ra |
| **kapcsolat-halmaz / lista** (`participants`) | ❌ | ✅ | ❌ | a halmaz már létezik (`new HashSet<>()`), a **tartalmát** módosítod: `getParticipants().add(...)` |
| **`@ManyToOne` szülő** (pl. `Task.project`) | ✅ | ✅ | ritkán | a gyerek nem létezhet szülő nélkül, ezért a konstruktorban kapja meg |

**Honnan tudod?**

| Kérdés | Honnan derül ki |
|---|---|
| Kell-e a konstruktorba? | **„Mit ad meg a felhasználó létrehozáskor?”** Ez pontosan a `Save…DTO` mezői: `new Event(dto.title(), dto.location(), dto.startDate(), dto.capacity())` |
| Kell-e setter? | **„Módosítja-e valaki később?”** Az `update…` az adatmezőket, a „törlés” (`cancel…`, `delete…`) a flaget. Az `id`-t és a halmazt senki nem írja felül |
| Kell-e getter? | **Mindig, minden mezőhöz.** A `from()` és a service ezekből olvas |

**`equals` / `hashCode` – mindig csak az `id`:**
- **Miért kell?** A `Set` (`contains`, `remove`) ezzel dönti el, hogy két objektum ugyanaz-e. E nélkül a „már jelentkezett / már felvett” ellenőrzés soha nem találna egyezést.
- **Miért csak az `id`?** Az entitást az azonosítója azonosítja. Ha a `name` is benne lenne, egy átnevezés után a halmaz „elveszítené” az elemet.
- **Hova kell?** Ahhoz az entitáshoz, amelyik **a halmazban van** (pl. `Participant`, `Student`). A gazdába is beírhatod, nem árt: az órai minta mindkettőbe beteszi.
- Az IntelliJ `Objects.equals(id, x.id)` / `Objects.hashCode(id)` formát generál. Ez is jó, nem kell átírni.

⚠️ **Ne Alt+Enter → *Create method***, ha valahol piros egy getter: az `return null;`-t generál. A *Getter and Setter* ablakban **ne pipáld be az `id`-t**. Ellenőrzés: *Ctrl+F* → `return null` → **0 találat**.

🔀 **Variációk:** a kapcsolatok, lásd a [9. pontot](#9-kapcsolatok-5-feladat).

⚠️ **Figyelj**
- **Generáld a gettereket** (Alt+Insert). Az *Alt+Enter → Create method* `return null;`-t ír. Ez volt a 12.10-i ZH egyik hibája.
- `jakarta.persistence`, nem `javax`.
- Az SQL `DEFAULT false`-ja **nem elég**: a Hibernate a `null`-t is beírná.

✅ ▶ elindul. Mezőnév-ellenőrzés: futtatási argumentum `--spring.jpa.hibernate.ddl-auto=validate` → `missing column` jelzi az elírást. (⚠️ `SERIAL` id-nél ez hibásan jelez, ott hagyd ki.)

---

## 5. Repositoryk

🟢 **1:1** szerkezet:
```java
public interface <Osztaly>Repository extends JpaRepository<<Osztaly>, Long> {
    // + a feladat kulon lekerdezesei
}
```
A `findAll`, `findById`, `save`, `delete` **készen jön**, ez a feladat 1–4. pontja.

🔀 **Variációk: a külön kért lekérdezések**

| A PDF mondata | Metódus | ZH |
|---|---|---|
| *„listázza a nem archivált kurzusokat”* | `List<Course> findByArchivedFalseOrderByIdAsc();` | K |
| *„nincsenek lemondva, és a paraméterként kapott időpontnál későbbiek, kezdés szerint növekvő”* | `List<Event> findByCancelledFalseAndStartDateAfterOrderByStartDateAsc(LocalDateTime time);` | R |
| *„keressen meg egy résztvevőt e-mail-cím alapján”* | `Optional<Participant> findByEmail(String email);` | R, K (új) |
| *„egy projekt feladatai”* (1–N) | `List<Task> findByProjectIdOrderByIdAsc(Long projectId);` | gyakorló |
| *„… nem kell külön delete metódust tartalmaznia”* | **semmi** (a service archivál) | K, R |

Névrészek: `XFalse` / `XTrue` · `XAfter` / `XBefore` · `XContainingIgnoreCase` · `And` / `Or` · `OrderByXAsc` / `Desc` · `<Kapcsolat>Id`. **Mezőnév, nem oszlopnév.**

⚠️ Ha a PDF JDBC-t kér vagy azt választod: `zh_jdbc/LEPESROL-LEPESRE.md`, és a yaml-ba `spring.data.jdbc.dialect: postgresql`.

✅ ▶ elindul (az elírt mezőnév: `No property 'x' found`).

---

## 6. DTO-k

🟡 **Minta**: entitásonként kettő, `record`:
```java
public record <Osztaly>DTO(Long id, String name) {                       // KI
    public static <Osztaly>DTO from(<Osztaly> x) {
        return new <Osztaly>DTO(x.getId(), x.getName());
    }
}

public record Save<Osztaly>DTO(                                          // BE: id NELKUL
        @NotBlank(message = "A név nem lehet üres.") @Size(max = 255) String name) {
}
```
A `from()` **váltja ki a mappert**. A record mezőit `dto.name()`-mel olvasod.

🔀 **Variációk**

| | K | A | R |
|---|---|---|---|
| kifelé mi marad ki | `archived` (a lista úgyis szűr) | | semmi (`cancelled` is benne) |
| a mentési DTO-ban | | **egy lista** (`List<@Valid VehicleDTO>`) | |
| ugyanaz a DTO ki és be | | `VehicleDTO` (az `id` dönti el, új-e) | |
| a kiinduló DTO-k | osztályok (régi) | | **`record`-ok, egyikben `Ł` hiba** |

⚠️ A kiinduló kódban lehetnek „csapda” hibák (a 12.10-in `Ł` betűk). Ha nem fordul: a Build ablak első piros sora.

---

## 7. Service-ek

🟡 **Minta** (a sorrend és a szerkezet mindig ez):
```java
@Service
@Transactional(readOnly = true)
public class <Osztaly>Service {

    private final <Osztaly>Repository repository;                   // INTERFACE

    public <Osztaly>Service(<Osztaly>Repository repository) {       // Alt+Insert -> Constructor
        this.repository = repository;
    }

    public List<<Osztaly>DTO> listAll…() {
        return repository.findAll(Sort.by("id")).stream().map(<Osztaly>DTO::from).toList();
    }

    public <Osztaly>DTO load…(Long id) {
        return <Osztaly>DTO.from(get(id));
    }

    @Transactional
    public <Osztaly>DTO create…(Save<Osztaly>DTO dto) {
        <Osztaly> x = new <Osztaly>(dto.name());
        x.setArchived(false);                                          // ha a PDF kéri
        return <Osztaly>DTO.from(repository.save(x));
    }

    @Transactional
    public <Osztaly>DTO update…(Long id, Save<Osztaly>DTO dto) {
        <Osztaly> x = get(id);                                         // letezik? -> 404
        x.setName(dto.name());
        return <Osztaly>DTO.from(repository.save(x));
    }

    private <Osztaly> get(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Nem létező …: " + id));
    }
}
```

🟢 **1:1** – a két kivétel (a második csak a nevében más):
```java
public class NotFoundException extends RuntimeException {       // -> 404
    public NotFoundException(String message) {
        super(message);
    }
}
public class ConflictException extends RuntimeException {       // -> 409
    public ConflictException(String message) {
        super(message);
    }
}
```

🔀 **Variációk**

| A PDF mondata | Kód | ZH |
|---|---|---|
| *„törlésekor ne törlődjön, a flag legyen true”* | `x.setArchived(true); repository.save(x);` | K (`archived`), R (`cancelled`) |
| *„új mentésekor default false”* | `x.setCancelled(false);` a create-ben | K, R |
| **a „törölt” elem rejtve legyen** | a listában `findByArchivedFalse…`, a `get`-ben `.filter(x -> !x.getArchived())` | K (új) |
| **a „törölt” elem látszódjon** (a DTO-ban ott a flag) | sima `findAll` | R |
| *„a hívás pillanatánál későbbiek”* | `repository.find…After(LocalDateTime.now())` | R |
| *„az e-mail egyedi … létrehozáskor ellenőrizze”* | `if (repository.findByEmail(dto.email()).isPresent()) throw new ConflictException(...)` | R, K (új) |
| ugyanez módosításnál (a sajátját megtarthatja) | `findByEmail(...).filter(o -> !o.getId().equals(id)).ifPresent(o -> { throw … })` | K (új) |
| **valódi törlés** | `repository.delete(get(id))`, **+ a kapcsolatok kezelése, lásd [9.](#9-kapcsolatok-5-feladat)** | K, R |
| a gyerek-lista szinkronizálása szerkesztéskor | lásd [9. / 1–N](#1n-a-gyerekek-a-szülővel-együtt) | A |
| *„a service nem adhat vissza entitást”* | minden publikus metódus DTO-t ad | A, R |

⚠️ **Figyelj**
- **A konstruktorba repositoryk kerülnek**, soha nem a saját osztály (a 12.10-i ZH-n az `EventService` önmagát kérte, ezért nem indult el).
- `@Transactional` importja: **`org.springframework.transaction.annotation`**.
- A ModelMapper helyett **kézzel, `new …` és setterek**, de a DTO-vá alakítás **`from()`**-mal.

✅ ▶ elindul.

---

## 8. Controllerek és hibakezelő

🟢 **1:1** – hibakezelő:
```java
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

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> errors = ex.getBindingResult().getFieldErrors().stream()
                .collect(Collectors.toMap(FieldError::getField, FieldError::getDefaultMessage, (a, b) -> a));
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Hibás adatok");
        problem.setProperty("errors", errors);
        return problem;
    }
}
```

🟡 **Minta** – controller:
```java
@RestController
@RequestMapping("/api/<tobbesszam>")
@CrossOrigin(origins = "http://localhost:4200")
@Tag(name = "…", description = "…")
public class <Osztaly>Controller {

    private final <Osztaly>Service service;

    public <Osztaly>Controller(<Osztaly>Service service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "…")
    public List<<Osztaly>DTO> listAll…() { return service.listAll…(); }

    @GetMapping("/{id}")
    @Operation(summary = "…")
    public <Osztaly>DTO load…(@PathVariable Long id) { return service.load…(id); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "…")
    public <Osztaly>DTO create…(@Valid @RequestBody Save<Osztaly>DTO dto) { return service.create…(dto); }

    @PutMapping("/{id}")
    @Operation(summary = "…")
    public <Osztaly>DTO edit…(@PathVariable Long id, @Valid @RequestBody Save<Osztaly>DTO dto) { return service.update…(id, dto); }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "…")
    public void delete…(@PathVariable Long id) { service.delete…(id); }
}
```

| Művelet | Annotáció | Válasz |
|---|---|---|
| lista / egy | `@GetMapping` / `@GetMapping("/{id}")` | 200 |
| új | `@PostMapping` + `CREATED` | **201** |
| módosítás | `@PutMapping("/{id}")` | 200 |
| törlés, lemondás, archiválás | `@DeleteMapping("/{id}")` + `NO_CONTENT` | **204** |
| szűrt lista | `@GetMapping("/upcoming")`, `/open` stb. | 200 |

🔀 **Variációk**

| | K | A | R |
|---|---|---|---|
| az útvonalakat megadja a PDF? | csak a listáét | **mindet**, a HTTP-metódussal együtt | **nem**, de a 7. (Angular) feladat elárulja |
| a controller és a service metódusneve eltér | `editCourse` ↔ `updateCourse` | `removeCar` ↔ `deleteCar` | `editEvent` ↔ `updateEvent` |
| a controller más DTO-t kap, mint a service | `StudentDTO` ↔ `SaveStudentDTO` (régi, mapperrel kellett) | | |
| külön szűrt lista | | | `/api/events/upcoming` |

⚠️ **Figyelj**
- **`@RestController`** nélkül minden 404 (a 12.10-i ZH `EventController`-éről hiányzott).
- A `RequestBody` importja: **`org.springframework.web.bind.annotation`**.
- **A szignatúrák nevei a PDF-ből jönnek**, még ha furcsák is.

✅ Swagger: http://localhost:&lt;port&gt;/docs → minden végpont, **a hibás esetek is** (400 / 404 / 409).

---

## 9. Kapcsolatok (5. feladat)

### N–M (K, R, és a gyakorlók)

🟡 **Minta** – a **gazda** entitásba (a PDF szerint melyik controllerbe kéri a végpontokat):
```java
@ManyToMany
@JoinTable(name = "<kapcsolotabla>",
        joinColumns = @JoinColumn(name = "<gazda>_id"),           // en
        inverseJoinColumns = @JoinColumn(name = "<masik>_id"))    // a masik
private Set<<Masik>> <masikok> = new HashSet<>();
```
A másik entitásba **`equals`/`hashCode` csak az `id` alapján** (Alt+Insert, vagy):
```java
@Override
public boolean equals(Object o) {
    return o instanceof <Masik> other && id != null && id.equals(other.getId());
}

@Override
public int hashCode() {
    return <Masik>.class.hashCode();
}
```

🟡 **Minta** – a service-ben (a felvétel):
```java
@Transactional
public void <felvetel>(Long aId, Long bId) {
    A a = getA(aId);                                   // 404
    B b = getB(bId);                                   // 404
    // + a PDF szabalyai (409), az add ELOTT
    if (a.getBs().contains(b)) throw new ConflictException("Már …");
    a.getBs().add(b);                                  // a GAZDA oldalon!
    aRepository.save(a);
}

@Transactional
public void <leadas>(Long aId, Long bId) {
    A a = getA(aId);
    B b = getB(bId);
    if (!a.getBs().remove(b)) throw new NotFoundException("Nincs felvéve …");
    aRepository.save(a);
}

public List<BDTO> <lista>(Long aId) {
    return getA(aId).getBs().stream().sorted(Comparator.comparing(B::getId)).map(BDTO::from).toList();
}
```
Controller: `GET /{aId}/bs` · `PUT /{aId}/bs/{bId}` (204) · `DELETE /{aId}/bs/{bId}` (204).

🔀 **Variációk: a felvétel szabályai**

| A PDF mondata | Kód | ZH |
|---|---|---|
| *„ellenőrizze, hogy mindkettő létezik”* | a két `get…` | K, R |
| *„ha már jelentkezett”* | `if (a.getBs().contains(b))` → 409 | R, K (új) |
| *„ha le van mondva”* | `if (a.getCancelled())` → 409 | R |
| *„ha elérte a capacity-t”* | `if (a.getBs().size() >= a.getCapacity())` → 409 | R |
| archivált elemre ne lehessen | a `getA` `.filter(...)`-je → 404 | K |

🔀 **Variációk: a nem-gazda törlése**

| Az SQL-ben | A kód | ZH |
|---|---|---|
| `ON DELETE CASCADE` van rajta | csak `repository.delete(x)` | R |
| **nincs** cascade | a nem-gazdába `@ManyToMany(mappedBy = "<masikok>") Set<Gazda> gazdak = new HashSet<>();`, és törlés előtt: `x.getGazdak().forEach(g -> g.getMasikok().remove(x));` | K |

⚠️ **A Hibernate csak a gazda oldal változását írja az adatbázisba.** `student.getCourses().add(course)` → semmi, hibaüzenet nélkül.

### 1–N: a gyerekek a szülővel együtt (A)
```java
@OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
@JoinColumn(name = "<szulo>_id", nullable = false)
@OrderBy("id")
private List<<Gyerek>> <gyerekek> = new ArrayList<>();
```
- `cascade = ALL`: a szülő mentése a gyerekeket is menti.
- `orphanRemoval = true`: ami **kikerül a listából**, az az adatbázisból is törlődik.
- **Szerkesztés** (*„a kapott lista a teljes új állapot”*): idegen id → 404 **előbb**; `removeIf` a kimaradtakra; az id-vel érkezőket setterekkel frissíted; az id nélkülieket `add`-dal; végül **`saveAndFlush`**. Teljes kód: `zh_autokereskedes_nullarol/LEPESROL-LEPESRE.md`.
- **Egy gyerek törlése:** `if (!szulo.getGyerekek().removeIf(g -> g.getId().equals(gyerekId))) throw new NotFoundException(...)`.

### 1–N: a gyerek külön (gyakorló: `task`)
```java
@ManyToOne(fetch = FetchType.LAZY, optional = false)
@JoinColumn(name = "<szulo>_id")
private <Szulo> <szulo>;
```
Repository: `findBy<Szulo>IdOrderByIdAsc(Long id)`, új gyerek: `new Gyerek(dto.x(), getSzulo(id))` + `save`.

✅ Swagger: felvétel 204, ugyanaz még egyszer 409, leadás 204, még egyszer 404, **egy felvett elem törlése** 204 (nem 409!).

---

## 10. Dokumentáció és validáció (6. feladat)

🟢 **1:1**

| A PDF | Hova | Mit |
|---|---|---|
| *„leírás a Controller osztályhoz”* | minden controllerre | `@Tag(name = "…", description = "…")` |
| *„… és az összes metódusához”* | minden végpontra | `@Operation(summary = "…")` |
| *„szöveges mező nem menthető üres értékkel”* | `Save…DTO` | `@NotBlank(message = "…")` |
| *„érvényes e-mail-cím”* | `Save…DTO` | `@Email` **+** `@NotBlank` |
| `CHECK (x > 0)` az SQL-ben | `Save…DTO` | `@Positive` |
| `CHECK (x >= 1886)` | | `@Min(1886)` |
| `NOT NULL` szám vagy dátum | | `@NotNull` (a `@NotBlank` csak szövegre!) |
| lista a DTO-ban | | `List<@Valid GyerekDTO>` |
| *(hogy le is fusson)* | controller | **`@Valid @RequestBody`** |

⚠️ **`@Valid` nélkül semmi nem fut le.** Az `@Email` átengedi a `null`-t. Az `ApiResponse` importja: `io.swagger.v3.oas.annotations.responses`.

✅ Üres névvel POST → 400, mezőnkénti hibákkal.

---

## 11. Angular (7. feladat)

🟢 **1:1**

**`app.config.ts`**
```ts
import { ApplicationConfig, provideBrowserGlobalErrorListeners } from '@angular/core';
import { provideRouter } from '@angular/router';
import { provideHttpClient } from '@angular/common/http';

import { routes } from './app.routes';

export const appConfig: ApplicationConfig = {
  providers: [provideBrowserGlobalErrorListeners(), provideRouter(routes), provideHttpClient()],
};
```

**`app.html`** (a generált ~340 sort töröld): 
```html
<app-header />
<main>
  <router-outlet />
</main>
```
**`app.ts`**: `imports: [RouterOutlet, Header]`

**Komponensek:** `ng g c header` · `ng g c <lista>-page` · `ng g c <reszlet>-page` · `ng g s <nev>-api`

🟡 **Minta**

**`app.routes.ts`**
```ts
export const routes: Routes = [
  { path: '<lista>', component: ListaPage },
  { path: '<lista>/:id/<reszlet>', component: ReszletPage },
  { path: '', redirectTo: '<lista>', pathMatch: 'full' },
];
```

**Header**: `imports: [RouterLink]`
```html
<header>
  <span class="title">… – IEKOO6</span>
  <nav><a routerLink="/<lista>">…</a></nav>
</header>
```

**`models.ts`**: interfészek, **a mezőnevek a JSON-éi**.

**Service**
```ts
@Injectable({ providedIn: 'root' })
export class XApi {
  private readonly http = inject(HttpClient);
  private readonly basePath = 'http://localhost:<backend port>/api';

  getList(): Observable<X[]> { return this.http.get<X[]>(`${this.basePath}/<utvonal>`); }
  getDetail(id: number): Observable<Y[]> { return this.http.get<Y[]>(`${this.basePath}/<utvonal>/${id}/<reszlet>`); }
  remove(id: number, yId: number): Observable<void> { return this.http.delete<void>(`${this.basePath}/<utvonal>/${id}/${yId}`); }
}
```

**Lista oldal** (`imports: [RouterLink, DatePipe]`)
```ts
private readonly api = inject(XApi);
protected readonly items = signal<X[] | null>(null);
protected readonly error = signal<string | null>(null);

ngOnInit(): void {
  this.api.getList().subscribe({
    next: (items) => this.items.set(items),
    error: () => this.error.set('Nem sikerült betölteni. Fut a backend?'),
  });
}
```
```html
@if (error()) { <p class="error">{{ error() }}</p> }
@if (items(); as items) {
  <table>
    <thead><tr><th>Azonosító</th><th>Név</th><th></th></tr></thead>
    <tbody>
      @for (item of items; track item.id) {
        <tr>
          <td>{{ item.id }}</td>
          <td>{{ item.name }}</td>
          <td><a [routerLink]="['/<lista>', item.id, '<reszlet>']">Részletek</a></td>
        </tr>
      } @empty {
        <tr><td colspan="3">Nincs adat.</td></tr>
      }
    </tbody>
  </table>
}
```

**Részlet oldal** (azonosító az útvonalból)
```ts
private readonly route = inject(ActivatedRoute);
protected readonly id = Number(this.route.snapshot.paramMap.get('id'));
```
```html
@if (items(); as items) {
  @if (items.length > 0) { <table>…</table> }
  @else { <p>Még senki nem jelentkezett.</p> }
}
```

🔀 **Variációk**

| A PDF | Kód | ZH |
|---|---|---|
| csak lista, Id és Név oszlop | lista oldal | K (régi) |
| *„közelgő rendezvények, oszlopok: …, kezdés időpontja”* | lista + `{{ x.startDate \| date: 'yyyy.MM.dd. HH:mm' }}` | R |
| *„minden sorban hivatkozás a …/:id/… oldalra”* | `[routerLink]` + részlet oldal | R, K (új), A (új) |
| *„ha senki, a táblázat helyett szöveg”* | `@if (length > 0) … @else …` (**nem `@empty`**) | R, K (új), A (új) |
| *„törlés gomb”* | `(click)="remove(x)"` → `api.remove(...).subscribe({ next: () => this.load() })` | A (új) |
| új elem űrlappal | `ReactiveFormsModule`, `FormGroup`, `[formGroup]`, `formControlName`, `(ngSubmit)`, `getRawValue()`, majd `router.navigate` | gyakorló (Gyak11) |
| *„a basePath-ot módosítani kell”* | a backend portja + az útvonal | K, R |

⚠️ **Figyelj**
- **`provideHttpClient()`**: az `ng new` nem teszi bele (`NullInjectorError`).
- **`provideZoneChangeDetection` a kiinduló `app.config`-ban** → fehér oldal (`NG0908`), a build és a teszt közben zöld! Cseréld `provideBrowserGlobalErrorListeners()`-re.
- A signalt **zárójellel** olvasod: `items()`. Az URL-ben **backtick**, nem aposztróf.
- **CORS:** a backend controllerein `@CrossOrigin(origins = "http://localhost:4200")`.
- **Tesztek:** a routert használó komponensek `.spec.ts`-ébe `providers: [provideRouter([])]`, az `app.spec.ts`-ben a Neptun-kódot keresd a régi „Hello” helyett.

✅ http://localhost:4200, F12 → Console tiszta, Network: a kérés a backend portjára megy 200-zal. `ng build`, `ng test --watch=false`.

---

## 12. Bónuszok és ZH1-es részek

### Dockerfile (K régi bónusz)
🟢 **1:1** a `pom.xml` mellé, kipróbálva:
```dockerfile
FROM maven:3-eclipse-temurin-25 AS builder
WORKDIR /build
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q package -DskipTests

FROM eclipse-temurin:25-jre
WORKDIR /app
COPY --from=builder /build/target/*.jar app.jar
EXPOSE <backend port>
ENTRYPOINT ["java", "-jar", "app.jar"]
```
✅ `docker build -t zh-backend .` (a pont a végén kell!). ⚠️ A két `FROM` Java-verziója egyezzen a `pom.xml`-lel.

### Security, jogosultság (Z1)
🟢 **1:1** + `spring-boot-starter-security`:
```java
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http.csrf(csrf -> csrf.disable())
            .cors(Customizer.withDefaults())
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/docs/**", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/<nyilvanos>/**").permitAll()
                .anyRequest().authenticated())
            .httpBasic(Customizer.withDefaults());
        return http.build();
    }

    @Bean
    public UserDetailsManager userDetailsManager() {
        var admin = User.builder().username("admin").password("{noop}password").roles("ADMIN").build();
        return new InMemoryUserDetailsManager(admin);
    }
}
```
| A PDF | Kód |
|---|---|
| *„engedélyezze a global method security-t”* | `@EnableMethodSecurity` |
| *„csak X jogosultsággal hívható”* | `@PreAuthorize("hasRole('X')")` a service metódusán |
| *„csak azokat adja vissza, amihez joga van”* | `@PostFilter("hasRole('ADMIN') or !filterObject.closed()")` |
| *„két implementáció, a ’mock’-ot használja, csak a nevére és az interface-re hivatkozzon”* | `@Service("mock")`, a használat helyén `@Qualifier("mock") Interface x` |
| *„a szövegek a messages bundle-ből”* | `messages.properties` + `messages_hu.properties`, `{kulcs}` és `MessageSource` |

Részletesen: `zh_mindenes/LEPESROL-LEPESRE.md`.

⚠️ `csrf.disable()` nélkül minden POST/PUT/DELETE 403. `{noop}` nélkül hiba. `hasRole('ADMIN')`, nem `'ROLE_ADMIN'`.

---

## 13. Leadás

1. `docker compose stop`
2. `$env:JAVA_HOME = "$HOME\.jdks\temurin-25.0.5"`
3. `.\mvnw.cmd clean package` → **BUILD SUCCESS** (ha nem: a backend 0 pont)
4. A két projektet tartalmazó mappában, törlés nélkül:
   ```powershell
   robocopy . ..\zh2-IEKOO6 /E /XD target node_modules .angular dist .git .idea
   Compress-Archive ..\zh2-IEKOO6\* ..\zh2-IEKOO6.zip
   ```
5. A zipben ott a `zh-backend` (a `docker/init-db.sql`-lel) és a `zh-angular`, a mérete néhány száz KB.

---

## 14. Ha valami nem megy

| Jelenség | Ok |
|---|---|
| a Sync `ProjectUtils` | wrapper: 3.10.2 |
| nem fordul | a Build ablak **első** piros sora |
| `circular reference` | a service önmagát kéri a konstruktorban |
| `Unable to determine Dialect` a buildnél | hiányzik a `dialect` + `allow_jdbc_metadata_access` |
| `Connection refused` | nem fut a Docker, vagy rossz a port |
| minden mező `null` a válaszban | `return null;` a getterben, vagy rossz `RequestBody` import |
| minden cím 404 | hiányzik a `@RestController` |
| 404 helyett 500 | hiányzik az `ApiExceptionHandler` |
| `LazyInitializationException` | hiányzik a `@Transactional` a service-ről |
| `violates foreign key constraint` törléskor | nincs cascade → a kapcsolatokat előbb ki kell venni (9.) |
| a kapcsolat nem mentődik | a nem-gazda oldalhoz adtad hozzá |
| a konténer `Exited` | `docker compose logs`: `already exists` = felesleges `POSTGRES_DB`; Postgres 18 = volume útvonal |
| nincsenek táblák | elírt `docker-entrypoint-initdb.d`, vagy az SQL nem volt ott az első `up`-kor → `down -v` |
| Angular fehér oldal | F12 → Console: `NG0908` (Zone), `NullInjectorError` (`provideHttpClient`) |
| Angular CORS | `@CrossOrigin` |
