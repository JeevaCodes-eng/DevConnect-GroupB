package com.devconnect.DevConnect.dto.project;

import com.devconnect.DevConnect.model.MemberRole;
import java.time.LocalDateTime;

public record MemberResponseDTO(Long developerId, MemberRole role, LocalDateTime joinedAt) {}
