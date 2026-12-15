# ZH2 megoldás – magyarázat

> ⚠️ **RÉGI FORMÁTUM.** Ez még a kiinduló projektes ZH, **Lombokkal és ModelMapperrel**, Spring Boot 3.5-tel és Java 21-gyel. A mostani szabályok szerint (Lombok, ModelMapper és MapStruct nélkül, kiinduló projekt nélkül) átírt változat: **[`../zh_kurzus_nullarol`](../zh_kurzus_nullarol)**. A régi feladatlap miatt maradt meg, mintának **ne** ezt használd.

A `zh2.pdf` feladatai lépésenként. A kódban ugyanezek a feladatszámok szerepelnek kommentben.

> **Részletes, lépésről lépésre változat:** [LEPESROL-LEPESRE.md](LEPESROL-LEPESRE.md) – minden feladatnál kész fájl, magyarázat, ellenőrző táblázat (Swagger-próbák), gyakori hibák, a Dockerfile változatai, a leadás és a ZH-stratégia. Ez a fájl a rövid áttekintés.

| Mappa | Tartalom |
|---|---|
| `zh-backend` | Spring Boot 3.5, Java 21, Spring Data JPA, ModelMapper |
| `zh-angular` | Angular 21 listázó felület |

## Indítás

```powershell
# 1. Adatbazis
cd zh-backend\develop
docker compose up -d

# 2. Backend (Java 21 kell hozza)
cd ..
$env:JAVA_HOME = "$HOME\.jdks\temurin-21.0.11"
.\mvnw.cmd spring-boot:run

# 3. Angular
cd ..\zh-angular
npm install
npm start
```

| Cím | Mi |
|---|---|
| http://localhost:8082/api/courses | Kurzusok JSON-ban |
| http://localhost:8082/docs | Swagger UI (OpenAPI dokumentáció) |
| http://localhost:4200 | Angular felület |

---

## Csapdák a kiinduló projektben

Ezek nincsenek benne a feladatleírásban, de nélkülük a megoldás nem működik. **Mindhármat ki is próbáltam.**

| Csapda | Mi történik | Javítás |
|---|---|---|
| A `CourseService` importálja a Lombokot, de a `pom.xml`-ben nincs benne | A projekt le sem fordul | Lombok függőség, és a `maven-compiler-plugin`-ben `annotationProcessorPaths` |
| A compose a `postgres:18` image-et a `/var/lib/postgresql/data` útvonalra csatolja | A konténer el sem indul: „in 18+, these Docker images are configured to store database data in a format…” | A volume a `/var/lib/postgresql` útvonalra kerül |
| Az `application.yaml` az 5432-es portra csatlakozik | Nem éri el az adatbázist, mert a compose az 5435-ön adja ki | `localhost:5435` |

**Egy negyedik, alattomosabb csapda:** a pontozáshoz a `mvn clean package` parancsnak le kell futnia. JPA-val a teszt (`contextLoads`) induláskor csatlakozni próbálna az adatbázishoz, ezért a javító gépén, ahol nem fut adatbázis, a teszt és így az egész build elbukna. A javítás az `application.yaml`-ban:

```yaml
spring:
  jpa:
    properties:
      hibernate:
        dialect: org.hibernate.dialect.PostgreSQLDialect
        boot:
          allow_jdbc_metadata_access: false
```

Így a Hibernate nem kérdezi le induláskor az adatbázis adatait, hanem a megadott dialektust használja. A build adatbázis és Docker nélkül is sikeres, ezt kipróbáltam.

---

## 1. Docker compose

```yaml
name: zh-backend-iekoo6
services:
  postgres:
    image: postgres:18-alpine
    environment:
      POSTGRES_USER: course_manager
      POSTGRES_PASSWORD: Secret12345678.
    ports:
      - "5435:5432"
    volumes:
      - pgdata:/var/lib/postgresql
      - ./init-db.sql:/docker-entrypoint-initdb.d/init-db.sql:ro
```

