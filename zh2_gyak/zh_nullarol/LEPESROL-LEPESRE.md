# ZH nulláról, lépésről lépésre

Ha csak a feladatlapot és az `init-db.sql`-t kapod meg, ezzel a sorrenddel jutsz el az üres mappától a kész alkalmazásig. A példa a `FELADAT.md`, a kész kód a `megoldas` mappában van. **Kipróbálva:** a két projekt az Initializrből (start.spring.io) és az `ng new`-ból indult, és a kész alkalmazás élesben is működött. Az IntelliJ varázslóját és a globális `@angular/cli` telepítést nem próbáltam, azok leírás alapján szerepelnek.

Más témánál csak a nevek változnak, a sorrend és a minták ugyanazok.

## A sorrend

| # | Lépés | Idő | Ellenőrzés |
|---|---|---|---|
| 0 | Feladat elolvasása, adatmodell felrajzolása | 5 perc | |
| 1 | Backend projekt az Initializrrel | 5 perc | lefordul |
| 2 | Docker compose, a kapott `init-db.sql` bemásolása | 5 perc | `docker compose ps` → Up, megvannak a táblák |
| 3 | `application.yaml` | 3 perc | elindul az alkalmazás |
| 4 | Entitások, repositoryk | 15 perc | elindul az alkalmazás |
| 5 | DTO-k, kivételek, service-ek | 20 perc | lefordul |
| 6 | Controllerek, hibakezelő, validáció, OpenAPI | 15 perc | Swagger |
| 7 | Angular | 20 perc | böngésző |
| 8 | Leadás | 5 perc | `mvnw clean package` adatbázis nélkül |

**Az `npm install`-t és az `ng new`-t indítsd el az elején**, a letöltés fusson a háttérben, amíg a backenden dolgozol.

---

## 0. Adatmodell

Írd fel, melyik entitásnak milyen mezői vannak, és mi a kapcsolat:

| A feladat mondata | Kapcsolat | Az adatbázisban | JPA |
|---|---|---|---|
| „egy projektre több önkéntes, egy önkéntes több projektre” | N–M | kapcsolótábla két idegen kulccsal | `@ManyToMany` + `@JoinTable` |
| „egy projekthez több feladat, egy feladat egy projekthez” | 1–N | idegen kulcs a „sok” oldal táblájában | `@ManyToOne` + `@JoinColumn` a „sok” oldalon |

## 1. Backend projekt

**IntelliJ Ultimate:** *New Project → Spring Boot*. **Más esetben:** https://start.spring.io, majd a letöltött zip kicsomagolása.

| Beállítás | Érték |
|---|---|
| Project / Language | Maven, Java |
| Spring Boot | 4.2.0, vagy ami az órán volt. **SNAPSHOT ne legyen** |
| Group / Artifact | `hu.mik.pte.prog5` / `zh-backend` |
| Package name | `hu.mik.pte.prog5.volunteer` |
| Configuration | YAML |
| Java | 25 |

**Függőségek (5 db):**

| Keresd így | Mire |
|---|---|
| Spring Web | REST végpontok |
| Spring Data JPA | adatbázis |
| Validation | `@NotBlank`, `@Email`, `@Valid` |
| PostgreSQL Driver | kapcsolat a Postgreshez |
| SpringDoc OpenAPI | Swagger |

Ha a SpringDoc nincs a listában, kézzel a `pom.xml`-be:

```xml
<dependency>
    <groupId>org.springdoc</groupId>
    <artifactId>springdoc-openapi-starter-webmvc-ui</artifactId>
    <version>3.2.1</version>
</dependency>
```

**A 3.x verzió a Spring Boot 4-hez való**, a 3.5-höz a 2.8.x kell.

**Csomagok** a főosztály mellé: `entity`, `repository`, `dto`, `service`, `controller`. Mindennek a főosztály csomagja **alatt** kell lennie, különben a Spring nem találja meg.

## 2. Docker és adatbázis

**Az `init-db.sql`-t a ZH-n megkapod.** Hozd létre a `zh-backend/docker` mappát, és másold bele, még az első `up` előtt. A compose fájlt neked kell megírni.

A `zh-backend` mappában: [docker-compose.yml](megoldas/zh-backend/docker-compose.yml) és [docker/init-db.sql](megoldas/zh-backend/docker/init-db.sql).

