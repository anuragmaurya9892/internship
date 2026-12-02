package com.school.dao;

import com.school.model.Student;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

public class StudentDao {
    private static final List<Student> DATA = new CopyOnWriteArrayList<>();
    private static final AtomicInteger NEXT_ID = new AtomicInteger(1);

    static { // sample data so the list is not empty at the first run
        save(new Student(0, "Asha", "asha@mail.com", "Java", 82));
        save(new Student(0, "Ravi", "ravi@mail.com", "Python", 55));
        save(new Student(0, "Meena", "meena@mail.com", "Java", 35));
    }

    public static List<Student> search(String q) {
        if (q == null || q.isBlank()) return DATA;
        return DATA.stream()
                .filter(s -> s.getName().toLowerCase().contains(q.toLowerCase()))
                .collect(Collectors.toList());
    }

    public static Student findById(int id) {
        return DATA.stream().filter(s -> s.getId() == id).findFirst().orElse(null);
    }

    public static void save(Student s) {
        if (s.getId() == 0) { // new student
            s.setId(NEXT_ID.getAndIncrement());
            DATA.add(s);
        } else { // update
            for (int i = 0; i < DATA.size(); i++) {
                if (DATA.get(i).getId() == s.getId()) DATA.set(i, s);
            }
        }
    }

    public static void delete(int id) {
        DATA.removeIf(s -> s.getId() == id);
    }
}
