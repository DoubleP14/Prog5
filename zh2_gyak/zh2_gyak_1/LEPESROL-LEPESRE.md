# ZH2 (kurzus–hallgató) – lépésről lépésre

> ⚠️ **RÉGI FORMÁTUM.** Ez még a kiinduló projektes ZH, **Lombokkal és ModelMapperrel**, Spring Boot 3.5-tel és Java 21-gyel. A mostani szabályok szerint (Lombok, ModelMapper és MapStruct nélkül, kiinduló projekt nélkül) átírt változat: **[`../zh_kurzus_nullarol`](../zh_kurzus_nullarol)**. A régi feladatlap miatt maradt meg, mintának **ne** ezt használd.

Ez a jegyzet abban a sorrendben megy végig a ZH-n, ahogy együtt csináltuk: minden lépésnél a **kész fájl**, a **magyarázat**, az **ellenőrzés** és a **gyakori hibák**. A rövid áttekintés a `MAGYARAZAT.md`-ben van, a teljes kész kód a `zh-backend` és `zh-angular` mappában.

**Hogyan használd:** csomagold ki a két eredeti zipet egy új mappába, és csináld végig egyedül. Ebbe a jegyzetbe csak akkor nézz, ha elakadsz, és jegyezd fel, hol akadtál el.

## Tartalom