```yaml
name: zh-onkentes-iekoo6          # kisbetű, Neptun-kód, és más név, mint a korábbi projektekben
services:
  postgres:
    image: postgres:17
    environment:
      POSTGRES_DB: volunteer_db
      POSTGRES_USER: volunteer_manager
      POSTGRES_PASSWORD: Volunteer2026!
    ports:
      - "5437:5432"
    volumes:
      - ./docker/init-db.sql:/docker-entrypoint-initdb.d/init-db.sql:ro
      - pgdata:/var/lib/postgresql/data
volumes:
  pgdata:
```

**Az SQL-t nem kell megírnod, de olvasni tudni kell**, mert ebből derülnek ki az entitások:

```sql
CREATE TABLE project (
    id             BIGSERIAL PRIMARY KEY,
    name           VARCHAR(255) NOT NULL,
    deadline       DATE         NOT NULL,
    max_volunteers INTEGER      NOT NULL CHECK (max_volunteers > 0),
    closed         BOOLEAN      NOT NULL
);
CREATE TABLE project_volunteer (                                            -- N–M
    project_id   BIGINT NOT NULL REFERENCES project (id),
    volunteer_id BIGINT NOT NULL REFERENCES volunteer (id) ON DELETE CASCADE,
    PRIMARY KEY (project_id, volunteer_id)
);
CREATE TABLE task (                                                         -- 1–N
    id          BIGSERIAL PRIMARY KEY,
    description VARCHAR(255) NOT NULL,
    project_id  BIGINT NOT NULL REFERENCES project (id)
);
```

| Java | SQL |
|---|---|
| `Long id` | `BIGSERIAL PRIMARY KEY` |
| `String` | `VARCHAR(255)` |
| `Integer` / `Boolean` | `INTEGER` / `BOOLEAN` |
| `LocalDate` / `LocalDateTime` | `DATE` / `TIMESTAMP` |
| `maxVolunteers` | `max_volunteers` (a Spring magától átalakítja) |

```powershell
docker compose up -d
docker compose ps
docker compose exec postgres psql -U volunteer_manager -d volunteer_db -c "\dt"
```

**Az `init-db.sql` csak üres kötetnél fut le.** Ha módosítottad: `docker compose down -v`, majd `up -d`.

**SQL nélkül is megy, ha a feladat nem kér scriptet:** `ddl-auto: update` mellett a Hibernate az entitásokból létrehozza a táblákat. Ilyenkor viszont a teszt adatbázis nélkül elbukhat, ezért az SQL-es út a biztosabb.

## 3. application.yaml

A teljes fájl: [application.yaml](megoldas/zh-backend/src/main/resources/application.yaml). Négy része van:

1. `datasource`: url, username, password, **ugyanaz, mint a compose-ban**
2. `jpa`: `ddl-auto: none`, `open-in-view: false`, `dialect`, `allow_jdbc_metadata_access: false`
3. `springdoc.swagger-ui.path: /docs`
4. `server.port: 8081`. **A 8080 a te gépeden foglalt**, egy Windows-szolgáltatás (`ApplicationWebServer.exe`) használja

A 2. pont két utolsó sora nélkül a `mvn clean package` futó adatbázis nélkül elbukik.

## 4. Entitások és repositoryk

**Entitás sablon** ([Project.java](megoldas/zh-backend/src/main/java/hu/mik/pte/prog5/volunteer/entity/Project.java)):

```java
@Entity
public class Project {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private Boolean closed = false;

    protected Project() {              // a JPA-nak kell
    }

    public Project(String name) {      // ezzel hozunk létre újat, id nélkül
        this.name = name;
    }

    // getterek, setterek: Alt+Insert → Getter and Setter. Az id-hez csak getter!
}
```

**N–M**, a „gazda” oldalon:

```java
@ManyToMany
@JoinTable(name = "project_volunteer",
        joinColumns = @JoinColumn(name = "project_id"),            // én
        inverseJoinColumns = @JoinColumn(name = "volunteer_id"))   // a másik
private Set<Volunteer> volunteers = new HashSet<>();
```

A `Volunteer`-be kell `equals` és `hashCode` az id alapján, mert a halmaz ezzel keres.

**1–N**, a „sok” oldalon ([Task.java](megoldas/zh-backend/src/main/java/hu/mik/pte/prog5/volunteer/entity/Task.java)):

```java
@ManyToOne(fetch = FetchType.LAZY, optional = false)
@JoinColumn(name = "project_id")
private Project project;
```

**Repository** (mindig `interface`):

