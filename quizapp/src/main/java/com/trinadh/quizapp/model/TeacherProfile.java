package com.trinadh.quizapp.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** A teacher's professional profile. It belongs to the person, not to one organization. */
@Entity
@Table(name = "teacher_profiles")
@Getter
@Setter
@NoArgsConstructor
public class TeacherProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private Long userId;

    private String qualification;
    private Integer experienceYears;
    private String subjects;

    @Column(length = 1000)
    private String bio;

    private String phone;
    private LocalDateTime updatedAt;
}
