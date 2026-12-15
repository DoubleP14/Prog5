# Gyakorló „mindenes” ZH – Önkéntes projektek + az első ZH anyaga

Saját gyakorlófeladat, nem hivatalos. Arra az esetre készült, ha a pót a két ZH anyagát együtt kérdezi.

**Kiinduló projekt nincs, csak ez a feladatlap és a mellékelt `init-db.sql`.**

## Általános szabályok

- Spring Boot, Java 25, Maven, Spring Data JPA.
- **Nem használható Lombok, ModelMapper és MapStruct.**
- Felhasználói felület kizárólag Angularban.
- A backend csak akkor értékelhető, ha a `mvn clean package` lefut, futó adatbázis nélkül is.
- A dependency injection során, ahol lehetséges, az interface-re hivatkozzon.

## 1–7. Alapok

Ugyanaz, mint a `zh_nullarol/FELADAT.md` 1–7. pontja: Docker, repositoryk, service-ek, controllerek, kapcsolatok, validáció és dokumentáció, valamint az Angular lista és az önkéntesek oldala. **Az új projekt űrlapja itt nem kell.**

Az egyetlen eltérés: a compose projekt neve `zh-mindenes-<neptun>`, a külső port **5438**.

---

## 8. Bejelentkezés (Spring Security)

- Az alkalmazás felhasználói a memóriában legyenek. A jelszó mindenkinél `password`:

| Felhasználó | Szerepkörök |
|---|---|
| `admin` | `ADMIN`, `ORGANIZER` |
| `szervezo` | `ORGANIZER` |
| `onkentes` | `VOLUNTEER` |

- A projektek olvasása (`GET /api/projects/**`) és a Swagger bejelentkezés nélkül is elérhető legyen. Ezt hívja az Angular felület, aminek bejelentkezés nélkül is működnie kell.
- Minden más végponthoz be kell jelentkezni, HTTP Basic módszerrel.
- Bejelentkezés nélkül **401**, jogosultság nélkül **403** legyen a válasz.
- A Swaggerben lehessen felhasználónevet és jelszót megadni.

## 9. Jogosultság (global method security)

1. Engedélyezze a global method security-t.
2. Projektet létrehozni, módosítani és feladatot felvenni csak `ORGANIZER` vagy `ADMIN` szerepkörrel lehessen.
3. Projektet lezárni és önkéntest törölni csak `ADMIN` tudjon.
4. **Bónusz:** a `GET /api/projects` (összes projekt) a lezárt projekteket csak `ADMIN` szerepkörű felhasználónak adja vissza. A szűrést global method security segítségével végezze, a service metódus visszatérési értékén.

## 10. Két implementáció (DI név szerint)

- Készítsen egy `NotificationService` interface-t két implementációval: `email` és `mock` néven.
  - Az `email` csak a naplóba írja az üzenetet.
  - A `mock` megjegyzi az elküldött üzeneteket.
- Sikeres jelentkezéskor a `ProjectService` küldjön értesítést a `mock` implementáción keresztül. **Az importok között nem szerepelhet egyik implementáció sem, csak az interface.**
- `GET /api/notifications`: az elküldött értesítések listája, csak `ADMIN` számára.

## 11. Többnyelvűség (I18n)

- Minden hibaüzenet, validációs üzenet és értesítés szövege a `messages` resource bundle-ből jöjjön.
- Legyen magyar és angol változat. A kérés `Accept-Language` fejléce döntse el a nyelvet. Ha nincs ilyen fejléc, magyar legyen.