- **Projektnév:** a Docker Compose a projektnévben csak kisbetűt, számot, `-` és `_` karaktert enged, ezért kisbetűvel: `IEKOO6` → `iekoo6`. Nagybetűvel a compose hibát adna. A feladat szerint enélkül az 1. feladat nem ér pontot.
- **`POSTGRES_USER`, `POSTGRES_PASSWORD`:** ezek hozzák létre a felhasználót. Az `init-db.sql` ennek a felhasználónak a nevével hozza létre a `course_db` adatbázist (`OWNER course_manager`), ezért a felhasználónévnek pontosan ennek kell lennie.
- **`"5435:5432"`:** a bal oldal a gép portja, a jobb a konténeré.

**Ha az adatbázis újratöltése kell:** `docker compose down -v`, majd `up -d`. Az `init-db.sql` csak üres volume-nál fut le.

## 2. Repository osztályok

A választott technológia a **Spring Data JPA**, ahogy a Gyak9 és a Gyak10 is.

```java
public interface CourseRepository extends JpaRepository<Course, Long> {
    List<Course> findByArchivedFalseOrderByIdAsc();
}

public interface StudentRepository extends JpaRepository<Student, Long> {
}
```

| Elvárt művelet | Honnan jön |
|---|---|
| Összes listázása | `findAll()` |
| Egy listázása id alapján | `findById(id)` |
| Mentés (új és meglévő) | `save(entity)` |
| Törlés | `delete(entity)` / `deleteById(id)` |
| Nem archivált kurzusok | `findByArchivedFalseOrderByIdAsc()`, a metódus nevéből generált lekérdezés |

**Az entitások** (`Course`, `Student`) annotációkat kaptak:
- `@Entity`, `@Table`
- `@Id` és `@GeneratedValue(strategy = IDENTITY)`, mert az `id` oszlop `SERIAL`, és az adatbázis adja az értéket
- Lombok `@Getter`, `@Setter`

**Szándékosan nem `@Data`:** annak `equals`, `hashCode` és `toString` metódusa a kapcsolat miatt végtelen ciklust vagy fölösleges lekérdezéseket okozhatna.

**`ddl-auto: none`:** a táblákat az `init-db.sql` hozza létre, ezért a Hibernate nem nyúlhat hozzájuk.

## 3. Service osztályok és mapping

### ModelMapper

A feladat szigorú: kézi átalakításra nem jár pont. A `MapperConfig` beanként hozza létre a ModelMappert:

```java
@Bean
public ModelMapper modelMapper() {
    ModelMapper modelMapper = new ModelMapper();
    modelMapper.getConfiguration().setMatchingStrategy(MatchingStrategies.STRICT);
    modelMapper.typeMap(SaveCourseDTO.class, Course.class)
            .addMappings(m -> m.skip(Course::setId));
    modelMapper.typeMap(SaveStudentDTO.class, Student.class)
            .addMappings(m -> m.skip(Student::setId));
    return modelMapper;
}
```

- **`STRICT`:** csak a pontosan azonos nevű mezőket párosítja, nem találgat.
- **Az `id` kihagyása:** a `SaveCourseDTO`-nak van `id` mezője. Ha a ModelMapper átmásolná, egy módosításnál a kérésben küldött id felülírhatná a meglévő entitás azonosítóját. Ezt kipróbáltam: `{"id":77,"name":"…"}` küldésekor az 1-es kurzus módosul, és az id 1 marad.
- **A DTO-k** `@Data` és `@NoArgsConstructor` annotációt kaptak, mert a ModelMapper getterekkel, setterekkel és üres konstruktorral dolgozik.

A használat:

```java
// Entitasbol DTO
this.modelMapper.map(course, CourseDTO.class);
// DTO-bol uj entitas
Course course = this.modelMapper.map(dto, Course.class);
// DTO mezoi egy MEGLEVO entitasba (modositasnal)
this.modelMapper.map(dto, course);
```

