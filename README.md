# Internship

Work from the Java web internship.

| Folder | Contents |
|---|---|
| `Day_1/` | Day 1 mini project (Library Management System) |
| `Day_2/` | Day 2 servlet project |
| `Day_3/JSPInternship` | JSP notes project: every example from *Day 3 JSP Internship Complete Notes* (Maven WAR, Tomcat 10.1) |
| `Day_3/Day_3_miniProject/StudentApp` | Student Record Management System (MVC mini-project from `Day_3.pdf`, section 10) |
| `Day_3/Day_3_miniProject/JSPGuideExamples` | Code samples from sections 1-9 of `Day_3.pdf` (life cycle, EL, JSTL, custom tags, forms, MVC) |
| `BookStore-main/` | Online book store (Servlets) |

## Run a Day 3 project (Tomcat 10.1, JDK 17+)

```powershell
cd Day_3\JSPInternship          # or Day_3\Day_3_miniProject\StudentApp, or ...\JSPGuideExamples
mvn clean package
Copy-Item target\*.war C:\path\to\apache-tomcat-10.1\webapps\
C:\path\to\apache-tomcat-10.1\bin\startup.bat
```

* JSPInternship: <http://localhost:8080/JSPInternship-1.0/> (rename the WAR to `JSPInternship.war` for `/JSPInternship/`)
* StudentApp: <http://localhost:8080/StudentApp/>
* GuideExamples: <http://localhost:8080/GuideExamples/>
