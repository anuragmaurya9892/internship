package com.demo;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class StudentDao {
    private static final List<Student> DATA = new CopyOnWriteArrayList<>();

    static { // sample data so the list is not empty at the first run
        DATA.add(new Student("Asha", 82));
        DATA.add(new Student("Ravi", 55));
        DATA.add(new Student("Meena", 35));
    }

    public static List<Student> findAll()  { return DATA; }
    public static void add(Student s)      { DATA.add(s); }
}
