package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.dto.developer.*;
import com.devconnect.DevConnect.model.*;
import com.devconnect.DevConnect.repository.*;
import com.devconnect.DevConnect.service.DeveloperService;
import static com.devconnect.DevConnect.service.Checks.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.*;

@Service
@Transactional
public class DeveloperServiceImpl implements DeveloperService {
    private final DeveloperRepository developers;
    private final SkillRepository skills;

    public DeveloperServiceImpl(DeveloperRepository developers, SkillRepository skills) {
        this.developers = developers;
        this.skills = skills;
    }

    private Developer find(Long id) {
        return developers.findById(id).orElseThrow(() -> missing("Developer not found"));
    }
    private DeveloperResponseDTO response(Developer d) {
        List<Skill> sorted = d.getSkills().stream().sorted(Comparator.comparing(Skill::getName)).toList();
        return new DeveloperResponseDTO(d.getDeveloperId(), d.getName(), d.getEmail(), d.getPhoneNumber(),
                d.getBio(), d.getCity(), d.getYearsOfExperience(), d.getGithubInURL(), d.getLinkedInURL(),
                sorted.stream().map(Skill::getName).toList(), sorted.stream().map(Skill::getSkillId).toList(),
                d.getCreatedAt(), d.getUpdatedAt());
    }
    @Override @Transactional(readOnly = true)
    public List<DeveloperResponseDTO> getAllDevelopers() {
        return developers.findAll().stream().map(this::response).toList();
    }
    @Override @Transactional(readOnly = true)
    public DeveloperResponseDTO getDeveloperByID(Long id) { return response(find(id)); }
    @Override @Transactional(readOnly = true)
    public List<DeveloperResponseDTO> getDevelopersBySkill(String skill) {
        return developers.findDevelopersBySkill(required(skill, "skill")).stream().map(this::response).toList();
    }
    private void duplicate(Optional<Developer> result, Developer d, String field) {
        if (result.isPresent() && !Objects.equals(result.get().getDeveloperId(), d.getDeveloperId()))
            throw conflict(field + " already exists");
    }
    private List<Skill> resolveSkills(List<Long> ids, List<String> names) {
        if (ids != null && names != null) throw bad("Use skillIds or skills, not both");
        Map<Long, Skill> result = new LinkedHashMap<>();
        if (ids != null) for (Long id : ids) {
            if (id == null) throw bad("Skill ID cannot be null");
            Skill skill = skills.findById(id).orElseThrow(() -> missing("Skill not found: " + id));
            result.put(skill.getSkillId(), skill);
        }
        if (names != null) for (String name : names) {
            String clean = required(name, "skill name");
            Skill skill = skills.findByNameIgnoreCase(clean).orElseGet(() -> skills.saveAndFlush(new Skill(clean, "General")));
            result.put(skill.getSkillId(), skill);
        }
        return new ArrayList<>(result.values());
    }
    private DeveloperResponseDTO apply(Developer d, String name, String email, String phone, String bio,
            String city, Double years, String github, String linkedin, List<Long> ids, List<String> names, boolean patch) {
        // PATCH nulls are ignored; PUT replaces all writable fields.
        if (!patch || name != null) d.setName(required(name, "name"));
        if (!patch || email != null) {
            String value = required(email, "email").toLowerCase(Locale.ROOT);
            duplicate(developers.findByEmail(value), d, "email"); d.setEmail(value);
        }
        if (!patch || phone != null) {
            String value = required(phone, "phoneNumber");
            duplicate(developers.findByPhoneNumber(value), d, "phoneNumber"); d.setPhoneNumber(value);
        }
        if (!patch || bio != null) d.setBio(required(bio, "bio"));
        if (!patch || city != null) d.setCity(optional(city));
        if (!patch || years != null) {
            if (years == null || !Double.isFinite(years) || years < 0 || years > 60) throw bad("yearsOfExperience must be 0 to 60");
            d.setYearsOfExperience(years);
        }
        if (!patch || github != null) {
            String value = optional(github);
            if (value != null) duplicate(developers.findByGithubInURL(value), d, "gitHubUrl");
            d.setGithubInURL(value);
        }
        if (!patch || linkedin != null) {
            String value = optional(linkedin);
            if (value != null) duplicate(developers.findByLinkedInURL(value), d, "linkedInUrl");
            d.setLinkedInURL(value);
        }
        if (!patch || ids != null || names != null) d.setSkills(resolveSkills(ids, names));
        if (d.getDeveloperId() != null) d.setUpdatedAt(LocalDateTime.now());
        return response(developers.saveAndFlush(d));
    }
    @Override public DeveloperResponseDTO addDeveloper(CreateDeveloperRequestDTO r) {
        return apply(new Developer(), r.name(), r.email(), r.phoneNumber(), r.bio(), r.city(), r.yearsOfExperience(), r.gitHubUrl(), r.linkedInUrl(), r.skillIds(), r.skills(), false);
    }
    @Override public DeveloperResponseDTO replaceDeveloper(Long id, UpdateDeveloperRequestDTO r) {
        return apply(find(id), r.name(), r.email(), r.phoneNumber(), r.bio(), r.city(), r.yearsOfExperience(), r.gitHubUrl(), r.linkedInUrl(), r.skillIds(), r.skills(), false);
    }
    @Override public DeveloperResponseDTO updateDeveloper(Long id, PatchDeveloperRequestDTO r) {
        return apply(find(id), r.name(), r.email(), r.phoneNumber(), r.bio(), r.city(), r.yearsOfExperience(), r.gitHubUrl(), r.linkedInUrl(), r.skillIds(), r.skills(), true);
    }
}