### Archived alapértéke

Az `archived` oszlop `NOT NULL`. Három helyen is false lesz:
- a mező kezdőértéke `= false`
- a `createCourse` beállítja
- a `@PrePersist` mentés előtt pótolja, ha mégis `null` lenne

### Törlés archiválással

```java
@Transactional
public void deleteCourse(Long id) {
    Course course = this.getCourse(id);
    course.setArchived(true);
    this.courseRepository.save(course);
}
```

A rekord megmarad, csak `archived = true` lesz. Ezt az adatbázisban is ellenőriztem.

**Döntés, amit a feladat nem határoz meg:** az archivált kurzust töröltnek tekintem. Nem jelenik meg a listában, és betöltésnél, módosításnál, jelentkezésnél 404-et ad. Erre szolgál a `getCourse` segédmetódus. Ha a tanár szerint a `loadCourse`-nak az archiváltat is vissza kell adnia, ezt a `.filter(...)` sort kell kivenni.

### Létezés ellenőrzése

```java
private Course getCourse(Long id) {
    return this.courseRepository.findById(id)
            .filter(course -> !Boolean.TRUE.equals(course.getArchived()))
            .orElseThrow(() -> new NotFoundException("Nem létező kurzus: " + id));
}
```

Módosításnál és törlésnél ez dobja a kivételt. Az `ApiExceptionHandler` ebből 404-es választ csinál.

### `@Transactional(readOnly = true)` az osztályon

Minden metódus tranzakcióban fut, az olvasók csak olvasási módban. A módosító metódusokon külön `@Transactional` van. **A kapcsolatok lusta betöltése (LAZY) is ezért működik:** a `course.getStudents()` a tranzakción belül még elérheti az adatbázist.

## 4. Controller osztályok

| Metódus | HTTP | Útvonal | Válasz |
|---|---|---|---|
| `listAllCourses` | GET | `/api/courses` | 200 |
| `loadCourse` | GET | `/api/courses/{id}` | 200 / 404 |
| `createCourse` | POST | `/api/courses` | **201** / 400 |
| `editCourse` | PUT | `/api/courses/{id}` | 200 / 400 / 404 |
| `deleteCourse` | DELETE | `/api/courses/{id}` | **204** / 404 |

A `/api/students` ugyanígy működik.

**REST elvek röviden:**
- A cím az erőforrást jelöli (főnév, többes szám), a művelet a HTTP metódus.
- GET olvas, POST létrehoz, PUT módosít, DELETE töröl.
- Új elemnél 201 Created, törlésnél 204 No Content, mert nincs válasz-tartalom.

**A `StudentController` `StudentDTO`-t kap** a mentésnél, ahogy a feladat előírja, a service viszont `SaveStudentDTO`-t vár. Ezt az átalakítást is a ModelMapper végzi, nem kézzel:

```java
return this.studentService.createStudent(this.modelMapper.map(dto, SaveStudentDTO.class));
```

**CORS:** a `@CrossOrigin(origins = "http://localhost:4200")` engedi, hogy az Angular a 4200-as portról hívja a backendet. Nélküle a böngésző blokkolná a kérést.

## 5. Entitás kapcsolat

```java
@ManyToMany
@JoinTable(name = "course_student",
        joinColumns = @JoinColumn(name = "course_id"),
        inverseJoinColumns = @JoinColumn(name = "student_id"))
private Set<Student> students = new HashSet<>();
```

A `course_student` kapcsolótáblát az `init-db.sql` már létrehozta. Ez N–N kapcsolat: egy kurzuson több hallgató, egy hallgató több kurzuson.

- **A `Course` a gazda,** itt van a `@JoinTable`.
- **A `Student` oldalon** `@ManyToMany(mappedBy = "students")` van. Ez csak a visszafelé irány, a hallgató törlésénél kell.

