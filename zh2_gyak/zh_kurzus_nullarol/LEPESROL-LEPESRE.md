# Kurzuskezelő nulláról – lépésről lépésre

A feladat a [FELADAT.md](FELADAT.md) (az eredeti kurzusos ZH a mostani szabályokra átírva), a kapott fájl az [init-db.sql](init-db.sql), a kész kód a `megoldas` mappában van.

A menet ugyanaz, mint az önkéntes projektnél (`zh_nullarol/LEPESROL-LEPESRE.md`), és a közös sablonok az [OSSZEFOGLALO-ZH.md](../OSSZEFOGLALO-ZH.md)-ben vannak. **Itt csak azt írom le, ami ennél a feladatnál más**, mert ezekben különbözik a rendezvénykezelőtől és az önkéntes projekttől.

**Kipróbálva:** a `mvn clean package` adatbázis nélkül sikeres, minden végpont és az Angular működik.

---

## 0. Az `init-db.sql` olvasása: itt három dolog más

```sql
CREATE DATABASE course_db OWNER course_manager ENCODING 'UTF8';
\connect course_db;

CREATE TABLE IF NOT EXISTS student (id SERIAL PRIMARY KEY, name VARCHAR(255) NOT NULL, email VARCHAR(255) UNIQUE NOT NULL);
CREATE TABLE IF NOT EXISTS course  (id SERIAL PRIMARY KEY, name VARCHAR(255) NOT NULL, archived boolean NOT NULL DEFAULT false);
CREATE TABLE course_student (
    student_id SERIAL NOT NULL, course_id SERIAL NOT NULL,
    PRIMARY KEY (student_id, course_id),
    CONSTRAINT FK_STUDENT FOREIGN KEY (student_id) REFERENCES student(ID),
    CONSTRAINT FK_COURSE  FOREIGN KEY (course_id)  REFERENCES course(ID));
```

| Amit látsz | Ami következik | Ellentétben a rendezvénykezelővel |
|---|---|---|
| **van `CREATE DATABASE course_db`** | a compose-ba **NEM kell `POSTGRES_DB`**; az adatbázis neve `course_db` (a yaml-ba ez kell) | ott nem volt, ott kellett |
| **`SERIAL`**, nem `BIGSERIAL` | futáskor a `Long id` működik, de a `validate` próba itt hibát ad (lásd 4.) | ott `BIGSERIAL` volt |
| **nincs `ON DELETE CASCADE`** a kapcsolótáblán | hallgató törlése előtt **kézzel ki kell venni a kurzusaiból** → a `Student`-be kell a `mappedBy` oldal | ott volt cascade, ott nem kellett |
| `archived ... DEFAULT false` | a Java-ban ettől még be kell állítani: a Hibernate a `null`-t is beírná | ott nem volt `DEFAULT` |
| **a mintaadatban nincs kurzusfelvétel** | az Angular hallgatók oldala elsőre mindenhol üres. Teszteléshez előbb vegyél fel valakit a Swaggerben | ott volt |
| a 3. kurzus `archived = true` | a listában nem jelenhet meg, és 404-et kell adnia | |

## 1. Projekt
Ugyanúgy, mint eddig: IntelliJ → *Spring Boot*, Maven, Java 25, YAML. Package: `hu.mik.pte.prog5.zh`. Függőségek: Spring Web, Spring Data JPA, Validation, PostgreSQL Driver, SpringDoc OpenAPI. `ProjectUtils` hibánál a wrapperben 3.10.2.

## 2. Docker
[docker-compose.yml](megoldas/zh-backend/docker-compose.yml)
```yaml
name: zh-kurzus-iekoo6

services:
  postgres:
    image: postgres:17
    environment:
      # POSTGRES_DB nem kell: az init-db.sql maga hozza letre a course_db-t
      POSTGRES_USER: course_manager
      POSTGRES_PASSWORD: Secret12345678.
    ports:
      - "5435:5432"
    volumes:
      - ./docker/init-db.sql:/docker-entrypoint-initdb.d/init-db.sql:ro
      - pgdata:/var/lib/postgresql/data

volumes:
  pgdata:
```

⚠️ **Kipróbáltam, mi történik, ha mégis beírod a `POSTGRES_DB: course_db`-t:** a Postgres előbb létrehozza az adatbázist, aztán az SQL első sora újra megpróbálja, és **a konténer leáll**:
```text
psql:/docker-entrypoint-initdb.d/init-db.sql:4: ERROR:  database "course_db" already exists
```
A `docker compose ps`-ben `Exited` lesz. **Szabály: ha az SQL-ben van `CREATE DATABASE`, a `POSTGRES_DB` nem kell; ha nincs, kell.**

Ellenőrzés: `docker compose exec postgres psql -U course_manager -d course_db -c "\dt"`, három tábla.

## 3. `application.yaml`
Mint eddig, csak `url: jdbc:postgresql://localhost:5435/course_db` és **`server.port: 8082`** (a feladat így kéri). [Teljes fájl](megoldas/zh-backend/src/main/resources/application.yaml)

