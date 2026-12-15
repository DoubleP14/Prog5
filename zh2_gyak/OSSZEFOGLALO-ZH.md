# ZH2 összefoglaló – nulláról, csak az `init-db.sql`-lel

Amit kapsz: **a feladatlap (PDF) és az `init-db.sql`**. Minden mást te írsz.
Tilos: **Lombok, ModelMapper, MapStruct**. Felület: **csak Angular**.

**A gyakorlók, mind a mostani formában** (feladatlap + `init-db.sql` + kipróbált megoldás + leírás):

| Mappa | Mit gyakorol |
|---|---|
| `zh2_rendezvenykezelo` | **a 12.10-i valódi ZH**: N–M, lemondás, kapacitás, közelgők |
| `zh_kurzus_nullarol` | N–M, archiválás, **`CREATE DATABASE` az SQL-ben, nincs cascade** |
| `zh_autokereskedes_nullarol` | **1–N, a lista szinkronizálása** (új / módosult / törölt), törlés gomb az Angularban, Dockerfile |
| `zh_nullarol` | N–M + 1–N, Angular űrlap |
| `zh_jdbc` | ugyanaz JPA helyett `JdbcTemplate`-tel |
| `zh_mindenes` | + az első ZH anyaga: security, `@PreAuthorize`, `@PostFilter`, `@Qualifier`, I18n |

A `zh2_gyak_1` és a `zh2_gyak_2` **régi formátum** (Lombok, mapper), csak a feladatlapok miatt maradtak meg.

**Kérdezd meg a tanártól, milyen segédanyag használható a ZH-n.** Ha semmi, ezt a jegyzetet fejből kell tudnod. A „sablon” részeket akkor is érdemes kívülről tudni.