```java
public interface ProjectRepository extends JpaRepository<Project, Long> {
    List<Project> findByClosedFalseAndDeadlineAfterOrderByDeadlineAsc(LocalDate date);
}
public interface VolunteerRepository extends JpaRepository<Volunteer, Long> {
    Optional<Volunteer> findByEmail(String email);
}
public interface TaskRepository extends JpaRepository<Task, Long> {
    List<Task> findByProjectIdOrderByIdAsc(Long projectId);      // a project mező id-je
}
```

| Névrész | SQL |
|---|---|
| `ClosedFalse` / `ClosedTrue` | `closed = false` / `true` |
| `DeadlineAfter` / `Before` | `deadline > ?` / `<` |
| `NameContainingIgnoreCase` | keresés névrészletre |
| `And`, `Or` | `and`, `or` |
| `OrderByXAsc` / `Desc` | `order by` |

**Most indítsd el.** Ha elírtál egy mezőnevet a metódusban, itt kiderül: `No property 'x' found for type 'Project'`.

## 5. DTO-k, kivételek, service

**Két DTO entitásonként, `record`-ként:**

```java
public record ProjectDTO(Long id, String name, Boolean closed) {          // kimenő
    public static ProjectDTO from(Project project) {
        return new ProjectDTO(project.getId(), project.getName(), project.getClosed());
    }
}

public record SaveProjectDTO(                                             // bejövő: nincs id
        @NotBlank(message = "A név nem lehet üres.") String name) {
}
```

**Két kivétel:** `NotFoundException` → 404, `ConflictException` → 409. Mindkettő `extends RuntimeException`, egy konstruktorral.

**Service sablon** ([ProjectService.java](megoldas/zh-backend/src/main/java/hu/mik/pte/prog5/volunteer/service/ProjectService.java)):

```java
@Service
@Transactional(readOnly = true)
public class ProjectService {

    private final ProjectRepository projectRepository;

    public ProjectService(ProjectRepository projectRepository) {     // Lombok helyett kézzel
        this.projectRepository = projectRepository;
    }

    public List<ProjectDTO> listAllProjects() {
        return projectRepository.findAll(Sort.by("id")).stream().map(ProjectDTO::from).toList();
    }

    @Transactional                                                   // minden író metóduson
    public ProjectDTO createProject(SaveProjectDTO dto) {
        return ProjectDTO.from(projectRepository.save(new Project(dto.name())));
    }

    @Transactional
    public ProjectDTO updateProject(Long id, SaveProjectDTO dto) {
        Project project = getProject(id);
        project.setName(dto.name());
        return ProjectDTO.from(projectRepository.save(project));
    }

    private Project getProject(Long id) {
        return projectRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Nem létező projekt: " + id));
    }
}
```

**Jelentkezés (N–M):** két `getX` (404), majd lezárt / már jelentkezett / betelt (409), végül `project.getVolunteers().add(volunteer)`.

**Feladat felvétele (1–N):** `new Task(dto.description(), getProject(projectId))`, majd `save`.

## 6. Controller, hibakezelő

```java
@RestController
@RequestMapping("/api/projects")
@CrossOrigin(origins = "http://localhost:4200")
@Tag(name = "Projektek", description = "...")
public class ProjectController {

    private final ProjectService projectService;

    public ProjectController(ProjectService projectService) {
        this.projectService = projectService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Új projekt")
    public ProjectDTO createProject(@Valid @RequestBody SaveProjectDTO dto) {
        return projectService.createProject(dto);
    }
}
```

| Művelet | Annotáció | Kód |
|---|---|---|
| lista | `@GetMapping` | 200 |
| egy elem | `@GetMapping("/{id}")` | 200 |
| létrehozás | `@PostMapping` | 201 |
| módosítás | `@PutMapping("/{id}")` | 200 |
| törlés, lezárás | `@DeleteMapping("/{id}")` | 204 |
| kapcsolat listája | `@GetMapping("/{projectId}/volunteers")` | 200 |
| jelentkezés | `@PutMapping("/{projectId}/volunteers/{volunteerId}")` | 204 |
| lejelentkezés | `@DeleteMapping(...)`, ugyanaz az útvonal | 204 |
| új gyerek elem (1–N) | `@PostMapping("/{projectId}/tasks")` | 201 |

**[ApiExceptionHandler.java](megoldas/zh-backend/src/main/java/hu/mik/pte/prog5/volunteer/controller/ApiExceptionHandler.java):** `@RestControllerAdvice`, benne három `@ExceptionHandler`. Minden projektben szinte szó szerint ugyanaz.

**Próbáld végig a Swaggerben:** http://localhost:8081/docs

## 7. Angular

