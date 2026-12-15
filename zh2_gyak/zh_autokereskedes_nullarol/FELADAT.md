# Autókereskedés ZH – nulláról, a mostani szabályokkal

A régi autókereskedéses ZH (`EREDETI-FELADAT.pdf`) átírva a 12.10-i ZH szabályaira. Saját gyakorlófeladat, nem hivatalos.

**Kiinduló projekt nincs, csak ez a feladatlap és a mellékelt `init-db.sql`.**

## Általános szabályok

- Spring Boot, Java 25, Maven. A JDBC és a JPA alapú megoldások közül szabadon lehet választani, de következetesen.
- **Nem használható Lombok, ModelMapper és MapStruct.**
- Felhasználói felület kizárólag Angularban.
- A dependency injection során, ahol lehetséges, az interface-re hivatkozzon.
- A backend csak akkor értékelhető, ha a `mvn clean package` lefut.
- Leadás: egy zip, `zh2-<NEPTUN-KÓD>.zip` néven, mindkét projekttel, a `target` és a `node_modules` mappa nélkül.

Az alkalmazás két entitást kezel:
- **CarDealer** (kereskedés): id, name, address
- **Vehicle** (forgalmazott jármű): id, brand, model, manufactureYear, price

Egy kereskedéshez több jármű tartozik, egy jármű pontosan egy kereskedéshez. A kapcsolatot a `vehicle` tábla `car_dealer_id` oszlopa tárolja.

## 1. Docker compose

A mellékelt `init-db.sql` létrehozza a táblákat és a mintaadatokat, ezt nem kell módosítania.

- A compose projekt neve tartalmazza a Neptun-kódját. **Ennek hiányában az 1. feladat nem ér pontot!**
- PostgreSQL 17. Adatbázis: `car_dealer_db`, felhasználó: `car_dealer`, jelszó: `Secret12345678.`, külső port: 5440, belső: 5432.
- Az adatok nevesített volume-ban tárolódjanak, és az `init-db.sql` az első induláskor fusson le.
- Az `application.yaml`-ban állítsa be a kapcsolódási adatokat.

## 2. CarDealerRepository

Készítsen egy `CarDealerRepository`-t a választott technológiával:
1. Összes kereskedés listázása
2. Egy kereskedés betöltése azonosító alapján
3. Kereskedés mentése (a járműveivel együtt)
4. Kereskedés törlése

## 3. CarDealerService

Implementálja az alábbi metódusokat. A service nem fogadhat és nem adhat vissza entitást, csak DTO-t. **A kereskedéseknek járművei vannak, ezeket is kezelni kell.**

1. `public List<CarDealerDTO> listAllCarDealers()`: a kereskedések a járműveikkel
2. `public CarDealerDTO loadCarDealer(Long id)`
3. `public CarDealerDTO create(CarDealerSaveDTO dto)`: a kereskedés a megadott járművekkel együtt jön létre
4. `public CarDealerDTO edit(Long id, CarDealerSaveDTO dto)`
5. `public void deleteCar(Long id, Long vehicleId)`: egy jármű törlése a kereskedésből

Meglévő elem szerkesztésekor és törlésekor ellenőrizze, hogy létezik-e. Ha nem, dobjon kivételt!

**A szerkesztésnél a kapott járműlista a kereskedés teljes új állapota:**
- az **azonosító nélküli** jármű új, ezt létre kell hozni;
- az **azonosítóval** érkező jármű meglévő, az adatait frissíteni kell;
- a meglévő járművek közül amelyik **kimaradt** a listából, azt törölni kell;
- ha a lista olyan azonosítót tartalmaz, ami nem ehhez a kereskedéshez tartozik, dobjon kivételt.

A `deleteCar` dobjon kivételt, ha a jármű nem ennél a kereskedésnél van.

## 4. CarDealerController

Minden útvonal a `/api/car-dealer` alá kerüljön.

| Szignatúra | Útvonal | HTTP |
|---|---|---|
| `public List<CarDealerDTO> listAllCarDealers()` | | GET |
| `public CarDealerDTO loadCarDealer(Long id)` | `/{id}` | GET |
| `public CarDealerDTO create(CarDealerSaveDTO dto)` | | POST |
| `public CarDealerDTO edit(Long id, CarDealerSaveDTO dto)` | `/{id}` | PUT |
| `public void removeCar(Long id, Long vehicleId)` | `/{id}/{vehicleId}` | DELETE |

## 5. Dokumentáció, validáció, hibakezelés

- OpenAPI leírás a controller osztályhoz és minden metódusához.
- Üres szöveges mező ne legyen menthető, a gyártási év és az ár kötelező (az év legalább 1886, az ár nem negatív). **A járműlista elemeit is ellenőrizni kell.**
- Értelmes HTTP-státuszkódok: 400, 404.

## 6. Angular felület

A backend a 8084-es porton fusson.

1. **Header:** a Neptun-kódja és egy hivatkozás a kereskedések listájára.
2. **Kereskedések:** a `/api/car-dealer` endpointot hívja, táblázatban: azonosító, név, cím, járművek száma.
3. **Részletek oldal:** a lista minden sorában egy hivatkozás a `/car-dealers/:id` útvonalra. Az oldal az útvonalból olvassa ki az azonosítót, és táblázatban mutatja a kereskedés járműveit (márka, típus, évjárat, ár). Ha nincs járműve, a táblázat helyett szöveg jelenjen meg.
4. **Törlés:** a részletek oldalon minden jármű mellett legyen egy *Törlés* gomb, ami a `DELETE /api/car-dealer/{id}/{vehicleId}` végpontot hívja, majd frissíti a listát.

---

### Mi változott az eredetihez képest?

| Eredeti | Most |
|---|---|
| kiinduló projekt Liquibase-zel | nincs, csak `init-db.sql` |
| Lombok használható | **tilos** |
| *„lehetőleg MapStruct”* | **tilos**, kézi `from()` |
| bónusz: tetszőleges UI | **kötelező Angular**, részletek oldallal és törléssel |
| Spring Boot 3.5, Java 21 | Spring Boot 4.2, Java 25 |
