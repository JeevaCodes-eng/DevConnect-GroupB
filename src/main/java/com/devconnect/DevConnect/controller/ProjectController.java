package com.devconnect.DevConnect.controller;

import com.devconnect.DevConnect.dto.project.*;
import com.devconnect.DevConnect.service.ProjectService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/projects")
public class ProjectController {
    private final ProjectService service;
    public ProjectController(ProjectService service) { this.service = service; }

    @GetMapping
    public List<ProjectResponseDTO> list() { return service.getAllProjects(); }

    @GetMapping("/{id}")
    public ProjectResponseDTO get(@PathVariable Long id) { return service.getProjectByID(id); }

    @GetMapping("/search")
    public List<ProjectResponseDTO> search(@RequestParam String skill) { return service.getProjectsBySkill(skill); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProjectResponseDTO create(@RequestBody CreateProjectRequestDTO request) { return service.addProject(request); }

    @PutMapping("/{id}")
    public ProjectResponseDTO replace(@PathVariable Long id, @RequestBody UpdateProjectRequestDTO request) { return service.replaceProject(id, request); }

    @PatchMapping("/{id}")
    public ProjectResponseDTO patch(@PathVariable Long id, @RequestBody PatchProjectRequestDTO request) { return service.updateProject(id, request); }

    @GetMapping({"/developer/{id}", "/by-developer/{id}"})
    public List<ProjectResponseDTO> byDeveloper(@PathVariable Long id) { return service.getProjectsByDeveloperId(id); }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, String>> conflict() {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("message", "Database constraint conflict"));
    }
}
