<%-- WEB-INF/tags/box.tag --%>
<%@ attribute name="title" required="true" %>
<div style="border:1px solid #888; padding:8px; margin:8px">
  <h4>${title}</h4>
  <jsp:doBody />             <%-- inserts the tag body --%>
</div>
