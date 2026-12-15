package hu.mik.pte.prog5.volunteer.service;

import hu.mik.pte.prog5.volunteer.dto.ProjectDTO;
import hu.mik.pte.prog5.volunteer.dto.SaveProjectDTO;
import hu.mik.pte.prog5.volunteer.dto.SaveTaskDTO;
import hu.mik.pte.prog5.volunteer.dto.TaskDTO;
import hu.mik.pte.prog5.volunteer.dto.VolunteerDTO;
import hu.mik.pte.prog5.volunteer.entity.Project;
import hu.mik.pte.prog5.volunteer.entity.Task;
import hu.mik.pte.prog5.volunteer.entity.Volunteer;
import hu.mik.pte.prog5.volunteer.notification.NotificationService;
import hu.mik.pte.prog5.volunteer.repository.ProjectRepository;
import hu.mik.pte.prog5.volunteer.repository.TaskRepository;
import hu.mik.pte.prog5.volunteer.repository.VolunteerRepository;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PostFilter;
import org.springframework.security.access.prepost.PreAuthorize;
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
    private final NotificationService notificationService;
    private final MessageSource messageSource;

    // 10. feladat: az interface-re hivatkozunk, a "mock" nevu implementaciot a @Qualifier valasztja ki
    public ProjectService(ProjectRepository projectRepository,
                          VolunteerRepository volunteerRepository,
                          TaskRepository taskRepository,
                          @Qualifier("mock") NotificationService notificationService,
                          MessageSource messageSource) {
        this.projectRepository = projectRepository;
        this.volunteerRepository = volunteerRepository;
        this.taskRepository = taskRepository;
        this.notificationService = notificationService;
        this.messageSource = messageSource;
    }

    // 9. feladat: a lezart projekteket csak ADMIN latja. A filterObject a lista aktualis eleme.
    @PostFilter("hasRole('ADMIN') or !filterObject.closed()")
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

    // 9. feladat: projektet csak szervezo vagy admin hozhat letre es modosithat
    @Transactional
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ProjectDTO createProject(SaveProjectDTO dto) {
        Project project = new Project(dto.name(), dto.location(), dto.deadline(), dto.maxVolunteers());
        return ProjectDTO.from(projectRepository.save(project));
    }

    @Transactional
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ProjectDTO updateProject(Long id, SaveProjectDTO dto) {
        Project project = getProject(id);
        project.setName(dto.name());
        project.setLocation(dto.location());
        project.setDeadline(dto.deadline());
        project.setMaxVolunteers(dto.maxVolunteers());
        return ProjectDTO.from(projectRepository.save(project));
    }

    // 9. feladat: lezarni csak admin tud
    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public void closeProject(Long id) {
        Project project = getProject(id);
        project.setClosed(true);
        projectRepository.save(project);
    }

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
            throw new ConflictException("error.project.closed", projectId);
        }
        if (project.getVolunteers().contains(volunteer)) {
            throw new ConflictException("error.volunteer.alreadyjoined");
        }
        if (project.getVolunteers().size() >= project.getMaxVolunteers()) {
            throw new ConflictException("error.project.full", projectId);
        }

        project.getVolunteers().add(volunteer);
        projectRepository.save(project);

        // 10. es 11. feladat: ertesites a keres nyelven
        notificationService.send(messageSource.getMessage("notification.joined",
                new Object[]{volunteer.getName(), project.getName()}, LocaleContextHolder.getLocale()));
    }

    @Transactional
    public void leaveProject(Long projectId, Long volunteerId) {
        Project project = getProject(projectId);
        Volunteer volunteer = getVolunteer(volunteerId);

        if (!project.getVolunteers().remove(volunteer)) {
            throw new NotFoundException("error.volunteer.notjoined");
        }
        projectRepository.save(project);
    }

    public List<TaskDTO> listTasks(Long projectId) {
        getProject(projectId);
        return taskRepository.findByProjectIdOrderByIdAsc(projectId).stream()
                .map(TaskDTO::from)
                .toList();
    }

    @Transactional
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public TaskDTO addTask(Long projectId, SaveTaskDTO dto) {
        Task task = new Task(dto.description(), getProject(projectId));
        return TaskDTO.from(taskRepository.save(task));
    }

    private Project getProject(Long id) {
        return projectRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("error.project.notfound", id));
    }

    private Volunteer getVolunteer(Long id) {
        return volunteerRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("error.volunteer.notfound", id));
    }
}
