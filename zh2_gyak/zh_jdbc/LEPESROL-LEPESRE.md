# ZH nulláról, JDBC-vel – lépésről lépésre

Ugyanaz a feladat (`FELADAT.md` + `init-db.sql`), mint a `zh_nullarol`-ban, csak **JPA helyett `JdbcTemplate`-tel** (Gyak8). A kész kód a `megoldas` mappában van, a JPA-s változattal való összevetés a [JPA-VS-JDBC.md](JPA-VS-JDBC.md)-ben.

**Ami ugyanaz, mint JPA-val:** Docker, DTO-k (csak a `from()` más), kivételek, controllerek, hibakezelő, Angular. Ezekhez a `zh_nullarol/LEPESROL-LEPESRE.md` a leírás, itt csak hivatkozom rájuk.

**Kipróbálva:** a projekt végigépítve, a `mvn clean package` adatbázis nélkül sikeres, minden végpont és az Angular működik.

## A sorrend

| # | Lépés | Idő | Ellenőrzés |
|---|---|---|---|
| 1 | Backend projekt (Initializr) | 3 p | Sync zöld |
| 2 | Docker, `init-db.sql` | 5 p | `\dt` → 4 tábla |
| 3 | `application.yaml` | 3 p | ▶ elindul, **és adatbázis nélkül is buildel** |
| 4 | Modellek (`record`) | 3 p | Rebuild |
| 5 | Repositoryk: interface + JDBC-s osztály | 30 p | ▶ elindul (**az SQL-t ez még nem ellenőrzi!**) |
| 6 | DTO-k | 5 p | Rebuild |
| 7 | Kivételek, service-ek | 20 p | ▶ elindul |
| 8 | Hibakezelő, controllerek | 15 p | **Swagger: minden végpont**, itt derülnek ki az SQL-hibák |
| 9 | Angular | 20 p | böngésző |
| 10 | Leadás | 5 p | `mvnw clean package` leállított Dockerrel |

**Fontos különbség a JPA-hoz képest:** JPA-nál az elírt mezőnév már indításkor kiderül. **JDBC-nél az SQL csak futáskor fut le**, az elírt oszlopnév csak akkor ad hibát, amikor a végpontot meghívod. Ezért a 8. lépésben **minden végpontot próbálj ki a Swaggerben.**

---

## 1. Backend projekt

IntelliJ → *New Project → Spring Boot*, ugyanazok a beállítások, mint a JPA-snál (Maven, Java 25, YAML, `hu.mik.pte.prog5.volunteer`).

**Függőségek (5 db):**

| Keresd így | Mire |
|---|---|
| Spring Web | REST |
| **Spring Data JDBC** | `JdbcTemplate` (az órán is ez volt). **A JDBC API is jó**, lásd a 3. lépést |
| Validation | `@NotBlank`, `@Valid` |
| PostgreSQL Driver | |
| SpringDoc OpenAPI | Swagger |

**Spring Data JPA ne legyen benne,** mert az egy másik út. Ha `ProjectUtils` hibát kapsz a Syncnél: a `maven-wrapper.properties`-ben 3.10.3 → 3.10.2.

## 2. Docker

Ugyanaz, mint a JPA-snál: `docker` mappa, a kapott `init-db.sql`, `docker-compose.yml` a `pom.xml` mellé, `docker compose up -d`, `\dt`. [docker-compose.yml](megoldas/zh-backend/docker-compose.yml)

## 3. `application.yaml`

[Teljes fájl](megoldas/zh-backend/src/main/resources/application.yaml)
```yaml
spring:
  application:
    name: volunteer
  datasource:
    url: jdbc:postgresql://localhost:5439/volunteer_db
    username: volunteer_manager
    password: Volunteer2026!
  data:
    jdbc:
      dialect: postgresql

springdoc:
  swagger-ui:
    path: /docs

server:
  port: 8081
```

