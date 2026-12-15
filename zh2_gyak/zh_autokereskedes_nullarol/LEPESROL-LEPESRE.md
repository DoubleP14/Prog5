# Autókereskedés nulláról – lépésről lépésre

A feladat a [FELADAT.md](FELADAT.md) (a régi autókereskedéses ZH a mostani szabályokra átírva), a kapott fájl az [init-db.sql](init-db.sql), a kész kód a `megoldas` mappában van.

A menet ugyanaz, mint eddig (`zh_nullarol/LEPESROL-LEPESRE.md`, sablonok: [OSSZEFOGLALO-ZH.md](../OSSZEFOGLALO-ZH.md)). **Itt csak azt írom le, ami új**, és ez nem kevés: **ez az egyetlen gyakorló 1–N kapcsolattal, ahol a gyerekeket a szülővel együtt kell menteni és szinkronizálni.**

**Kipróbálva:** a `mvn clean package` adatbázis nélkül sikeres. Minden végpontot végigpróbáltam, a szerkesztést minden esetével együtt. Az Angular működik, a törléssel együtt. A Dockerfile is felépül, és a konténer kiszolgál.

---

## 0. Az `init-db.sql` olvasása

```sql
CREATE TABLE car_dealer (id BIGSERIAL PRIMARY KEY, name VARCHAR(255) NOT NULL, address VARCHAR(255) NOT NULL);
CREATE TABLE vehicle (
    id BIGSERIAL PRIMARY KEY, brand VARCHAR(100) NOT NULL, model VARCHAR(100) NOT NULL,
    manufacture_year INTEGER NOT NULL CHECK (manufacture_year >= 1886),
    price            INTEGER NOT NULL CHECK (price >= 0),
    car_dealer_id    BIGINT  NOT NULL REFERENCES car_dealer (id));
```

| Amit látsz | Ami következik |
|---|---|
| nincs `CREATE DATABASE` | **kell** `POSTGRES_DB: car_dealer_db` |
| **nincs kapcsolótábla**, de a `vehicle`-ben ott a `car_dealer_id` | **1–N kapcsolat** |
| `car_dealer_id ... NOT NULL` | egy jármű nem létezhet kereskedés nélkül |
| `CHECK (manufacture_year >= 1886)`, `CHECK (price >= 0)` | `@Min(1886)`, `@Min(0)` a DTO-n |
| `VARCHAR(100)` | `@Size(max = 100)` |
| a 3. kereskedésnek nincs járműve (a komment is mondja) | az Angularban a szöveges eset |

## 1–3. Projekt, Docker, yaml
Ugyanúgy, mint eddig. Compose: `POSTGRES_DB: car_dealer_db`, `car_dealer` / `Secret12345678.`, `5440:5432`. Yaml: `localhost:5440/car_dealer_db`, `server.port: 8084`.

## 4. Entitások: az 1–N kapcsolat

### Melyik oldalra?
Az órán (Gyak9) a `Book`-ban `@ManyToOne Author author` volt: **a „sok” oldalon**. Itt viszont **a kereskedés kezeli a járműveit**: a kereskedést a járműlistával együtt kapjuk, és együtt mentjük. Ezért a kapcsolat **a kereskedésben** van, egyirányú `@OneToMany`-ként:

```java
@Entity
@Table(name = "car_dealer")
public class CarDealer {
    ...
    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "car_dealer_id", nullable = false)
    @OrderBy("id")
    private List<Vehicle> vehicles = new ArrayList<>();
```

| Rész | Mit csinál | Ha kimarad |
|---|---|---|
| `@OneToMany` | egy kereskedés → sok jármű | |
| `@JoinColumn(name = "car_dealer_id")` | **melyik oszlop** köti össze őket, a `vehicle` táblában | a Hibernate egy nem létező kapcsolótáblát keres (`car_dealer_vehicles`) |
| `nullable = false` | a `car_dealer_id`-t már az INSERT-ben kitölti | `null value in column "car_dealer_id"` hiba lehet |
| `cascade = CascadeType.ALL` | a kereskedés mentése **a járműveit is menti** | az új járművek nem mentődnek |
| **`orphanRemoval = true`** | ami **kikerül a listából**, az az adatbázisból is törlődik | **a szerkesztés és a törlés nem törölne semmit** |
| `@OrderBy("id")` | mindig ugyanabban a sorrendben jönnek | |

**A `@Table(name = "car_dealer")` itt kell**, mert az osztály neve `CarDealer`. Ebből a Spring `car_dealer`-t csinálna magától is, de így biztos.

A `Vehicle`-ben **nincs** visszamutató mező (nincs `CarDealer carDealer`), csak a sima mezők, a konstruktor, a getterek és a setterek.

## 5. Repository
```java
public interface CarDealerRepository extends JpaRepository<CarDealer, Long> {
}
```
A feladat négy művelete mind ebből jön. **Vehicle repository nem kell**, mert a járműveket a kereskedésen keresztül kezeljük.

