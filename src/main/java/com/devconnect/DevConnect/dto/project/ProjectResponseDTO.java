package com.devconnect.DevConnect.dto.project;

import com.devconnect.DevConnect.model.ProjectStatus;
import java.time.LocalDateTime;
import java.util.List;

public record ProjectResponseDTO(Long id, String title, String description, ProjectStatus status,
        Long ownerId, List<MemberResponseDTO> members, LocalDateTime createdAt, LocalDateTime updatedAt) {}
