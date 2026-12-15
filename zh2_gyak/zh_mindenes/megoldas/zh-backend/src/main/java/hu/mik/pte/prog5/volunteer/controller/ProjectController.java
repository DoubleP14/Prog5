package hu.mik.pte.prog5.volunteer.controller;

import hu.mik.pte.prog5.volunteer.dto.ProjectDTO;
import hu.mik.pte.prog5.volunteer.dto.SaveProjectDTO;
import hu.mik.pte.prog5.volunteer.dto.SaveTaskDTO;
import hu.mik.pte.prog5.volunteer.dto.TaskDTO;
import hu.mik.pte.prog5.volunteer.dto.VolunteerDTO;
import hu.mik.pte.prog5.volunteer.service.ProjectService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/projects")
@CrossOrigin(origins = "http://localhost:4200")
@Tag(name = "Projektek", description = "Önkéntes projektek, jelentkezések és feladatok")
public class ProjectController {

    private final ProjectService projectService;

    public ProjectController(ProjectService projectService) {
        this.projectService = projectService;
    }

    @GetMapping
    @Operation(summary = "Összes projekt")
    public List<ProjectDTO> listAllProjects() {
        return projectService.listAllProjects();
    }

    @GetMapping("/open")
    @Operation(summary = "Nyitott projektek", description = "Nem lezárt, jövőbeli határidejű projektek, határidő szerint.")
    public List<ProjectDTO> listOpenProjects() {
        return projectService.listOpenProjects();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Egy projekt")
    public ProjectDTO loadProject(@PathVariable Long id) {
        return projectService.loadProject(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Új projekt")
    public ProjectDTO createProject(@Valid @RequestBody SaveProjectDTO dto) {
        return projectService.createProject(dto);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Projekt módosítása")
    public ProjectDTO editProject(@PathVariable Long id, @Valid @RequestBody SaveProjectDTO dto) {
        return projectService.updateProject(id, dto);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Projekt lezárása", description = "A rekord megmarad, a closed értéke lesz true.")
    public void closeProject(@PathVariable Long id) {
        projectService.closeProject(id);
    }

    @GetMapping("/{projectId}/volunteers")
    @Operation(summary = "A projekt önkéntesei")
    public List<VolunteerDTO> listVolunteers(@PathVariable Long projectId) {
        return projectService.listVolunteers(projectId);
    }

    @PutMapping("/{projectId}/volunteers/{volunteerId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Jelentkezés a projektre")
    public void joinProject(@PathVariable Long projectId, @PathVariable Long volunteerId) {
        projectService.joinProject(projectId, volunteerId);
    }

    @DeleteMapping("/{projectId}/volunteers/{volunteerId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Lejelentkezés a projektről")
    public void leaveProject(@PathVariable Long projectId, @PathVariable Long volunteerId) {
        projectService.leaveProject(projectId, volunteerId);
    }

    @GetMapping("/{projectId}/tasks")
    @Operation(summary = "A projekt feladatai")
    public List<TaskDTO> listTasks(@PathVariable Long projectId) {
        return projectService.listTasks(projectId);
    }

    @PostMapping("/{projectId}/tasks")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Új feladat a projekthez")
    public TaskDTO addTask(@PathVariable Long projectId, @Valid @RequestBody SaveTaskDTO dto) {
        return projectService.addTask(projectId, dto);
    }
}