| Metódus | HTTP | Útvonal |
|---|---|---|
| `listEnrolledStudents` | GET | `/api/courses/{courseId}/students` |
| `enrollStudent` | **PUT** | `/api/courses/{courseId}/students/{studentId}` |
| `dropStudent` | DELETE | `/api/courses/{courseId}/students/{studentId}` |

**Miért PUT a felvétel?** A PUT idempotens: többször meghívva is ugyanaz az eredmény, a hallgató fel van véve. Mivel `Set`-ről van szó, a második felvétel nem hoz létre duplikátumot. A Gyak10 `addGenre` metódusa is így működik. A POST is elfogadható lenne.

**Figyelj a paraméterek sorrendjére:** a feladatban `enrollStudent(Long studentId, Long courseId)` szerepel, előbb a hallgató, az útvonalban viszont előbb a kurzus jön. A `@PathVariable` név szerint párosít, így ez nem okoz gondot.

**Kivétel a nem felvett hallgatóra:** ha a hallgató nincs a kurzuson, a `dropStudent` 404-et ad. Ezt a feladat nem írja elő, de így látszik, ha valami nem stimmel.

**Hallgató törlése:** ha a hallgató valamelyik kurzuson szerepel, a kapcsolótábla idegen kulcsa megakadályozná a törlést. Ezért előbb minden kurzusból kivesszük:

```java
student.getCourses().forEach(course -> course.getStudents().remove(student));
this.studentRepository.delete(student);
```

## 6. Dokumentáció és validáció

**OpenAPI:** a springdoc a controllerekből magától elkészíti a dokumentációt. A leírásokat annotációkkal adjuk meg:

| Annotáció | Hol | Mire |
|---|---|---|
| `@Tag(name, description)` | Controller osztály | A controller csoportja és leírása |
| `@Operation(summary, description)` | Metódus | Mit csinál a végpont |
| `@ApiResponse(responseCode, description)` | Metódus | Milyen válaszok lehetnek |
| `@Parameter(description, example)` | Paraméter | Az útvonal-paraméter leírása |
| `@Schema(description, example)` | DTO mező | A mező leírása |

Megtekintés: http://localhost:8082/docs

**Validáció:**

```java
@NotBlank(message = "A név nem lehet üres.")
private String name;

@NotBlank(message = "Az e-mail cím nem lehet üres.")
@Email(message = "Érvénytelen e-mail cím.")
private String email;
```

- A `@NotBlank` a csak szóközből álló szöveget is elutasítja, a `@NotNull` nem.
- **A `@Valid` kell a controller paraméterére is,** különben az annotációk nem futnak le.
- Ehhez a `spring-boot-starter-validation` függőség kell.

Hibánál az `ApiExceptionHandler` mezőnként adja vissza a hibát:

```json
{"status":400,"detail":"Hibás adatok","errors":{"name":"A név nem lehet üres.","email":"Érvénytelen e-mail cím."}}
```

Foglalt e-mail címre 409 Conflict a válasz, mert a `student.email` oszlop egyedi.

## 7. Angular listázó képernyő

| Fájl | Változás |
|---|---|
| `app.config.ts` | `provideHttpClient()`: nélküle a `CourseService` nem kapná meg a `HttpClient`-et |
| `app.routes.ts` | `courses` útvonal a listára, a kezdőoldal ide irányít |
| `app.html` | `<app-header/>`: a kiindulóban nem volt benne |
| `header.html`, `header.ts` | A cím a Neptun-kóddal, és egy `routerLink="/courses"` gomb |
| `course-list.component.*` | Táblázat Id és Név oszloppal |

```typescript
readonly courses = signal<CourseDto[]>([]);

ngOnInit(): void {
  this.courseService.listCourses().subscribe({
    next: courses => this.courses.set(courses),
    error: () => this.error.set('Nem sikerült betölteni a kurzusokat. Fut a backend?')
  });
}
```