Tartalom:
1. [A ZH előtt](#1-a-zh-előtt)
2. [A ZH menete, időbeosztással](#2-a-zh-menete)
3. [Amire figyelni kell (csapdák)](#3-csapdák)
4. [Az `init-db.sql` olvasása](#4-az-init-dbsql-olvasása)
4b. [A feladatlap mondatai: mi mire utal](#4b-a-feladatlap-mondatai-mi-mire-utal)
5. [Sablonok, majdnem 1:1](#5-sablonok)
6. [Parancsok](#6-parancsok)
7. [Leadás előtti ellenőrzőlista](#7-leadás-előtt)

---

## 1. A ZH előtt

| Mi | Ellenőrzés |
|---|---|
| Docker Desktop | `docker info` hiba nélkül |
| JDK 25 | `$env:JAVA_HOME = "$HOME\.jdks\temurin-25.0.5"`, majd `java -version` |
| IntelliJ (Ultimate) | Spring Boot varázsló, Angular CLI Server |
| Node + Angular CLI | `node -v`, `npm install -g @angular/cli@21`, majd **új terminál**, `ng version` |

**Az előző napon „melegíts be”:** egy próbaprojektben futtasd le az `mvnw clean package`-et és az `npm install`-t, valamint a `docker pull postgres:17`-et. Így a ZH-n nem kell várni a letöltésekre.

---

## 2. A ZH menete

| # | Lépés | Idő | Ellenőrzés, mielőtt továbbmész |
|---|---|---|---|
| 0 | **A feladatlap végigolvasása**, közben az `init-db.sql` (lásd 4.) | 5 p | tudod, milyen entitások és kapcsolatok vannak |
| 1 | Backend: IntelliJ → *New Project → Spring Boot* | 3 p | **Sync zöld** |
| 1b | **Az Angular indítása a háttérben** (`ng new`), hogy töltsön, amíg a backenden dolgozol | 1 p | |
| 2 | `docker` mappa + `init-db.sql` + `docker-compose.yml` → `up -d` | 5 p | `\dt` → **minden tábla ott van** |
| 3 | `application.yaml` | 3 p | ▶ elindul, a port jó, a `/docs` betölt |
| 4 | Entitások | 15 p | ▶ elindul a `ddl-auto=validate` argumentummal |
| 5 | Repositoryk | 5 p | ▶ elindul |
| 6 | DTO-k (`record` + `from`) | 10 p | Rebuild |
| 7 | Kivételek + service-ek | 20 p | ▶ elindul |
| 8 | Hibakezelő + controllerek | 15 p | **Swagger: minden végpont, a hibás esetek is** |
| 9 | Angular | 20 p | böngésző + F12 Console |
| 10 | (Security, ha kérik) | 15 p | 401 / 403 |
| 11 | Leadás | 5 p | **`mvnw clean package` leállított Dockerrel** |

**Szabály: minden lépés után indítsd el.** A beadott ZH-dban az első indításkor kiderült volna az összes végzetes hiba.

**Ha elakadsz:** ugorj tovább, és a végén térj vissza. A félkész rész is érhet pontot, a nem forduló kód viszont nullát ér.

---

## 3. Csapdák

### Végzetesek: a backend 0 pont, ha valamelyik bennmarad

| Csapda | Hogyan veszed észre | Megoldás |
|---|---|---|
| **nem fordul / nem indul** | ▶ hibával áll le | a Build/Run ablak **első** piros sora |
| **adatbázis nélkül nem buildel** | `Unable to determine Dialect` | `dialect` + `allow_jdbc_metadata_access: false` a yaml-ban |
| **ugyanez JDBC-vel** (`spring-boot-starter-data-jdbc`) | `jdbcDialect ... Failed to obtain JDBC Connection` | `spring.data.jdbc.dialect: postgresql` a yaml-ban (lásd `zh_jdbc/JPA-VS-JDBC.md`) |
| **elgépelt vagy rossz szintre behúzott yaml-kulcs** | a Spring **nem szól**, csak nem működik | Ctrl+Space, gépelés helyett válassz a listából; a `spring`, `springdoc`, `server` mindig a sor elején |
| **a service saját magát kéri a konstruktorban** | `circular reference` | a konstruktorba repository kell |
| **`return null;` a getterben** | minden mező `null` a válaszban | **Alt+Insert → Getter and Setter**, ne Alt+Enter → *Create method* |

### Környezet

| Csapda | Megoldás |
|---|---|
| a Sync `ProjectUtils` hibát ír | `.mvn/wrapper/maven-wrapper.properties`: 3.10.3 → **3.10.2** (2 helyen) |
| a 8080 foglalt a gépeden | `server.port: 8081` |
| a terminál Java 17-tel fordít | `$env:JAVA_HOME = "$HOME\.jdks\temurin-25.0.5"` |
| a **Type: Gradle** van kijelölve a varázslóban | **Maven** kell |
| ugyanaz a compose `name` két projektben | a Docker lecseréli a másik konténerét. **Minden projektnek saját név kell** |

### Docker

| Csapda | Megoldás |
|---|---|
| a projektnév nagybetűs | **csak kisbetű** + a Neptun-kód (anélkül 0 pont) |
| nincs `CREATE DATABASE` az SQL-ben | `POSTGRES_DB` a compose-ba |
| `docker-entrypoint-initdb.d` elírva | nincs hibaüzenet, csak nincsenek táblák |
| a compose a `docker` mappában van | a `./docker/init-db.sql` a `pom.xml` mellől számít |
| az `init-db.sql` nem létezett az első `up`-kor | a Docker egy **mappát** csinált belőle → töröld, másold be, `down -v`, `up -d` |
| az SQL csak üres kötetnél fut le | módosítás után `down -v` |
| `postgres:18` | a volume `/var/lib/postgresql` (a 17-nél `/var/lib/postgresql/data`) |

### Backend

| Csapda | Megoldás |
|---|---|
| a repository `class` | **`interface ... extends JpaRepository<X, Long>`** |
| `@RestController` hiányzik | minden cím 404 |
| `@Valid` hiányzik | a validáció nem fut le |
| a `NOT NULL` boolean nincs beállítva | `private Boolean closed = false;`, és a service-ben is, ha a feladat kéri |
| „ne törölje, csak…” | `setX(true)` + `save`, nincs `delete` |
| UNIQUE e-mail | mentés előtt `findByEmail` + kivétel; módosításnál a saját címét megtarthatja |
| update/törlés előtt létezés | `getX(id)` + `orElseThrow` |
| kapcsolatnál több feltétel | sorrend: létezik-e mindkettő (404) → tiltások (409) → `add` |
| `jakarta.transaction.Transactional` | **`org.springframework.transaction.annotation.Transactional`** kell |
| `javax.persistence` | **`jakarta.persistence`** |

### Angular

| Csapda | Megoldás |
|---|---|
| fehér oldal, `NG0908` | `provideZoneChangeDetection` → `provideBrowserGlobalErrorListeners()` |
| `NullInjectorError: HttpClient` | `provideHttpClient()` az `app.config.ts`-be (**az `ng new` nem teszi bele**) |
| a fejléc nem látszik | `<app-header />` az `app.html`-be, `Header` az `imports`-ba |
| az `ng new` generált tartalma | az `app.html` ~340 sorát töröld ki |
| `Cannot find module './models'` | a fájlnév és az import egyezzen (Alt+Enter → *Add import*) |
| `CORS` | `@CrossOrigin(origins = "http://localhost:4200")` a controllerre |
| `ERR_CONNECTION_REFUSED` | nem fut a backend, vagy rossz a port a service-ben |
| a signal üresnek látszik | olvasás **zárójellel:** `projects()` |
| az URL-ben `${...}` marad | backtick kell (AltGr+7), nem aposztróf |

### Security (ha kérik)

| Csapda | Megoldás |
|---|---|
| a függőség felvétele után minden 401 | `SecurityConfig` a `permitAll` szabályokkal |
| POST/PUT/DELETE 403 belépve is | `csrf.disable()` |
| `PasswordEncoder mapped for the id "null"` | `{noop}password` |
| a `@PreAuthorize` nem csinál semmit | `@EnableMethodSecurity` |
| `hasRole('ROLE_ADMIN')` | elég `hasRole('ADMIN')` |
| `found 2` bean | `@Qualifier("név")` = a `@Service("név")` |

---

## 4. Az `init-db.sql` olvasása

**Öt kérdés:**
1. Van `CREATE DATABASE`? Ha nincs → `POSTGRES_DB`.
2. Milyen típusúak az oszlopok?
3. Hol van `NOT NULL` alapérték nélkül, `CHECK`, `UNIQUE`?
4. Melyik tábla csak kapcsolótábla? Van rajta `ON DELETE CASCADE`?
5. Mit mutat a mintaadat? → ezek a teszteseteid.

| SQL | Java |
|---|---|
| `BIGSERIAL PRIMARY KEY` | `@Id @GeneratedValue(strategy = GenerationType.IDENTITY) Long id` |
| `VARCHAR(n) NOT NULL` | `String`, a DTO-ban `@NotBlank` |
| `INTEGER` / `BOOLEAN` | `Integer` / `Boolean` |
| `TIMESTAMP` | `LocalDateTime` |
| `DATE` | `LocalDate` |
| `start_date` | `startDate` (magától átalakul) |
| `CHECK (x > 0)` | `@Positive` |
| `UNIQUE` | kézi ellenőrzés + `ConflictException` |
| tábla csak két idegen kulccsal | `@ManyToMany` + `@JoinTable` |
| idegen kulcs egy rendes táblában (`task.project_id`) | `@ManyToOne` + `@JoinColumn` a „sok” oldalon |
| `ON DELETE CASCADE` | annak a törlésénél nem kell kézzel kivenni a kapcsolatokat |
| nincs cascade | törlés előtt ki kell venni a kapcsolatokat (vagy a feladat eleve nem enged törölni) |

### Döntési lista: a PDF és az SQL együtt

Kiinduló kód nélkül **minden döntés a két fájlból jön**. Mielőtt kódot írsz, válaszold meg ezeket:

| # | Kérdés | Honnan | Hogyan döntesz | Példa (kurzus / rendezvény) |
|---|---|---|---|---|
| 1 | Kell-e `POSTGRES_DB`? | **SQL** | van `CREATE DATABASE` → **nem**; nincs → **igen** | kurzus: nem · rendezvény: igen |
| 2 | Mi az adatbázis neve a yaml-ba? | **SQL** vagy **PDF** | a `CREATE DATABASE` neve, vagy amit a PDF a compose-hoz megad | `course_db` · `event_db` |
| 3 | Milyen típus az `id`? | **SQL** | `BIGSERIAL` → `Long`; `SERIAL` → `Long` is működik, de a `validate` próba hibát ad | `SERIAL` · `BIGSERIAL` |
| 4 | N–M vagy 1–N? | **SQL** | külön tábla csak két idegen kulccsal → **N–M**; idegen kulcs a gyerek táblában → **1–N** | N–M · N–M |
| 5 | **Melyik a gazda** (hova a `@JoinTable`)? | **PDF** | melyik **controllerbe és service-be** kéri a kapcsolat végpontjait | *„a CourseController-be … CourseService-be”* → `Course` · *„az EventController-be … EventService-be”* → `Event` |
| 6 | A `@JoinTable` nevei | **SQL** | a kapcsolótábla neve; `joinColumns` = a gazda oszlopa, `inverseJoinColumns` = a másiké | `course_student`, `course_id`, `student_id` |
| 7 | Van-e `ON DELETE CASCADE` a kapcsolótáblán? | **SQL** | a nem-gazda oldal oszlopán | kurzus: nincs · rendezvény: van (`participant_id`) |
| 8 | Kéri-e a PDF a **nem-gazda** oldal törlését? | **PDF** | a service felsorolásában van-e `delete…` | `deleteStudent` · `deleteParticipant` |
| 9 | **Kell-e `mappedBy`?** | **7 + 8** | törlést kér **és nincs** cascade → **kell** (törlés előtt `x.getGazdak().forEach(g -> g.getXek().remove(x))`); különben nem | kurzus: **kell** · rendezvény: nem |
| 10 | „Ne törölje, csak…” | **PDF** | melyik flag lesz `true` | `archived` · `cancelled` |
| 11 | Van alapérték nélküli `NOT NULL` boolean? | **SQL** + **PDF** | `= false` az entitásban **és** a create-ben | mindkettő |
| 12 | Milyen külön lekérdezések kellenek? | **PDF** (2. feladat) | metódusnév: `findBy…` | `findByArchivedFalse…` · `findByCancelledFalseAndStartDateAfter…` |
| 13 | Milyen szabályok vannak a kapcsolaton? | **PDF** (5. feladat) | 404-ek (létezik-e), aztán 409-ek (már fel van véve, betelt…) | 1 szabály · 3 szabály |
| 14 | Mik a pontos útvonalak? | **PDF** (4., 5. **és 7.** feladat) | az Angular rész gyakran megadja a backend útvonalát is | `/api/events/upcoming` |
| 15 | Melyik port? | **PDF** | compose: külső port; backend: amit az Angular service vár | 5435 / 8082 · 5436 / 8081 |

**A Hibernate csak a gazda oldal változásait írja az adatbázisba:** `course.getStudents().add(student)` → INSERT ✅, `student.getCourses().add(course)` → semmi ❌, hibaüzenet nélkül.

---

## 4b. A feladatlap mondatai: mi mire utal

A három ZH2-es feladatlap (kurzus, autókereskedés, rendezvénykezelő) szinte ugyanazokkal a mondatokkal dolgozik. Ha egy ilyen mondatot látsz, ez a teendő.

### Általános szabályok (a bevezetőben)

| A feladatlap mondata | Mit jelent | Mit csinálsz |
|---|---|---|
| *„csak akkor kerül kiértékelésre, ha a kód lefordul (mvn clean package)”* | **ha nem fordul, a backend 0 pont** | minden lépés után ▶; a végén `mvnw clean package` **leállított Dockerrel**; `dialect` + `allow_jdbc_metadata_access` |
| *„a dependency injection során, ahol lehetséges, az interface-re hivatkozzon”* | a mező típusa interface legyen | repository: `interface`; két megvalósításnál `@Qualifier("név")`; az implementációt ne importáld |
| *„nem használható Lombok”* | getter, setter, konstruktor kézzel | Alt+Insert; a DTO legyen `record` |
| *„mindenképp mapping szolgáltatással (modelMapper vagy mapstruct)”* | **csak ha a feladatlap ezt írja!** | ilyenkor ModelMapper; különben a kézi `from()` |
| *„JDBC vagy JPA … a választott technológiát következetesen használja”* | ne keverd | mindenhol Spring Data JPA |
| *„felhasználói felületként kizárólag Angular”* | se Thymeleaf, se Vaadin | |
| *„a zip elnevezése: zh2-<NEPTUN-KÓD>”* | | `zh2-IEKOO6.zip` |
| *„töröld a target és a node_modules mappát”* | a méret miatt | `robocopy … /XD` (7. pont) |

### 1. Docker

| A feladatlap mondata | Mit csinálsz |
|---|---|
| *„a compose projekt nevét módosítsa, hogy tartalmazza a Neptun-kódját. Ennek hiányában … nem ér pontot”* | `name: …-iekoo6`, **kisbetűvel** |
| *„adatbázis neve: …”* | `POSTGRES_DB` |
| *„felhasználó neve”, „jelszó”* | `POSTGRES_USER`, `POSTGRES_PASSWORD` |
| *„külső port X, belső port 5432”* | `"X:5432"`, külső:belső |
| *„nevesített volume-ban (pgdata) … megmaradjanak”* | `pgdata:/var/lib/postgresql/data` **és** a legalsó `volumes: pgdata:` |
| *„az application.yaml-ban állítsa be a kapcsolódási adatokat”* | ugyanaz a port, adatbázis, felhasználó, jelszó |
| *„ha más portot kell használnia, kommentben írja mellé az elvártat”* | `- "5440:5432"   # elvart: "5436:5432"` |
| *„az init-db.sql-t nem kell módosítania”* | csak másold be a `docker` mappába |

### 2. Repository

| A feladatlap mondata | Mit csinálsz |
|---|---|
| *„összes listázása, egy lekérdezése id alapján, mentés, törlés”* | ezt mind adja a `JpaRepository`, **nem kell megírni** |
| *„… törlésekor a rekord ne törlődjön, hanem a … flag állítódjon true-ra”* | a service-ben `setX(true)` + `save`; **a repositoryba nem kell törlés** |
| *„listázza azokat, amelyek nincsenek lemondva / archiválva”* | `findBy<Flag>False…` |
| *„… a paraméterként kapott időpontnál későbbi”* | `…<Datum>After(LocalDateTime x)` |
| *„… szerint növekvő sorrendben”* | `…OrderBy<Mezo>Asc` |
| *„keressen meg egyet e-mail-cím alapján”* | `Optional<X> findByEmail(String email)` |

### 3. Service

| A feladatlap mondata | Mit csinálsz |
|---|---|
| a metódusok felsorolása (`public List<XDTO> listAll…()`) | **pontosan ezek a nevek és típusok**, ne találj ki újat |
| *„az oszlopon NOT NULL megkötés van, új mentésekor adjon meg default értékként false-t”* | `x.setCancelled(false)` a create-ben (+ `= false` az entitásban) |
| *„a hívás pillanatánál későbbi”* | `LocalDateTime.now()` (dátumnál `LocalDate.now()`) a service-ben |
| *„meglévő módosításakor és törlésekor ellenőrizze, hogy létezik-e. Ha nem, dobjon kivételt”* | `getX(id)` + `orElseThrow(NotFoundException)` → 404 |
| *„az e-mail-cím egyedi. Létrehozáskor ellenőrizze …, ha igen, dobjon kivételt”* | `findByEmail(...).isPresent()` → `ConflictException` → 409 |
| *„a service nem fogadhat és nem adhat vissza entitást, csak DTO-t”* | minden publikus metódus DTO-t kap és ad |
| *„kezelje a járműveket is: törlés, új, módosult”* (autókereskedés) | a kapott lista szinkronizálása: ami nincs benne → törlés, id nélküli → új, id-s → módosítás |

### 4. Controller

| A feladatlap mondata | Mit csinálsz |
|---|---|
| *„az útvonalakat a REST elvei alapján kell megadnia, a HTTP metódussal együtt”* | GET / POST (201) / PUT / DELETE (204), főnév többes számban, ige nélkül |
| *„minden útvonal a /api előtag alatt”* | `@RequestMapping("/api/<tobbesszam>")` |
| a táblázatban üres útvonal | itt **te döntesz**; a 7. pontban gyakran ott a válasz |
| a controller és a service metódusneve eltér (`editX` ↔ `updateX`) | szándékos, mindkettőt úgy írd, ahogy a lap kéri |
| a controller más DTO-t kap, mint a service (kurzusos ZH: `StudentDTO` ↔ `SaveStudentDTO`) | át kell alakítani; ha mapper kötelező, mapperrel |

### 5. Kapcsolat

| A feladatlap mondata | Mit csinálsz |
|---|---|
| *„több-több kapcsolat … a kapcsolótábla tárolja”* | `@ManyToMany` + `@JoinTable` a „gazda” entitásba |
| *„az útvonalak adottak, de a metódust REST elvek alapján kell beállítani”* | lista: GET, felvétel: PUT (vagy POST), kivétel: DELETE, mind 204 |
| *„jelentkezéskor és lejelentkezéskor ellenőrizze, hogy mindkettő létezik”* | két `getX` az elején → 404 |
| *„kivételt kell dobni, ha … le van mondva / már jelentkezett / elérte a kapacitást”* | három `if` + `ConflictException` → 409, **az `add` előtt** |

### 6. Dokumentáció, validáció, hibakezelés

| A feladatlap mondata | Mit csinálsz |
|---|---|
| *„a projektben megtalálható a szükséges OpenAPI függőség”* | nulláról: Initializrnél a *SpringDoc OpenAPI*-t pipáld be |
| *„rövid leírás a Controller osztályhoz”* | `@Tag(name, description)` minden controllerre |
| *„… és azok összes metódusához”* | `@Operation(summary = ...)` **minden** végpontra |
| *„szöveges mező nem menthető üres értékkel”* | `@NotBlank` a `Save...DTO`-ban + `@Valid` a controllerben |
| *„az e-mail-cím érvényes legyen”* | `@Email` (+ `@NotBlank`, mert az `@Email` átengedi a `null`-t) |
| *„hibakezelés”* (csak a címben, részletek nélkül) | `ApiExceptionHandler`: 404 / 409 / 400 |

### 7. Angular

| A feladatlap mondata | Mit csinálsz |
|---|---|
| *„a service elő van készítve, de a basePath értékét módosítani kell”* | a port egyezzen a `server.port`-tal, az útvonalak a backendével |
| *„header komponens, ami tartalmazza a Neptun-kódját”* | `ng g c header`, és **az `app.html`-be is betenni** |
| *„hivatkozás a … listájára”, „javasolt a RouterLink”* | `<a routerLink="/...">`, `RouterLink` az `imports`-ba |
| *„a /api/… endpointot hívja”* | **ez megadja a backend útvonalát is!** |
| *„oszlopok: azonosító, megnevezés, …”* | pontosan ezek a fejlécek, ebben a sorrendben |
| *„kezdés időpontja”* | `| date: 'yyyy.MM.dd. HH:mm'`, `DatePipe` |
| *„minden sorban gomb vagy hivatkozás, ami a … oldalra navigál (útvonal: /x/:id/y)”* | route `x/:id/y` + `[routerLink]="['/x', item.id, 'y']"` |
| *„az oldal az útvonalból olvassa ki az azonosítót”* | `ActivatedRoute` → `paramMap.get('id')` |
| *„ha még senki…, a táblázat helyett jelenjen meg egy szöveg”* | `@if (lista.length > 0) {…} @else {…}`, **nem** `@empty` |
| *„ha a backend és az Angular eltérő porton fut, CORS hiba … a backend oldalon oldja meg”* | `@CrossOrigin(origins = "http://localhost:4200")` |
| *„Angular telepítés: npm install -g @angular/cli@21”* | ha nincs fent, ezzel kezdd |

### Ha ZH1-es rész is jön (pót)

| A feladatlap mondata | Mit csinálsz |
|---|---|
| *„engedélyezze a global method security-t”* | `@EnableMethodSecurity` |
| *„csak X jogosultsággal hívható”* | `@PreAuthorize("hasRole('X')")` a service metódusán |
| *„csak azokat adja vissza, amihez joga van”* | `@PostFilter("...filterObject...")` |
| *„két implementáció, ’db’ és ’mock’, az utóbbit használja … nem hivatkozhat az implementációra, csak a nevére és az interface-re”* | `@Qualifier("mock") Interface x`, az implementáció ne legyen az importok között |
| *„a szövegeket I18n segítségével a messages resource bundle-ből”* | `messages.properties` + `messages_hu.properties`, `{kulcs}` / `MessageSource` |

---

## 5. Sablonok

A `<...>` részeket cseréld. A teljes, működő példák: `zh_nullarol/megoldas` és `zh2_rendezvenykezelo`.

**1–N kapcsolat, ahol a gyerekeket a szülővel együtt mentjük** (pl. kereskedés + járművek): `@OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)` + `@JoinColumn(name = "<szulo>_id", nullable = false)` a szülőben, a DTO-ban `List<@Valid GyerekDTO>`, mentés `saveAndFlush`-sal. Részletesen: `zh_autokereskedes_nullarol/LEPESROL-LEPESRE.md`.

### 5.0 A projekt létrehozása (IntelliJ → *New Project → Spring Boot*)

| Mező | Érték |
|---|---|
| Name | `zh-backend` |
| Location | egy **új, üres** mappa |
| Create Git repository | **ne** legyen bepipálva |
| Language | Java |
| **Type** | **Maven** (az alapértelmezés néha Gradle!) |
| Group | `hu.mik.pte.prog5` |
| Artifact | pl. `zh` (ebből lesz a főosztály neve: `ZhApplication`) |
| Package name | pl. `hu.mik.pte.prog5.zh` |
| JDK / Java | **25** |
| Packaging | **Jar** |
| Configuration | **YAML** |

**Next → Spring Boot: 4.2.0** (ne SNAPSHOT), és ez az **5 függőség**:

| Keresd így | Mire kell |
|---|---|
| **Spring Web** | REST végpontok |
| **Spring Data JPA** | adatbázis (JDBC-vel: *Spring Data JDBC* vagy *JDBC API*) |
| **Validation** | `@NotBlank`, `@Email`, `@Valid` |
| **PostgreSQL Driver** | kapcsolat a Postgreshez |
| **SpringDoc OpenAPI** | Swagger, `@Tag`, `@Operation` |
| (*Spring Security*) | csak ha a feladat bejelentkezést kér |

**Lombok: NEM.** Create után várd meg a Syncet, és ha `ProjectUtils` hibát ír, a `.mvn/wrapper/maven-wrapper.properties`-ben 3.10.3 → 3.10.2.

### 5.1 `docker-compose.yml` (a `pom.xml` mellé)
```yaml
name: <projekt>-iekoo6

services:
  postgres:
    image: postgres:17
    environment:
      POSTGRES_DB: <adatbazis>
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

### 5.2 `application.yaml`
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
  port: 8081
```

### 5.3 Entitás
```java
@Entity
public class <Osztaly> {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private Boolean closed = false;

    // N-M (a "gazda" oldalon)
    @ManyToMany
    @JoinTable(name = "<kapcsolotabla>",
            joinColumns = @JoinColumn(name = "<sajat>_id"),
            inverseJoinColumns = @JoinColumn(name = "<masik>_id"))
    private Set<<Masik>> <masikok> = new HashSet<>();

    // 1-N (a "sok" oldalon)
    // @ManyToOne(fetch = FetchType.LAZY, optional = false)
    // @JoinColumn(name = "<szulo>_id")
    // private <Szulo> <szulo>;

    protected <Osztaly>() {
    }

    // Alt+Insert: Constructor (id NELKUL), Getter (mind), Setter (id NELKUL)
    // A kapcsolatban "keresett" oldalra: Alt+Insert -> equals() and hashCode(), CSAK az id
}
```

### 5.4 Repository
```java
public interface <Osztaly>Repository extends JpaRepository<<Osztaly>, Long> {

    List<<Osztaly>> findByClosedFalseAndDeadlineAfterOrderByDeadlineAsc(LocalDate date);

    Optional<<Osztaly>> findByEmail(String email);

    List<<Gyerek>> findBy<Szulo>IdOrderByIdAsc(Long id);
}
```
Névrészek: `ClosedFalse` · `XAfter` / `XBefore` · `XContainingIgnoreCase` · `And` / `Or` · `OrderByXAsc` / `Desc`. **A mezőnév, nem az oszlopnév.**

### 5.5 DTO-k
```java
public record <Osztaly>DTO(Long id, String name, Boolean closed) {
    public static <Osztaly>DTO from(<Osztaly> x) {
        return new <Osztaly>DTO(x.getId(), x.getName(), x.getClosed());
    }
}

public record Save<Osztaly>DTO(
        @NotBlank(message = "A név nem lehet üres.") @Size(max = 255) String name,
        @NotNull @Positive Integer capacity,
        @NotBlank @Email String email) {
}
```
A bejövőben nincs `id`, és nincs benne, amit a szerver állít (pl. `closed`). A record mezői: `dto.name()`.

### 5.6 Kivételek (kettő, csak a név más)
```java
public class NotFoundException extends RuntimeException {
    public NotFoundException(String message) {
        super(message);
    }
}
```
`NotFoundException` → 404 (nincs ilyen) · `ConflictException` → 409 (van, de most nem lehet).

### 5.7 Service
```java
@Service
@Transactional(readOnly = true)
public class <Osztaly>Service {

    private final <Osztaly>Repository repository;

    public <Osztaly>Service(<Osztaly>Repository repository) {   // Alt+Insert -> Constructor
        this.repository = repository;
    }

    public List<<Osztaly>DTO> listAll() {
        return repository.findAll(Sort.by("id")).stream().map(<Osztaly>DTO::from).toList();
    }

    public <Osztaly>DTO load(Long id) {
        return <Osztaly>DTO.from(get(id));
    }

    @Transactional
    public <Osztaly>DTO create(Save<Osztaly>DTO dto) {
        <Osztaly> x = new <Osztaly>(dto.name());
        x.setClosed(false);
        return <Osztaly>DTO.from(repository.save(x));
    }

    @Transactional
    public <Osztaly>DTO update(Long id, Save<Osztaly>DTO dto) {
        <Osztaly> x = get(id);
        x.setName(dto.name());
        return <Osztaly>DTO.from(repository.save(x));
    }

    @Transactional
    public void close(Long id) {              // "ne torolje, csak..."
        <Osztaly> x = get(id);
        x.setClosed(true);
        repository.save(x);
    }

    private <Osztaly> get(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Nem létező ...: " + id));
    }
}
```

**Jelentkezés (N–M):**
```java
@Transactional
public void join(Long aId, Long bId) {
    A a = getA(aId);                                                          // 404
    B b = getB(bId);                                                          // 404
    if (a.getClosed()) throw new ConflictException("...");                   // 409
    if (a.getBs().contains(b)) throw new ConflictException("...");           // 409
    if (a.getBs().size() >= a.getCapacity()) throw new ConflictException("...");  // 409
    a.getBs().add(b);
    aRepository.save(a);
}
```

### 5.8 Hibakezelő (szinte mindig ugyanez)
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

### 5.9 Controller
```java
@RestController
@RequestMapping("/api/<tobbesszam>")
@CrossOrigin(origins = "http://localhost:4200")
@Tag(name = "...", description = "...")
public class <Osztaly>Controller {

    private final <Osztaly>Service service;

    public <Osztaly>Controller(<Osztaly>Service service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Összes")
    public List<<Osztaly>DTO> listAll() { return service.listAll(); }

    @GetMapping("/{id}")
    @Operation(summary = "Egy")
    public <Osztaly>DTO load(@PathVariable Long id) { return service.load(id); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Új")
    public <Osztaly>DTO create(@Valid @RequestBody Save<Osztaly>DTO dto) { return service.create(dto); }

    @PutMapping("/{id}")
    @Operation(summary = "Módosítás")
    public <Osztaly>DTO edit(@PathVariable Long id, @Valid @RequestBody Save<Osztaly>DTO dto) { return service.update(id, dto); }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Törlés / lezárás")
    public void delete(@PathVariable Long id) { service.close(id); }
}
```

| Művelet | Annotáció | Válasz |
|---|---|---|
| lista / egy | `@GetMapping` / `@GetMapping("/{id}")` | 200 |
| új | `@PostMapping` + `CREATED` | 201 |
| módosítás | `@PutMapping("/{id}")` | 200 |
| törlés, lemondás | `@DeleteMapping("/{id}")` + `NO_CONTENT` | 204 |
| kapcsolat listája | `@GetMapping("/{aId}/bs")` | 200 |
| jelentkezés / lejelentkezés | `@PutMapping` / `@DeleteMapping("/{aId}/bs/{bId}")` | 204 |
| gyerek felvétele (1–N) | `@PostMapping("/{aId}/bs")` | 201 |

**A feladatlap 7. pontjában (Angular) sokszor ott vannak a pontos útvonalak** (pl. `/api/events/upcoming`). Olvasd el, mielőtt a controllert írod.

### 5.10 Security (ha kérik)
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
A service-en: `@PreAuthorize("hasRole('ADMIN')")`, `@PreAuthorize("hasAnyRole('A', 'B')")`, `@PostFilter("hasRole('ADMIN') or !filterObject.closed()")`.
Két megvalósítás: `@Service("mock")`, és a használat helyén `@Qualifier("mock") <Interface> x`.

### 5.11 Angular

**`app.config.ts`**
```ts
export const appConfig: ApplicationConfig = {
  providers: [provideBrowserGlobalErrorListeners(), provideRouter(routes), provideHttpClient()],
};
```

**`app.routes.ts`**
```ts
export const routes: Routes = [
  { path: '<lista>', component: ListPage },
  { path: '<lista>/:id/<reszlet>', component: DetailPage },
  { path: '', redirectTo: '<lista>', pathMatch: 'full' },
];
```

**`app.html`** → `<app-header />` + `<main><router-outlet /></main>`, az `app.ts` `imports`-ában: `RouterOutlet, Header`.

**Service**
```ts
@Injectable({ providedIn: 'root' })
export class Api {
  private readonly http = inject(HttpClient);
  private readonly basePath = 'http://localhost:8081/api';

  getList(): Observable<X[]> { return this.http.get<X[]>(`${this.basePath}/<utvonal>`); }
  getDetail(id: number): Observable<Y[]> { return this.http.get<Y[]>(`${this.basePath}/<utvonal>/${id}/<reszlet>`); }
}
```

**Lista komponens**
```ts
private readonly api = inject(Api);
protected readonly items = signal<X[] | null>(null);
protected readonly error = signal<string | null>(null);

ngOnInit(): void {
  this.api.getList().subscribe({
    next: (items) => this.items.set(items),
    error: () => this.error.set('Nem sikerült betölteni.'),
  });
}
```
```html
@if (items(); as items) {
  <table>
    <tbody>
      @for (item of items; track item.id) {
        <tr>
          <td>{{ item.name }}</td>
          <td>{{ item.date | date: 'yyyy.MM.dd. HH:mm' }}</td>
          <td><a [routerLink]="['/<lista>', item.id, '<reszlet>']">Részletek</a></td>
        </tr>
      }
    </tbody>
  </table>
}
```
`imports: [DatePipe, RouterLink]`

**Azonosító az útvonalból:** `Number(inject(ActivatedRoute).snapshot.paramMap.get('id'))`

**„Táblázat helyett szöveg, ha üres”:** `@if (items.length > 0) { <table>… } @else { <p>…</p> }`

**Űrlap** (Gyak11): `ReactiveFormsModule`, `FormGroup` + `FormControl('', { nonNullable: true, validators: [Validators.required] })`, `[formGroup]` + `formControlName` + `(ngSubmit)`, `getRawValue()`.

**Tesztek:** a routert használó komponensek `.spec.ts`-ébe `providers: [provideRouter([])]`, az `app.spec.ts`-ben a régi „Hello” helyett a Neptun-kódot keresd.

### 5.12 Bónusz: Dockerfile (ha kérik)
A `pom.xml` mellé, kiterjesztés nélkül. Java 25-tel kipróbálva (`zh_autokereskedes_nullarol`):
```dockerfile
# 1. lepes: forditas, ebbol jon letre a jar ("builder")
FROM maven:3-eclipse-temurin-25 AS builder
WORKDIR /build
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q package -DskipTests

# 2. lepes: csak a JRE + a kesz jar
FROM eclipse-temurin:25-jre
WORKDIR /app
COPY --from=builder /build/target/*.jar app.jar
EXPOSE <server.port>
ENTRYPOINT ["java", "-jar", "app.jar"]
```
- **A két `FROM` sorban a Java verzió egyezzen a `pom.xml`-lel** (`<java.version>25`).
- Ellenőrzés a `pom.xml` mappájában: `docker build -t zh-backend .` (a pont a végén kell).
- Futtatás: `docker run --rm -p <port>:<port> -e SPRING_DATASOURCE_URL=jdbc:postgresql://host.docker.internal:<db port>/<db> zh-backend`. A konténerben a `localhost` maga a konténer, ezért kell a `host.docker.internal`.
- Az első build 1–2 percig tart, mert letölti a két alap image-et.

---

## 6. Parancsok

### Docker (a `pom.xml` mappájában)
```powershell
docker compose up -d
docker compose ps
docker compose logs
docker compose exec postgres psql -U <felhasznalo> -d <adatbazis> -c "\dt"
docker compose stop
docker compose start
docker compose down -v          # a kötet is törlődik, az SQL újra lefut
```

### Backend
```powershell
$env:JAVA_HOME = "$HOME\.jdks\temurin-25.0.5"
.\mvnw.cmd clean package        # ez a pontozás feltétele
.\mvnw.cmd spring-boot:run
```
IntelliJ: indítási argumentum az elírt mezőnevek ellen: `--spring.jpa.hibernate.ddl-auto=validate`
Próba: `curl.exe -u admin:password http://localhost:8081/api/...`

### Angular
```powershell
npm install -g @angular/cli@21      # egyszer, utána új terminál
ng new zh-angular --style=css --ssr=false --skip-git
ng g c <nev>                        # komponens
ng g s <nev>                        # service
ng serve
ng test --watch=false
ng build
npm install                          # ha node_modules nélkül kapod vissza
```
Ha a PowerShell nem engedi az `ng`-t: `npx ng ...`

### Címek
| | |
|---|---|
| Swagger | http://localhost:8081/docs |
| API | http://localhost:8081/api/... |
| Angular | http://localhost:4200 |

---

## 7. Leadás előtt

- [ ] A compose projektneve kisbetűs, benne a Neptun-kód
- [ ] `\dt` → minden tábla megvan
- [ ] A Swaggerben minden végpont, a hibás esetek is (400 / 404 / 409)
- [ ] Minden controlleren `@RestController`, `@Tag`, minden metóduson `@Operation`, minden `@RequestBody` előtt `@Valid`
- [ ] Angular: fejléc Neptun-kóddal, lista, részletek, üres eset, F12 Console tiszta
- [ ] **`docker compose stop`, utána `.\mvnw.cmd clean package` → BUILD SUCCESS**
- [ ] Csomagolás (törlés nélkül, a két projektet tartalmazó mappában):
  ```powershell
  robocopy . ..\zh2-IEKOO6 /E /XD target node_modules .angular dist .git .idea
  Compress-Archive ..\zh2-IEKOO6\* ..\zh2-IEKOO6.zip
  ```
- [ ] A zipben ott a `zh-backend` (a `docker/init-db.sql`-lel) és a `zh-angular`, a mérete néhány száz KB
