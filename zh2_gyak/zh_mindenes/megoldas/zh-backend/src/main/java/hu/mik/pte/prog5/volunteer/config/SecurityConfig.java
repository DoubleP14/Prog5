package hu.mik.pte.prog5.volunteer.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.provisioning.UserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity   // 9. feladat: @PreAuthorize, @PostFilter
public class SecurityConfig {

    // 8. feladat: mely utvonalak nyilvanosak, es hogyan lehet bejelentkezni
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // REST API, nincs urlap es session: a CSRF vedelem itt csak akadaly lenne
                .csrf(csrf -> csrf.disable())
                // a @CrossOrigin beallitasait a security is vegye figyelembe
                .cors(Customizer.withDefaults())
                .authorizeHttpRequests(auth -> auth
                        // Swagger
                        .requestMatchers("/docs/**", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                        // a projektek olvasasa nyilvanos (ezt hivja az Angular)
                        .requestMatchers(HttpMethod.GET, "/api/projects/**").permitAll()
                        // minden mashoz be kell jelentkezni
                        .anyRequest().authenticated())
                // bejelentkezes a keres fejleceben kuldott felhasznalonevvel es jelszoval
                .httpBasic(Customizer.withDefaults());
        return http.build();
    }

    // Felhasznalok a memoriaban, ugyanugy, mint a ZH1-ben. A {noop} = a jelszo nincs titkositva.
    @Bean
    public UserDetailsManager userDetailsManager() {
        var admin = User.builder()
                .username("admin")
                .password("{noop}password")
                .roles("ADMIN", "ORGANIZER")
                .build();
        var organizer = User.builder()
                .username("szervezo")
                .password("{noop}password")
                .roles("ORGANIZER")
                .build();
        var volunteer = User.builder()
                .username("onkentes")
                .password("{noop}password")
                .roles("VOLUNTEER")
                .build();
        return new InMemoryUserDetailsManager(admin, organizer, volunteer);
    }
}