- **Nincs `jpa:` rész.** A `ddl-auto` és a Hibernate-es sorok itt nem kellenek.
- **A `data.jdbc.dialect: postgresql` a ZH-n a legfontosabb sor.** Nélküle a *Spring Data JDBC* induláskor csatlakozni próbál az adatbázishoz, és adatbázis nélkül **a build elbukik**: `jdbcDialect ... Failed to obtain JDBC Connection`.
  - Ha az Initializrnél a **JDBC API**-t választottad (`spring-boot-starter-jdbc`), erre a sorra nincs szükség.

**Ellenőrzés:**
1. ▶ elindul, `Tomcat started on port 8081`.
2. `docker compose stop`, majd `.\mvnw.cmd clean package` → **BUILD SUCCESS**, végül `docker compose start`.

## 4. Modellek (`model` csomag)

Entitás helyett **egysoros `record`**, mezőnként egy oszlop:

```java
package hu.mik.pte.prog5.volunteer.model;

import java.time.LocalDate;

public record Project(Long id, String name, String location, LocalDate deadline,
                      Integer maxVolunteers, Boolean closed) {
}
```
```java
public record Volunteer(Long id, String name, String email, String phone) {
}
```
```java
public record Task(Long id, String description, Boolean done, Long projectId) {
}
```

| JPA-nál | Itt |
|---|---|
| `@Entity`, `@Id`, `@GeneratedValue`, `@Column` | **semmi** |
| üres konstruktor, getterek, setterek | **semmi**, a record megadja |
| `@ManyToOne Project project` | **`Long projectId`**, csak az azonosító |
| `@ManyToMany Set<Volunteer> volunteers` | **semmi**, a kapcsolótáblát SQL-lel kezeled |

## 5. Repositoryk

Itt van a JDBC-s munka nagy része. Entitásonként **két fájl**: egy interface (ezt kapja a service) és egy `Jdbc...` osztály, ami megvalósítja.

### 5.1 Az interface

[ProjectRepository.java](megoldas/zh-backend/src/main/java/hu/mik/pte/prog5/volunteer/repository/ProjectRepository.java)
```java
public interface ProjectRepository {
    List<Project> findAll();
    Optional<Project> findById(long id);
    List<Project> findOpen(LocalDate date);
    Project insert(Project project);
    void update(Project project);

    // N-M: a kapcsolótábla
    List<Volunteer> findVolunteers(long projectId);
    int countVolunteers(long projectId);
    boolean hasVolunteer(long projectId, long volunteerId);
    void addVolunteer(long projectId, long volunteerId);
    int removeVolunteer(long projectId, long volunteerId);
}
```

**Honnan tudod, milyen metódusok kellenek?** A feladatlap felsorolja: összes, egy id alapján, mentés, törlés, plusz a külön kért lekérdezések. A kapcsolatos metódusok a service igényeiből jönnek: mit kell ellenőriznie a jelentkezésnél?

### 5.2 A megvalósítás vázlata

```java
@Repository                                                   // nélküle: No qualifying bean
public class JdbcProjectRepository implements ProjectRepository {

    private final JdbcTemplate jdbcTemplate;
    private final SimpleJdbcInsert projectInsert;

    public JdbcProjectRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
        this.projectInsert = new SimpleJdbcInsert(jdbcTemplate)
                .withTableName("project")
                .usingGeneratedKeyColumns("id");              // az id-t az adatbázis adja
    }

    // egy sor -> egy record. Az OSZLOPNEVEK kellenek (max_volunteers, nem maxVolunteers)!
    private static final RowMapper<Project> PROJECT_MAPPER = (rs, rowNum) -> new Project(
            rs.getLong("id"),
            rs.getString("name"),
            rs.getString("location"),
            rs.getObject("deadline", LocalDate.class),
            rs.getInt("max_volunteers"),
            rs.getBoolean("closed"));
```

