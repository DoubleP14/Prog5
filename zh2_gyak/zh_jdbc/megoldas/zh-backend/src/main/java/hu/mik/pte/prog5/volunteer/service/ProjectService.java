package hu.mik.pte.prog5.volunteer.service;

import hu.mik.pte.prog5.volunteer.dto.ProjectDTO;
import hu.mik.pte.prog5.volunteer.dto.SaveProjectDTO;
import hu.mik.pte.prog5.volunteer.dto.SaveTaskDTO;
import hu.mik.pte.prog5.volunteer.dto.TaskDTO;
import hu.mik.pte.prog5.volunteer.dto.VolunteerDTO;
import hu.mik.pte.prog5.volunteer.model.Project;
import hu.mik.pte.prog5.volunteer.model.Task;
import hu.mik.pte.prog5.volunteer.repository.ProjectRepository;
import hu.mik.pte.prog5.volunteer.repository.TaskRepository;
import hu.mik.pte.prog5.volunteer.repository.VolunteerRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final VolunteerRepository volunteerRepository;
    private final TaskRepository taskRepository;

    public ProjectService(ProjectRepository projectRepository,
                          VolunteerRepository volunteerRepository,
                          TaskRepository taskRepository) {
        this.projectRepository = projectRepository;
        this.volunteerRepository = volunteerRepository;
        this.taskRepository = taskRepository;
    }

    public List<ProjectDTO> listAllProjects() {
        return projectRepository.findAll().stream()
                .map(ProjectDTO::from)
                .toList();
    }

    public List<ProjectDTO> listOpenProjects() {
        return projectRepository.findOpen(LocalDate.now()).stream()
                .map(ProjectDTO::from)
                .toList();
    }

    public ProjectDTO loadProject(Long id) {
        return ProjectDTO.from(getProject(id));
    }

    @Transactional
    public ProjectDTO createProject(SaveProjectDTO dto) {
        // id = null (az adatbazis adja), closed = false (NOT NULL, default nelkul)
        Project project = new Project(null, dto.name(), dto.location(), dto.deadline(), dto.maxVolunteers(), false);
        return ProjectDTO.from(projectRepository.insert(project));
    }

    @Transactional
    public ProjectDTO updateProject(Long id, SaveProjectDTO dto) {
        Project old = getProject(id);
        // a record nem modosithato: uj peldany, a regi id-vel es closed ertekkel
        Project project = new Project(id, dto.name(), dto.location(), dto.deadline(), dto.maxVolunteers(), old.closed());
        projectRepository.update(project);
        return ProjectDTO.from(project);
    }

    @Transactional
    public void closeProject(Long id) {
        Project old = getProject(id);
        projectRepository.update(new Project(id, old.name(), old.location(), old.deadline(), old.maxVolunteers(), true));
    }

    public List<VolunteerDTO> listVolunteers(Long projectId) {
        getProject(projectId);
        return projectRepository.findVolunteers(projectId).stream()
                .map(VolunteerDTO::from)
                .toList();
    }

    @Transactional
    public void joinProject(Long projectId, Long volunteerId) {
        Project project = getProject(projectId);
        getVolunteer(volunteerId);

        if (project.closed()) {
            throw new ConflictException("A projekt már lezárult: " + projectId);
        }
        if (projectRepository.hasVolunteer(projectId, volunteerId)) {
            throw new ConflictException("Az önkéntes már jelentkezett erre a projektre.");
        }
        if (projectRepository.countVolunteers(projectId) >= project.maxVolunteers()) {
            throw new ConflictException("A projekt betelt.");
        }

        projectRepository.addVolunteer(projectId, volunteerId);
    }

    @Transactional
    public void leaveProject(Long projectId, Long volunteerId) {
        getProject(projectId);
        getVolunteer(volunteerId);

        if (projectRepository.removeVolunteer(projectId, volunteerId) == 0) {
            throw new NotFoundException("Az önkéntes nem jelentkezett erre a projektre.");
        }
    }

    public List<TaskDTO> listTasks(Long projectId) {
        getProject(projectId);
        return taskRepository.findByProjectId(projectId).stream()
                .map(TaskDTO::from)
                .toList();
    }

    @Transactional
    public TaskDTO addTask(Long projectId, SaveTaskDTO dto) {
        getProject(projectId);
        return TaskDTO.from(taskRepository.insert(new Task(null, dto.description(), false, projectId)));
    }

    private Project getProject(Long id) {
        return projectRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Nem létező projekt: " + id));
    }

    private void getVolunteer(Long id) {
        volunteerRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Nem létező önkéntes: " + id));
    }
}
