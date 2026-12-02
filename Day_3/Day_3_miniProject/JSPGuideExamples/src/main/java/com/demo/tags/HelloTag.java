package com.demo.tags;

import jakarta.servlet.jsp.JspException;
import jakarta.servlet.jsp.tagext.SimpleTagSupport;
import java.io.IOException;

public class HelloTag extends SimpleTagSupport {
    private String name;
    public void setName(String name) { this.name = name; }   // called by the container

    @Override
    public void doTag() throws JspException, IOException {
        getJspContext().getOut().print("Hello, " + name + "!");
    }
}
