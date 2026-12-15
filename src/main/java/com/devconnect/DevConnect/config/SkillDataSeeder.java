package com.devconnect.DevConnect.config;

import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.SkillRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class SkillDataSeeder implements CommandLineRunner {

    private final SkillRepository skillRepository;

    public SkillDataSeeder(SkillRepository skillRepository) {
        this.skillRepository = skillRepository;
    }

    @Override
    public void run(String... args) {
        if (skillRepository.count() == 0) {
            skillRepository.saveAll(List.of(
                    new Skill("Java", "Backend"),
                    new Skill("Spring Boot", "Backend"),
                    new Skill("PostgreSQL", "Database"),
                    new Skill("React", "Frontend"),
                    new Skill("Python", "Backend"),
                    new Skill("Docker", "DevOps")
            ));
        }
    }
}
