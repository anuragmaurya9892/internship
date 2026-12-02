package com.school.tags;

import jakarta.servlet.jsp.JspException;
import jakarta.servlet.jsp.tagext.SimpleTagSupport;
import java.io.IOException;

public class GradeTag extends SimpleTagSupport {
    private int marks;

    public void setMarks(int marks) {
        this.marks = marks;
    }

    @Override
    public void doTag() throws JspException, IOException {
        String grade = marks >= 75 ? "A" : marks >= 60 ? "B" : marks >= 40 ? "C" : "Fail";
        String color = marks >= 40 ? "green" : "red";
        getJspContext().getOut().print("<b style='color:" + color + "'>" + grade + "</b>");
    }
}