## 6. DTO-k: a lista egy DTO-n belül

```java
public record VehicleDTO(
        Long id,                                                            // mentésnél: null = új
        @NotBlank(...) @Size(max = 100) String brand,
        @NotBlank(...) @Size(max = 100) String model,
        @NotNull(...) @Min(value = 1886, ...) Integer manufactureYear,
        @NotNull(...) @Min(value = 0, ...) Integer price) {

    public static VehicleDTO from(Vehicle vehicle) { ... }
}

public record CarDealerDTO(Long id, String name, String address, List<VehicleDTO> vehicles) {

    public static CarDealerDTO from(CarDealer carDealer) {
        return new CarDealerDTO(carDealer.getId(), carDealer.getName(), carDealer.getAddress(),
                carDealer.getVehicles().stream().map(VehicleDTO::from).toList());   // a lista is átalakul
    }
}

public record CarDealerSaveDTO(
        @NotBlank(...) String name,
        @NotBlank(...) String address,
        @NotNull(...) List<@Valid VehicleDTO> vehicles) {                      // <- a @Valid!
}
```

- **A `VehicleDTO` ki- és bemenetnek is jó:** kifelé az `id` ki van töltve, befelé az `id` dönti el, hogy új-e a jármű.
- ⚠️ **A `@Valid` a lista elemtípusán** (`List<@Valid VehicleDTO>`) **nélkül a járművek mezőit nem ellenőrzi senki.** A controllerben lévő `@Valid` csak a `CarDealerSaveDTO` saját mezőit nézi. A hibaüzenetben a mező neve ilyenkor `vehicles[0].brand`.
- A `@NotNull` a listán: ha a kliens nem küld `vehicles`-t, 400 legyen, ne `NullPointerException`.

## 7. Service: a szinkronizálás

[CarDealerService.java](megoldas/zh-backend/src/main/java/hu/mik/pte/prog5/zh/service/CarDealerService.java)

**Létrehozás:** a járműveket a listába tesszük, a `save` a cascade miatt mindet menti.
```java
CarDealer carDealer = new CarDealer(dto.name(), dto.address());
for (VehicleDTO vehicle : dto.vehicles()) {
    carDealer.getVehicles().add(new Vehicle(vehicle.brand(), vehicle.model(), vehicle.manufactureYear(), vehicle.price()));
}
return CarDealerDTO.from(carDealerRepository.save(carDealer));
```
A kliens által küldött jármű-`id` itt nem számít, mindegyik új lesz.

**Szerkesztés, a ZH legnehezebb része.** A feladat:

| A kapott listában | Teendő |
|---|---|
| jármű **id nélkül** | új → `add` |
| jármű **id-vel** | meglévő → setterekkel frissítjük |
| meglévő jármű, ami **nincs a listában** | törölni → `removeIf`, az `orphanRemoval` törli az adatbázisból |
| **idegen vagy nem létező id** | kivétel, és **semmi ne változzon** |

```java
@Transactional
public CarDealerDTO edit(Long id, CarDealerSaveDTO dto) {
    CarDealer carDealer = getCarDealer(id);
    carDealer.setName(dto.name());
    carDealer.setAddress(dto.address());

    // 1. a meglévők id szerint
    Map<Long, Vehicle> existing = carDealer.getVehicles().stream()
            .collect(Collectors.toMap(Vehicle::getId, Function.identity()));

    // 2. idegen id? -> hiba, MIELŐTT bármit módosítanánk
    for (VehicleDTO vehicle : dto.vehicles()) {
        if (vehicle.id() != null && !existing.containsKey(vehicle.id())) {
            throw new NotFoundException("...");
        }
    }

    // 3. törlés: ami nincs benne a kapott id-k között
    Set<Long> kept = dto.vehicles().stream().map(VehicleDTO::id).filter(Objects::nonNull).collect(Collectors.toSet());
    carDealer.getVehicles().removeIf(vehicle -> !kept.contains(vehicle.getId()));

    // 4. frissítés vagy új
    for (VehicleDTO vehicle : dto.vehicles()) {
        if (vehicle.id() != null) {
            Vehicle entity = existing.get(vehicle.id());
            entity.setBrand(vehicle.brand());   // ... a többi mező is
        } else {
            carDealer.getVehicles().add(new Vehicle(...));
        }
    }

    // 5. saveAndFlush: az új járművek már az id-jükkel kerülnek a válaszba
    return CarDealerDTO.from(carDealerRepository.saveAndFlush(carDealer));
}
```

