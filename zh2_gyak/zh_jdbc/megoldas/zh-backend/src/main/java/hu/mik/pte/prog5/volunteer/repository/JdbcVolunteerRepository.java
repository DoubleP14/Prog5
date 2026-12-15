package hu.mik.pte.prog5.volunteer.repository;

import hu.mik.pte.prog5.volunteer.model.Volunteer;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.SimpleJdbcInsert;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
public class JdbcVolunteerRepository implements VolunteerRepository {

    // A JdbcProjectRepository is ezt hasznalja (onkentesek listaja egy projekthez)
    static final RowMapper<Volunteer> VOLUNTEER_MAPPER = (rs, rowNum) -> new Volunteer(
            rs.getLong("id"),
            rs.getString("name"),
            rs.getString("email"),
            rs.getString("phone")
    );

    private final JdbcTemplate jdbcTemplate;
    private final SimpleJdbcInsert volunteerInsert;

    public JdbcVolunteerRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
        this.volunteerInsert = new SimpleJdbcInsert(jdbcTemplate)
                .withTableName("volunteer")
                .usingGeneratedKeyColumns("id");
    }

    @Override
    public List<Volunteer> findAll() {
        return jdbcTemplate.query("select id, name, email, phone from volunteer order by id", VOLUNTEER_MAPPER);
    }

    @Override
    public Optional<Volunteer> findById(long id) {
        return jdbcTemplate.query("select id, name, email, phone from volunteer where id = ?",
                VOLUNTEER_MAPPER, id).stream().findFirst();
    }

    @Override
    public Optional<Volunteer> findByEmail(String email) {
        return jdbcTemplate.query("select id, name, email, phone from volunteer where email = ?",
                VOLUNTEER_MAPPER, email).stream().findFirst();
    }

    @Override
    public Volunteer insert(Volunteer volunteer) {
        Number id = volunteerInsert.executeAndReturnKey(Map.of(
                "name", volunteer.name(),
                "email", volunteer.email(),
                "phone", volunteer.phone()));
        return new Volunteer(id.longValue(), volunteer.name(), volunteer.email(), volunteer.phone());
    }

    @Override
    public void update(Volunteer volunteer) {
        jdbcTemplate.update("update volunteer set name = ?, email = ?, phone = ? where id = ?",
                volunteer.name(), volunteer.email(), volunteer.phone(), volunteer.id());
    }

    // A project_volunteer sorait az adatbazis torli (ON DELETE CASCADE)
    @Override
    public void delete(long id) {
        jdbcTemplate.update("delete from volunteer where id = ?", id);
    }
}
