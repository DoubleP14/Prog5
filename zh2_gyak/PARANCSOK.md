# Parancsok a ZH-hoz – az elejétől a leadásig

Csak a parancsok, sorrendben. Mindegyik **PowerShellben** fut (Windows Terminal vagy az IntelliJ terminálja).
A `<…>` részeket cseréld le. A példák a kurzusos gyakorlóból vannak (port 5435, `course_db`, backend 8082).

A magyarázatok: [SEGEDLET.md](SEGEDLET.md) (feladatonként), [OSSZEFOGLALO-ZH.md](OSSZEFOGLALO-ZH.md) (témánként).

---

## 0. A ZH előtt (otthon, egyszer)

```powershell
# Megvan minden?
docker version
node -v
ng version
& "$HOME\.jdks\temurin-25.0.5\bin\java.exe" -version
```

```powershell
# Ha nincs Angular CLI (utana uj terminal kell)
npm install -g @angular/cli@21
```

```powershell
# Az image elore letoltve (a ZH-n gyorsabb)
docker pull postgres:17
```

```powershell
# Ha a PowerShell nem engedi az ng-t ("running scripts is disabled")
Set-ExecutionPolicy -Scope CurrentUser RemoteSigned
```
(Vagy minden `ng` elé `npx`: `npx ng serve`.)

---

## 1. A ZH elején

```powershell
# Docker Desktop elinditasa (vagy a Start menubol), aztan:
docker info
```
Ha hibát ír: még nem indult el, várj fél percet.

```powershell
# Egy mappa mindkét projektnek
mkdir C:\ZH
cd C:\ZH
```

```powershell
# Az Angular projektet ELORE inditsd, mert sokaig tolt (kozben jöhet a backend)
ng new zh-angular --style=css --ssr=false --skip-git
```
Ha AI-eszközről kérdez: *None*.

