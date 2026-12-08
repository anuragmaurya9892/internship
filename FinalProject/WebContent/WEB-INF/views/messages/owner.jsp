<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Messages — Contact Admin"/>
<%@ include file="/WEB-INF/views/layout/header.jspf" %>

<div class="page-header">
    <div>
        <h1>Messages &amp; Admin Support</h1>
        <p class="page-subtitle">Communicate directly with the MSME Pulse Platform Administrator via in-app messages and SMTP email.</p>
    </div>
    <div class="page-actions">
        <form method="post" action="${pageContext.request.contextPath}/messages/sync" class="inline-form">
            <input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}'/>">
            <button type="submit" class="btn btn-secondary">Sync Gmail Replies</button>
        </form>
    </div>
</div>

<div class="smtp-banner">
    <div>
        <strong>Platform Admin:</strong>
        <c:choose>
            <c:when test="${not empty adminContact}">
                <c:out value="${adminContact.fullName}"/>
                (&lt;<code><c:out value="${adminContact.email}"/></code>&gt;)
            </c:when>
            <c:otherwise>
                Not configured
            </c:otherwise>
        </c:choose>
    </div>
    <div>
        <c:choose>
            <c:when test="${smtpConfig.readyToSend}">
                <span class="badge badge-success">SMTP Email Active (<c:out value="${smtpConfig.host}"/>:<c:out value="${smtpConfig.port}"/>)</span>
            </c:when>
            <c:otherwise>
                <span class="badge badge-warning">In-App Inbox Only (SMTP Disabled)</span>
            </c:otherwise>
        </c:choose>
    </div>
</div>

<div class="grid-sidebar">
    <section class="card">
        <div class="card-header">
            <h2 class="card-title">Conversation History</h2>
            <span class="badge badge-neutral"><c:out value="${messages.size()}"/> message(s)</span>
        </div>

        <c:choose>
            <c:when test="${empty messages}">
                <div class="empty-state">
                    No messages yet. Use the form to send an inquiry or support request to the Platform Administrator.
                </div>
            </c:when>
            <c:otherwise>
                <div class="message-list">
                    <c:forEach var="m" items="${messages}">
                        <article class="message-item ${m.senderRole eq 'ADMIN' ? 'message-from-admin' : 'message-from-owner'}">
                            <div class="message-meta">
                                <div>
                                    <span class="badge ${m.senderRole eq 'ADMIN' ? 'badge-info' : 'badge-success'}">
                                        <c:out value="${m.senderRole eq 'ADMIN' ? 'Admin' : 'You'}"/>
                                    </span>
                                    <strong><c:out value="${m.senderName}"/></strong>
                                    &rarr; <code><c:out value="${m.recipientEmail}"/></code>
                                </div>
                                <span><c:out value="${m.formattedCreatedAt}"/></span>
                            </div>

                            <h3 class="message-subject"><c:out value="${m.subject}"/></h3>
                            <p class="message-body"><c:out value="${m.body}"/></p>

                            <div class="message-footer">
                                <div>
                                    <c:choose>
                                        <c:when test="${m.emailStatus eq 'RECEIVED'}">
                                            <span class="badge badge-info">Reply via Email</span>
                                        </c:when>
                                        <c:when test="${m.emailStatus eq 'SENT'}">
                                            <span class="badge badge-success">Email Sent</span>
                                        </c:when>
                                        <c:when test="${m.emailStatus eq 'FAILED'}">
                                            <span class="badge badge-danger">Email Failed</span>
                                            <c:if test="${not empty m.emailError}">
                                                <span>&mdash; <c:out value="${m.emailError}"/></span>
                                            </c:if>
                                        </c:when>
                                        <c:otherwise>
                                            <span class="badge badge-neutral">Saved In-App (SMTP Off)</span>
                                        </c:otherwise>
                                    </c:choose>
                                </div>

                                <c:if test="${m.senderRole eq 'OWNER' and m.emailStatus ne 'SENT' and m.emailStatus ne 'RECEIVED'}">
                                    <form method="post" action="${pageContext.request.contextPath}/messages/resend" class="inline-form">
                                        <input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}'/>">
                                        <input type="hidden" name="messageId" value="${m.id}">
                                        <button type="submit" class="btn btn-secondary btn-sm">Retry Email</button>
                                    </form>
                                </c:if>
                            </div>
                        </article>
                    </c:forEach>
                </div>
            </c:otherwise>
        </c:choose>
    </section>

    <aside class="card">
        <div class="card-header">
            <h2 class="card-title">Message Platform Admin</h2>
        </div>
        <form method="post" action="${pageContext.request.contextPath}/messages/send" novalidate>
            <input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}'/>">

            <div class="field">
                <label for="subject">Subject</label>
                <input type="text" id="subject" name="subject" required maxlength="160"
                       placeholder="e.g., Support request or account inquiry"
                       value="<c:out value='${prefillSubject}'/>"
                       data-error="subject-error">
                <div id="subject-error" class="error-msg <c:if test='${not empty fieldErrors.subject}'>visible</c:if>">
                    <c:out value="${empty fieldErrors.subject ? 'Please enter a subject.' : fieldErrors.subject}"/>
                </div>
            </div>

            <div class="field">
                <label for="body">Message</label>
                <textarea id="body" name="body" required maxlength="4000" rows="6"
                          placeholder="Write your message to the Platform Administrator..."
                          data-error="body-error"><c:out value="${prefillBody}"/></textarea>
                <div id="body-error" class="error-msg <c:if test='${not empty fieldErrors.body}'>visible</c:if>">
                    <c:out value="${empty fieldErrors.body ? 'Please enter a message.' : fieldErrors.body}"/>
                </div>
            </div>

            <button type="submit" class="btn btn-primary" style="inline-size: 100%;">
                Send Message &amp; Email
            </button>
        </form>
    </aside>
</div>

<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
