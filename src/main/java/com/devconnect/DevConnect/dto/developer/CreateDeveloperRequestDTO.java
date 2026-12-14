package com.devconnect.DevConnect.dto.developer;

import java.util.List;

public record CreateDeveloperRequestDTO(String name, String email, String phoneNumber, String bio, String city,
        Double yearsOfExperience, String gitHubUrl, String linkedInUrl,
        List<Long> skillIds, List<String> skills) {}
