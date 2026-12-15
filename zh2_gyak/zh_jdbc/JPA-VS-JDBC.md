# Ugyanaz a feladat JDBC-vel

Ugyanaz a feladat (`FELADAT.md`, önkéntes projektek), mint a `zh_nullarol`-ban, csak **Spring Data JPA helyett `JdbcTemplate`-tel**, a Gyak8 `jdbc-demo` mintájára.

A feladatlap mindig így fogalmaz: *„JDBC (Spring JDBC, Spring Data JDBC) és JPA (JPA, Spring Data JPA) alapú megoldások közül szabadon lehet választani … következetesen”*. Tehát **bármelyik jó**, de egy projekten belül ne keverd őket.

**Kipróbálva:** a `mvn clean package` adatbázis nélkül is sikeres. Minden végpontot végigpróbáltam a hibás esetekkel együtt, és az Angular az űrlappal együtt ugyanúgy működik, mint a JPA-s változattal.

## Melyiket válaszd?

| | **Spring Data JPA** | **JDBC (`JdbcTemplate`)** |
|---|---|---|
| órai anyag | Gyak9–10 | Gyak8 |
| repository | csak `interface`, a Spring írja meg | `interface` + **saját osztály SQL-lel** |
| SQL | nem kell (metódusnévből) | **minden lekérdezést te írsz** |
| kapcsolat (N–M) | `@ManyToMany`, `add`/`remove` a halmazon | `insert` / `delete` a kapcsolótáblába |
| kódmennyiség | kevesebb | kb. kétszer annyi a repository |
| ha az SQL-t jobban tudod, mint a JPA-t | | **ez a biztosabb** |

**Ajánlás:** maradj a JPA-nál, mert rövidebb. Ha a ZH-n a JPA valamiért nem megy (elírt kapcsolat, `LazyInitializationException`), a JDBC a vésztartalék. Csak ha az elején eldöntöd, mert menet közben átállni sok munka.

## Mi változik a JPA-s változathoz képest?

| Fájl | JPA | JDBC |
|---|---|---|
| `pom.xml` | `spring-boot-starter-data-jpa` | `spring-boot-starter-data-jdbc` (mint az órán) |
| `application.yaml` | `jpa:` rész | **`data.jdbc.dialect: postgresql`** (lásd lent) |
| `entity/` | `@Entity` osztályok, getterekkel, setterekkel | **`model/`: egysoros `record`-ok** |
| `repository/` | 3 interface, összesen ~20 sor | 3 interface + 3 `Jdbc...Repository` osztály SQL-lel |
| `service/` | módosítás setterekkel | módosítás: **új record** a régi id-vel |
| `dto/` | `from(entity)` getterekkel (`getName()`) | `from(record)` (`name()`) |
| controller, hibakezelő, Angular | | **változatlan** |

## ⚠️ A JDBC-s csapda: adatbázis nélkül nem buildel

A `spring-boot-starter-data-jdbc` induláskor **az adatbázistól kérdezi meg**, milyen SQL-nyelvjárást használjon. Ha nem fut az adatbázis (a javító gépén), a `contextLoads` teszt elbukik:
```text
Error creating bean with name 'jdbcDialect' ... Failed to obtain JDBC Connection
BUILD FAILURE
```
**Javítás** (kipróbálva) az `application.yaml`-ban:
```yaml
spring:
  data:
    jdbc:
      dialect: postgresql
```
**Másik megoldás:** a `spring-boot-starter-data-jdbc` helyett `spring-boot-starter-jdbc`. Ez nem kérdez induláskor, és a `JdbcTemplate` ugyanúgy benne van. Ez is működik.

A JPA-s `dialect` + `allow_jdbc_metadata_access` sorokra itt **nincs szükség**.

## A fájlok

### Modell (`model/Project.java`)
```java
public record Project(Long id, String name, String location, LocalDate deadline,
                      Integer maxVolunteers, Boolean closed) {
}

public record Task(Long id, String description, Boolean done, Long projectId) {   // 1-N: csak az id
}
```
Nincs `@Entity`, `@Id`, konstruktor, getter. **A kapcsolatok csak azonosítók** (`projectId`), objektum nincs.

### Repository: interface + megvalósítás
```java
public interface ProjectRepository {
    List<Project> findAll();
    Optional<Project> findById(long id);
    List<Project> findOpen(LocalDate date);
    Project insert(Project project);
    void update(Project project);
    // N-M
    List<Volunteer> findVolunteers(long projectId);
    int countVolunteers(long projectId);
    boolean hasVolunteer(long projectId, long volunteerId);
    void addVolunteer(long projectId, long volunteerId);
    int removeVolunteer(long projectId, long volunteerId);
}
```

