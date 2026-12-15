package hu.mik.pte.prog5.volunteer.repository;

import hu.mik.pte.prog5.volunteer.model.Task;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.SimpleJdbcInsert;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

@Repository
public class JdbcTaskRepository implements TaskRepository {

    private static final RowMapper<Task> TASK_MAPPER = (rs, rowNum) -> new Task(
            rs.getLong("id"),
            rs.getString("description"),
            rs.getBoolean("done"),
            rs.getLong("project_id")
    );

    private final JdbcTemplate jdbcTemplate;
    private final SimpleJdbcInsert taskInsert;

    public JdbcTaskRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
        this.taskInsert = new SimpleJdbcInsert(jdbcTemplate)
                .withTableName("task")
                .usingGeneratedKeyColumns("id");
    }

    @Override
    public List<Task> findByProjectId(long projectId) {
        return jdbcTemplate.query("select id, description, done, project_id from task where project_id = ? order by id",
                TASK_MAPPER, projectId);
    }

    @Override
    public Task insert(Task task) {
        Number id = taskInsert.executeAndReturnKey(Map.of(
                "description", task.description(),
                "done", task.done(),
                "project_id", task.projectId()));
        return new Task(id.longValue(), task.description(), task.done(), task.projectId());
    }
}
