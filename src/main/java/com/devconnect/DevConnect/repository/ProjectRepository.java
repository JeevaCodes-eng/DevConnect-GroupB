package com.devconnect.DevConnect.repository;

import com.devconnect.DevConnect.model.Project;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface ProjectRepository extends JpaRepository<Project, Long> {
    @Query("select distinct p from Project p left join p.members m left join m.developer md where p.owner.developerId = :id or md.developerId = :id")
    List<Project> findByDeveloperId(@Param("id") Long id);

    @Query("select distinct p from Project p join p.owner o left join o.skills os left join p.members m left join m.developer md left join md.skills ms where lower(os.name) = lower(:skill) or lower(ms.name) = lower(:skill)")
    List<Project> findBySkill(@Param("skill") String skill);
}