| SQL-típus | `ResultSet` metódus |
|---|---|
| `BIGINT`, `BIGSERIAL` | `rs.getLong("x")` |
| `INTEGER` | `rs.getInt("x")` |
| `VARCHAR` | `rs.getString("x")` |
| `BOOLEAN` | `rs.getBoolean("x")` |
| `DATE` | `rs.getObject("x", LocalDate.class)` |
| `TIMESTAMP` | `rs.getObject("x", LocalDateTime.class)` |

### 5.3 A metódusok: öt minta

**Lista:**
```java
@Override
public List<Project> findAll() {
    return jdbcTemplate.query(
            "select id, name, location, deadline, max_volunteers, closed from project order by id",
            PROJECT_MAPPER);
}
```

**Egy elem, ami lehet, hogy nincs:**
```java
@Override
public Optional<Project> findById(long id) {
    return jdbcTemplate.query(
            "select id, name, location, deadline, max_volunteers, closed from project where id = ?",
            PROJECT_MAPPER, id).stream().findFirst();
}
```
A `queryForObject` itt kivételt dobna, ha nincs sor. A `query(...).stream().findFirst()` üres `Optional`-t ad.

**Szűrt lista** (a feladat külön lekérdezése):
```java
@Override
public List<Project> findOpen(LocalDate date) {
    return jdbcTemplate.query("""
                    select id, name, location, deadline, max_volunteers, closed
                    from project
                    where closed = false and deadline > ?
                    order by deadline""",
            PROJECT_MAPPER, date);
}
```
Ez ugyanaz, amit JPA-nál a `findByClosedFalseAndDeadlineAfterOrderByDeadlineAsc` metódusnév írt meg helyetted.

**Beszúrás, az új id-vel:**
```java
@Override
public Project insert(Project project) {
    Number id = projectInsert.executeAndReturnKey(Map.of(
            "name", project.name(),
            "location", project.location(),
            "deadline", project.deadline(),
            "max_volunteers", project.maxVolunteers(),
            "closed", project.closed()));
    return new Project(id.longValue(), project.name(), project.location(),
            project.deadline(), project.maxVolunteers(), project.closed());
}
```
A `Map` kulcsai az **oszlopnevek**. A `Map.of` nem fogad `null`-t, ezért a `closed` értéke legyen `false`, ne `null`.

**Módosítás, törlés:**
```java
@Override
public void update(Project project) {
    jdbcTemplate.update(
            "update project set name = ?, location = ?, deadline = ?, max_volunteers = ?, closed = ? where id = ?",
            project.name(), project.location(), project.deadline(),
            project.maxVolunteers(), project.closed(), project.id());
}
```
A `?` jelek helyére **sorrendben** kerülnek a paraméterek. Számold meg: hat `?`, hat paraméter.

### 5.4 A kapcsolótábla (N–M)

```java
@Override
public List<Volunteer> findVolunteers(long projectId) {
    return jdbcTemplate.query("""
                    select v.id, v.name, v.email, v.phone
                    from volunteer v
                    join project_volunteer pv on pv.volunteer_id = v.id
                    where pv.project_id = ?
                    order by v.id""",
            JdbcVolunteerRepository.VOLUNTEER_MAPPER, projectId);
}

@Override
public int countVolunteers(long projectId) {
    Integer count = jdbcTemplate.queryForObject(
            "select count(*) from project_volunteer where project_id = ?", Integer.class, projectId);
    return count == null ? 0 : count;
}

@Override
public boolean hasVolunteer(long projectId, long volunteerId) {
    Integer count = jdbcTemplate.queryForObject(
            "select count(*) from project_volunteer where project_id = ? and volunteer_id = ?",
            Integer.class, projectId, volunteerId);
    return count != null && count > 0;
}

@Override
public void addVolunteer(long projectId, long volunteerId) {
    jdbcTemplate.update("insert into project_volunteer (project_id, volunteer_id) values (?, ?)",
            projectId, volunteerId);
}

@Override
public int removeVolunteer(long projectId, long volunteerId) {
    return jdbcTemplate.update("delete from project_volunteer where project_id = ? and volunteer_id = ?",
            projectId, volunteerId);
}
```
- A **`count(*)`** mindig egy sort ad, ezért itt jó a `queryForObject`.
- A **`removeVolunteer`** visszaadja, hány sor törlődött. A `0` azt jelenti, hogy nem volt jelentkezve, és ebből lesz a service-ben a 404.
- A **`VOLUNTEER_MAPPER`** a `JdbcVolunteerRepository`-ban van, `static` és csomagszintű, így innen is használható.

