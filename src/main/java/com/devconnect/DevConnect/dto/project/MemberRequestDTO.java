package com.devconnect.DevConnect.dto.project;

import com.devconnect.DevConnect.model.MemberRole;

public record MemberRequestDTO(Long developerId, MemberRole role) {}