**A backend projekt:** IntelliJ → *New Project → Spring Boot* (`C:\ZH\zh-backend`), lásd [SEGEDLET 1.](SEGEDLET.md#1-projekt-létrehozása).

---

## 2. Adatbázis (a `zh-backend` mappában)

```powershell
cd C:\ZH\zh-backend
```

```powershell
# Az SQL a helyere (ha a Letoltesekben van)
mkdir docker
Copy-Item $HOME\Downloads\init-db.sql .\docker\
```

Megírod a `docker-compose.yml`-t, aztán:

```powershell
docker compose up -d
```

```powershell
# Fut? (Up = jo, Exited = baj)
docker compose ps
```

```powershell
# Megvannak a tablak?
docker compose exec postgres psql -U <felhasznalo> -d <adatbazis> -c "\dt"
# pl.:
docker compose exec postgres psql -U course_manager -d course_db -c "\dt"
```

```powershell
# Egy tabla tartalma (a mintaadatok)
docker compose exec postgres psql -U course_manager -d course_db -c "select * from course"
```

### Ha baj van

```powershell
# Miert allt le?
docker compose logs
```

```powershell
# Ujrakezdes: torli a kotetet is, az SQL ujra lefut (compose vagy SQL modositasa utan)
docker compose down -v
docker compose up -d
```

```powershell
# Melyik program foglalja a portot? (pl. 5435 vagy 8082)
netstat -ano | findstr :5435
```

```powershell
# Az osszes futo kontener (a regi projektjeidei is)
docker ps
```

---

## 3. Backend

**Futtatás:** IntelliJ-ben a ▶ gomb a `…Application` osztály mellett.

```powershell
# Ugyanez terminalbol (a zh-backend mappaban)
$env:JAVA_HOME = "$HOME\.jdks\temurin-25.0.5"
.\mvnw.cmd spring-boot:run
```

**Swagger:** `http://localhost:<backend port>/docs` → pl. http://localhost:8082/docs

```powershell
# Gyors probak Swagger helyett (a hibakodot is kiirja)
Invoke-RestMethod http://localhost:8082/api/courses
```

```powershell
Invoke-RestMethod -Method Post -Uri http://localhost:8082/api/courses -ContentType "application/json; charset=utf-8" -Body '{"name":"Programozás 5"}'
```

```powershell
Invoke-RestMethod -Method Put http://localhost:8082/api/courses/1/students/2
Invoke-RestMethod -Method Delete http://localhost:8082/api/courses/1/students/2
```

```powershell
# Hibas kerés: a valaszban a 400 / 404 / 409 es a hibauzenet
curl.exe -i http://localhost:8082/api/courses/999
```

**Mezőnév-ellenőrzés** (IntelliJ: *Run → Edit Configurations → Program arguments*):
```text
--spring.jpa.hibernate.ddl-auto=validate
```
(`SERIAL` id-nél hamis hibát ad, ott hagyd ki.)

---

## 4. A build próbája adatbázis nélkül (a ZH-n így pontoznak!)

```powershell
cd C:\ZH\zh-backend
docker compose stop
$env:JAVA_HOME = "$HOME\.jdks\temurin-25.0.5"
.\mvnw.cmd clean package
```
**BUILD SUCCESS** kell. Utána:
```powershell
docker compose start
```

---

## 5. Angular (a `zh-angular` mappában)

```powershell
cd C:\ZH\zh-angular
```

```powershell
# Komponensek es service (a nevek a feladatbol)
ng g c header
ng g c <lista>-page
ng g c <reszlet>-page
ng g s <nev>-api
# pl.:
ng g c courses-page
ng g c students-page
ng g s course-api
```

```powershell
# Inditas: http://localhost:4200 (leallitas: Ctrl+C)
ng serve
```
A böngészőben: **F12 → Console** (piros hibák) és **Network** (a kérések portja és státusza).

```powershell
# Leadas elott mindketto zold legyen
ng build
ng test --watch=false
```

```powershell
# Ha node_modules nelkul kapod vissza a projektet
npm install
```

---

## 6. Bónusz: Dockerfile (ha kérik)

```powershell
cd C:\ZH\zh-backend
docker build -t zh-backend .
```
(A pont a végén kell!)

```powershell
# Kiprobalas: a backend a kontenerben, az adatbazis a gepen
docker run --rm -p 8082:8082 -e SPRING_DATASOURCE_URL=jdbc:postgresql://host.docker.internal:5435/course_db zh-backend
```

---

## 7. Leadás

```powershell
# 1. A build a vegleges kodon (adatbazis NELKUL)
cd C:\ZH\zh-backend
docker compose stop
$env:JAVA_HOME = "$HOME\.jdks\temurin-25.0.5"
.\mvnw.cmd clean package
```

```powershell
# 2. Masolat a felesleges mappak nelkul (az eredetibol semmi nem torlodik)
cd C:\ZH
robocopy . ..\zh2-IEKOO6 /E /XD target node_modules .angular dist .git .idea
```
A robocopy **1-es kilépési kódja is siker** (nem hiba).

```powershell
# 3. Tomorites
Compress-Archive ..\zh2-IEKOO6\* ..\zh2-IEKOO6.zip
```

```powershell
# 4. Ellenorzes: mi van a zipben, es mekkora
Get-Item ..\zh2-IEKOO6.zip | Select-Object Name, Length
Add-Type -AssemblyName System.IO.Compression.FileSystem
$zip = [IO.Compression.ZipFile]::OpenRead("C:\zh2-IEKOO6.zip")
$zip.Entries.FullName | Select-String "docker-compose|init-db|pom.xml|package.json"
$zip.Dispose()
```
(A `Dispose()` kell, különben a zip zárolva marad, és nem tudod feltölteni.)
Benne kell lennie: `zh-backend\docker-compose.yml`, `zh-backend\docker\init-db.sql`, `zh-backend\pom.xml`, `zh-angular\package.json`. A méret: **néhány száz KB** (ha több MB, bent maradt a `node_modules` vagy a `target`).

---

## 8. A ZH után: takarítás

```powershell
cd C:\ZH\zh-backend
docker compose down        # a kontener le, a kotet marad
docker compose down -v     # a kotet is torlodik
```
