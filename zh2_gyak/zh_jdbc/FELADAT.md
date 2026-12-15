# Gyakorló ZH – Önkéntes projektek (nulláról)

**Kiinduló projekt nincs, csak ez a feladatlap és a mellékelt `init-db.sql`.** Saját gyakorlófeladat a legutóbbi ZH mintájára, nem hivatalos feladatsor.

Készítsen backendet (`zh-backend`) és Angular felületet (`zh-angular`) önkéntes projektek kezeléséhez.

## Általános szabályok

- Spring Boot, Java 25, Maven. JDBC vagy JPA alapú megoldás, következetesen.
- **Nem használható Lombok, ModelMapper és MapStruct.**
- Felhasználói felület kizárólag Angularban.
- A backend csak akkor értékelhető, ha a `mvn clean package` lefut.
- A dependency injection során, ahol lehetséges, az interface-re hivatkozzon.

## Adatmodell

- **Project:** id, name, location, deadline (dátum), maxVolunteers (pozitív), closed
- **Volunteer:** id, name, email (egyedi), phone
- **Task:** id, description, done
- Egy projektre több önkéntes, egy önkéntes több projektre jelentkezhet.
- Egy projekthez több feladat (task) tartozik, egy feladat pontosan egy projekthez.

## 1. Docker compose és adatbázis

- A compose projekt neve tartalmazza a Neptun-kódot.
- PostgreSQL 17, adatbázis: `volunteer_db`, felhasználó: `volunteer_manager`, jelszó: `Volunteer2026!`, külső port: 5437.
- Az adatok nevesített volume-ban tárolódjanak.
- A mellékelt `init-db.sql` az adatbázis első indulásakor fusson le. A fájlt nem kell módosítani.

## 2. Repository

Mindhárom entitáshoz. Külön lekérdezések:

- a nem lezárt, a megadott dátumnál későbbi határidejű projektek, határidő szerint növekvő sorrendben
- önkéntes keresése e-mail-cím alapján
- egy projekt feladatai

## 3–4. Service és Controller

**Projektek** (`/api/projects`): összes, nyitottak (`/open`), egy projekt, létrehozás, módosítás, lezárás. Lezáráskor a rekord nem törlődik, a `closed` lesz `true`.

**Önkéntesek** (`/api/volunteers`): összes, egy önkéntes, létrehozás, módosítás, törlés. Foglalt e-mail-cím esetén kivétel.

Nem létező azonosító esetén kivétel. A service nem adhat ki entitást, csak DTO-t.

## 5. Kapcsolatok

- Projekt önkénteseinek listázása, jelentkezés, lejelentkezés. Jelentkezéskor kivétel, ha a projekt lezárt, betelt, vagy az önkéntes már jelentkezett.
- Projekt feladatainak listázása, új feladat felvétele a projekthez.

## 6. Dokumentáció, validáció, hibakezelés

- OpenAPI leírás minden controllerhez és metódushoz.
- Üres szöveg, hibás e-mail és nem pozitív létszám ne legyen menthető.
- Értelmes HTTP státuszkódok: 400, 404, 409.

## 7. Angular

1. Header a Neptun-kóddal, hivatkozás a projektlistára és az új projekt oldalra.
2. Lista a nyitott projektekről, táblázatban.
3. Önkéntesek oldal: `/projects/:id/volunteers`. Ha nincs jelentkező, táblázat helyett szöveg.
4. Űrlap új projekt felvételéhez (`/projects/new`). Sikeres mentés után a listára navigál.
