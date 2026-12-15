package hu.mik.pte.prog5.volunteer.repository;

import hu.mik.pte.prog5.volunteer.model.Project;
import hu.mik.pte.prog5.volunteer.model.Volunteer;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.SimpleJdbcInsert;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
public class JdbcProjectRepository implements ProjectRepository {

    private final JdbcTemplate jdbcTemplate;
    private final SimpleJdbcInsert projectInsert;

    public JdbcProjectRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
        // INSERT, ami visszaadja az adatbazis altal kiosztott id-t
        this.projectInsert = new SimpleJdbcInsert(jdbcTemplate)
                .withTableName("project")
                .usingGeneratedKeyColumns("id");
    }

    // Egy sor (ResultSet) -> egy Project. Az oszlopnev az adatbazise: max_volunteers!
    private static final RowMapper<Project> PROJECT_MAPPER = (rs, rowNum) -> new Project(
            rs.getLong("id"),
            rs.getString("name"),
            rs.getString("location"),
            rs.getObject("deadline", LocalDate.class),
            rs.getInt("max_volunteers"),
            rs.getBoolean("closed")
    );

    @Override
    public List<Project> findAll() {
        return jdbcTemplate.query(
                "select id, name, location, deadline, max_volunteers, closed from project order by id",
                PROJECT_MAPPER);
    }

    @Override
    public Optional<Project> findById(long id) {
        // a query listat ad: ures, ha nincs ilyen. Igy nem kell kivetelt elkapni.
        return jdbcTemplate.query(
                "select id, name, location, deadline, max_volunteers, closed from project where id = ?",
                PROJECT_MAPPER, id).stream().findFirst();
    }

    @Override
    public List<Project> findOpen(LocalDate date) {
        return jdbcTemplate.query("""
                        select id, name, location, deadline, max_volunteers, closed
                        from project
                        where closed = false and deadline > ?
                        order by deadline""",
                PROJECT_MAPPER, date);
    }

    @Override
    public Project insert(Project project) {
        Number id = projectInsert.executeAndReturnKey(Map.of(
                "name", project.name(),
                "location", project.location(),
                "deadline", project.deadline(),
                "max_volunteers", project.maxVolunteers(),
                "closed", project.closed()));
        return new Project(id.longValue(), project.name(), project.location(),
                project.deadline(), project.maxVolunteers(), project.closed());
    }

    @Override
    public void update(Project project) {
        jdbcTemplate.update(
                "update project set name = ?, location = ?, deadline = ?, max_volunteers = ?, closed = ? where id = ?",
                project.name(), project.location(), project.deadline(),
                project.maxVolunteers(), project.closed(), project.id());
    }

    @Override
    public List<Volunteer> findVolunteers(long projectId) {
        return jdbcTemplate.query("""
                        select v.id, v.name, v.email, v.phone
                        from volunteer v
                        join project_volunteer pv on pv.volunteer_id = v.id
                        where pv.project_id = ?
                        order by v.id""",
                JdbcVolunteerRepository.VOLUNTEER_MAPPER, projectId);
    }

    @Override
    public int countVolunteers(long projectId) {
        Integer count = jdbcTemplate.queryForObject(
                "select count(*) from project_volunteer where project_id = ?", Integer.class, projectId);
        return count == null ? 0 : count;
    }

    @Override
    public boolean hasVolunteer(long projectId, long volunteerId) {
        Integer count = jdbcTemplate.queryForObject(
                "select count(*) from project_volunteer where project_id = ? and volunteer_id = ?",
                Integer.class, projectId, volunteerId);
        return count != null && count > 0;
    }

    @Override
    public void addVolunteer(long projectId, long volunteerId) {
        jdbcTemplate.update("insert into project_volunteer (project_id, volunteer_id) values (?, ?)",
                projectId, volunteerId);
    }

    // Visszaadja, hany sor torlodott: 0, ha nem volt jelentkezve
    @Override
    public int removeVolunteer(long projectId, long volunteerId) {
        return jdbcTemplate.update("delete from project_volunteer where project_id = ? and volunteer_id = ?",
                projectId, volunteerId);
    }
}
