# Autókereskedés ZH – magyarázat

> ⚠️ **RÉGI FORMÁTUM.** Ez még a kiinduló projektes ZH, **Lombokkal, MapStructtal és Liquibase-zel**, Spring Boot 3.5-tel és Java 21-gyel. A mostani szabályok szerint (Lombok és mapper nélkül, kiinduló projekt nélkül, `init-db.sql`-lel) átírt változat: **[`../zh_autokereskedes_nullarol`](../zh_autokereskedes_nullarol)**. A régi feladatlap miatt maradt meg, mintának **ne** ezt használd.

A feladat a `FELADAT.pdf`, kiegészítve a lenti **6. feladattal (Angular)**. **A kiinduló projekteket én raktam össze**, mert a valódik nem voltak meg. A mezők, a táblák és a portok ezért eltérhetnek a valódi ZH-étól, de a feladatok és a nehéz részek ugyanazok.

| Mappa | Mire |
|---|---|
| `zh-backend-kiindulo` | Ebből gyakorolj: entitások és DTO-k csak mezőkkel, üres service, Liquibase, compose |
| `zh-backend-megoldas` | A kész backend |
| `zh-angular-kiindulo` | Üres Angular 21 projekt (`ng new`), ugyanaz, mint a kurzusos ZH-ban |
| `zh-angular-megoldas` | A kész Angular felület |

