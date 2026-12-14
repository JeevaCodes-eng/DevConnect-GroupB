package com.devconnect.DevConnect.service;

import com.devconnect.DevConnect.dto.project.*;
import java.util.List;

public interface ProjectService {
    List<ProjectResponseDTO> getAllProjects();
    ProjectResponseDTO getProjectByID(Long id);
    List<ProjectResponseDTO> getProjectsBySkill(String skill);
    ProjectResponseDTO addProject(CreateProjectRequestDTO request);
    ProjectResponseDTO replaceProject(Long id, UpdateProjectRequestDTO request);
    ProjectResponseDTO updateProject(Long id, PatchProjectRequestDTO request);
    List<ProjectResponseDTO> getProjectsByDeveloperId(Long id);
}