### 5.5 A másik két repository
Ugyanezek a minták:
- [JdbcVolunteerRepository.java](megoldas/zh-backend/src/main/java/hu/mik/pte/prog5/volunteer/repository/JdbcVolunteerRepository.java): `findAll`, `findById`, `findByEmail`, `insert`, `update`, `delete`
- [JdbcTaskRepository.java](megoldas/zh-backend/src/main/java/hu/mik/pte/prog5/volunteer/repository/JdbcTaskRepository.java): `findByProjectId`, `insert`

A **`delete from volunteer`** elég, mert a `project_volunteer` sorait az `ON DELETE CASCADE` törli. Ha nem lenne cascade, előbb a kapcsolótáblából kellene törölni.

**Ellenőrzés:** ▶ elindul. Ez csak azt bizonyítja, hogy a Spring létre tudta hozni a beaneket. **Az SQL-t majd a 8. lépésben a Swagger ellenőrzi.**

## 6. DTO-k

Ugyanazok, mint a JPA-snál, **csak a `from()` record-hívásokat használ** (`name()`, nem `getName()`):

```java
public record ProjectDTO(Long id, String name, String location, LocalDate deadline,
                         Integer maxVolunteers, Boolean closed) {

    public static ProjectDTO from(Project project) {
        return new ProjectDTO(project.id(), project.name(), project.location(),
                project.deadline(), project.maxVolunteers(), project.closed());
    }
}
```
Az import: `hu.mik.pte.prog5.volunteer.model.Project` (nem `entity`).

**Itt a modell és a DTO szinte ugyanaz.** Mégis külön kell, mert a feladat szerint a service csak DTO-t adhat ki.

## 7. Service-ek

[ProjectService.java](megoldas/zh-backend/src/main/java/hu/mik/pte/prog5/volunteer/service/ProjectService.java) · [VolunteerService.java](megoldas/zh-backend/src/main/java/hu/mik/pte/prog5/volunteer/service/VolunteerService.java)

A szerkezet ugyanaz: `@Service`, `@Transactional(readOnly = true)`, konstruktor a repository-**interfészekkel**, `getX(id)` + `orElseThrow`. **A különbség az, hogy a record nem módosítható**, ezért setterek helyett **új példányt** adsz át:

| Művelet | JPA | JDBC |
|---|---|---|
| létrehozás | `new Project(dto.name(), …)` + `save` | `new Project(null, dto.name(), …, false)` + `insert` |
| módosítás | `p.setName(dto.name())` + `save` | `update(new Project(id, dto.name(), …, old.closed()))` |
| lezárás | `p.setClosed(true)` + `save` | `update(new Project(id, old.name(), …, true))` |
| jelentkezett-e | `p.getVolunteers().contains(v)` | `projectRepository.hasVolunteer(pId, vId)` |
| létszám | `p.getVolunteers().size()` | `projectRepository.countVolunteers(pId)` |
| jelentkezés | `p.getVolunteers().add(v)` | `projectRepository.addVolunteer(pId, vId)` |
| lejelentkezés | `if (!p.getVolunteers().remove(v))` | `if (projectRepository.removeVolunteer(pId, vId) == 0)` |

