package com.demo.tags;

import jakarta.servlet.jsp.JspException;
import jakarta.servlet.jsp.tagext.SimpleTagSupport;
import java.io.IOException;

public class UpperTag extends SimpleTagSupport {
    @Override
    public void doTag() throws JspException, IOException {
        java.io.StringWriter sw = new java.io.StringWriter();
        getJspBody().invoke(sw);                                  // run the body, capture the output
        getJspContext().getOut().print(sw.toString().toUpperCase());
    }
}