```powershell
npm install -g @angular/cli@21
ng new zh-angular --style=css --ssr=false --skip-git
cd zh-angular
ng generate component header
ng generate component projects-page
ng generate component volunteers-page
ng generate component project-form
ng generate service project-api
```

Globális telepítés nélkül: `npx @angular/cli@21 new zh-angular ...`, utána a projektben `npx ng ...`. Ha az `ng new` AI-eszközről kérdez, válaszd a *None*-t.

**Ha a PowerShell nem engedi futtatni az `ng`-t** (`running scripts is disabled`), használd az `npx ng` vagy az `ng.cmd` alakot.

| # | Fájl | Mit |
|---|---|---|
| 1 | `app.config.ts` | `provideHttpClient()`. **Az `ng new` nem teszi bele!** |
| 2 | `models.ts` | interfészek, a mezőnevek = a JSON mezőnevei |
| 3 | `project-api.ts` | HTTP-hívások, `basePath = 'http://localhost:8081/api'` |
| 4 | `app.routes.ts` | útvonalak |
| 5 | `app.html` | a generált tartalom törlése, `<app-header />` és `<router-outlet />` |
| 6 | `app.ts` | `Header` az `imports`-ba |
| 7 | komponensek | header, lista, részletek, űrlap |

**Lista:** [projects-page.ts](megoldas/zh-angular/src/app/projects-page/projects-page.ts)

```ts
private readonly projectApi = inject(ProjectApi);
protected readonly projects = signal<Project[] | null>(null);

ngOnInit(): void {
  this.projectApi.getOpenProjects().subscribe((projects) => this.projects.set(projects));
}
```

**Azonosító az útvonalból:** [volunteers-page.ts](megoldas/zh-angular/src/app/volunteers-page/volunteers-page.ts)

```ts
protected readonly projectId = Number(inject(ActivatedRoute).snapshot.paramMap.get('id'));
```

**Űrlap** (Gyak11): [project-form.ts](megoldas/zh-angular/src/app/project-form/project-form.ts)

```ts
protected readonly form = new FormGroup({
  name: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
});

protected submit(): void {
  if (this.form.invalid) { return; }
  this.projectApi.createProject(this.form.getRawValue())
    .subscribe(() => this.router.navigate(['/projects']));
}
```

```html
<form [formGroup]="form" (ngSubmit)="submit()">
  <input type="text" formControlName="name">
  <button type="submit">Mentés</button>
</form>
```

Az `imports`-ba a `ReactiveFormsModule` kell.

**Útvonalsorrend:** a konkrét útvonal (`projects/new`) kerüljön a paraméteres (`projects/:id`) elé, mert az Angular az első egyezőt választja.

## 8. Leadás

1. `docker compose stop`
2. `$env:JAVA_HOME = "$HOME\.jdks\temurin-25.0.5"` (a terminálod alapból Java 17)
3. `.\mvnw.cmd clean package` → `BUILD SUCCESS`
4. `target`, `node_modules`, `.angular`, `dist` törlése
5. zip

---

## Gyakori hibák

| Hiba | Ok |
|---|---|
| `release version 25 not supported` | a `JAVA_HOME` vagy az IntelliJ SDK nem 25 |
| `Port 8080 was already in use` | állítsd a `server.port`-ot 8081-re |
| `relation "project" does not exist` | nem futott le az `init-db.sql` → `down -v`, `up -d` |
| `password authentication failed` | eltér a yaml és a compose, vagy régi a kötet → `down -v` |
| `No default constructor for entity` | hiányzik a `protected X() {}` |
| `LazyInitializationException` | hiányzik a `@Transactional` a service-ről |
| `Unable to determine Dialect` a buildnél | hiányzik a `dialect` és az `allow_jdbc_metadata_access` |
| minden végpont 404 | az osztály nem a főosztály csomagja alatt van |
| `No provider for HttpClient` | hiányzik a `provideHttpClient()` |
| `blocked by CORS policy` | hiányzik a `@CrossOrigin` |
| `Can't bind to 'formGroup'` | hiányzik a `ReactiveFormsModule` |
| fehér oldal, a build zöld | F12 → Console, az első piros sor |

## Amit fejből kell tudni

1. Az Initializr öt függősége
2. A compose fájl
3. Az `application.yaml` `jpa` része
4. Egy entitás, `@ManyToMany` és `@ManyToOne`
5. `record` DTO `from()` metódussal
6. Egy service `getX` + `orElseThrow` segédmetódussal
7. Az `ApiExceptionHandler`
8. Angular: `provideHttpClient`, route, `signal` + `subscribe`, `@for`