A jelentkezés:
```java
@Transactional
public void joinProject(Long projectId, Long volunteerId) {
    Project project = getProject(projectId);                                  // 404
    getVolunteer(volunteerId);                                                // 404

    if (project.closed()) {
        throw new ConflictException("A projekt már lezárult: " + projectId);
    }
    if (projectRepository.hasVolunteer(projectId, volunteerId)) {
        throw new ConflictException("Az önkéntes már jelentkezett erre a projektre.");
    }
    if (projectRepository.countVolunteers(projectId) >= project.maxVolunteers()) {
        throw new ConflictException("A projekt betelt.");
    }
    projectRepository.addVolunteer(projectId, volunteerId);
}
```
A `@Transactional` JDBC-vel is működik: az ellenőrzések és az `insert` egy tranzakcióban futnak.

## 8. Controllerek, hibakezelő

**Szó szerint ugyanazok, mint a JPA-snál**, csak a csomagnevek egyezzenek. [controller mappa](megoldas/zh-backend/src/main/java/hu/mik/pte/prog5/volunteer/controller)

**Most jön az SQL valódi próbája.** Menj végig a Swaggerben **minden** végponton. Ha egy oszlopnév el van írva, itt derül ki:
```text
ERROR: column "maxvolunteers" does not exist
```
Ez a konzolban jelenik meg, a válasz pedig **500**.

| # | Kérés | Elvárt |
|---|---|---|
| 1 | `GET /api/projects/open` | 1, 2, 3 |
| 2 | `GET /api/projects/99` | 404 |
| 3 | `PUT /api/projects/1/volunteers/2`, majd ugyanez még egyszer | 204, majd 409 |
| 4 | `PUT /api/projects/2/volunteers/3` | 409, betelt |
| 5 | `PUT /api/projects/4/volunteers/3` | 409, lezárult |
| 6 | `DELETE /api/projects/1/volunteers/2`, majd ugyanez még egyszer | 204, majd 404 |
| 7 | `POST /api/projects` | 201, van `id` |
| 8 | `DELETE /api/projects/{új id}`, majd `GET` | 204, majd `closed: true` |
| 9 | `POST /api/projects/1/tasks` | 201 |
| 10 | `POST /api/volunteers` foglalt e-maillel | 409 |
| 11 | `DELETE /api/volunteers/1` (jelentkezett) | 204 |

## 9. Angular

**Ugyanaz, mint a JPA-snál**, a backend ugyanazt a JSON-t adja. Lásd a `zh_nullarol/LEPESROL-LEPESRE.md` 7. lépését.

## 10. Leadás
`docker compose stop`, `.\mvnw.cmd clean package` → **BUILD SUCCESS**. Ha a `jdbcDialect` hiba jön, hiányzik a 3. lépésből a `dialect` sor.

---

## Gyakori hibák

| Hiba | Ok |
|---|---|
| `jdbcDialect ... Failed to obtain JDBC Connection` a buildnél | hiányzik a `spring.data.jdbc.dialect: postgresql` |
| `column "..." does not exist` (500) | az SQL-ben vagy a `RowMapper`-ben a Java-név szerepel az oszlopnév helyett |
| `Incorrect result size: expected 1, actual 0` | `queryForObject` egy sorra, ami nincs → `query(...).stream().findFirst()` |
| `No qualifying bean of type 'ProjectRepository'` | hiányzik a `@Repository` a `Jdbc...` osztályról |
| `NullPointerException` a `Map.of`-nál | `null` érték az `insert`-ben (pl. `closed`) → adj neki értéket |
| rossz adat egy mezőben | a `?` paraméterek sorrendje nem egyezik az SQL-lel |
| `violates foreign key constraint` | előbb a kapcsolótáblából kell törölni (ha nincs `ON DELETE CASCADE`) |
| `PSQLException: syntax error` | hiányzó vessző, szóköz a sorok között; a `"""` blokk segít |
