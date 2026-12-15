package com.devconnect.DevConnect.repository;

import com.devconnect.DevConnect.model.ProjectMember;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProjectMemberRepository extends JpaRepository<ProjectMember, Long> {

    boolean existsByProjectProjectIdAndDeveloperDeveloperId(Long projectId, Long developerId);

    List<ProjectMember> findByProjectProjectId(Long projectId);
}
