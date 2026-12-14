package com.devconnect.DevConnect.dto.project;

import java.util.List;
import com.devconnect.DevConnect.model.ProjectStatus;

public record CreateProjectRequestDTO(String title, String description, ProjectStatus status, Long ownerId, List<MemberRequestDTO> members) {}
