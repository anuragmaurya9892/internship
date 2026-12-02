<%@ page contentType="text/html; charset=UTF-8" %>
<%!
    int hits = 0;                                   // instance variable (shared by all users)
    public void jspInit()    { System.out.println("jspInit called once"); }
    public void jspDestroy() { System.out.println("jspDestroy called once"); }
%>
<%
    hits++;                                         // runs on every request
    int local = 1;                                  // new variable on every request
%>
<p>This page has been viewed <%= hits %> times.</p>