```java
@Repository
public class JdbcProjectRepository implements ProjectRepository {

    private final JdbcTemplate jdbcTemplate;
    private final SimpleJdbcInsert projectInsert;

    public JdbcProjectRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
        this.projectInsert = new SimpleJdbcInsert(jdbcTemplate)
                .withTableName("project")
                .usingGeneratedKeyColumns("id");
    }

    private static final RowMapper<Project> PROJECT_MAPPER = (rs, rowNum) -> new Project(
            rs.getLong("id"),
            rs.getString("name"),
            rs.getString("location"),
            rs.getObject("deadline", LocalDate.class),
            rs.getInt("max_volunteers"),          // az OSZLOP neve!
            rs.getBoolean("closed"));
    ...
}
```

A teljes fájlok: `megoldas/zh-backend/src/main/java/hu/mik/pte/prog5/volunteer/repository/`.

### A `JdbcTemplate` öt művelete, amit tudni kell

| Mit | Hogyan |
|---|---|
| **több sor** | `jdbcTemplate.query("select … where x = ?", MAPPER, x)` → `List` |
| **egy sor, ami lehet, hogy nincs** | `jdbcTemplate.query(…).stream().findFirst()` → `Optional` |
| **egy szám** | `jdbcTemplate.queryForObject("select count(*) …", Integer.class, x)` |
| **beszúrás, kell az új id** | `simpleJdbcInsert.executeAndReturnKey(Map.of("oszlop", ertek, …))` |
| **update / delete / insert id nélkül** | `jdbcTemplate.update("update … where id = ?", a, b, id)` → az érintett sorok száma |

- A `?` helyére a paraméterek **sorrendben** kerülnek.
- **Az `update` visszatérési értéke:** hány sor módosult. Ha `0`, nem volt mit törölni vagy módosítani (pl. „nem jelentkezett”).
- **A `queryForObject` kivételt dob, ha nincs sor.** Egy elemhez ezért a `query(...).stream().findFirst()` a kényelmesebb.
- **Több soros SQL:** szövegblokk, `"""…"""` (az órai mintában is így van).

### N–M JDBC-vel: nincs halmaz, csak SQL

| Művelet | SQL |
|---|---|
| jelentkezők listája | `select v.* from volunteer v join project_volunteer pv on pv.volunteer_id = v.id where pv.project_id = ?` |
| jelentkezett-e már | `select count(*) from project_volunteer where project_id = ? and volunteer_id = ?` |
| hányan vannak | `select count(*) from project_volunteer where project_id = ?` |
| jelentkezés | `insert into project_volunteer (project_id, volunteer_id) values (?, ?)` |
| lejelentkezés | `delete from project_volunteer where project_id = ? and volunteer_id = ?` |

### Service: a record nem módosítható
```java
@Transactional
public void closeProject(Long id) {
    Project old = getProject(id);
    projectRepository.update(new Project(id, old.name(), old.location(), old.deadline(),
            old.maxVolunteers(), true));
}
```
**Létrehozásnál** az `id` `null`, a `closed` `false`, és a repository a beszúrás után az új id-vel adja vissza:
```java
Project project = new Project(null, dto.name(), dto.location(), dto.deadline(), dto.maxVolunteers(), false);
return ProjectDTO.from(projectRepository.insert(project));
```

A `@Transactional` JDBC-nél is működik: a jelentkezés ellenőrzései és az `insert` egy tranzakcióban futnak.

## Gyakori hibák

| Hiba | Ok |
|---|---|
| `jdbcDialect ... Failed to obtain JDBC Connection` a buildnél | hiányzik a `spring.data.jdbc.dialect: postgresql` |
| `column "maxVolunteers" does not exist` | az SQL-ben és a `RowMapper`-ben az **oszlop** neve kell: `max_volunteers` |
| `Incorrect result size: expected 1, actual 0` | `queryForObject` olyan sorra, ami nincs → `query(...).stream().findFirst()` |
| `null` dátum vagy szám | `rs.getObject("x", LocalDate.class)`; a `getInt` `null` helyett `0`-t ad |
| `No qualifying bean of type ProjectRepository` | hiányzik a `@Repository` a `Jdbc...` osztályról |
| `PSQLException: ... violates foreign key` | előbb a kapcsolótáblából kell törölni, vagy `ON DELETE CASCADE` kell |
| az `insert`-ben elírt oszlop | `SimpleJdbcInsert`: a `Map` kulcsai az oszlopnevek |