```html
@for (course of courses(); track course.id) {
  <tr><td>{{ course.id }}</td><td>{{ course.name }}</td></tr>
} @empty {
  <tr><td colspan="2">Nincs megjeleníthető kurzus.</td></tr>
}
```

**A `basePath`-on nem kellett módosítani:** a service a `http://localhost:8082/api/courses` címet hívja, és a backend a 8082-es porton fut.

Az `app.spec.ts` eredetileg egy nem létező `h1`-et keresett, ezért a teszt elbukott volna. Átírtam, hogy a fejlécben a Neptun-kódot ellenőrizze.

## 8. Bónusz: Dockerfile

```dockerfile
FROM maven:3-eclipse-temurin-21 AS builder
WORKDIR /build
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=builder /build/target/*.jar app.jar
EXPOSE 8082
ENTRYPOINT ["java", "-jar", "app.jar"]
```

- **Első lépés (`builder`):** Mavenes image-ben lefordítja a projektet, ebből lesz a jar.
- **Második lépés:** csak a JRE és a jar kerül a végső image-be. A Maven és a forráskód nem, ezért kisebb és biztonságosabb.
- **`COPY pom.xml` a forrás előtt:** a függőségek letöltése külön réteg, így kódváltozáskor nem kell újra letölteni őket.
- **`-DskipTests`:** a tesztek az image építésekor nem futnak le.
- **`.dockerignore`:** a `target`, `.git`, `.idea` mappák nem kerülnek a build kontextusába.

```powershell
docker build -t zh-backend-iekoo6 .
```

## Leadás

A feladat szerint egy zip, `zh2-<NEPTUN>` néven, **`target` és `node_modules` nélkül**:

```powershell
cd C:\Patrik\Prog5\zh2-megoldas
Remove-Item -Recurse -Force zh-backend\target, zh-angular\node_modules, zh-angular\dist, zh-angular\.angular -ErrorAction SilentlyContinue
Compress-Archive -Path zh-backend, zh-angular -DestinationPath zh2-IEKOO6.zip
```

## Mit próbáltam ki?

| Mit | Eredmény |
|---|---|
| `mvn clean package` Java 21-gyel, adatbázis és Docker nélkül | Sikeres, a teszt lefut |
| `docker compose up` | Az adatbázis elindul, az `init-db.sql` lefut |
| Az eredeti `/var/lib/postgresql/data` volume a Postgres 18-cal | A konténer hibával leáll |
| Kurzus: lista, betöltés, létrehozás, módosítás, törlés | Működik. A törölt kurzus `archived = true` lett, és eltűnt a listából |
| Validáció: üres név, rossz e-mail | 400, mezőnkénti üzenettel |
| Nem létező id módosítása, törlése | 404 |
| Foglalt e-mail cím | 409 |
| Felvétel, kétszeri felvétel, kivétel, nem létező hallgató vagy archivált kurzus | Működik, 204 / 404 |
| Felvett hallgató törlése | Törlődik, a kapcsolat is |
| Swagger UI és CORS fejléc | Működik |
| `ng build`, `ng test` | Sikeres, 2/2 teszt |
| Angular felület böngészőben | A fejlécben a Neptun-kód, a táblázatban a kurzusok |
| `docker build`, majd a konténer futtatása | Az image elkészül, és a konténerből is működik a `/api/courses` |

**Mit nem próbáltam ki:** a Flutter változatot, mert az Angulart választottam.

## A ZH-n

- **Először fordítsd le az üres projektet.** A hiányzó Lombok miatt a kiinduló kód eleve nem fordul.
- **Indítsd el a compose-t a feladat elején.** Ha nem indul, nézd meg a naplót: `docker compose logs`. Ott derül ki a volume-hiba.
- **Mielőtt leadod, futtasd le a `mvn clean package` parancsot leállított adatbázissal** is. Így derül ki, hogy a javító gépén is fordul-e.
- **A zipből maradjon ki a `target` és a `node_modules`.**
