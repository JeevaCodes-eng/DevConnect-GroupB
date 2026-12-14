package com.devconnect.DevConnect.dto.developer;

import java.time.LocalDateTime;
import java.util.List;

public record DeveloperResponseDTO(Long id, String name, String email, String phoneNumber,
        String bio, String city, Double yearsOfExperience, String githubUrl, String linkedinUrl,
        List<String> skills, List<Long> skillIds, LocalDateTime createdAt, LocalDateTime updatedAt) {}
