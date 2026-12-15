package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.exception.ResourceNotFoundException;
import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.SkillRepository;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class SkillLookupHelper {

    private final SkillRepository skillRepository;

    public SkillLookupHelper(SkillRepository skillRepository) {
        this.skillRepository = skillRepository;
    }

    public List<Skill> resolveSkills(List<Long> skillIds) {
        if (skillIds == null || skillIds.isEmpty()) {
            return new ArrayList<>();
        }

        Set<Long> uniqueIds = new LinkedHashSet<>(skillIds);
        Map<Long, Skill> skillsById = skillRepository.findAllById(uniqueIds)
                .stream()
                .collect(Collectors.toMap(Skill::getSkillId, Function.identity()));

        List<Skill> resolved = new ArrayList<>();
        for (Long skillId : uniqueIds) {
            Skill skill = skillsById.get(skillId);
            if (skill == null) {
                throw new ResourceNotFoundException("Skill not found with id: " + skillId);
            }
            resolved.add(skill);
        }
        return resolved;
    }
}
