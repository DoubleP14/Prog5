# „Mindenes” ZH – az új részek lépésről lépésre

Az 1–7. rész ugyanaz, mint a `zh_nullarol/LEPESROL-LEPESRE.md`-ben. Itt csak a **8–11.** jön, a kész kód a `megoldas` mappában van.

**Kipróbálva:** a `mvn clean package` adatbázis nélkül is sikeres. Minden felhasználóval és mindkét nyelven végigpróbáltam a végpontokat, és az Angular is működik bejelentkezés nélkül.

## Honnan ismerős?

| Rész | Az első ZH-ban (Vaadin) | Itt (REST) |
|---|---|---|
| felhasználók | `InMemoryUserDetailsManager`, `{noop}password` | **ugyanaz** |
| bejelentkezés | `LoginView`, Vaadin-os konfiguráció | HTTP Basic, felhasználónév és jelszó minden kérésben |
| `@EnableMethodSecurity` | 7-1 | **ugyanaz** |
| `@PreAuthorize("hasRole('REGISTER')")` | 7-2 | **ugyanaz**, más szerepkörrel |
| `@PostFilter` | 7-3 bónusz | **ugyanaz** |
| `@Qualifier("mock")` | 2. feladat, `PetRepository` | **ugyanaz**, `NotificationService`-szel |
| `messages.properties` | a felület szövegei | hibaüzenetek, validáció |

---

## 8. Spring Security

### 8.1 Függőség (`pom.xml`)
```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-security</artifactId>
</dependency>
```
Initializrrel a *Spring Security* bepipálásával is bekerül.

**Rögtön a felvétele után minden végpont 401-et ad,** a Spring alapból mindent levéd. A beállítás lazít ezen.

### 8.2 `config/SecurityConfig.java`
[Teljes fájl](megoldas/zh-backend/src/main/java/hu/mik/pte/prog5/volunteer/config/SecurityConfig.java)

```java
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .cors(Customizer.withDefaults())
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/docs/**", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/projects/**").permitAll()
                        .anyRequest().authenticated())
                .httpBasic(Customizer.withDefaults());
        return http.build();
    }

    @Bean
    public UserDetailsManager userDetailsManager() {
        var admin = User.builder().username("admin").password("{noop}password")
                .roles("ADMIN", "ORGANIZER").build();
        // ... szervezo, onkentes ugyanígy
        return new InMemoryUserDetailsManager(admin, organizer, volunteer);
    }
}
```

| Sor | Miért |
|---|---|
| `csrf.disable()` | **enélkül minden POST, PUT és DELETE 403-at ad**, bejelentkezve is. A CSRF a böngészős űrlapokat védi, REST API-nál csak akadály |
| `cors(...)` | a `@CrossOrigin` beállítást a security is figyelembe veszi |
| `requestMatchers(...).permitAll()` | ezek bejelentkezés nélkül is elérhetők. **A sorrend számít:** az első egyező szabály dönt |
| `anyRequest().authenticated()` | minden máshoz be kell jelentkezni. **Mindig ez az utolsó** |
| `httpBasic(...)` | a felhasználónév és a jelszó a kérés fejlécében érkezik |
| `{noop}` | a jelszó nincs titkosítva. **Nélküle hibát kapsz:** `There is no PasswordEncoder mapped for the id "null"` |
| `.roles("ADMIN")` | a Spring `ROLE_ADMIN`-ként tárolja, a `hasRole('ADMIN')` ezt keresi |

### 8.3 Swagger: Authorize gomb
[OpenApiConfig.java](megoldas/zh-backend/src/main/java/hu/mik/pte/prog5/volunteer/config/OpenApiConfig.java)

```java
@Configuration
@SecurityScheme(name = "basicAuth", type = SecuritySchemeType.HTTP, scheme = "basic")
@OpenAPIDefinition(security = @SecurityRequirement(name = "basicAuth"))
public class OpenApiConfig {
}
```
A Swagger jobb felső sarkában megjelenik az **Authorize** gomb. Ide írod be a felhasználónevet és a jelszót, és ettől kezdve minden *Try it out* azzal megy.

### 8.4 Kipróbálás curl-lel
```powershell
curl.exe -u szervezo:password http://localhost:8081/api/volunteers
```

| Kérés | Válasz |
|---|---|
| `GET /api/projects/open`, felhasználó nélkül | 200 |
| `GET /api/volunteers`, felhasználó nélkül vagy rossz jelszóval | **401** |
| `GET /api/volunteers`, bármelyik felhasználóval | 200 |

## 9. `@PreAuthorize` és `@PostFilter`

A service metódusain, ugyanúgy, mint az első ZH-ban:

```java
@PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
public ProjectDTO createProject(SaveProjectDTO dto) { ... }

@PreAuthorize("hasRole('ADMIN')")
public void closeProject(Long id) { ... }

@PostFilter("hasRole('ADMIN') or !filterObject.closed()")
public List<ProjectDTO> listAllProjects() { ... }
```

| Annotáció | Mikor fut | Mit csinál |
|---|---|---|
| `@PreAuthorize` | a metódus **előtt** | ha a feltétel hamis, a metódus le sem fut: **403** |
| `@PostFilter` | a metódus **után** | a visszaadott listából kiveszi azokat az elemeket, amelyekre a feltétel hamis |

