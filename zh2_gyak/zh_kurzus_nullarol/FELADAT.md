# Kurzuskezelő ZH – nulláról, a mostani szabályokkal

Az eredeti kurzusos ZH (`EREDETI-FELADAT.pdf`) átírva a 12.10-i ZH szabályaira. Saját gyakorlófeladat, nem hivatalos.

**Kiinduló projekt nincs, csak ez a feladatlap és a mellékelt `init-db.sql`.**

## Általános szabályok

- Spring Boot, Java 25, Maven. A JDBC és a JPA alapú megoldások közül szabadon lehet választani, de következetesen.
- **Nem használható Lombok, ModelMapper és MapStruct.**
- Felhasználói felület kizárólag Angularban.
- A dependency injection során, ahol lehetséges, az interface-re hivatkozzon.
- A backend csak akkor értékelhető, ha a `mvn clean package` lefut.
- Leadás: egy zip, `zh2-<NEPTUN-KÓD>.zip` néven, mindkét projekttel, a `target` és a `node_modules` mappa nélkül.

Az alkalmazás két entitást kezel:
- **Course** (kurzus): id, name, archived
- **Student** (hallgató): id, name, email

Egy kurzusra több hallgató, egy hallgató több kurzusra jelentkezhet. Az adatbázisban ezt a `course_student` kapcsolótábla tárolja.

## 1. Docker compose

A mellékelt `init-db.sql` létrehozza az adatbázist és a struktúrát, ezt nem kell módosítania. A compose fájlt Önnek kell megírnia:

- A compose projekt neve tartalmazza a Neptun-kódját. **Ennek hiányában az 1. feladat nem ér pontot!**
- PostgreSQL 17. Felhasználó: `course_manager`, jelszó: `Secret12345678.`, külső port: 5435, belső: 5432.
- Az adatok nevesített volume-ban tárolódjanak.
- Az `init-db.sql` az adatbázis első indulásakor fusson le.
- Az alkalmazás `application.yaml` fájljában állítsa be a kapcsolódási adatokat. Az adatbázis neve az `init-db.sql`-ből derül ki.

Ha más portot kell használnia, a compose fájlban a port mellé kommentként írja be az elvárt beállítást.

## 2. Repository osztályok

Készítse el a `CourseRepository` és a `StudentRepository` osztályt a választott technológiával. Mindkettő valósítsa meg:

1. Összes entitás listázása
2. Egy entitás lekérdezése azonosító alapján
3. Entitás mentése
4. Entitás törlése

Kurzus törlésekor a rekord ne törlődjön, hanem az `archived` flag állítódjon `true`-ra. A `CourseRepository`-nak ezért nem kell külön törlő metódust tartalmaznia.

A `CourseRepository` tartalmazza továbbá:
1. Az összes nem archivált kurzus listázása, azonosító szerint növekvő sorrendben.

A `StudentRepository` tartalmazza továbbá:
1. Hallgató keresése e-mail-cím alapján.

## 3. Service osztályok

**CourseService:**
1. `public List<CourseDTO> listAllCourses()`: csak a nem archivált kurzusok
2. `public CourseDTO loadCourse(Long id)`
3. `public CourseDTO createCourse(SaveCourseDTO dto)`
4. `public CourseDTO updateCourse(Long id, SaveCourseDTO dto)`
5. `public void deleteCourse(Long id)`: archiválás

Az `archived` oszlopon NOT NULL megkötés van. Új kurzus mentésekor adjon meg default értékként `false`-t. Archivált kurzus nem tölthető be, nem módosítható és nem törölhető újra: ilyenkor úgy kell viselkednie, mintha nem létezne.

**StudentService:**
1. `public List<StudentDTO> listAllStudents()`
2. `public StudentDTO loadStudent(Long id)`
3. `public StudentDTO createStudent(SaveStudentDTO dto)`
4. `public StudentDTO updateStudent(Long id, SaveStudentDTO dto)`
5. `public void deleteStudent(Long id)`

Az e-mail-cím egyedi. Létrehozáskor és módosításkor ellenőrizze, hogy nincs-e már másik hallgató a megadott e-mail-címmel. Ha van, dobjon kivételt!

