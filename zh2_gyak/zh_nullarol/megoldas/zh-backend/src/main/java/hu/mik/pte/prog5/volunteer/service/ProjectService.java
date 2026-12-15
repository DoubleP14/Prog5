package hu.mik.pte.prog5.volunteer.service;

import hu.mik.pte.prog5.volunteer.dto.ProjectDTO;
import hu.mik.pte.prog5.volunteer.dto.SaveProjectDTO;
import hu.mik.pte.prog5.volunteer.dto.SaveTaskDTO;
import hu.mik.pte.prog5.volunteer.dto.TaskDTO;
import hu.mik.pte.prog5.volunteer.dto.VolunteerDTO;
import hu.mik.pte.prog5.volunteer.entity.Project;
import hu.mik.pte.prog5.volunteer.entity.Task;
import hu.mik.pte.prog5.volunteer.entity.Volunteer;
import hu.mik.pte.prog5.volunteer.repository.ProjectRepository;
import hu.mik.pte.prog5.volunteer.repository.TaskRepository;
import hu.mik.pte.prog5.volunteer.repository.VolunteerRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Comparator;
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
        return projectRepository.findAll(Sort.by("id")).stream()
                .map(ProjectDTO::from)
                .toList();
    }

    public List<ProjectDTO> listOpenProjects() {
        return projectRepository.findByClosedFalseAndDeadlineAfterOrderByDeadlineAsc(LocalDate.now()).stream()
                .map(ProjectDTO::from)
                .toList();
    }

    public ProjectDTO loadProject(Long id) {
        return ProjectDTO.from(getProject(id));
    }

    @Transactional
    public ProjectDTO createProject(SaveProjectDTO dto) {
        Project project = new Project(dto.name(), dto.location(), dto.deadline(), dto.maxVolunteers());
        return ProjectDTO.from(projectRepository.save(project));
    }

    @Transactional
    public ProjectDTO updateProject(Long id, SaveProjectDTO dto) {
        Project project = getProject(id);
        project.setName(dto.name());
        project.setLocation(dto.location());
        project.setDeadline(dto.deadline());
        project.setMaxVolunteers(dto.maxVolunteers());
        return ProjectDTO.from(projectRepository.save(project));
    }

    @Transactional
    public void closeProject(Long id) {
        Project project = getProject(id);
        project.setClosed(true);
        projectRepository.save(project);
    }

    // ===== N-M: onkentesek =====

    public List<VolunteerDTO> listVolunteers(Long projectId) {
        return getProject(projectId).getVolunteers().stream()
                .sorted(Comparator.comparing(Volunteer::getId))
                .map(VolunteerDTO::from)
                .toList();
    }

    @Transactional
    public void joinProject(Long projectId, Long volunteerId) {
        Project project = getProject(projectId);
        Volunteer volunteer = getVolunteer(volunteerId);

        if (project.getClosed()) {
            throw new ConflictException("A projekt már lezárult: " + projectId);
        }
        if (project.getVolunteers().contains(volunteer)) {
            throw new ConflictException("Az önkéntes már jelentkezett erre a projektre.");
        }
        if (project.getVolunteers().size() >= project.getMaxVolunteers()) {
            throw new ConflictException("A projekt betelt.");
        }

        project.getVolunteers().add(volunteer);
        projectRepository.save(project);
    }

    @Transactional
    public void leaveProject(Long projectId, Long volunteerId) {
        Project project = getProject(projectId);
        Volunteer volunteer = getVolunteer(volunteerId);

        if (!project.getVolunteers().remove(volunteer)) {
            throw new NotFoundException("Az önkéntes nem jelentkezett erre a projektre.");
        }
        projectRepository.save(project);
    }

    // ===== 1-N: feladatok =====

    public List<TaskDTO> listTasks(Long projectId) {
        getProject(projectId);
        return taskRepository.findByProjectIdOrderByIdAsc(projectId).stream()
                .map(TaskDTO::from)
                .toList();
    }

    @Transactional
    public TaskDTO addTask(Long projectId, SaveTaskDTO dto) {
        Task task = new Task(dto.description(), getProject(projectId));
        return TaskDTO.from(taskRepository.save(task));
    }

    private Project getProject(Long id) {
        return projectRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Nem létező projekt: " + id));
    }

    private Volunteer getVolunteer(Long id) {
        return volunteerRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Nem létező önkéntes: " + id));
    }
}
