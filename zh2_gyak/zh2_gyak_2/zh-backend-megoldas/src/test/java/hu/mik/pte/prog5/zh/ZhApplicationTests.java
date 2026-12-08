package hu.mik.pte.prog5.zh;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Azt ellenorzi, hogy a Spring kontextus felall (beanek, mapper, controller).
 * A Liquibase-t es a Hibernate metaadat-lekerdezeset kikapcsoljuk, igy a "mvn clean package"
 * futo adatbazis nelkul is lefut. Az adatbazissal valo mukodest a futo alkalmazason probaltuk ki.
 */
@SpringBootTest(properties = {
		"spring.liquibase.enabled=false",
		"spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.PostgreSQLDialect",
		"spring.jpa.properties.hibernate.boot.allow_jdbc_metadata_access=false"
})
class ZhApplicationTests {

	@Test
	void contextLoads() {
	}

}