Meglévő entitás módosításakor és törlésekor ellenőrizze, hogy az azonosító alapján létezik-e. Ha nem létezik, dobjon kivételt!

A service-ek nem fogadhatnak és nem adhatnak vissza entitást, csak DTO-t.

## 4. Controller osztályok

Készítse el a `CourseController` és a `StudentController` osztályt. Az útvonalakat és a HTTP-metódusokat a REST elvei alapján kell megadnia. Minden útvonal a `/api` előtag alatt legyen.

**CourseController:**
- `public List<CourseDTO> listAllCourses()`
- `public CourseDTO loadCourse(Long id)`
- `public CourseDTO createCourse(SaveCourseDTO dto)`
- `public CourseDTO editCourse(Long id, SaveCourseDTO dto)`
- `public void deleteCourse(Long id)`

**StudentController:**
- `public List<StudentDTO> listAllStudents()`
- `public StudentDTO loadStudent(Long id)`
- `public StudentDTO createStudent(SaveStudentDTO dto)`
- `public StudentDTO editStudent(Long id, SaveStudentDTO dto)`
- `public void deleteStudent(Long id)`

## 5. Entitás kapcsolat – kurzusfelvétel

Készítsen három új endpointot a `CourseController`-be, és a hozzájuk tartozó metódusokat a `CourseService`-be. Az útvonalakat és a HTTP-metódust a REST elvei alapján kell megválasztania.

- `public List<StudentDTO> listEnrolledStudents(Long courseId)`: a kurzus összes hallgatója
- `public void enrollStudent(Long courseId, Long studentId)`: a hallgató felvétele a kurzusra
- `public void dropStudent(Long courseId, Long studentId)`: a felvétel megszüntetése

Felvételkor és leadáskor ellenőrizze, hogy a kurzus és a hallgató is létezik. Felvételkor ezen felül kivételt kell dobni, ha a hallgató már fel van véve a kurzusra.

Hallgató törlésekor a kurzusfelvételei is szűnjenek meg.

## 6. Dokumentáció, validáció, hibakezelés

- A szükséges OpenAPI függőség segítségével írjon rövid szöveges leírást mindkét controller osztályhoz és azok összes metódusához.
- Szöveges mező nem menthető üres értékkel, az e-mail-címnek érvényesnek kell lennie.
- A hibákhoz értelmes HTTP-státuszkód tartozzon (400, 404, 409).

## 7. Angular felület

A backend a 8082-es porton fusson.

1. **Header:** tartalmazza a Neptun-kódját és egy hivatkozást a kurzusok listájára.
2. **Kurzuslista:** a `/api/courses` endpointot hívja, és táblázatban jeleníti meg a kurzusokat. Oszlopok: azonosító, név.
3. **Hallgatók oldal:** a lista minden sorában legyen egy hivatkozás, amely a kurzus hallgatóinak oldalára navigál (útvonal: `/courses/:id/students`). Az oldal az útvonalból olvassa ki az azonosítót, a `/api/courses/{courseId}/students` endpointot hívja, és táblázatban jeleníti meg a hallgatók nevét és e-mail-címét. Ha a kurzusra még senki nem jelentkezett, a táblázat helyett jelenjen meg egy erre utaló szöveg.

A navigációt Angular Routerrel valósítsa meg. A CORS-hibát a backend oldalon oldja meg.

---

### Mi változott az eredetihez képest?

| Eredeti | Most |
|---|---|
| kiinduló projekt volt | nincs, csak az `init-db.sql` |
| Lombok használható | **tilos** |
| kötelező a ModelMapper vagy a MapStruct | **tilos**, kézi `from()` |
| `StudentController` `StudentDTO`-t kapott mentésnél | egységesen `SaveStudentDTO` |
| `enrollStudent(studentId, courseId)` | `enrollStudent(courseId, studentId)`, az útvonal sorrendjében |
| e-mail egyediség: csak az adatbázis védte | kivétel létrehozáskor és módosításkor (mint a 12.10-i ZH-n) |
| Angular: csak lista | lista + hallgatók oldal (mint a 12.10-i ZH-n) |
| bónusz: Dockerfile | kimaradt (a 12.10-i ZH-n nem volt) |
| Postgres 18 | Postgres 17 |
