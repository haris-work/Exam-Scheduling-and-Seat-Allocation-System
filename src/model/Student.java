package model;

import java.util.List;

public record Student(String id, String name, String email, List<String> courseCodes) {
    public Student {
        courseCodes = List.copyOf(courseCodes);
    }
}
