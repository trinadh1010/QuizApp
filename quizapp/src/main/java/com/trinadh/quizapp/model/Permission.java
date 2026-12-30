package com.trinadh.quizapp.model;

/**
 * Quiz-related permissions the organization administrator can grant to a teacher.
 * An ADMIN implicitly has all of them. Spring Security authority name: "PERM_" + name.
 */
public enum Permission {
    CREATE_QUIZ,        // create quizzes and edit the quizzes assigned to the teacher
    MANAGE_QUESTIONS,   // add / edit / delete questions the teacher created in the question bank
    DELETE_QUIZ,        // delete the quizzes assigned to the teacher
    VIEW_RESULTS        // see results of students in the teacher's courses
}
