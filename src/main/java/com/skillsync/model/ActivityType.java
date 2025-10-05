package com.skillsync.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

/**
 * Activity types used by progress entities and tests.
 * Add or remove constants to match your domain/tests.
 *
 * The fromString method allows resilient conversion from strings (case-insensitive).
 */
public enum ActivityType {
    LESSON,
    QUIZ,
    PROJECT,
    EXERCISE,
    ASSIGNMENT,
    COURSE,
    OTHER;

    @JsonCreator
    public static ActivityType fromString(String key) {
        if (key == null) return OTHER;
        try {
            return ActivityType.valueOf(key.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            // fallback: attempt to match by common synonyms
            String k = key.trim().toLowerCase();
            switch (k) {
                case "lesson":
                case "lessons":
                    return LESSON;
                case "quiz":
                case "quizzes":
                    return QUIZ;
                case "project":
                    return PROJECT;
                case "exercise":
                case "exercises":
                    return EXERCISE;
                case "assignment":
                case "assignments":
                    return ASSIGNMENT;
                case "course":
                case "courses":
                    return COURSE;
                default:
                    return OTHER;
            }
        }
    }

    @JsonValue
    @Override
    public String toString() {
        return name();
    }
}
