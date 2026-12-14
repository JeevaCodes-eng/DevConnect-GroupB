package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.dto.project.*;
import com.devconnect.DevConnect.model.*;
import com.devconnect.DevConnect.repository.*;
import com.devconnect.DevConnect.service.ProjectService;
import static com.devconnect.DevConnect.service.Checks.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.*;

@Service
@Transactional
public class ProjectServiceImpl implements ProjectService {
    private final ProjectRepository projects;
    private final DeveloperRepository developers;
    public ProjectServiceImpl(ProjectRepository projects, DeveloperRepository developers) {
        this.projects = projects; this.developers = developers;
    }
    private Project find(Long id) { return projects.findById(id).orElseThrow(() -> missing("Project not found")); }
    private Developer developer(Long id) {
        if (id == null) throw bad("Developer ID is required");
        return developers.findById(id).orElseThrow(() -> missing("Developer not found: " + id));
    }
    private ProjectResponseDTO response(Project p) {
        List<MemberResponseDTO> members = p.getMembers().stream()
                .map(m -> new MemberResponseDTO(m.getDeveloper().getDeveloperId(), m.getMemberRole(), m.getJoinedAt()))
                .sorted(Comparator.comparing(MemberResponseDTO::developerId)).toList();
        return new ProjectResponseDTO(p.getProjectId(), p.getTitle(), p.getDescription(), p.getStatus(),
                p.getOwner().getDeveloperId(), members, p.getCreatedAt(), p.getUpdatedAt());
    }
    @Override @Transactional(readOnly = true)
    public List<ProjectResponseDTO> getAllProjects() { return projects.findAll().stream().map(this::response).toList(); }
    @Override @Transactional(readOnly = true)
    public ProjectResponseDTO getProjectByID(Long id) { return response(find(id)); }
    @Override @Transactional(readOnly = true)
    public List<ProjectResponseDTO> getProjectsBySkill(String skill) {
        return projects.findBySkill(required(skill, "skill")).stream().map(this::response).toList();
    }
    @Override @Transactional(readOnly = true)
    public List<ProjectResponseDTO> getProjectsByDeveloperId(Long id) {
        developer(id);
        return projects.findByDeveloperId(id).stream().map(this::response).toList();
    }
    private void replaceMembers(Project p, List<MemberRequestDTO> requests) {
        Map<Long, MemberRequestDTO> desired = new LinkedHashMap<>();
        Map<Long, Developer> resolved = new LinkedHashMap<>();
        if (requests != null) for (MemberRequestDTO r : requests) {
            if (r == null || r.developerId() == null) throw bad("Member developerId is required");
            if (desired.putIfAbsent(r.developerId(), r) != null) throw conflict("Duplicate project member");
            if (Objects.equals(r.developerId(), p.getOwner().getDeveloperId()) || r.role() == MemberRole.OWNER)
                throw conflict("Owner is represented by ownerId, not members");
            resolved.put(r.developerId(), developer(r.developerId()));
        }
        p.getMembers().removeIf(m -> !desired.containsKey(m.getDeveloper().getDeveloperId()));
        Map<Long, ProjectMember> existing = new HashMap<>();
        for (ProjectMember m : p.getMembers()) existing.put(m.getDeveloper().getDeveloperId(), m);
        for (MemberRequestDTO r : desired.values()) {
            ProjectMember member = existing.get(r.developerId());
            if (member == null) {
                member = new ProjectMember(); member.setProject(p); member.setDeveloper(resolved.get(r.developerId()));
                p.getMembers().add(member);
            }
            member.setMemberRole(r.role() == null ? MemberRole.CONTRIBUTOR : r.role());
        }
    }
    private ProjectResponseDTO apply(Project p, String title, String description, ProjectStatus status,
            Long ownerId, List<MemberRequestDTO> members, boolean patch) {
        // Resolve owner before writing any incomplete project fields.
        Developer owner = !patch || ownerId != null ? developer(ownerId) : p.getOwner();
        if (!patch || title != null) p.setTitle(required(title, "title"));
        if (!patch || description != null) p.setDescription(required(description, "description"));
        if (!patch || status != null) {
            if (status == null) throw bad("status is required");
            p.setStatus(status);
        }
        p.setOwner(owner);
        if (!patch || members != null) replaceMembers(p, members);
        else if (p.getMembers().stream().anyMatch(m -> Objects.equals(m.getDeveloper().getDeveloperId(), owner.getDeveloperId())))
            throw conflict("New owner is already a member; supply an updated members list");
        if (p.getProjectId() != null) p.setUpdatedAt(LocalDateTime.now());
        return response(projects.saveAndFlush(p));
    }
    @Override public ProjectResponseDTO addProject(CreateProjectRequestDTO r) {
        return apply(new Project(), r.title(), r.description(), r.status() == null ? ProjectStatus.OPEN : r.status(), r.ownerId(), r.members(), false);
    }
    @Override public ProjectResponseDTO replaceProject(Long id, UpdateProjectRequestDTO r) {
        return apply(find(id), r.title(), r.description(), r.status(), r.ownerId(), r.members(), false);
    }
    @Override public ProjectResponseDTO updateProject(Long id, PatchProjectRequestDTO r) {
        return apply(find(id), r.title(), r.description(), r.status(), r.ownerId(), r.members(), true);
    }
}