**Javasolt menet:** előbb egyedül a két `-kiindulo` mappában, és csak elakadásnál nézz bele a megoldásba. Részletesen lásd: [Hogyan gyakorolj és ellenőrizz](#hogyan-gyakorolj-és-ellenőrizz).

## Indítás

Három dolog fut egyszerre, mindegyik a saját terminálablakában:

```powershell
# 1. terminál: adatbázis (Docker Desktop fusson!)
cd zh-backend-megoldas\develop
docker compose up -d

# ugyanitt, utána: backend (Java 21 kell hozzá)
cd ..
$env:JAVA_HOME = "$HOME\.jdks\temurin-21.0.11"
.\mvnw.cmd spring-boot:run
```

```powershell
# 2. terminál: Angular
cd zh-angular-megoldas
npm install
npm start
```

| Cím | Mi |
|---|---|
| http://localhost:8084/api/car-dealer | Kereskedések JSON-ban |
| http://localhost:8084/docs | Swagger UI |
| http://localhost:8084/ | Bónusz listaoldal (sima HTML) |
| http://localhost:4200 | Angular felület |

A két backend projekt ugyanazt az adatbázist használja (`zh-car-dealer`). Tiszta, kezdeti adatokhoz: `docker compose down -v`, majd `up -d`. Az első indításkor a Liquibase újra létrehozza a táblákat és a demóadatokat.

---

## Mit kellett hozzáadni a kiinduló projekthez?

```xml
spring-boot-starter-data-jpa      <!-- 1. feladat (a starter-jdbc-t le is lehet cserelni, benne van) -->
spring-boot-starter-validation    <!-- 4. feladat -->
mapstruct                         <!-- 2. feladat -->
lombok                            <!-- getterek, setterek, konstruktor -->
```

**A MapStruct és a Lombok is fordításkor generál kódot,** ezért mindkettőt a `maven-compiler-plugin` `annotationProcessorPaths` részébe is be kell írni:

```xml
<annotationProcessorPaths>
    <path>lombok</path>
    <path>lombok-mapstruct-binding</path>
    <path>mapstruct-processor</path>
</annotationProcessorPaths>
```

**A sorrend számít.** A MapStruct a gettereket és settereket használja, amiket a Lombok generál. A `lombok-mapstruct-binding` gondoskodik róla, hogy a Lombok fusson le előbb. Nélküle a MapStruct ilyen hibát adhat: „Unknown property … in result type”, mert nem látja a mezőket.

## Liquibase

A táblákat a Liquibase hozza létre az alkalmazás indulásakor a `db/changelog/db.changelog-master.yaml` alapján. **A feladat szerint ehhez nem kell nyúlni.**

Két dolgot viszont tudni kell róla:
- **`spring.jpa.hibernate.ddl-auto: none`:** a Hibernate ne próbálja maga létrehozni vagy módosítani a táblákat, mert azt a Liquibase végzi. Spring Bootban Postgresnél ez az alapértelmezés, de érdemes kiírni.
- **Két plusz tábla:** a `databasechangelog` és a `databasechangeloglock`. Ezekben jegyzi fel a Liquibase, melyik changeset futott már le, így minden csak egyszer fut le.

## 1. CarDealerRepository

```java
public interface CarDealerRepository extends JpaRepository<CarDealer, Long> {
}
```

A négy elvárt műveletet a `JpaRepository` adja, kód nélkül:

| Elvárt | Metódus |
|---|---|
| Összes listázása | `findAll()` |
| Betöltés id alapján | `findById(id)` |
| Mentés (új és meglévő) | `save(entity)` |
| Törlés | `delete(entity)` / `deleteById(id)` |

**Az entitás kapcsolata:**

```java
@OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
@JoinColumn(name = "car_dealer_id", nullable = false)
@OrderBy("id")
private List<Vehicle> vehicles = new ArrayList<>();
```

| Rész | Mit csinál |
|---|---|
| `@OneToMany` | Egy kereskedésnek sok járműve van |
| `@JoinColumn(name = "car_dealer_id")` | A `vehicle` tábla ezen oszlopa köti őket össze. A `Vehicle`-ben nincs visszamutató mező, ez egyirányú kapcsolat |
| `cascade = ALL` | A kereskedés mentésekor a járművei is mentődnek. Új kereskedésnél így egy `save` hívással a járművek is létrejönnek |
| `orphanRemoval = true` | **Ha egy jármű kikerül a listából, az adatbázisból is törlődik.** Erre épül a szerkesztés és a jármű törlése |
| `@OrderBy("id")` | A járművek mindig azonos sorrendben jönnek |

**Az `orphanRemoval` nem volt benne az órai kódban,** de ennél a feladatnál kulcsfontosságú. Nélküle a listából kivett jármű az adatbázisban maradna.

## 2. Mapping: MapStruct

**Ezért jár a legtöbb pont:** MapStruct nélkül a 20%-ból legfeljebb 10% jár. Az órán ilyen nem volt, ott kézi `from()` metódusok voltak.

```java
@Mapper(componentModel = "spring")
public interface CarDealerMapper {

    CarDealerDTO toDto(CarDealer carDealer);
    List<CarDealerDTO> toDtoList(List<CarDealer> carDealers);
    VehicleDTO toDto(Vehicle vehicle);

    @Mapping(target = "id", ignore = true)
    CarDealer toEntity(CarDealerSaveDTO dto);

    @Mapping(target = "id", ignore = true)
    Vehicle toEntity(VehicleDTO dto);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "vehicles", ignore = true)
    void updateEntity(CarDealerSaveDTO dto, @MappingTarget CarDealer carDealer);

    @Mapping(target = "id", ignore = true)
    void updateEntity(VehicleDTO dto, @MappingTarget Vehicle vehicle);
}
```

- **Csak az interfészt írod meg.** Az implementációt (`CarDealerMapperImpl`) a MapStruct fordításkor generálja a `target/generated-sources/annotations` mappába. Érdemes egyszer belenézni, mert ott látszik, hogy ugyanazt a kódot írja meg, amit kézzel írnál.
- **`componentModel = "spring"`:** a generált osztály Spring bean lesz, így a service injektálhatja.
- **Listák:** a `CarDealerDTO.vehicles` listát a MapStruct magától átalakítja a `toDto(Vehicle)` metódussal. Elég, ha a mapper ismeri az egyes elemek átalakítását.
- **`@Mapping(target = "id", ignore = true)`:** új elemnél az id-t az adatbázis adja. A kliens által küldött id-t figyelmen kívül hagyjuk. Ezt kipróbáltam: `"id": 555` küldésekor a jármű az adatbázistól kapta az id-t.
- **`@MappingTarget`:** nem új objektumot hoz létre, hanem a meglévőbe másol. Ez kell a szerkesztéshez.
- **`vehicles` kihagyása szerkesztéskor:** a járműlistát nem cseréljük le egyben, hanem a service elemenként hasonlítja össze. Lásd lent.

## 2. Service

A feladat szerint a service **csak DTO-t fogadhat és adhat vissza**, entitást nem. A mapper mindig a service-en belül fut, a `@Transactional` tranzakcióban. Ez azért fontos, mert a járművek lustán (LAZY) töltődnek be, és a tranzakción kívül már nem érhetők el.

### Az `edit`: a legnehezebb rész

A feladat szerint a kapott járműlistában háromféle változás lehet:

| Kapott lista | Mit kell tenni |
|---|---|
| Egy meglévő jármű hiányzik belőle | Törölni |
| Van benne id nélküli jármű | Új járműként létrehozni |
| Van benne meglévő id-jű jármű | A meglévő adatait frissíteni |

```java
// a) torolt: amelyik meglevo nincs a kapott listaban
Set<Long> megmaradok = dto.getVehicles().stream()
        .map(VehicleDTO::getId).filter(Objects::nonNull).collect(Collectors.toSet());
carDealer.getVehicles().removeIf(vehicle -> !megmaradok.contains(vehicle.getId()));

for (VehicleDTO jarmu : dto.getVehicles()) {
    if (jarmu.getId() != null) {
        // b) meglevo: frissul
        this.carDealerMapper.updateEntity(jarmu, meglevok.get(jarmu.getId()));
    } else {
        // c) uj
        carDealer.getVehicles().add(this.carDealerMapper.toEntity(jarmu));
    }
}
```

**Miért nem cseréljük le az egész listát?** Ha a régi listát kiürítenénk, és a DTO-kból újat építenénk, minden jármű törlődne, majd új id-vel jönne létre. Akkor a „meglévő jármű adatai változtak” eset elveszne, és az id-k is megváltoznának.

**Idegen jármű:** ha a kliens egy másik kereskedés járművének id-jét küldi, a service 404-et ad. Különben egy kereskedés átírhatná egy másik kereskedés járművét. A hiba miatt az egész tranzakció visszagördül, így a név sem változik meg. Ezt is kipróbáltam.

**`saveAndFlush`:** a módosítások azonnal az adatbázisba kerülnek, így az új járművek már a válaszban id-vel jelennek meg.

### A `deleteCar`

```java
boolean torolve = carDealer.getVehicles().removeIf(vehicle -> vehicle.getId().equals(vehicleId));
if (!torolve) {
    throw new NotFoundException("A(z) " + vehicleId + " azonosítójú jármű nem ennél a kereskedésnél van.");
}
```

Elég kivenni a listából, az `orphanRemoval` törli az adatbázisból. A `removeIf` visszatérési értékéből derül ki, hogy a jármű egyáltalán ehhez a kereskedéshez tartozott-e.

## 3. Controller

| Metódus | HTTP | Útvonal | Válasz |
|---|---|---|---|
| `listAllCarDealers` | GET | `/api/car-dealer` | 200 |
| `loadCarDealer` | GET | `/api/car-dealer/{id}` | 200 / 404 |
| `create` | POST | `/api/car-dealer` | 201 / 400 |
| `edit` | PUT | `/api/car-dealer/{id}` | 200 / 400 / 404 |
| `removeCar` | DELETE | `/api/car-dealer/{id}/{vehicleId}` | 204 / 404 |

**Névkülönbség:** a controllerben `removeCar`, a service-ben `deleteCar` a neve. A feladat így adja meg, a controller a service `deleteCar` metódusát hívja.

## 4. Dokumentáció és validáció

**OpenAPI:** `@Tag` a controlleren, `@Operation` és `@ApiResponse` a metódusokon, `@Parameter` az útvonal-paramétereken, `@Schema` a DTO-mezőkön. Megtekintés: http://localhost:8084/docs

**Validáció:**

```java
public class CarDealerSaveDTO {
    @NotBlank private String name;
    @NotBlank private String address;
    @NotNull @Valid private List<VehicleDTO> vehicles;
}
```

**A `@Valid` a lista mezőn kulcsfontosságú.** Nélküle a járművek mezőit (`@NotBlank brand`, `@NotNull price`) nem ellenőrizné a rendszer, csak a kereskedés saját mezőit. A hibaüzenetben a mező neve ilyenkor `vehicles[0].brand`.

A controller paraméterén is kell a `@Valid`, különben semmi nem fut le.

## 5. Bónusz: listaoldal

A `src/main/resources/static/index.html` egy egyszerű HTML oldal, ami JavaScriptből lekéri a `/api/car-dealer` végpontot, és táblázatba teszi az eredményt.

- **A `static` mappát a Spring Boot magától kiszolgálja** a `/` címen, ehhez nem kell kód.
- **Nem kell CORS,** mert az oldal és az API ugyanarról a címről jön.
- **Az adatok `textContent`-tel kerülnek a táblázatba,** nem `innerHTML`-lel, így egy kereskedés nevében lévő HTML-kód nem futna le.

A feladat szerint bármilyen UI technológia jó. **A valódi ZH-n viszont Angular lesz,** ezért ehhez a gyakorlóhoz is készült Angular feladat, lásd a 6. feladatot.

## 6. Angular (kiegészítő feladat)

Ez nincs benne a `FELADAT.pdf`-ben, a kurzusos ZH 7. feladatának mintájára írtam hozzá.

> **Feladat** (`zh-angular-kiindulo`, a backend fusson közben):
> 1. A backend engedje, hogy a `http://localhost:4200` címről hívják (CORS).
> 2. Legyen egy fejléc komponens, benne a cím: `Autókereskedés: <NEPTUN-KÓD>`, és egy **Kereskedések** gomb, ami a `/car-dealers` oldalra navigál. A fejléc minden oldalon látszódjon.
> 3. A `/car-dealers` oldalon táblázat: Id, Név, Cím, járművek száma, és soronként egy **Részletek** gomb. Az üres útvonal (`''`) erre irányítson át.
> 4. A **Részletek** gomb a `/car-dealers/:id` oldalra visz. Itt látszik a kereskedés neve, címe és a járművei táblázatban (márka, típus, évjárat, ár). Minden jármű mellett **Törlés** gomb, ami megerősítés után törli a járművet (`DELETE /api/car-dealer/{id}/{vehicleId}`), majd frissíti a listát.
> 5. Ha a backend nem érhető el, vagy nincs ilyen kereskedés, hibaüzenet jelenjen meg.
> 6. A backend hívások egy service-ben legyenek, ne a komponensekben. Az `ng build` és az `ng test` fusson le.

### A megoldás felépítése

```text
src/app/
├── app.config.ts           provideHttpClient(), withComponentInputBinding(), magyar számformátum
├── app.routes.ts           /car-dealers, /car-dealers/:id, '' → átirányítás
├── app.html                <app-header/> + <router-outlet/>
├── core/
│   ├── model/car-dealer.model.ts      a backend DTO-k TypeScript interfészei
│   └── services/car-dealer.service.ts a 3 HTTP hívás
└── components/
    ├── header/                         cím + routerLink gomb
    ├── car-dealer-list/                lista (GET /api/car-dealer)
    └── car-dealer-details/             részletek + törlés
```

### Lépésenként, a kiinduló projektből

**1. CORS a backenden** (`CarDealerController`):

```java
@CrossOrigin(origins = "http://localhost:4200")
```

Az Angular a 4200-as porton fut, a backend a 8084-esen. A böngésző ezt két külön oldalnak tekinti, és a backend engedélye nélkül blokkolja a választ. A bónusz `index.html`-nél ez nem kellett, mert az ugyanarról a szerverről jön, mint az API.

**2. `HttpClient` regisztrálása** (`app.config.ts`): `provideHttpClient()`. Nélküle a böngésző konzoljában `NullInjectorError: No provider for HttpClient` hiba jön, és üres az oldal.

**3. Modell** (`car-dealer.model.ts`): interfészek, a mezőnevek pontosan egyeznek a JSON mezőivel (`manufactureYear`, nem `year`). A TypeScript csak segít, futáskor nem ellenőriz semmit: ha elírod a mezőnevet, egyszerűen üres lesz a cella.

**4. Service** (`car-dealer.service.ts`):

```ts
private readonly http = inject(HttpClient);
private readonly baseUrl = 'http://localhost:8084/api/car-dealer';

listCarDealers()               { return this.http.get<CarDealerDto[]>(this.baseUrl); }
loadCarDealer(id: number)      { return this.http.get<CarDealerDto>(`${this.baseUrl}/${id}`); }
removeCar(id, vehicleId)       { return this.http.delete<void>(`${this.baseUrl}/${id}/${vehicleId}`); }
```

Ezek `Observable`-t adnak vissza. **A kérés csak akkor indul el, ha valaki `subscribe`-ol rá**, ezt a komponens teszi meg.

**5. Fejléc** (`ng generate component components/header`): a gomb `routerLink="/car-dealers"`, az `imports`-ban kell a `RouterLink`. Az `app.html`-ben `<app-header/>` a `<router-outlet/>` fölött, így minden oldalon látszik.

**6. Lista** (`car-dealer-list`):

```ts
readonly carDealers = signal<CarDealerDto[]>([]);

ngOnInit(): void {
  this.carDealerService.listCarDealers().subscribe({
    next: carDealers => this.carDealers.set(carDealers),
    error: () => this.error.set('Nem sikerült betölteni ... Fut a backend?')
  });
}
```

A sablonban `@for (carDealer of carDealers(); track carDealer.id) { ... } @empty { ... }`. A signalt függvényként kell olvasni: `carDealers()`. A Részletek gomb: `[routerLink]="['/car-dealers', carDealer.id]"`, ebből lesz a `/car-dealers/1`.

**7. Részletek** (`car-dealer-details`): az új rész az **útvonal-paraméter**.

```ts
// app.routes.ts
{ path: 'car-dealers/:id', component: CarDealerDetailsComponent }

// app.config.ts
provideRouter(routes, withComponentInputBinding())

// a komponensben: az URL :id része automatikusan ide kerül
readonly id = input.required<number, string>({ transform: Number });
```

Az URL-ben minden szöveg, ezért a `transform: Number` számmá alakítja. **Régebbi, szintén jó megoldás**, ha az órán ezt tanultátok:

```ts
private route = inject(ActivatedRoute);
const id = Number(this.route.snapshot.paramMap.get('id'));
```

A törlés után újra le kell kérni az adatokat (`next: () => this.load()`), különben a táblázatban ott maradna a törölt sor.

**8. Ár formázása:** a `{{ vehicle.price | number }}` alapból angol formátumot ad (`8,900,000`). A magyarhoz (`8 900 000`) az `app.config.ts`-ben `registerLocaleData(localeHu)` és `{ provide: LOCALE_ID, useValue: 'hu' }` kell. Ez csak szépítés, pontot valószínűleg nem ér.

**9. Teszt** (`app.spec.ts`): a generált teszt a `Hello, zh-angular` szöveget keresi, ami már nincs ott, ezért **át kell írni**, különben az `ng test` elbukik. A megoldásban a fejlécben lévő Neptun-kódot ellenőrzi. A `provideRouter([])` azért kell, mert a fejléc `routerLink`-et használ.

### Gyakori hibák (F12 → Console)

| Hibaüzenet | Ok |
|---|---|
| `blocked by CORS policy` | Hiányzik a `@CrossOrigin`, vagy rossz a port benne |
| `ERR_CONNECTION_REFUSED` | Nem fut a backend, vagy rossz a port a service-ben |
| `NullInjectorError: No provider for HttpClient` | Hiányzik a `provideHttpClient()` |
| `'app-header' is not a known element` | A komponens nincs benne az `App` `imports` tömbjében |
| A Részletek oldalon az `id` `undefined` | Hiányzik a `withComponentInputBinding()`, vagy az input neve nem egyezik a `:id`-vel |

## A teszt adatbázis nélkül

A `ZhApplicationTests` itt kikapcsolja a Liquibase-t és a Hibernate metaadat-lekérdezését:

```java
@SpringBootTest(properties = {
        "spring.liquibase.enabled=false",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.PostgreSQLDialect",
        "spring.jpa.properties.hibernate.boot.allow_jdbc_metadata_access=false"
})
```

Így a `mvn clean package` futó adatbázis nélkül is lefut. Ilyenkor a teszt csak azt ellenőrzi, hogy a Spring beanek felállnak-e (mapper, service, controller). Az előző ZH-ban kifejezetten feltétel volt, hogy a projekt forduljon, ezért érdemes megszokni.

## Mit próbáltam ki?

| Mit | Eredmény |
|---|---|
| A kiinduló projekt fordítása | Fordul |
| A kiinduló projekt indítása adatbázissal | A Liquibase létrehozza a táblákat és a demóadatokat |
| A megoldás `mvn clean package` parancsa adatbázis nélkül | Sikeres, a MapStruct legenerálja a `CarDealerMapperImpl`-t |
| Listázás, betöltés, nem létező id | 200 / 404 |
| Létrehozás járművekkel, a küldött id figyelmen kívül hagyásával | 201 |
| Üres név, üres cím, hibás jármű | 400, mezőnként, a `vehicles[0].brand` mezőt is beleértve |
| **Edit egy kéréssel:** két meglévő módosul, egy kimarad, egy új | Mind a négy megtörtént, a kimaradt jármű az adatbázisból is törlődött |
| Edit idegen jármű id-vel | 404, és semmi nem változott |
| Jármű törlése: sajátot, kétszer, idegent, nem létező kereskedésből | 204 / 404 / 404 / 404 |
| Swagger UI, listaoldal böngészőben | Működik |
| Angular: `ng build`, `ng test` | Sikeres, 2/2 teszt |
| Angular a böngészőben: lista, Részletek, jármű törlése, nem létező id (999) | Működik, a CORS fejléc megjön, a 999-nél hibaüzenet |

## A ZH-n

1. **Fordítsd le először a kiinduló projektet,** és indítsd el a compose-t. Az előző ZH-ban a kiinduló környezetben is volt hiba.
2. **Kezdd a MapStructtal,** mert az ér a legtöbbet. Ha a fordítás `Unknown property` hibát ad, nézd meg az `annotationProcessorPaths` sorrendjét.
3. **Az `edit`-nél ne felejtsd el az `orphanRemoval`-t,** különben a listából kivett jármű az adatbázisban marad.
4. **A `@Valid` kell a lista mezőre is,** nem csak a controller paraméterére.
5. **Az Angularnál ne felejtsd el a `@CrossOrigin`-t és a `provideHttpClient()`-et,** és írd át a generált `app.spec.ts`-t.

## Hogyan gyakorolj és ellenőrizz

### 1. Friss másolat

A kiinduló mappákat ne írd felül, mert akkor nem tudsz újrakezdeni. Másold ki őket egy új helyre:

```powershell
cd C:\Patrik\Prog5
mkdir gyakorlas-autokereskedes
Copy-Item -Recurse zh2-autokereskedes\zh-backend-kiindulo gyakorlas-autokereskedes\zh-backend
Copy-Item -Recurse zh2-autokereskedes\zh-angular-kiindulo gyakorlas-autokereskedes\zh-angular
```

Az IntelliJ-ben a `zh-backend` mappát nyisd meg, a VS Code-ban a `zh-angular` mappát.

### 2. A két projekt egyszerre fut, nem kell váltogatni

A két projekt csak HTTP-n keresztül találkozik, ezért **egyszerre fut mindkettő, két külön ablakban**:

| Ablak | Mi fut benne | Mikor indítsd újra |
|---|---|---|
| IntelliJ | backend, 8084 | Java-módosítás után (Stop → Run) |
| VS Code terminál | `npm start`, 4200 | Szinte soha: mentésre magától újratölt |
| Docker Desktop | Postgres, 5436 | Soha, csak ha nullázni akarod (`down -v`) |

### 3. Ellenőrzés lépésenként

**Backend, az Angular előtt.** Ha a backend nem jó, az Angular sem lesz az.
1. **Swagger:** http://localhost:8084/docs, és minden végpont *Try it out* gombbal. Nézd a státuszkódokat is: 201, 204, 400, 404.
2. **`mvnw clean package` adatbázis nélkül:** állítsd le a compose-t (`docker compose stop`), és fusson le BUILD SUCCESS-szel.

**Angular, a backenddel együtt:**
1. Fusson a Docker, a backend és az `npm start`.
2. **Nyisd meg:** http://localhost:4200, és nyomj F12-t.
   - A *Console* fülön látszanak a hibák.
   - A *Network* fülön látszik minden kérés a backend felé: az URL, a státusz, és a *Response* alatt a JSON. **Itt látszik, hogy a két projekt tényleg beszélget.**
3. **Kattints végig:** lista → Részletek → Törlés. A törlés után a Swaggerben a `GET /api/car-dealer/1` is mutassa, hogy a jármű eltűnt.
4. **Teszt és build:** `npx ng test --watch=false` és `npx ng build`.

### 4. Összevetés a megoldással

A megoldást ne másold, hanem a sajátod mellé téve vesd össze. Az IntelliJ-ben két mappa összehasonlítása: jobb klikk a két mappán → *Compare Directories*. A VS Code-ban: jobb klikk egy fájlon → *Select for Compare*, majd a másikon *Compare with Selected*.

A megoldást csak akkor indítsd el, ha a sajátod le van állítva. Ugyanazokat a portokat használják (8084, 4200), ezért egyszerre nem futhatnak.