| Részlet | Miért |
|---|---|
| a 2. lépés a módosítások **előtt** | a kivétel úgyis visszagörgeti a tranzakciót, de így egyértelmű, és a név sem módosul |
| `Map<Long, Vehicle>` | gyorsan megtaláljuk a meglévőt az id alapján |
| `removeIf` + `orphanRemoval` | a listából kivett elemet a Hibernate magától törli (`DELETE FROM vehicle …`) |
| **`saveAndFlush`**, nem `save` | a `save` után az új járművek `id`-je még `null` lehet a válaszban. A flush azonnal elküldi az INSERT-et, és megkapjuk az id-t |

**Jármű törlése:**
```java
boolean removed = carDealer.getVehicles().removeIf(vehicle -> vehicle.getId().equals(vehicleId));
if (!removed) {
    throw new NotFoundException("A(z) " + vehicleId + " azonosítójú jármű nem ennél a kereskedésnél van.");
}
carDealerRepository.save(carDealer);
```
A `removeIf` visszatérési értékéből derül ki, hogy a jármű ehhez a kereskedéshez tartozott-e. A törlést megint az `orphanRemoval` végzi.

## 8. Controller
A feladatlap megadja az útvonalakat és a HTTP-metódusokat (`/api/car-dealer`, `/{id}`, `/{id}/{vehicleId}`). **A controller metódusa `removeCar`, a service-é `deleteCar`**, ahogy a feladat kéri.

| # | Kérés | Elvárt |
|---|---|---|
| 1 | `POST`, két járművel | 201, mindkét jármű `id`-t kap |
| 2 | `PUT /api/car-dealer/1`: az 1-es módosítva, a 2-es kihagyva, a 3-as marad, plusz egy új | 200: 1 (új ár), 3, és az új id-vel; **a 2-es az adatbázisból is eltűnt** |
| 3 | `PUT /api/car-dealer/1` a 4-es járművel (a 2. kereskedésé) | **404**, és **semmi nem változott** (a neve sem) |
| 4 | `POST` üres márkával, `1500`-as évvel, negatív árral | 400, `vehicles[0].brand`, `vehicles[0].manufactureYear`, `vehicles[0].price` |
| 5 | `POST` `vehicles` nélkül | 400 |
| 6 | `DELETE /api/car-dealer/1/3`, majd még egyszer | 204, majd 404 |
| 7 | `DELETE /api/car-dealer/1/4` (idegen jármű) | 404 |

Az adatbázisban is nézd meg:
```powershell
docker compose exec postgres psql -U car_dealer -d car_dealer_db -c "select id, brand, price, car_dealer_id from vehicle order by id"
```

## 9. Angular
- `dealers-page`: táblázat, a járművek száma `{{ carDealer.vehicles.length }} db`.
- `dealer-page` (`/car-dealers/:id`): egyetlen kereskedést kér le (`GET /api/car-dealer/{id}`), és **a válaszban már benne vannak a járművek**, nem kell külön kérés.
- **Törlés gomb:** `http.delete<void>(...)`, majd **újra lekérjük** a kereskedést, különben a törölt sor a táblázatban maradna:
  ```ts
  protected removeCar(vehicle: Vehicle): void {
    if (!confirm(`Biztosan törlöd: ${vehicle.brand} ${vehicle.model}?`)) { return; }
    this.carDealerApi.removeCar(this.id, vehicle.id).subscribe({ next: () => this.load() });
  }
  ```
  ```html
  <button type="button" (click)="removeCar(vehicle)">Törlés</button>
  ```
- **Ár formázása:** `{{ vehicle.price | number }}`, `DecimalPipe`. Alapból angol formátumot ad (`7,500,000`). Magyarhoz az `app.config.ts`-be: `registerLocaleData(localeHu)` és `{ provide: LOCALE_ID, useValue: 'hu' }`. A feladat ezt nem kéri.

## Bónusz: Dockerfile
Ebben a projektben kipróbálva: [Dockerfile](megoldas/zh-backend/Dockerfile). A sablon és a magyarázat az `OSSZEFOGLALO-ZH.md` 5.12-es pontjában van.

---

## Gyakori hibák

| Hiba | Ok |
|---|---|
| `relation "car_dealer_vehicles" does not exist` | hiányzik a `@JoinColumn(name = "car_dealer_id")` |
| `null value in column "car_dealer_id"` | hiányzik a `nullable = false` a `@JoinColumn`-ból |
| a kihagyott jármű az adatbázisban marad | hiányzik az `orphanRemoval = true` |
| az új járművek nem mentődnek | hiányzik a `cascade = CascadeType.ALL` |
| az új jármű `id`-je `null` a válaszban | `save` helyett `saveAndFlush` kell |
| a jármű mezőit nem validálja | hiányzik a `@Valid` a lista elemtípusáról: `List<@Valid VehicleDTO>` |
| idegen id esetén mégis módosult a név | az ellenőrzés a módosítás után van, vagy hiányzik a `@Transactional` |
| az Angularban a törölt sor ott marad | a törlés után nem kéred le újra az adatokat |