- [0. Előkészület](#0-előkészület)
- [1. Docker compose](#1-docker-compose)
- [2. pom.xml, application.yaml, entitások, repositoryk](#2-pomxml-applicationyaml-entitások-repositoryk)
- [3. ModelMapper és service-ek](#3-modelmapper-és-service-ek)
- [4. Controllerek](#4-controllerek)
- [5. Kurzus–hallgató kapcsolat](#5-kurzushallgató-kapcsolat)
- [6. Dokumentáció és validáció](#6-dokumentáció-és-validáció)
- [7. Angular listázó képernyő](#7-angular-listázó-képernyő)
- [8. Bónusz: Dockerfile](#8-bónusz-dockerfile)
- [Leadás](#leadás)
- [Stratégia a ZH-n](#stratégia-a-zh-n)
- [Hibakeresés általában](#hibakeresés-általában)

---

## 0. Előkészület

1. **Docker Desktop indítása elsőként**, mert lassan indul. Amíg nem fut (a bálna ikon mozog), a `docker` parancsok ezt írják: `failed to connect to the docker API ... dockerDesktopLinuxEngine`.
2. **Kicsomagolás új mappába** (az eredetit ne írd felül, hogy újra tudd kezdeni):
   ```powershell
   mkdir C:\Patrik\Prog5\gyakorlas-kurzus
   Expand-Archive $HOME\Downloads\zh-backend.zip C:\Patrik\Prog5\gyakorlas-kurzus
   Expand-Archive $HOME\Downloads\zh-angular.zip C:\Patrik\Prog5\gyakorlas-kurzus
   ```
   Intézőből is megy (jobb klikk → *Összes kibontása*). Figyelj, hogy ne legyen dupla mappa (`zh-backend\zh-backend\pom.xml`): azt a mappát nyisd meg, amelyikben közvetlenül a `pom.xml` van.
3. **IntelliJ:** *File → Open* → `zh-backend` → *Trust Project*. Várd meg, amíg jobb lent eltűnik a csík (Maven letölti a függőségeket, az IntelliJ indexel).
4. **Java 21:** *File → Project Structure → Project → SDK* = 21 (temurin-21). A terminálod alapból Java 17-et használ, az IntelliJ a saját beállítását.
5. **Körülnézés, mielőtt bármihez nyúlsz** (3 perc, a ZH-n is):

| Fájl | Mit veszel észre |
|---|---|
| `develop/docker-compose.yml` | hiányos (1. feladat) |
| `develop/init-db.sql` | **ebből látod a táblákat és kapcsolatokat**: `student`, `course`, `course_student` |
| `entity/*.java`, `dto/*.java` | csak mezők, se annotáció, se getter/setter |
| `service/CourseService.java` | importálja a `lombok`-ot, de a `pom.xml`-ben nincs Lombok → **piros, nem fordul** |
| `application.yaml` | `localhost:5432` – rossz port |
| `controller/CourseController.java` | a `@CrossOrigin` már benne van |

---

## 1. Docker compose

**Feladat:** projektnév Neptun-kóddal (különben 0 pont), felhasználó `course_manager`, jelszó `Secret12345678.`, port külső 5435 / belső 5432.

### Kész fájl: `develop/docker-compose.yml`

```yaml
# A projekt neve: kisbetuvel, a neptun koddal (kulonben 0 pont)
name: zh-backend-iekoo6

services:
  postgres:
    image: postgres:18-alpine

    # Ezekbol hozza letre a Postgres az elso indulaskor a felhasznalot.
    # Az init-db.sql "OWNER course_manager"-t var, ezert pont ez a nev kell.
    environment:
      POSTGRES_USER: course_manager
      POSTGRES_PASSWORD: Secret12345678.

    # "KULSO:BELSO" -> a gepedrol localhost:5435-on ered el,
    # a kontenerben a Postgres a szokasos 5432-n figyel
    ports:
      - "5435:5432"

    volumes:
      # Postgres 18-tol az adatok helye /var/lib/postgresql (NEM .../data),
      # a regi utvonallal a kontener el sem indul
      - pgdata:/var/lib/postgresql
      # Az elso indulaskor (ures volume-nal) lefut: tablak + demoadatok
      - ./init-db.sql:/docker-entrypoint-initdb.d/init-db.sql:ro

volumes:
  pgdata:
```

### Mi változott és miért

| Sor | Eredeti | Javított | Miért |
|---|---|---|---|
| `name` | `zh-backend-<NEPTUN-KÓD>` | `zh-backend-iekoo6` | ezért jár pont; **csak kisbetűs lehet** (`project name must not contain uppercase characters`) |
| `environment` | hiányzott | `POSTGRES_USER`, `POSTGRES_PASSWORD` | a feladat kéri, és az `init-db.sql` erre a felhasználóra épít (`OWNER course_manager`) |
| `ports` | `"5555:4444"` | `"5435:5432"` | formátum: `"KÜLSŐ:BELSŐ"`; az idézőjel kell, mert a YAML a `xx:yy` számot félreértheti |
| volume | `/var/lib/postgresql/data` | `/var/lib/postgresql` | **rejtett csapda**, lásd lent |

**A sorok szerepe:** `services` = a konténerek listája; `image` = melyik kész image-ből induljon (Docker Hubról tölti le); `environment` = környezeti változók; `ports` = port kivezetése a gépedre; az első volume sor a `pgdata` nevesített volume-ot csatolja (így az adat megmarad a konténer törlése után is); a második bemásolja az `init-db.sql`-t abba a mappába, amit a Postgres első induláskor lefuttat (`:ro` = csak olvasható); a legalsó `volumes: pgdata:` deklarálja a nevesített volume-ot.

### A „régi útvonal” – Postgres 18 csapda

```text
pgdata          :   /var/lib/postgresql/data
└─ a volume neve    └─ mappa a KONTÉNEREN BELÜL (Linux), nem a C:\ meghajtód
```

- Postgres 17-ig az adatok a `/var/lib/postgresql/data` mappában voltak, ezért szerepel így a kiinduló projektben.
- **A 18-astól** egy verziószámos almappába kerülnek (`/var/lib/postgresql/18/docker`), ezért a volume-ot egy szinttel feljebb kell csatolni.
- A régi útvonallal a konténer szándékosan leáll, a `docker compose logs`: `Error: in 18+, these Docker images are configured to store database data in a format ...`, a `docker compose ps` pedig `Exited` vagy üres.

| Image | Volume útvonal |
|---|---|
| `postgres:18-alpine` (ahogy a kiindulóban) | `pgdata:/var/lib/postgresql` ← **ez a tisztább** |
| `postgres:17-alpine` (ha visszaállítod) | `pgdata:/var/lib/postgresql/data` + komment, hogy miért |

**Ha más portot kell használnod**, a feladat kéri, hogy kommentben írd mellé az elvártat:
```yaml
    ports:
      - "5436:5432"   # elvart: "5435:5432", az 5435 foglalt volt a gepemen
```

### Az `application.yaml` portja

```yaml
url: jdbc:postgresql://localhost:5435/course_db
```
5432 helyett 5435, mert a compose ezen adja ki; az adatbázis neve `course_db`, mert az `init-db.sql` ezt hozza létre. (A JPA-s sorok a 2. lépésben jönnek.)

### Indítás és ellenőrzés

A Docker Desktopban **nem kell kézzel konténert létrehozni** – azt a `docker compose up -d` csinálja a yml alapján. A Docker Desktop csak a motort futtatja és megmutatja, mi fut.

IntelliJ terminál (*View → Tool Windows → Terminal*):
```powershell
cd develop
docker compose up -d      # letolti az image-et, letrehozza a volume-ot es a kontenert, lefuttatja az init-db.sql-t
docker compose ps         # STATUS: Up ...
docker compose logs       # ha nem Up: itt a hiba oka
docker compose down -v    # ha elrontottad: konteer + volume torlese, a kovetkezo up ujra lefuttatja az init-db.sql-t
```

- `-d` = detached, a háttérben fut, visszakapod a terminált.
- **Az `init-db.sql` csak üres volume-nál fut le.** Ha egyszer rossz beállítással indult el, a javítás után `down -v` kell.
- Docker Desktopban: *Containers* alatt a `zh-backend-iekoo6` csoport, benne a `postgres-1` (zöld pötty = fut). *Logs* fül végén: `database system is ready to accept connections`. *Volumes* alatt a `zh-backend-iekoo6_pgdata`.

### Az adatbázis megnézése

```powershell
docker compose exec postgres psql -U course_manager -d course_db -c "select * from course order by id;"
docker compose exec postgres psql -U course_manager -d course_db -c "select * from course_student;"
```
(A `develop` mappában állva.) IntelliJ Ultimate-ben: *Database* → **+** → *PostgreSQL*, host `localhost`, port `5435`, user `course_manager`, jelszó `Secret12345678.`, adatbázis `course_db`.

---

## 2. pom.xml, application.yaml, entitások, repositoryk

Választott technológia: **Spring Data JPA** (a feladat megengedi, és ezzel a legkevesebb a kód).

### 2.1 `pom.xml` – `<dependencies>` és `<build>`

A fájl eleje (`<parent>` 3.5.8, `<java.version>21</java.version>`) marad.

```xml
	<dependencies>
		<dependency>
			<groupId>org.springframework.boot</groupId>
			<artifactId>spring-boot-starter-web</artifactId>
		</dependency>

		<!-- UJ – 2. feladat: Spring Data JPA (JpaRepository, @Entity, Hibernate) -->
		<dependency>
			<groupId>org.springframework.boot</groupId>
			<artifactId>spring-boot-starter-data-jpa</artifactId>
		</dependency>

		<!-- UJ – 6. feladat: validacio (@NotBlank, @Email, @Valid) -->
		<dependency>
			<groupId>org.springframework.boot</groupId>
			<artifactId>spring-boot-starter-validation</artifactId>
		</dependency>

		<!-- UJ – 3. feladat: entitas <-> DTO atalakitas (kezi mapping = 0 pont) -->
		<dependency>
			<groupId>org.modelmapper</groupId>
			<artifactId>modelmapper</artifactId>
			<version>3.2.4</version>
		</dependency>

		<!-- UJ – a CourseService mar importalja, de hianyzott: enelkul nem fordul -->
		<dependency>
			<groupId>org.projectlombok</groupId>
			<artifactId>lombok</artifactId>
			<optional>true</optional>
		</dependency>

        <dependency>
            <groupId>org.springdoc</groupId>
            <artifactId>springdoc-openapi-starter-webmvc-ui</artifactId>
            <version>2.8.14</version>
        </dependency>
		<dependency>
			<groupId>org.springframework.boot</groupId>
			<artifactId>spring-boot-devtools</artifactId>
			<scope>runtime</scope>
			<optional>true</optional>
		</dependency>
		<dependency>
			<groupId>org.postgresql</groupId>
			<artifactId>postgresql</artifactId>
			<scope>runtime</scope>
		</dependency>
		<dependency>
			<groupId>org.springframework.boot</groupId>
			<artifactId>spring-boot-starter-test</artifactId>
			<scope>test</scope>
		</dependency>
    </dependencies>

	<build>
		<plugins>
			<!-- UJ – a Lombok annotacio-feldolgozoja: forditaskor ez generalja a gettereket stb. -->
			<plugin>
				<groupId>org.apache.maven.plugins</groupId>
				<artifactId>maven-compiler-plugin</artifactId>
				<configuration>
					<annotationProcessorPaths>
						<path>
							<groupId>org.projectlombok</groupId>
							<artifactId>lombok</artifactId>
						</path>
					</annotationProcessorPaths>
				</configuration>
			</plugin>
			<plugin>
				<groupId>org.springframework.boot</groupId>
				<artifactId>spring-boot-maven-plugin</artifactId>
				<!-- UJ – a Lombok csak forditaskor kell, a kesz jar-ba ne keruljon bele -->
				<configuration>
					<excludes>
						<exclude>
							<groupId>org.projectlombok</groupId>
							<artifactId>lombok</artifactId>
						</exclude>
					</excludes>
				</configuration>
			</plugin>
		</plugins>
	</build>
```

| Függőség | Mire | Feladat |
|---|---|---|
| `spring-boot-starter-data-jpa` | Hibernate + `JpaRepository` | 2. |
| `spring-boot-starter-validation` | `@NotBlank`, `@Email`, `@Valid` | 6. |
| `modelmapper` | DTO ↔ entitás | 3. |
| `lombok` | getter/setter/konstruktor generálás | mindenhol |

- **Mind a négyet egyszerre** vedd fel, hogy ne kelljen háromszor a `pom.xml`-hez nyúlni.
- **Verzió:** a Spring-es függőségeknek és a Lomboknak a `<parent>` adja; a **ModelMapper nem Spring-projekt**, annak kézzel kell (`3.2.4`).
- **`annotationProcessorPaths`:** a Lombok fordítás közben írja meg a kódot. Ha kimarad, előfordulhat, hogy az IntelliJ-ben minden zöld, de a `mvn clean package` „cannot find symbol: getName()” hibával elbukik → **0 pont a backendre**.
- **Mentés után töltsd újra a Mavent:** jobb felül a kis „m” ikon frissítő nyíllal (*Load Maven Changes*) vagy **Ctrl+Shift+O**. Enélkül a `lombok` import piros marad.

### 2.2 `application.yaml`

```yaml
spring:
  application:
    name: zh
  datasource:
    driver-class-name: org.postgresql.Driver
    # 5432 helyett 5435: a compose ezen a porton adja ki az adatbazist
    url: jdbc:postgresql://localhost:5435/course_db
    username: course_manager
    password: Secret12345678.
  jpa:
    # A tablakat az init-db.sql hozza letre, a Hibernate ne nyuljon hozzajuk
    hibernate:
      ddl-auto: none
    open-in-view: false
    properties:
      hibernate:
        dialect: org.hibernate.dialect.PostgreSQLDialect
        # Indulaskor ne csatlakozzon az adatbazishoz a metaadatokert:
        # igy a "mvn clean package" teszt adatbazis nelkul is lefut
        boot:
          allow_jdbc_metadata_access: false

# 6. feladat: a Swagger UI a /docs cimen
springdoc:
  swagger-ui:
    path: /docs

server:
  port: 8082
```

- **`ddl-auto: none`:** a táblákat az `init-db.sql` hozta létre, a Hibernate ne módosítsa őket.
- **`open-in-view: false`:** csak egy figyelmeztetést kapcsol ki, jó gyakorlat.
- **`dialect` + `allow_jdbc_metadata_access: false` – FONTOS CSAPDA:** a `mvn clean package` közben lefut a `contextLoads` teszt, ami elindítja a Springet; a JPA alapból csatlakozna az adatbázishoz. **A javító gépén nem fut a Dockered** → a teszt és a build elbukik → 0 pont. Ezzel a két sorral a Hibernate nem kérdez rá, eleve tudja, hogy PostgreSQL.
- **YAML behúzás:** csak szóköz, tabulátor nem. A `jpa:` pontosan a `datasource:` alá.

### 2.3 Entitások

Az `init-db.sql` alapján:
```sql
CREATE TABLE student (id SERIAL PRIMARY KEY, name VARCHAR NOT NULL, email VARCHAR UNIQUE NOT NULL);
CREATE TABLE course  (id SERIAL PRIMARY KEY, name VARCHAR NOT NULL, archived boolean NOT NULL DEFAULT false);
```

**`entity/Course.java`** (a 2. feladat végén; a `students` mező az 5.-nél jön):
```java
package hu.mik.pte.prog5.zh.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity                 // ez egy adatbazis-tabla Java megfeleloje
@Table(name = "course") // a tabla neve
@Getter                 // Lombok: minden mezohoz getter
@Setter                 // Lombok: minden mezohoz setter
@NoArgsConstructor      // Lombok: ures konstruktor (a JPA-nak kotelezo)
public class Course {

    // Elsodleges kulcs. SERIAL oszlop -> az adatbazis adja az erteket (IDENTITY)
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    // A feladat: "archived oszlopan null-check van, mentesnel default false"
    @Column(nullable = false)
    private Boolean archived = false;

    // Mentes (INSERT) elott fut le: ha valahogy megis null lett, legyen false
    @PrePersist
    void alapertekek() {
        if (this.archived == null) {
            this.archived = false;
        }
    }
}
```

**`entity/Student.java`** (a `courses` mező az 5.-nél jön):
```java
package hu.mik.pte.prog5.zh.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "student")
@Getter
@Setter
@NoArgsConstructor
public class Student {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, unique = true)
    private String email;
}
```

| Annotáció | Jelentése |
|---|---|
| `@Entity` | az osztály adatbázistáblát képvisel |
| `@Table(name = ...)` | a tábla neve (itt elhagyható lenne, de így egyértelmű) |
| `@Id` | elsődleges kulcs |
| `@GeneratedValue(IDENTITY)` | az id-t az adatbázis adja (`SERIAL`); új mentéskor `null`, a mentés után kitöltődik |
| `@Column(nullable = false)` | leírja, hogy nem lehet NULL (a validációt nem ez végzi, az a 6. feladat) |
| `@PrePersist` | az első mentés előtt automatikusan lefut |

- **Entitáson `@Getter @Setter`, nem `@Data`!** A `@Data` saját `equals/hashCode/toString`-et generál; az 5. feladatnál a kurzus ↔ hallgató kapcsolaton ez végtelen ciklusba fut (`StackOverflowError`). DTO-n viszont nyugodtan jöhet a `@Data`.
- **`archived = false` + `@PrePersist`:** a mező alapértéke az új objektumokra vonatkozik, a `@PrePersist` akkor is megfog, ha a ModelMapper utólag `null`-t írna bele. A 3. feladatban a service-ben is beállítjuk – a javító ott keresi.

### 2.4 Repositoryk

```java
package hu.mik.pte.prog5.zh.repository;

import hu.mik.pte.prog5.zh.entity.Course;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * A JpaRepository mar tartalmazza: findAll (osszes), findById (id alapjan), save (mentes).
 * Kulon torles nem kell: a kurzus torlese csak az archived flaget allitja (a service-ben).
 */
public interface CourseRepository extends JpaRepository<Course, Long> {

    // A metodus nevebol a Spring maga general lekerdezest:
    // SELECT * FROM course WHERE archived = false ORDER BY id ASC
    List<Course> findByArchivedFalseOrderByIdAsc();
}
```

```java
package hu.mik.pte.prog5.zh.repository;

import hu.mik.pte.prog5.zh.entity.Student;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * A JpaRepository mar tartalmazza: findAll, findById, save, deleteById.
 */
public interface StudentRepository extends JpaRepository<Student, Long> {
}
```

| A feladat kérése | Mi adja |
|---|---|
| összes listázása | `findAll()` (örökölt) |
| egy id alapján | `findById(id)` (örökölt, `Optional`-t ad) |
| mentés (új és meglévő) | `save()` (örökölt: id `null` → INSERT, különben UPDATE) |
| törlés | `delete` / `deleteById` (örökölt; **a kurzusnál nem használjuk**, ott archiválás) |
| nem archivált kurzusok | `findByArchivedFalseOrderByIdAsc()` – **ezt neked kell megírni** |

- `JpaRepository<Course, Long>`: entitás + az id típusa. Csak interfészt írsz, az implementációt a Spring készíti el.
- **A metódusnévből generált lekérdezés:** `findBy` + `ArchivedFalse` (`WHERE archived = false`) + `OrderByIdAsc`. Ha elírod a mezőnevet (`findByArchiveFalse`), **az alkalmazás el sem indul**, és a hiba megmondja, melyik tulajdonság nem létezik.
- „Interface-re hivatkozzon”: a repository interfész, így a service-ben automatikusan interfészre hivatkozol.

### Ellenőrzés

1. **Build → Rebuild Project** – ne legyen piros.
2. `ZhApplication` ▶ → a konzolban: `Tomcat started on port 8082` és `Started ZhApplication`. Végpont még nincs, de ha elindul: az entitások illeszkednek, a repository-metódus neve helyes, a beállítások jók.

| Hiba | Ok |
|---|---|
| `package lombok does not exist` | nem töltötted újra a Mavent (Ctrl+Shift+O) |
| `No property 'archive' found for type 'Course'` | elírtad a repository-metódus nevét |
| `Not a managed type: class ...Course` | hiányzik az `@Entity` |
| `release version 21 not supported` | az SDK nem 21-es |
| `mapping values are not allowed here` | rossz behúzás az `application.yaml`-ban |

---

## 3. ModelMapper és service-ek

**Feladat:** a felsorolt service metódusok; az átalakítás **mapping szolgáltatással** (kézi mapping, pl. `dto.setName(entity.getName())` → arra a részre nincs pont); mentéskor `archived = false`; kurzus törlésekor `archived = true`; update és törlés előtt létezés-ellenőrzés, ha nincs → kivétel.

Új csomag: jobb klikk a `hu.mik.pte.prog5.zh` csomagon → *New → Package* (`config`). Új osztály: *New → Java Class*.

### 3.1 DTO-k: Lombok rájuk

A ModelMapper getterekkel/setterekkel és üres konstruktorral dolgozik – nélkülük üres objektumokat adna.

```java
package hu.mik.pte.prog5.zh.dto;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class CourseDTO {
    private Long id;
    private String name;
}
```
Ugyanígy a `SaveCourseDTO` (`id`, `name`), a `StudentDTO` és a `SaveStudentDTO` (`id`, `name`, `email`). A validáció és a `@Schema` a 6. feladatnál kerül rájuk (lásd ott a végleges változatot).

- **DTO = amit a REST API-n küldünk és fogadunk. Kifelé sosem adunk entitást:** lehetnek benne olyan mezők, amiket nem akarunk kiadni (a `CourseDTO`-ban nincs `archived`), és a kapcsolatok JSON-ban végtelen ciklust okozhatnak.

### 3.2 `config/MapperConfig.java`

```java
package hu.mik.pte.prog5.zh.config;

import hu.mik.pte.prog5.zh.dto.SaveCourseDTO;
import hu.mik.pte.prog5.zh.dto.SaveStudentDTO;
import hu.mik.pte.prog5.zh.entity.Course;
import hu.mik.pte.prog5.zh.entity.Student;
import org.modelmapper.ModelMapper;
import org.modelmapper.convention.MatchingStrategies;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class MapperConfig {

    @Bean
    public ModelMapper modelMapper() {
        ModelMapper modelMapper = new ModelMapper();
        // Csak a pontosan azonos nevu mezoket parositja, ne talalgasson
        modelMapper.getConfiguration().setMatchingStrategy(MatchingStrategies.STRICT);

        // A mentesi DTO-k id mezojet NEM masoljuk az entitasba:
        // uj elemnel az adatbazis adja, modositasnal az utvonalbol jon
        modelMapper.typeMap(SaveCourseDTO.class, Course.class)
                .addMappings(m -> m.skip(Course::setId));
        modelMapper.typeMap(SaveStudentDTO.class, Student.class)
                .addMappings(m -> m.skip(Student::setId));
        return modelMapper;
    }
}
```

- **Miért bean?** A ModelMapper egy sima osztály a könyvtárból; a `@Configuration` + `@Bean` azt mondja a Springnek: „hozd létre egyszer, és add oda mindenkinek”. Így a service-ek konstruktoron kapják.
- **`STRICT`:** alapból hasonló nevű mezőket is összepárosít (`name` ↔ `studentName`) – meglepetések elkerülésére.
- **Miért kell kihagyni az id-t?** Ha a kliens `{"id": 1, "name": "Új"}`-t küld: létrehozásnál a `save()` új kurzus helyett **felülírná az 1-est**; módosításnál a `PUT /api/courses/2` törzsében lévő `"id": 1` átírná a betöltött entitás id-jét.
- **Csomag:** a `hu.mik.pte.prog5.zh` alatt legyen, különben a Spring nem találja (`No qualifying bean of type 'org.modelmapper.ModelMapper'`).

### 3.3 `service/NotFoundException.java`

```java
package hu.mik.pte.prog5.zh.service;

// Nem letezo kurzus vagy hallgato. A 4. feladatnal 404-es valasz lesz belole.
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }
}
```
Saját kivétel, hogy később meg tudjuk mondani: „ebből 404 legyen”. `RuntimeException`, hogy ne kelljen mindenhova `throws`.

### 3.4 `service/StudentService.java`

```java
package hu.mik.pte.prog5.zh.service;

import hu.mik.pte.prog5.zh.dto.SaveStudentDTO;
import hu.mik.pte.prog5.zh.dto.StudentDTO;
import hu.mik.pte.prog5.zh.entity.Student;
import hu.mik.pte.prog5.zh.repository.StudentRepository;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service                     // Spring bean: a controller ezt kapja meg injektalva
@RequiredArgsConstructor     // Lombok: konstruktor a final mezokhoz -> konstruktoros injektalas
@Transactional(readOnly = true)
public class StudentService {

    // Interfeszre hivatkozunk (a feladat kerese)
    private final StudentRepository studentRepository;
    private final ModelMapper modelMapper;

    // 1. Osszes hallgato
    public List<StudentDTO> listAllStudents() {
        return this.studentRepository.findAll().stream()
                .map(student -> this.modelMapper.map(student, StudentDTO.class))
                .toList();
    }

    // 2. Egy hallgato id alapjan
    public StudentDTO loadStudent(Long id) {
        return this.modelMapper.map(this.getStudent(id), StudentDTO.class);
    }

    // 3. Uj hallgato
    @Transactional
    public StudentDTO createStudent(SaveStudentDTO dto) {
        Student student = this.modelMapper.map(dto, Student.class);
        return this.modelMapper.map(this.studentRepository.save(student), StudentDTO.class);
    }

    // 4. Modositas: elobb ellenorizzuk, hogy letezik-e
    @Transactional
    public StudentDTO updateStudent(Long id, SaveStudentDTO dto) {
        Student student = this.getStudent(id);
        // A meglevo entitasba masolja a DTO mezoit (az id kimarad, lasd MapperConfig)
        this.modelMapper.map(dto, student);
        return this.modelMapper.map(this.studentRepository.save(student), StudentDTO.class);
    }

    // 5. Torles: elobb ellenorizzuk, hogy letezik-e
    //    (az 5. feladatnal kiegeszul: elobb kivesszuk a kurzusokbol)
    @Transactional
    public void deleteStudent(Long id) {
        Student student = this.getStudent(id);
        this.studentRepository.delete(student);
    }

    // Letezo hallgato, kulonben kivetel.
    // Nem private, mert az 5. feladatnal a CourseService is hasznalja (ugyanabban a csomagban van).
    Student getStudent(Long id) {
        return this.studentRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Nem létező hallgató: " + id));
    }
}
```

- **`@RequiredArgsConstructor` + `final` mezők = konstruktoros dependency injection.** A Lombok legenerálja a konstruktort, a Spring beadja neki a repositoryt és a ModelMappert. Ez a javasolt mód (nem a mezőre tett `@Autowired`).
- **`map(forrás, Cél.class)`** új objektumot hoz létre; **`map(dto, meglévő)`** a meglévőbe írja bele a mezőket – az update-nél ez kell, így a `save()` UPDATE-et futtat, nem INSERT-et.
- **Lista:** `findAll()` → `stream()` → `map(...)` → `toList()`, mert a ModelMapper egyszerre egy objektumot alakít.
- **`getStudent` – a létezés-ellenőrzés egy helyen:** `findById` → `Optional` → `orElseThrow`. A `load`, `update` és `delete` is ezt használja.
- **`@Transactional`:** az osztályon `readOnly = true` (alapból csak olvasunk), az író metódusokon sima `@Transactional` felülírja: vagy minden sikerül, vagy semmi.

### 3.5 `service/CourseService.java`

```java
package hu.mik.pte.prog5.zh.service;

import hu.mik.pte.prog5.zh.dto.CourseDTO;
import hu.mik.pte.prog5.zh.dto.SaveCourseDTO;
import hu.mik.pte.prog5.zh.entity.Course;
import hu.mik.pte.prog5.zh.repository.CourseRepository;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CourseService {

    private final CourseRepository courseRepository;
    private final ModelMapper modelMapper;

    // 1. Csak a nem archivalt ("nem torolt") kurzusok
    public List<CourseDTO> listAllCourses() {
        return this.courseRepository.findByArchivedFalseOrderByIdAsc().stream()
                .map(course -> this.modelMapper.map(course, CourseDTO.class))
                .toList();
    }

    // 2. Egy kurzus
    public CourseDTO loadCourse(Long id) {
        return this.modelMapper.map(this.getCourse(id), CourseDTO.class);
    }

    // 3. Uj kurzus
    @Transactional
    public CourseDTO createCourse(SaveCourseDTO dto) {
        Course course = this.modelMapper.map(dto, Course.class);
        // A feladat: archived NOT NULL, mentesnel default false
        course.setArchived(false);
        return this.modelMapper.map(this.courseRepository.save(course), CourseDTO.class);
    }

    // 4. Modositas
    @Transactional
    public CourseDTO updateCourse(Long id, SaveCourseDTO dto) {
        Course course = this.getCourse(id);
        this.modelMapper.map(dto, course);
        if (course.getArchived() == null) {
            course.setArchived(false);
        }
        return this.modelMapper.map(this.courseRepository.save(course), CourseDTO.class);
    }

    // 5. "Torles": nem torli a rekordot, csak archivalja
    @Transactional
    public void deleteCourse(Long id) {
        Course course = this.getCourse(id);
        course.setArchived(true);
        this.courseRepository.save(course);
    }

    // Letezo es NEM archivalt kurzus, kulonben kivetel
    private Course getCourse(Long id) {
        return this.courseRepository.findById(id)
                .filter(course -> !Boolean.TRUE.equals(course.getArchived()))
                .orElseThrow(() -> new NotFoundException("Nem létező kurzus: " + id));
    }
}
```

- **`listAllCourses`** a saját `findByArchivedFalse...`-t hívja, nem a `findAll()`-t – az archivált kurzus „törölt”.
- **`course.setArchived(false)`** a `createCourse`-ban: a feladat kifejezett kérése, a javító itt keresi.
- **`deleteCourse`:** nincs `delete()`, csak `setArchived(true)` + `save()` – ezért nem kellett törlő metódus a repositoryba.
- **`getCourse` + `.filter(...)`:** az archivált kurzust is nem létezőként kezeljük (ne lehessen betölteni, módosítani, újra törölni). **`Boolean.TRUE.equals(...)`** azért, mert a `Boolean` lehet `null`, és a `!null` `NullPointerException`-t dobna.

### Ellenőrzés

Rebuild + indítás → `Started ZhApplication`. Kipróbálni a 4. feladat után lehet (Swagger).

| Hiba | Ok |
|---|---|
| `No qualifying bean of type 'org.modelmapper.ModelMapper'` | hiányzik a `@Configuration`/`@Bean`, vagy rossz csomagban van a `MapperConfig` |
| `ConfigurationException` a `typeMap` sornál | nincs `@Data` a DTO-n |
| a válaszban minden mező `null` | nincs getter/setter a DTO-n |

---

## 4. Controllerek

**Feladat:** a megadott szignatúrák; csak a kurzuslista útvonala adott (`/api/courses`), **a többit a REST elvei szerint neked kell kitalálni**.

### A REST-terv

| Szignatúra | HTTP | Útvonal | Siker |
|---|---|---|---|
| `listAllCourses()` | GET | `/api/courses` | 200 + lista |
| `loadCourse(id)` | GET | `/api/courses/{id}` | 200 |
| `createCourse(dto)` | POST | `/api/courses` | **201** + az új elem |
| `editCourse(id, dto)` | PUT | `/api/courses/{id}` | 200 |
| `deleteCourse(id)` | DELETE | `/api/courses/{id}` | **204**, nincs törzs |

Ugyanez a `StudentController`-ben `/api/students`-szel.

**Szabály:** az URL főnév, többes számban (gyűjtemény), egy elem: `/{id}`; a művelet a HTTP-metódus; **ige nem kerül az URL-be** (se `/create`, se `/deleteCourse`).

### 4.1 `controller/CourseController.java` (a 4. feladat végén)

```java
package hu.mik.pte.prog5.zh.controller;

import hu.mik.pte.prog5.zh.dto.CourseDTO;
import hu.mik.pte.prog5.zh.dto.SaveCourseDTO;
import hu.mik.pte.prog5.zh.service.CourseService;
import lombok.RequiredArgsConstructor;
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

@RestController                       // a visszateresi ertek JSON lesz
@RequestMapping("/api/courses")       // kozos utvonal-elotag minden vegpontnak
@CrossOrigin(origins = "http://localhost:4200")  // mar a kiinduloban is benne volt: az Angular hivhatja
@RequiredArgsConstructor
public class CourseController {

    private final CourseService courseService;

    @GetMapping
    public List<CourseDTO> listAllCourses() {
        return this.courseService.listAllCourses();
    }

    @GetMapping("/{id}")
    public CourseDTO loadCourse(@PathVariable Long id) {
        return this.courseService.loadCourse(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CourseDTO createCourse(@RequestBody SaveCourseDTO dto) {
        return this.courseService.createCourse(dto);
    }

    @PutMapping("/{id}")
    public CourseDTO editCourse(@PathVariable Long id, @RequestBody SaveCourseDTO dto) {
        return this.courseService.updateCourse(id, dto);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCourse(@PathVariable Long id) {
        this.courseService.deleteCourse(id);
    }
}
```

| Annotáció | Mit csinál |
|---|---|
| `@RestController` | bean + a visszatérési értékből JSON (a sima `@Controller` Thymeleaf-sablont keresne) |
| `@RequestMapping("/api/courses")` | közös előtag; a `@GetMapping("/{id}")` így `/api/courses/{id}` |
| `@CrossOrigin` | a 4200-as portról futó Angular hívhatja (7. feladat) |
| `@PathVariable Long id` | az URL `{id}` részéből; a név egyezzen |
| `@RequestBody` | a JSON törzsből Java objektum (setterekkel tölti fel) |
| `@ResponseStatus(CREATED)` / `(NO_CONTENT)` | 200 helyett 201 / 204 |

- Az `editCourse` hívja az `updateCourse`-t: mindkét nevet a feladat adja, szándékos.
- **A controller „vékony”:** semmi logika, csak továbbad. A logika a service-ben van – a javítók ezt figyelik.

### 4.2 `controller/StudentController.java` – csapda!

```java
package hu.mik.pte.prog5.zh.controller;

import hu.mik.pte.prog5.zh.dto.SaveStudentDTO;
import hu.mik.pte.prog5.zh.dto.StudentDTO;
import hu.mik.pte.prog5.zh.service.StudentService;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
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

/**
 * A feladat szerint a mentesek StudentDTO-t kapnak, a service viszont SaveStudentDTO-t var:
 * a ketto kozotti atalakitast is a ModelMapper vegzi (kezi masolas = pontlevonas).
 */
@RestController
@RequestMapping("/api/students")
@CrossOrigin(origins = "http://localhost:4200")
@RequiredArgsConstructor
public class StudentController {

    private final StudentService studentService;
    private final ModelMapper modelMapper;

    @GetMapping
    public List<StudentDTO> listAllStudents() {
        return this.studentService.listAllStudents();
    }

    @GetMapping("/{id}")
    public StudentDTO loadStudent(@PathVariable Long id) {
        return this.studentService.loadStudent(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public StudentDTO createStudent(@RequestBody StudentDTO dto) {
        return this.studentService.createStudent(this.modelMapper.map(dto, SaveStudentDTO.class));
    }

    @PutMapping("/{id}")
    public StudentDTO editStudent(@PathVariable Long id, @RequestBody StudentDTO dto) {
        return this.studentService.updateStudent(id, this.modelMapper.map(dto, SaveStudentDTO.class));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteStudent(@PathVariable Long id) {
        this.studentService.deleteStudent(id);
    }
}
```

**A csapda:** a controller szignatúrája **`StudentDTO`-t** kap, a service **`SaveStudentDTO`-t** vár. Ha kézzel alakítod át (`new SaveStudentDTO()` + setterek), az kézi mapping → pontlevonás. Ezért itt is `modelMapper.map(dto, SaveStudentDTO.class)`. A kurzusnál ez nem kell, ott mindkettő `SaveCourseDTO`.

### 4.3 `controller/ApiExceptionHandler.java`

```java
package hu.mik.pte.prog5.zh.controller;

import hu.mik.pte.prog5.zh.service.NotFoundException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiExceptionHandler {

    // A service "nem letezik" kivetele -> 404 Not Found
    @ExceptionHandler(NotFoundException.class)
    public ProblemDetail handleNotFound(NotFoundException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    // Adatbazis-szabaly megsertese, pl. mar letezo e-mail cim (a student.email UNIQUE) -> 409 Conflict
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail handleConflict(DataIntegrityViolationException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
                "Az adat ütközik egy meglévővel (pl. foglalt e-mail cím).");
    }

    // A 6. feladatnal ide jon meg a validacios hiba (400) kezelese
}
```

- **Nélküle** a `NotFoundException`-ből **500** lenne („elromlott a szerver”), ami hazugság – a helyes a **404**.
- `@RestControllerAdvice` = közös hibakezelő az összes controllerhez, nem kell `try-catch`.
- `ProblemDetail` = a Spring szabványos hibaválasza:
  ```json
  { "type": "about:blank", "title": "Not Found", "status": 404,
    "detail": "Nem létező kurzus: 99", "instance": "/api/courses/99" }
  ```

### Ellenőrzés: Swagger

A `springdoc` már a kiindulóban is benne volt, a `/docs` útvonalat a 2. lépésben állítottuk be. **http://localhost:8082/docs** → átirányít a `/swagger-ui/index.html`-re (ez normális).

**Mit látsz:** az API neve (`OpenAPI definition v0`), `/v3/api-docs` (a gépi leírás JSON-ban), *Servers* (melyik szerverre küld), a controllerek csoportjai (`course-controller` – a 6.-nál a `@Tag` ad nekik szép nevet), és a színes sávok (kék GET, zöld POST, narancs PUT, piros DELETE).

**Használat:** kattints a végpontra → **Try it out** → (töltsd ki az `id`-t vagy a *Request body*-t) → **Execute** → lent *Code* (státusz) és *Response body*. Fölötte a *Curl* parancs: pontosan ez ment a szerverhez. A 404 mellett az **„Undocumented”** felirat azt jelenti, hogy nincs leírva, hogy ez a végpont 404-et is adhat – a 6.-nál az `@ApiResponse` megoldja.

| # | Végpont | Bemenet | Elvárt |
|---|---|---|---|
| 1 | `GET /api/courses` | – | 200, 2 kurzus (**a 3., archivált nincs benne**) |
| 2 | `GET /api/courses/{id}` | 1 | 200 |
| 3 | `GET /api/courses/{id}` | 3 | **404** (archivált) |
| 4 | `GET /api/courses/{id}` | 99 | **404** |
| 5 | `POST /api/courses` | `{"name": "Programozás 5"}` | **201**, van `id` |
| 6 | `PUT /api/courses/{id}` | az új id, új név | 200 |
| 7 | `DELETE /api/courses/{id}` | az új id | **204** |
| 8 | `GET /api/courses` | – | a törölt nincs benne; **az adatbázisban a sor megvan, `archived = t`** |
| 9 | `GET /api/students` | – | 200, 5 hallgató |
| 10 | `POST /api/students` | `{"name": "Próba Péter", "email": "proba@pte.hu"}` | **201** |
| 11 | ugyanez még egyszer | ugyanaz az e-mail | **409** |
| 12 | `DELETE /api/students/{id}` | az új id | **204** (a hallgató tényleg törlődik) |

| Jelenség | Ok |
|---|---|
| a `/docs` 404 | hiányzik a `springdoc.swagger-ui.path`; próbáld a `/swagger-ui.html`-t |
| üres Swagger | hiányzik a `@RestController` |
| a POST után minden mező `null` | hiányzik a `@RequestBody` vagy a `@Data` a DTO-n |
| 404 helyett 500 | hiányzik az `ApiExceptionHandler`, vagy rossz csomagban van |
| POST 200-at ad | hiányzik a `@ResponseStatus(HttpStatus.CREATED)` |
| az 1. lépésnél 3 kurzus | a service `findAll()`-t hív |

**Tiszta adatbázis:** `docker compose down -v`, `docker compose up -d`, majd a backend újraindítása.

---

## 5. Kurzus–hallgató kapcsolat

**Feladat:** három új végpont a `CourseController`-be és mögéjük a `CourseService`-be. Az útvonalak adottak, **a HTTP-metódust neked kell kitalálni**. Felvételnél és törlésnél ellenőrizni kell, hogy a kurzus **és** a hallgató is létezik.

| Szignatúra | Útvonal (adott) | HTTP |
|---|---|---|
| `listEnrolledStudents(courseId)` | `/api/courses/{courseId}/students` | **GET** |
| `enrollStudent(studentId, courseId)` | `/api/courses/{courseId}/students/{studentId}` | **PUT** |
| `dropStudent(studentId, courseId)` | `/api/courses/{courseId}/students/{studentId}` | **DELETE** |

### A kapcsolótábla

```sql
CREATE TABLE course_student (
    student_id ... REFERENCES student(ID),
    course_id  ... REFERENCES course(ID),
    PRIMARY KEY (student_id, course_id)
);
```

Egy sora = „ez a hallgató fel van véve erre a kurzusra”. Egy kurzuson több hallgató, egy hallgató több kurzuson → **sok–sok (N:M), JPA-ban `@ManyToMany`**. Az összetett kulcs miatt ugyanaz a pár kétszer nem szerepelhet. **A kapcsolótáblához nem kell külön entitás.**

```text
course                course_student              student
┌────┬──────────┐     ┌────────────┬───────────┐ ┌────┬────────────┐
│ id │ name     │     │ student_id │ course_id │ │ id │ name       │
├────┼──────────┤     ├────────────┼───────────┤ ├────┼────────────┤
│ 1  │ Munkav.  │◄────│     2      │    1      │►│ 2  │ Teobald    │
│ 4  │ Prog 5   │◄────│     2      │    4      │ │ 3  │ Tamerlán   │
│    │          │◄────│     3      │    1      │►│    │            │
└────┴──────────┘     └────────────┴───────────┘ └────┴────────────┘
```

### 5.1 `Course.java` – az új mező (a többi marad)

```java
    // 5. feladat: a course_student kapcsolotabla. A Course a kapcsolat "gazdaja".
    @ManyToMany
    @JoinTable(name = "course_student",                          // a kapcsolotabla neve
            joinColumns = @JoinColumn(name = "course_id"),        // a SAJAT (Course) id-m oszlopa
            inverseJoinColumns = @JoinColumn(name = "student_id")) // a MASIK oldal (Student) oszlopa
    private Set<Student> students = new HashSet<>();
```
Importok: `jakarta.persistence.JoinColumn`, `JoinTable`, `ManyToMany`, `java.util.HashSet`, `java.util.Set`.

### 5.2 `Student.java` – az új mező

```java
    // A kapcsolat visszafele iranya. A gazda a Course (ott van a @JoinTable),
    // ez csak arra kell, hogy a hallgato torlesekor tudjuk, melyik kurzusokbol kell kivenni.
    @ManyToMany(mappedBy = "students")
    private Set<Course> courses = new HashSet<>();
```

### Magyarázat

- **`@JoinTable`** a Course szemszögéből: `joinColumns` = az **én** id-m oszlopa (`course_id`), `inverseJoinColumns` = a **másik** oldal oszlopa (`student_id`). Felcserélve hibát nem kapsz, de fordítva olvassa a táblát. **Ellenőrizd az `init-db.sql` oszlopneveivel.**
- **Gazda oldal és `mappedBy`:** a JPA csak a gazda oldal változásait írja az adatbázisba. Gazda a `Course` (itt a `@JoinTable`), mert minden művelet kurzusból indul. A `mappedBy = "students"` azt jelenti: „ezt a `Course.students` írja le, én csak tükör vagyok”. **Ha csak a `student.getCourses()`-hoz adsz hozzá, az nem kerül be az adatbázisba.**
- **Kell a `Student` oldal?** A három végponthoz nem, a **hallgató törléséhez** igen (5.4).
- **`Set` és nem `List`:** nem enged duplikátumot (a második `add` nem csinál semmit, a kulcs nem sérül); ráadásul a Hibernate `List`-nél törléskor az egész kapcsolatot újraírja, `Set`-nél csak az érintett sort.
- **`= new HashSet<>()`:** sosem `null`, nincs `NullPointerException` az `add`-nál.
- **Ezért nem `@Data` az entitáson:** a `students → courses → students …` láncon a generált `hashCode`/`toString` végtelen ciklusba futna (`StackOverflowError`).

### 5.3 `CourseService.java` – új mező és három metódus

```java
    private final CourseRepository courseRepository;
    private final StudentService studentService;   // UJ – a hallgato letezesenek ellenorzesehez
    private final ModelMapper modelMapper;

    // ...a meglevo 5 metodus valtozatlan...

    // A kurzus osszes hallgatoja (id szerint rendezve, hogy mindig ugyanabban a sorrendben jojjon)
    public List<StudentDTO> listEnrolledStudents(Long courseId) {
        return this.getCourse(courseId).getStudents().stream()
                .sorted(Comparator.comparing(Student::getId))
                .map(student -> this.modelMapper.map(student, StudentDTO.class))
                .toList();
    }

    // Felvetel: a kurzus ES a hallgato is letezzen (kulonben NotFoundException -> 404)
    @Transactional
    public void enrollStudent(Long studentId, Long courseId) {
        Course course = this.getCourse(courseId);
        Student student = this.studentService.getStudent(studentId);
        course.getStudents().add(student);   // Set: ha mar fel van veve, nem tortenik semmi
        this.courseRepository.save(course);  // -> INSERT INTO course_student
    }

    // Kivetel: a kurzus ES a hallgato is letezzen, es a hallgato legyen is felveve
    @Transactional
    public void dropStudent(Long studentId, Long courseId) {
        Course course = this.getCourse(courseId);
        Student student = this.studentService.getStudent(studentId);
        if (!course.getStudents().remove(student)) {
            throw new NotFoundException("A hallgató nincs felvéve erre a kurzusra.");
        }
        this.courseRepository.save(course);  // -> DELETE FROM course_student WHERE ...
    }
```
Új importok: `hu.mik.pte.prog5.zh.dto.StudentDTO`, `hu.mik.pte.prog5.zh.entity.Student`, `java.util.Comparator`.

- **Miért `StudentService` és nem `StudentRepository`?** A „létezik-e, ha nem → kivétel” logika már megvan a `getStudent`-ben, nem írjuk kétszer. Ezért volt a `getStudent` **package-private** (se `public`, se `private`): a `CourseService` ugyanabban a csomagban eléri, a controllerek nem. (A repository közvetlen használata is elfogadható.)
- **A „létezik-e mindkettő”** az első két sor: ha bármelyik nincs, kivétel repül, a lenti kód le sem fut.
- **`enrollStudent`:** a kurzus a gazda, így a `students` halmaz módosítását a Hibernate lefordítja `INSERT INTO course_student`-re. A `save` itt el is hagyható: tranzakción belül a Hibernate figyeli a betöltött entitásokat, és a végén kiírja a változást (*dirty checking*).
- **`dropStudent`:** a `Set.remove` `true`-t ad, ha volt mit kivenni. Ha a hallgató létezik, de nincs felvéve → 404 (értelmes, nem kötelező). Saját `equals` nélkül is működik, mert ugyanabban a tranzakcióban a Hibernate **ugyanazt a Java objektumot** adja vissza ugyanarra az id-re.
- **Lusta betöltés:** a `@ManyToMany` alapból **LAZY** – a `students` csak akkor töltődik be, amikor hozzányúlsz, ehhez nyitott tranzakció kell. Az osztályon lévő `@Transactional(readOnly = true)` biztosítja. Nélküle: **`LazyInitializationException: failed to lazily initialize a collection ... no Session`** – az egyik leggyakoribb JPA-hiba.

### 5.4 `StudentService.deleteStudent` – javítás

Csak ezt az egy metódust cseréld (**vigyázz, ne jelöld ki mellé az `updateStudent`-et is!**):

```java
    @Transactional
    public void deleteStudent(Long id) {
        Student student = this.getStudent(id);
        // Elobb kivesszuk minden kurzusbol, kulonben a course_student idegen kulcsa
        // megakadalyozna a torlest (a sor a kapcsolotablaban meg hivatkozna ra)
        student.getCourses().forEach(course -> course.getStudents().remove(student));
        this.studentRepository.delete(student);
    }
```
Felvett hallgató törlésénél az adatbázis tiltakozna (`violates foreign key constraint "fk_student"` → 409). Megoldás: a hallgató kurzusain végigmegyünk, és **a gazda oldalon** kivesszük belőlük – ettől törlődnek a kapcsolótábla sorai –, utána törölhető.

### 5.5 `CourseController` – a három végpont

Az osztály végére, és importnak `hu.mik.pte.prog5.zh.dto.StudentDTO`:

```java
    // GET /api/courses/1/students
    @GetMapping("/{courseId}/students")
    public List<StudentDTO> listEnrolledStudents(@PathVariable Long courseId) {
        return this.courseService.listEnrolledStudents(courseId);
    }

    // PUT /api/courses/1/students/3 -> 204
    // PUT, mert idempotens: tobbszor meghivva is ugyanaz az eredmeny (a hallgato fel van veve)
    @PutMapping("/{courseId}/students/{studentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void enrollStudent(@PathVariable Long studentId, @PathVariable Long courseId) {
        this.courseService.enrollStudent(studentId, courseId);
    }

    // DELETE /api/courses/1/students/3 -> 204
    @DeleteMapping("/{courseId}/students/{studentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void dropStudent(@PathVariable Long studentId, @PathVariable Long courseId) {
        this.courseService.dropStudent(studentId, courseId);
    }
```

- **PUT vagy POST a felvételhez?** A PUT pontosabb: az URL megnevezi az erőforrást („ez a hallgató ezen a kurzuson”), és **idempotens** (kétszer hívva ugyanaz az eredmény). A POST („adj hozzá”) is elfogadható – ha rákérdeznek, ezt mondd.
- **Paraméter-sorrend:** a szignatúrában `studentId` az első, az URL-ben `courseId`. **Nem baj, mert a `@PathVariable` név alapján párosít**, nem sorrend alapján (ha eltér a név: `@PathVariable("courseId") Long kurzus`). **A service hívásánál viszont a sorrend számít!**

### Ellenőrzés

| # | Végpont | Paraméterek | Elvárt |
|---|---|---|---|
| 1 | `GET /api/courses/{courseId}/students` | 1 | 200, `[]` |
| 2 | `PUT .../students/{studentId}` | 1, 2 | **204** |
| 3 | ugyanez | 1, 3 | 204 |
| 4 | **még egyszer** | 1, 3 | 204, nincs duplikátum (idempotencia) |
| 5 | `GET .../students` | 1 | Teobald, Tamerlán |
| 6 | `PUT` | 1, **99** | **404** nem létező hallgató |
| 7 | `PUT` | **99**, 2 | **404** nem létező kurzus |
| 8 | `PUT` | **2** (archivált), 2 | **404** |
| 9 | `DELETE .../students/{studentId}` | 1, 2 | 204 |
| 10 | még egyszer | 1, 2 | **404** nincs felvéve |
| 11 | `GET .../students` | 1 | csak Tamerlán |
| 12 | `DELETE /api/students/{id}` | 3 (fel van véve) | **204, nem 409** (5.4 próbája) |
| 13 | `GET .../students` | 1 | `[]` |

| Jelenség | Ok |
|---|---|
| `LazyInitializationException ... no Session` | hiányzik a `@Transactional` a `CourseService`-ről |
| `StackOverflowError` | `@Data` az entitáson → `@Getter @Setter` |
| a PUT 204, de a lista üres | a `Student` oldalhoz adtad hozzá, nem a gazdához |
| `relation "course_students" does not exist` | elírtad a `@JoinTable` nevét (`course_student`) |
| `column "courses_id" does not exist` | hiányzik vagy el van írva a `joinColumns`/`inverseJoinColumns` |
| a 12. lépésnél 409 | kimaradt az 5.4 |
| rossz hallgatók jönnek | felcserélted a paramétereket a service hívásánál |
| nem indul el, `cannot find symbol` | lásd [Hibakeresés](#hibakeresés-általában) – nálunk az `updateStudent` tűnt el a cserénél, és a 3 végpont nem került be a controllerbe |

---

## 6. Dokumentáció és validáció

**Feladat:** rövid leírás a metódusokhoz **és** a Controller osztályhoz (OpenAPI); szöveges mező nem lehet üres, az e-mail legyen érvényes.

### 6.1 DTO-k – végleges változat

```java
package hu.mik.pte.prog5.zh.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@Schema(description = "Kurzus létrehozása vagy módosítása")
public class SaveCourseDTO {
    @Schema(description = "Nem kötelező, a mentés figyelmen kívül hagyja", example = "1")
    private Long id;

    @NotBlank(message = "A kurzus neve nem lehet üres.")
    @Schema(description = "A kurzus neve", example = "Programozás 5")
    private String name;
}
```

```java
package hu.mik.pte.prog5.zh.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.NoArgsConstructor;

// A StudentController a mentesnel is StudentDTO-t kap, ezert ITT IS kell a validacio!
@Data
@NoArgsConstructor
@Schema(description = "Egy hallgató")
public class StudentDTO {
    @Schema(description = "A hallgató azonosítója", example = "1")
    private Long id;

    @NotBlank(message = "A név nem lehet üres.")
    @Schema(description = "A hallgató neve", example = "Teszt Teodor")
    private String name;

    @NotBlank(message = "Az e-mail cím nem lehet üres.")
    @Email(message = "Érvénytelen e-mail cím.")
    @Schema(description = "A hallgató e-mail címe", example = "test.teodor@mik.pte.demo.hu")
    private String email;
}
```
A `SaveStudentDTO` ugyanígy (`@Schema(description = "Hallgató létrehozása vagy módosítása")`), a `CourseDTO`-ra csak `@Schema` kell (kimenő adat, nincs mit validálni).

| Annotáció | Átengedi | Nem engedi |
|---|---|---|
| `@NotNull` | `""`, `"  "` | `null` |
| `@NotEmpty` | `"  "` | `null`, `""` |
| **`@NotBlank`** | csak valódi szöveget | `null`, `""`, `"   "` |
| `@Email` | `a@b.hu` – **és a `null`-t is!** | `nem-email` |

- **„Üres érték nem menthető” → `@NotBlank`** (a csupa szóköz is üres).
- **Az `@Email` átengedi a `null`-t**, ezért kell mellé `@NotBlank`.
- **Csapda: a `StudentDTO`-ra is kell**, mert a controller azt kapja – a `@Valid` azt ellenőrzi, amit a controller paraméterként kap.
- **`@Schema`:** a Swagger alján a *Schemas* részben jelenik meg; az `example` tölti ki előre a *Try it out*-ot (`"string"` helyett `"Programozás 5"`).

### 6.2 Controllerek – OpenAPI és `@Valid`

Egy minta, a többi metódus ugyanígy (a teljes fájl: `zh-backend/src/main/java/.../controller/CourseController.java`):

```java
@RestController
@RequestMapping("/api/courses")
@CrossOrigin(origins = "http://localhost:4200")
@RequiredArgsConstructor
@Tag(name = "Kurzusok", description = "Kurzusok kezelése és a hallgatók kurzusra jelentkezése")
public class CourseController {

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Új kurzus", description = "Az új kurzus nem archivált.")
    @ApiResponse(responseCode = "201", description = "Létrehozva")
    @ApiResponse(responseCode = "400", description = "Hibás adatok, pl. üres név")
    public CourseDTO createCourse(@Valid @RequestBody SaveCourseDTO dto) {
        return this.courseService.createCourse(dto);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Egy kurzus lekérése", description = "Nem létező vagy archivált kurzusnál 404.")
    @ApiResponse(responseCode = "200", description = "A kurzus")
    @ApiResponse(responseCode = "404", description = "Nincs ilyen kurzus")
    public CourseDTO loadCourse(
            @Parameter(description = "A kurzus azonosítója", example = "1") @PathVariable Long id) {
        return this.courseService.loadCourse(id);
    }
    // ...
}
```
Importok: `io.swagger.v3.oas.annotations.Operation`, `.Parameter`, `.responses.ApiResponse` (**ezt válaszd, ha az IntelliJ többet ajánl fel**), `.tags.Tag`, és `jakarta.validation.Valid`.

| Annotáció | Hova | Mi lesz belőle |
|---|---|---|
| `@Tag` | controller osztály | `course-controller` helyett „Kurzusok” + leírás – **ez a „Controller osztály leírása”** |
| `@Operation(summary, description)` | metódus | a végpont sorában a rövid leírás – **ez a „metódusok leírása”** |
| `@ApiResponse` | metódus | a lehetséges státuszkódok – eltűnik az „Undocumented” |
| `@Parameter` | `@PathVariable` | leírás + előre kitöltött példa |

**Minimum a ponthoz:** `@Tag` minden controlleren, `@Operation` minden metóduson. A többi szépítés.

**`@Valid` – a legfontosabb:** a DTO-n lévő `@NotBlank` **önmagában semmit nem csinál**, a `@Valid` mondja a Springnek, hogy ellenőrizze. Minden `@RequestBody` elé (POST, PUT, kurzus és hallgató is). Hiba esetén a Spring `MethodArgumentNotValidException`-t dob, **mielőtt** a metódus lefutna.

### 6.3 `ApiExceptionHandler` – a validációs ág

```java
    // 6. feladat: a @Valid hibai -> 400, mezonkenti hibauzenettel
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> errors = ex.getBindingResult().getFieldErrors().stream()
                .collect(Collectors.toMap(
                        FieldError::getField,           // kulcs: a mezo neve
                        FieldError::getDefaultMessage,  // ertek: a message szovege
                        (first, second) -> first));     // egy mezo tobb hibajanal az elso marad
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Hibás adatok");
        problem.setProperty("errors", errors);
        return problem;
    }
```
Importok: `org.springframework.validation.FieldError`, `org.springframework.web.bind.MethodArgumentNotValidException`, `java.util.Map`, `java.util.stream.Collectors`.

- A Spring alapból is 400-at ad, de **az üzeneteid nélkül**. Így: `{"status": 400, "detail": "Hibás adatok", "errors": {"name": "A név nem lehet üres.", "email": "Érvénytelen e-mail cím."}}`.
- **`(first, second) -> first`:** egy mezőhöz több hiba is jöhet; enélkül a `toMap` kulcsütközés miatt kivételt dobna.

### Ellenőrzés

Kinézet: „Kurzusok” / „Hallgatók” csoportcímek, leírások a végpontoknál, *Responses* alatt a kódok, előre kitöltött példák, alul a *Schemas*.

| # | Végpont | Törzs | Elvárt |
|---|---|---|---|
| 1 | `POST /api/courses` | `{"name": ""}` | **400**, `errors.name` |
| 2 | `POST /api/courses` | `{"name": "   "}` | 400 |
| 3 | `POST /api/courses` | `{}` | 400 |
| 4 | `PUT /api/courses/1` | `{"name": ""}` | 400 |
| 5 | `POST /api/students` | `{"name": "", "email": "nem-email"}` | 400, két hiba |
| 6 | `POST /api/students` | `{"name": "Valaki"}` | 400, `errors.email` |
| 7 | `PUT /api/students/2` | `{"name": "Teobald", "email": "rossz"}` | 400 |
| 8 | `POST /api/students` | `{"name": "Jó Elek", "email": "jo.elek@pte.hu"}` | **201** |

| Jelenség | Ok |
|---|---|
| az 1. lépés 201 | hiányzik a `@Valid`, vagy rossz az import (`jakarta.validation.Valid`) |
| a kurzusnál megy, a hallgatónál nem | csak a `SaveStudentDTO`-ra tetted, a `StudentDTO`-ra nem |
| 400, de nincs `errors` | hiányzik a `handleValidation` |
| továbbra is `course-controller` | hiányzik a `@Tag`, vagy nem indítottad újra |
| `cannot find symbol: NotBlank` | hiányzik a validation függőség, vagy nem töltötted újra a Mavent |

---

## 7. Angular listázó képernyő

**Feladat:** fejléc a Neptun-kóddal, benne hivatkozás a listázó oldalra; táblázat a backend kurzuslistájával (Id, Név). A `baseUrl` a service-ben már jó (`http://localhost:8082/api/courses`).

### 7.0 Megnyitás és indítás

**IntelliJ:** *File → Open* → `zh-angular` → **New Window** (így a backend a másik ablakban fut tovább).
- `npm install`: a `package.json` tetején a sárga sáv, vagy jobb klikk a `package.json`-on → *Run 'npm install'*. Csak egyszer kell.
- **Indítás: felül az „Angular CLI Server” futtatási konfiguráció + zöld ▶** (ezt az IntelliJ magától létrehozta; ugyanaz, mint az `ng serve`). Vagy a `package.json`-ban a `"start"` sor melletti ▶, vagy az *npm* panel.
- Leállítás: piros ■.
- **IntelliJ Community**-ben nincs JavaScript-támogatás (se ▶, se npm panel) – ott a terminál mindig megy, vagy VS Code.

**VS Code:** *File → Open Folder* → `zh-angular`; ajánlott bővítmény: *Angular Language Service*. Terminál:
```powershell
npm install   # a package.json alapjan letolti a node_modules-ba (feltolteni TILOS)
npm start     # = ng serve, http://localhost:4200, mentesre magatol ujrafordit; leallitas: Ctrl+C
```
Ha a Google statisztikáról kérdez: `N`.

**Akkor fut**, ha megjelenik: `Local: http://localhost:4200/`. Elsőre üres fehér oldal – rendben van.

| Ablak | Mi fut | Port |
|---|---|---|
| Docker Desktop | Postgres | 5435 |
| IntelliJ #1 | backend | 8082 |
| IntelliJ #2 / VS Code | Angular | 4200 |

### Mi van már a kiindulóban?

| Fájl | Állapot |
|---|---|
| `core/services/course.service.ts` | ✅ kész, a `listCourses()` hívja a végpontot |
| `core/model/course.model.ts` | ✅ `CourseDto` |
| `app.ts` | ✅ az `imports`-ban már ott a `Header` |
| `header.ts` | ⚠️ `<NEPTUN-KÓD>` a `title`-ben |
| `header.html`, `course-list.component.html` | ❌ üres |
| `course-list.component.ts` | ❌ üres `ngOnInit` |
| `app.routes.ts` | ❌ nincs útvonal |
| `app.html` | ❌ nincs benne a fejléc |
| `app.config.ts` | ❌ **hiányzik a `provideHttpClient()` – rejtett csapda** |
| `app.spec.ts` | ⚠️ a régi szöveget keresi → az `ng test` elbukik |

### Hogyan épül fel

```text
index.html
  └─ <app-root>                      ← App (app.ts + app.html)
       ├─ <app-header>               ← Header: cím + gomb (routerLink)
       └─ <router-outlet>            ← ide tölti a router az aktuális oldalt
            └─ CourseListComponent   ← ha az URL /courses
                 └─ CourseService.listCourses()  ──HTTP GET──►  backend :8082
```
Komponens = `.ts` + `.html` + `.css`; a service hívja a backendet; a router az URL alapján választ komponenst.

### 7.1 `app.config.ts`

```typescript
import { ApplicationConfig, provideBrowserGlobalErrorListeners } from '@angular/core';
import { provideRouter } from '@angular/router';
import { provideHttpClient } from '@angular/common/http';

import { routes } from './app.routes';

export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),
    provideRouter(routes),
    // A CourseService HttpClient-et hasznal, enelkul nem lehetne injektalni
    provideHttpClient()
  ]
};
```
Nélküle: üres oldal, konzolban `NullInjectorError: No provider for HttpClient!`. Ugyanaz a szerepe, mint a Spring `@Bean`-jének.

### 7.2 `app.routes.ts`

```typescript
import { Routes } from '@angular/router';
import { CourseListComponent } from './components/course-list/course-list.component';

export const routes: Routes = [
  { path: 'courses', component: CourseListComponent },
  // A kezdooldal iranyitson at a listara
  { path: '', redirectTo: 'courses', pathMatch: 'full' }
];
```
- A `path` elé **nem kell** perjel.
- `pathMatch: 'full'` átirányításnál **kötelező** (csak a teljesen üres útvonalat irányítsa át), különben hibát dob.

### 7.3 `app.html`

```html
<app-header/>
<div class="container">
  <router-outlet/>
</div>
```
A `<router-outlet>` fölött → minden oldalon látszik. Csak az használható a sablonban, ami az `imports` tömbben van (különben `'app-header' is not a known element`).

### 7.4 Fejléc

```typescript
// header.ts
import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'app-header',
  imports: [RouterLink],
  templateUrl: './header.html',
  styleUrl: './header.css',
})
export class Header {
  title = 'Listázó alkalmazás: IEKOO6';
}
```

```html
<!-- header.html -->
<header class="header">
  <span class="title">{{ title }}</span>
  <nav class="nav">
    <button routerLink="/courses">Kurzusok</button>
  </nav>
</header>
```
- `{{ title }}` = interpoláció, kiírja a mezőt.
- `routerLink="/courses"` = navigáció **újratöltés nélkül**; itt **kell** a perjel. `<a routerLink>` is jó, de `href` nem (az újratölt).
- A `RouterLink` import nélkül a gomb nem csinál semmit. A CSS osztályok a `header.css`-ben már megvannak.

### 7.5 Lista

```typescript
// course-list.component.ts
import { Component, OnInit, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { CourseService } from '../../core/services/course.service';
import { CourseDto } from '../../core/model/course.model';

@Component({
  selector: 'app-course-list',
  imports: [CommonModule],
  templateUrl: './course-list.component.html',
  styleUrl: './course-list.component.css',
})
export class CourseListComponent implements OnInit {

  readonly courses = signal<CourseDto[]>([]);
  readonly error = signal<string | null>(null);

  constructor(private courseService: CourseService) {
  }

  ngOnInit(): void {
    this.courseService.listCourses().subscribe({
      next: courses => this.courses.set(courses),
      error: () => this.error.set('Nem sikerült betölteni a kurzusokat. Fut a backend?')
    });
  }
}
```

```html
<!-- course-list.component.html -->
<h2>Kurzusok</h2>

@if (error()) {
  <p class="hiba">{{ error() }}</p>
}

<table>
  <thead>
  <tr>
    <th>Id</th>
    <th>Név</th>
  </tr>
  </thead>
  <tbody>
    @for (course of courses(); track course.id) {
      <tr>
        <td>{{ course.id }}</td>
        <td>{{ course.name }}</td>
      </tr>
    } @empty {
      <tr>
        <td colspan="2">Nincs megjeleníthető kurzus.</td>
      </tr>
    }
  </tbody>
</table>
```
A CSS-hez: `th { text-align: left; padding: 5px; }` és `.hiba { color: #c62828; }`.

- **`Observable` + `subscribe`:** a `listCourses()` csak egy ígéret, **a kérés a `subscribe`-kor indul**. `next` = megjött a válasz, `error` = hiba (nem fut a backend, CORS). Aszinkron: a `next` később fut le.
- **`signal`:** írás `set(...)`, olvasás **`courses()` – zárójellel!** A `set` után az Angular újrarajzol. (Sima tömb-mezővel is menne, de Angular 21-ben a signal a javasolt.)
- **`ngOnInit`:** egyszer fut, amikor a komponens megjelenik – ide az adatbetöltés, nem a konstruktorba.
- **`@for … track course.id`:** a `track` kötelező; `@empty` = üres tömbnél. A régi `*ngFor` is megy (`CommonModule`).
- Csak `id` és `name` jön, mert a backend `CourseDTO`-ja csak ezt adja.

### 7.6 `app.spec.ts`

```typescript
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { App } from './app';

describe('App', () => {
  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [App],
      providers: [provideRouter([])],   // a header routerLink-et hasznal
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
    expect(compiled.querySelector('.header .title')?.textContent).toContain('IEKOO6');
  });
});
```
A generált teszt a `Hello, zh-angular` szöveget kereste → elbukna. Nem kötelező, de a javító lefuttathatja.

### Ellenőrzés

1. Mindhárom fusson; mentés után az Angular magától újrafordít.
2. http://localhost:4200 → kék fejléc „Listázó alkalmazás: IEKOO6” + „Kurzusok” gomb, az URL `/courses`, táblázat a nem archivált kurzusokkal.
3. **A két projekt kommunikációja:** F12 → **Network** → F5 → `courses` kérés: `Request URL: http://localhost:8082/api/courses`, `Status: 200`, *Response*: ugyanaz a JSON, mint a Swaggerben.
4. Hibaág: állítsd le a backendet, frissíts → piros hibaüzenet.
5. Teszt: `package.json` → `"test"` ▶, vagy `npx ng test --watch=false` → `Tests 2 passed`.

| Hiba (F12 → Console) | Ok |
|---|---|
| `NullInjectorError: No provider for HttpClient` | hiányzik a `provideHttpClient()` |
| `blocked by CORS policy` | hiányzik vagy rossz a `@CrossOrigin` a backenden |
| `ERR_CONNECTION_REFUSED` | nem fut a backend, vagy rossz a port a service-ben |
| `'app-header' is not a known element` | a `Header` nincs az `App` `imports`-ában |
| üres oldal, nincs hiba | hiányzik az útvonal vagy a `<router-outlet>` |
| a gomb nem csinál semmit | hiányzik a `RouterLink` import |
| üres táblázat, a Network 200 | a sablonban `courses` van `courses()` helyett |

---

## 8. Bónusz: Dockerfile

**Feladat:** `Dockerfile` a `zh-backend` gyökerébe, **két lépésben** (build → jar, majd futtatható image). Akkor ér pontot, ha **benne van a builder** és **módosítás nélkül** készíthető image.

### Melyik image micsoda?

Az 1. feladatnál a compose **letöltött egy kész image-et** (`postgres:18-alpine` – az adatbázis). A backended eddig **nem Dockerben futott**, hanem az IntelliJ-ben. A Dockerfile azt írja le, hogyan lesz **a te kódodból** image – ilyen nincs a Docker Hubon, ezt meg kell építeni (`docker build`).

```text
EDDIG:                                        A DOCKERFILE-LAL:
IntelliJ ▶ backend (8082) ──┐                 ┌──── Docker ───────────────────────┐
┌── Docker ───────────┐     │ JDBC            │ zh-backend (a TE kódod, jar) ──┐  │
│ postgres (5435) ◄───┼─────┘                 │ postgres (letöltve)  ◄─────────┘  │
└─────────────────────┘                       └───────────────────────────────────┘
```

| | `postgres:18-alpine` | `zh-backend` |
|---|---|---|
| mi van benne | adatbázis-szerver | a te Spring Boot alkalmazásod |
| ki készítette | a Postgres csapata | te, a `Dockerfile` alapján |
| honnan | Docker Hub | `docker build` |
| feladat | 1. (compose) | 8. (bónusz) |

### Kész fájl: `zh-backend/Dockerfile` (kiterjesztés nélkül)

```dockerfile
# ===== 1. lepes: forditas egy Mavenes image-ben, ebbol jon letre a jar =====
FROM maven:3-eclipse-temurin-21 AS builder
WORKDIR /build
# Elobb csak a pom: a fuggosegek letoltese kulon reteg (cache)
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
# A teszteket kihagyjuk: az image epitesekor nem fut adatbazis
RUN mvn -B -q package -DskipTests

# ===== 2. lepes: csak a futtatashoz szukseges JRE + a kesz jar =====
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=builder /build/target/*.jar app.jar
EXPOSE 8082
ENTRYPOINT ["java", "-jar", "app.jar"]
```

| Sor | Jelentése |
|---|---|
| `FROM maven:3-eclipse-temurin-21 AS builder` | Maven + Java 21 JDK; az `AS builder` nevet ad – **ez a „builder”** |
| `WORKDIR /build` | munkamappa a konténerben (mint egy `cd`) |
| `COPY pom.xml .` | a gépedről a `/build`-be (`.` = a `WORKDIR`) |
| `RUN mvn -B -q dependency:go-offline` | függőségek letöltése (`-B` batch, `-q` csendes) |
| `COPY src ./src` + `RUN mvn ... package -DskipTests` | fordítás → `target/*.jar` |
| `FROM eclipse-temurin:21-jre` | **új, tiszta image**, csak JRE – kisebb, biztonságosabb |
| `COPY --from=builder ... app.jar` | **a kulcssor:** a builderből átveszi a kész jar-t |
| `EXPOSE 8082` | csak dokumentáció |
| `ENTRYPOINT [...]` | induláskor ezt futtatja |

- **Külön `pom.xml` és `src`:** a Docker soronként rétegeket cache-el; kódváltozáskor a függőségletöltés rétege újrahasznosul. Csak gyorsítás.
- **`-DskipTests`:** építés közben nincs adatbázis; a biztonság kedvéért kihagyjuk.
- **Multi-stage lényege:** a végső image-be csak a jar és a JRE kerül (nincs Maven, forráskód, `.m2`).

`.dockerignore` (nem kötelező, a build context-ből hagyja ki):
```text
target
.git
.idea
.mvn
develop
mvnw
mvnw.cmd
HELP.md
*.iml
```

### Mindig ugyanaz?

Spring Boot + Maven projektnél szinte szó szerint újrahasznosítható. Ami változhat:

| Mi | Hol nézed | Mit írsz át |
|---|---|---|
| **Java verzió** | `pom.xml` → `<java.version>` | **mindkét `FROM`** sorban a szám (`temurin-21` → `-17`/`-25`); különben `release version 21 not supported` |
| port | `application.yaml` → `server.port` | `EXPOSE` (csak dokumentáció) |
| build eszköz | `pom.xml` vagy `build.gradle` | Gradle-nél más builder (lent) |

A jar neve (`*.jar`), a szerkezet és a mappanevek (`/build`, `/app` – bármi lehet, csak a `COPY --from`-ban egyezzen) nem változnak.

**Legrövidebb, még megfelelő változat** (kevés időre):
```dockerfile
FROM maven:3-eclipse-temurin-21 AS builder
WORKDIR /build
COPY . .
RUN mvn -B package -DskipTests

FROM eclipse-temurin:21-jre
COPY --from=builder /build/target/*.jar app.jar
ENTRYPOINT ["java", "-jar", "app.jar"]
```

**Gradle esetén:**
```dockerfile
FROM gradle:8-jdk21 AS builder
WORKDIR /build
COPY . .
RUN gradle bootJar -x test

FROM eclipse-temurin:21-jre
COPY --from=builder /build/build/libs/*.jar app.jar
ENTRYPOINT ["java", "-jar", "app.jar"]
```

### Mikor írd meg?

**Független a többi feladattól, egy feltétellel: a projekt forduljon**, mert a `docker build` belül `mvn package`-et futtat. Nem kell hozzá adatbázis, se a 2–7. feladat. A legkorábban a `pom.xml` (Lombok) javítása után; jellemzően a végén. Ha a végén nem fordul a kódod, a bónusz is elveszik.

### Ellenőrzés

A `zh-backend` gyökerében (nem a `develop`-ban):
```powershell
docker build -t zh-backend .
```
`-t` = az image neve; **a `.` = build context, fontos**. Első futás 2–4 perc. Jó, ha nincs `ERROR`, és a végén `naming to docker.io/library/zh-backend:latest`. **Ez a ponthoz szükséges feltétel** – a javító is ezt futtatja. Docker Desktop → *Images*: `postgres`, `zh-backend`, és az alap image-ek (`maven`, `eclipse-temurin`).

Futtatás (nem kötelező; előbb állítsd le az IntelliJ backendet a port miatt):
```powershell
docker run --rm -p 8082:8082 -e SPRING_DATASOURCE_URL=jdbc:postgresql://host.docker.internal:5435/course_db zh-backend
```
- **A konténerben a `localhost` maga a konténer**, nem a géped → az `application.yaml` `localhost:5435`-je nem érné el a Postgrest.
- **`host.docker.internal`** = a konténerből a te géped.
- A Spring a `SPRING_DATASOURCE_URL` környezeti változót automatikusan a `spring.datasource.url`-re fordítja és felülírja vele a yaml-t.
- `--rm` = leállítás után törli a konténert; Ctrl+C a leállítás.

| Hiba | Ok |
|---|---|
| `failed to read dockerfile` | nem a gyökérben állsz, vagy `Dockerfile.txt` lett a neve |
| `COPY failed: no source files were specified` | az `AS builder` és a `--from=builder` nem egyezik, vagy nem jött létre jar |
| `release version 21 not supported` | rossz Java verzió a `FROM` sorban |
| `Connection refused` a Postgresre | kimaradt a `-e SPRING_DATASOURCE_URL=...host.docker.internal...` |
| `port is already allocated` | fut még az IntelliJ backend |

---

## Leadás

Egy zip `zh2-<NEPTUN-KÓD>` néven, benne a két projekt, `target` és `node_modules` nélkül.

**1. Fordul-e adatbázis nélkül – a legfontosabb (ha nem: a backend 0 pont).** Állíts le mindent, az adatbázist is:
```powershell
docker compose stop                                   # a develop mappaban
$env:JAVA_HOME = "$HOME\.jdks\temurin-21.0.11"        # a terminal alapbol Java 17
.\mvnw.cmd clean package                              # a zh-backend gyokereben
```
Elvárt: `BUILD SUCCESS`, `Tests run: 1, Failures: 0, Errors: 0`. Ha a teszt adatbázis-hibával bukik: `dialect` + `allow_jdbc_metadata_access: false` (2.2).

**2. Felesleges mappák törlése** (utána újra `npm install` kell – a ZH-n csak a legvégén):
```powershell
Remove-Item -Recurse -Force .\zh-backend\target
Remove-Item -Recurse -Force .\zh-angular\node_modules, .\zh-angular\.angular
```

**3. Zip:**
```powershell
Compress-Archive -Path .\zh-backend, .\zh-angular -DestinationPath .\zh2-IEKOO6.zip
```
Vagy Intézőben: a két mappa kijelölése → jobb klikk → *Tömörítés ZIP-fájlba*.

**4. Ellenőrizd a zipet:** két mappa, nincs `target` és `node_modules`, a mérete néhány száz KB (ha több tíz MB, valami bennmaradt).

---

## Stratégia a ZH-n

**Ami miatt minden vagy egy egész feladat elveszhet:**
1. **A backend nem fordul (`mvn clean package`) → semmit nem értékelnek belőle.** Közben többször futtasd, leállított Dockerrel is.
2. **Nincs Neptun-kód a compose projektnévben → az 1. feladat 0.**
3. **Kézi mapping → a mapping részre nincs pont** (a `StudentController`-ben is!).
4. **`target` / `node_modules` a zipben.**

**Sorrend, ha szorít az idő:**
1. **1. feladat** (minden erre épül).
2. **2–4.** minimálisan, de működőre.
3. **6.** (csak annotációk, 10–15 perc) és **7.** (4 fájl) – gyors pontok.
4. **5.** a végére, ha marad idő.
5. **Bónusz** legvégül (2 perc, ha fejből tudod).

Ha egy feladatnál elakadsz, ugorj a következőre, és a végén térj vissza. A ponthatárokat a feladatlap nem írja – kérdezd meg a tanártól.

### Csapdák összefoglalva

| # | Csapda | Hol |
|---|---|---|
| 1 | projektnév kisbetűvel, Neptun-kóddal | compose |
| 2 | Postgres 18: volume `/var/lib/postgresql` | compose |
| 3 | 5435 az `application.yaml`-ban is | backend |
| 4 | hiányzó Lombok + `annotationProcessorPaths` | `pom.xml` |
| 5 | `allow_jdbc_metadata_access: false` + `dialect` | `application.yaml` |
| 6 | ModelMapper, a `StudentController`-ben is | 3–4. |
| 7 | `archived = false` mentéskor, törléskor archiválás | 3. |
| 8 | `@Getter @Setter` az entitáson, nem `@Data` | 5. |
| 9 | gazda oldal (`Course`) + `deleteStudent` előbb kivesz a kurzusokból | 5. |
| 10 | `@Valid` a controllerben, validáció a `StudentDTO`-n is | 6. |
| 11 | `provideHttpClient()`, `app.spec.ts` javítása | 7. |
| 12 | `mvnw clean package` leállított Dockerrel; `target`, `node_modules` törlése | leadás |

---

## Hibakeresés általában

- **Ha az alkalmazás nem indul el:** *Build → Rebuild Project*, és nézd a *Build* / *Run* ablak **első** piros sorát – az a valódi ok, a többi következmény. Kattints rá: az IntelliJ odaugrik és aláhúzza.
- **`cannot find symbol`:** valamit hívsz, ami nem létezik – elírtad a nevét, kitörölted, vagy hiányzik az import. (Nálunk: a `deleteStudent` cseréjénél az `updateStudent` is eltűnt, így a `StudentController` 53. sora nem fordult.)
- **A konténer nem indul:** `docker compose logs` – többnyire pontosan megmondja a bajt.
- **Az Angular üres / nem tölt:** F12 → *Console* (hibák) és *Network* (a kérés URL-je, státusza, válasza).
- **Mi van ténylegesen az adatbázisban:** `docker compose exec postgres psql -U course_manager -d course_db -c "select ..."`.