- A **`filterObject`** a lista aktuális eleme. Itt egy `ProjectDTO`, ezért `filterObject.closed()`, ahogy a recordnál a mezőt olvasod.
- Az első ZH-ban: `@PostFilter("@securityService.getRolesAsString().contains(filterObject.species.name())")`. Ott egy bean metódusát hívtad (`@beanNév`), itt elég a beépített `hasRole`.
- **`@EnableMethodSecurity` nélkül ezek az annotációk hibaüzenet nélkül semmit nem csinálnak.**

| Kérés | Válasz |
|---|---|
| `POST /api/projects` mint `onkentes` | **403** |
| `POST /api/projects` mint `szervezo` | 201 |
| `DELETE /api/projects/6` mint `szervezo` | **403** |
| `DELETE /api/projects/6` mint `admin` | 204 |
| `GET /api/projects` név nélkül vagy szervezőként | a lezártak nélkül (1, 2, 3, 5) |
| `GET /api/projects` mint `admin` | mind |

## 10. `@Qualifier`

```java
public interface NotificationService {
    void send(String message);
    List<String> sentMessages();
}

@Service("email")                // a bean neve
public class EmailNotificationService implements NotificationService { ... }

@Service("mock")
public class MockNotificationService implements NotificationService { ... }
```

A használat helyén:
```java
public ProjectService(..., @Qualifier("mock") NotificationService notificationService, ...)
```

- **Miért kell?** Két bean is `NotificationService`, és a Spring nem tudja, melyiket adja. `@Qualifier` nélkül el sem indul: `expected single matching bean but found 2: email,mock`.
- **„Ne szerepeljen az implementáció az importok között”:** a `ProjectService` csak az interface-t és a nevet ismeri. Ez a *„hivatkozzon az interface-re”* szabály lényege.
- Az első ZH-ban ugyanez volt: `@Qualifier("mock") PetRepository`.

## 11. I18n

### 11.1 Két fájl a `resources`-ba
[messages.properties](megoldas/zh-backend/src/main/resources/messages.properties) (angol, ez az alapértelmezett) és [messages_hu.properties](megoldas/zh-backend/src/main/resources/messages_hu.properties):
```properties
error.project.notfound=Nem létező projekt: {0}
project.name.notblank=A név nem lehet üres.
```
A `{0}`, `{1}` helyére a paraméterek kerülnek.

### 11.2 `application.yaml`
```yaml
spring:
  messages:
    basename: messages
    fallback-to-system-locale: false
  web:
    locale: hu
```
- `web.locale: hu`: ha a kérésben nincs nyelv, magyar legyen.
- `fallback-to-system-locale: false`: angol kérésre a `messages.properties` jöjjön, ne a gép nyelve.

### 11.3 Validációs üzenetek
```java
@NotBlank(message = "{project.name.notblank}") String name
```
A **kapcsos zárójel** azt jelenti, hogy ez kulcs, nem szöveg. A Spring Boot a `messages` fájlból, a kérés nyelvén fordítja le, ehhez nem kell semmi más.

### 11.4 Kivételek
A kivétel szöveg helyett a **kulcsot** viszi, a fordítást az `ApiExceptionHandler` végzi:

```java
throw new NotFoundException("error.project.notfound", id);
```
```java
@ExceptionHandler(NotFoundException.class)
public ProblemDetail handleNotFound(NotFoundException ex, Locale locale) {
    String text = messageSource.getMessage(ex.getMessage(), ex.getArgs(), locale);
    return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, text);
}
```
A `Locale` paramétert a Spring tölti ki az `Accept-Language` fejlécből.

**A service-ben** (az értesítésnél) nincs `Locale` paraméter, ott: `LocaleContextHolder.getLocale()`.

### 11.5 Kipróbálás
```powershell
curl.exe -H "Accept-Language: en" http://localhost:8081/api/projects/99
```
→ `Project not found: 99`. Fejléc nélkül → `Nem létező projekt: 99`.

A Swaggerben a nyelvet nem lehet állítani, ott magyar lesz.

---

## Gyakori hibák

| Hiba | Ok |
|---|---|
| minden végpont 401, a Swagger is | hiányzik a `SecurityConfig`, vagy nincs benne a `permitAll` |
| POST, PUT, DELETE 403, pedig van jog | hiányzik a `csrf.disable()` |
| `There is no PasswordEncoder mapped for the id "null"` | hiányzik a `{noop}` |
| a `@PreAuthorize` nem csinál semmit | hiányzik az `@EnableMethodSecurity` |
| `hasRole('ROLE_ADMIN')` sosem igaz | a `hasRole` magától elé teszi a `ROLE_`-t, ezért csak `'ADMIN'` kell |
| `expected single matching bean but found 2` | hiányzik a `@Qualifier`, vagy nem egyezik a `@Service("...")` nevével |
| a válaszban a kulcs jelenik meg, pl. `{project.name.notblank}` | elírtad a kulcsot, vagy a fájl nem a `resources` gyökerében van |
| `No message found under code '...'` | a kulcs hiányzik a `messages.properties`-ből (az angolból is kell!) |
| az Angular CORS-hibát ír | hiányzik a `.cors(Customizer.withDefaults())` |