## 4. Entitások
[Course.java](megoldas/zh-backend/src/main/java/hu/mik/pte/prog5/zh/entity/Course.java) · [Student.java](megoldas/zh-backend/src/main/java/hu/mik/pte/prog5/zh/entity/Student.java)

A szokásos recept (mezők, `protected` üres konstruktor, konstruktor `id` nélkül, getterek, setterek). Ami itt más:

**A `Course` a gazda** (a végpontok kurzusból indulnak):
```java
@ManyToMany
@JoinTable(name = "course_student",
        joinColumns = @JoinColumn(name = "course_id"),
        inverseJoinColumns = @JoinColumn(name = "student_id"))
private Set<Student> students = new HashSet<>();
```

**A `Student`-be kell a visszafelé irány is**, mert nincs cascade:
```java
@ManyToMany(mappedBy = "students")
private Set<Course> courses = new HashSet<>();
```
Az önkéntes projektnél ez nem kellett, mert ott az adatbázis törölte a kapcsolatokat.

**A `validate` próba itt nem használható.** Az `--spring.jpa.hibernate.ddl-auto=validate` argumentummal az alkalmazás nem indul el:
```text
Schema validation: wrong column type encountered in column [id] in table [course]
```
Az ok: a `SERIAL` 32 bites (`Integer`), a feladat szignatúrái viszont `Long id`-t kérnek. **Futás közben ez nem okoz gondot**, az alkalmazás és minden végpont rendben működik. Itt a mezőneveket a Swaggerrel ellenőrizd, vagy a próbához ideiglenesen írd `Integer`-re az `id` típusát.

## 5. Repositoryk
```java
public interface CourseRepository extends JpaRepository<Course, Long> {
    List<Course> findByArchivedFalseOrderByIdAsc();
}

public interface StudentRepository extends JpaRepository<Student, Long> {
    Optional<Student> findByEmail(String email);
}
```

## 6. DTO-k
`CourseDTO(Long id, String name)`: **az `archived` nincs benne**, mert a kliensnek nem kell (a lista úgyis csak a nem archiváltakat adja). `SaveCourseDTO(name)`, `StudentDTO(id, name, email)`, `SaveStudentDTO(name, email)`, mind `from()`-mal, ahol kimenő.

## 7. Service-ek
[CourseService.java](megoldas/zh-backend/src/main/java/hu/mik/pte/prog5/zh/service/CourseService.java) · [StudentService.java](megoldas/zh-backend/src/main/java/hu/mik/pte/prog5/zh/service/StudentService.java)

**Az archivált kurzus „nem létezik”:** a `getCourse` kiszűri, így a betöltés, a módosítás, az újratörlés és a felvétel is 404-et ad rá:
```java
private Course getCourse(Long id) {
    return courseRepository.findById(id)
            .filter(course -> !course.getArchived())
            .orElseThrow(() -> new NotFoundException("Nem létező kurzus: " + id));
}
```

**A hallgató törlése cascade nélkül:**
```java
@Transactional
public void deleteStudent(Long id) {
    Student student = getStudent(id);
    student.getCourses().forEach(course -> course.getStudents().remove(student));   // a GAZDA oldalon!
    studentRepository.delete(student);
}
```
Az első sor nélkül egy felvett hallgató törlésénél idegenkulcs-hiba jön (`violates foreign key constraint "fk_student"`).

**A felvétel:** két `get` (404), majd ha már fel van véve, `ConflictException` (409), végül `add`. Itt nincs lemondás és kapacitás, csak ez az egy szabály.

## 8. Controllerek
`/api/courses` és `/api/students`, mint eddig. A felvétel: `PUT /api/courses/{courseId}/students/{studentId}`, a kivétel ugyanez `DELETE`-tel.

| # | Kérés | Elvárt |
|---|---|---|
| 1 | `GET /api/courses` | 1, 2 (a 3. archivált) |
| 2 | `GET /api/courses/3` | **404** |
| 3 | `PUT /api/courses/1/students/2`, majd még egyszer | 204, majd **409** |
| 4 | `PUT /api/courses/3/students/2` | 404 (archivált) |
| 5 | `DELETE /api/courses/1/students/2`, majd még egyszer | 204, majd 404 |
| 6 | `POST /api/courses` → `DELETE` → `DELETE` | 201 → 204 → **404** |
| 7 | `POST /api/students` foglalt e-maillel | 409 |
| 8 | egy felvett hallgató törlése, majd a kurzus hallgatói | 204, és eltűnt a listából |

## 9. Angular
Ugyanaz a szerkezet, mint az önkéntes projektnél: `header`, `courses-page`, `students-page`, `course-api`, `models.ts`. A `basePath` itt **`http://localhost:8082/api`**.

**Mielőtt megnézed a hallgatók oldalát,** vegyél fel 1-2 hallgatót egy kurzusra a Swaggerben, mert a mintaadatban nincs felvétel.
