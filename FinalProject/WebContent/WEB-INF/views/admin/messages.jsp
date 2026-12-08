<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Messages & SMTP (Admin)"/>
<%@ include file="/WEB-INF/views/layout/header.jspf" %>

<div class="page-header">
    <div>
        <h1>Business Messages &amp; SMTP Communication</h1>
        <p class="page-subtitle">Communicate with registered business owners via in-app threads and SMTP email delivery.</p>
    </div>
    <div class="page-actions">
        <form method="post" action="${pageContext.request.contextPath}/admin/messages/sync" class="inline-form">
            <input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}'/>">
            <c:if test="${not empty selectedBusinessId}">
                <input type="hidden" name="businessId" value="${selectedBusinessId}">
            </c:if>
            <button type="submit" class="btn btn-primary">Sync Gmail Replies</button>
        </form>
        <form method="post" action="${pageContext.request.contextPath}/admin/messages/test-smtp" class="inline-form">
            <input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}'/>">
            <button type="submit" class="btn btn-secondary">Send Test SMTP Email</button>
        </form>
        <a href="${pageContext.request.contextPath}/admin/businesses" class="btn btn-secondary">Back to Businesses</a>
    </div>
</div>

<div class="smtp-banner">
    <div>
        <strong>SMTP Server:</strong>
        <code><c:out value="${smtpConfig.host}"/>:<c:out value="${smtpConfig.port}"/></code>
        &bull;
        <strong>From:</strong>
        <code><c:out value="${smtpConfig.fromEmail}"/></code>
        &bull;
        <strong>TLS:</strong>
        <c:out value="${smtpConfig.starttls ? 'STARTTLS' : (smtpConfig.ssl ? 'SSL' : 'Plain')}"/>
    </div>
    <div class="actions-cell">
        <c:choose>
            <c:when test="${smtpConfig.readyToSend}">
                <span class="badge badge-success">SMTP Ready</span>
            </c:when>
            <c:otherwise>
                <span class="badge badge-warning">SMTP Disabled</span>
            </c:otherwise>
        </c:choose>
        <c:choose>
            <c:when test="${smtpConfig.imapReady}">
                <span class="badge badge-info">IMAP Reply Sync Active (<c:out value="${smtpConfig.imapPollSeconds}"/>s)</span>
            </c:when>
            <c:otherwise>
                <span class="badge badge-neutral">IMAP Sync Off</span>
            </c:otherwise>
        </c:choose>
    </div>
</div>

<div class="grid-sidebar">
    <div>
        <section class="card">
            <div class="card-header">
                <h2 class="card-title">Send Message &amp; Email to Business Owner</h2>
            </div>

            <form method="post" action="${pageContext.request.contextPath}/admin/messages/send" novalidate>
                <input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}'/>">

                <div class="form-grid">
                    <div class="field">
                        <label for="businessId">Recipient Business</label>
                        <select id="businessId" name="businessId" required data-error="businessId-error">
                            <option value="">-- Select a registered business --</option>
                            <c:forEach var="t" items="${threads}">
                                <option value="${t.businessId}"
                                        <c:if test="${selectedBusinessId eq t.businessId}">selected</c:if>>
                                    <c:out value="${t.businessName}"/> (<c:out value="${t.ownerEmail}"/>)
                                </option>
                            </c:forEach>
                        </select>
                        <div id="businessId-error" class="error-msg">Please select a recipient business.</div>
                    </div>

                    <div class="field">
                        <label for="subject">Subject</label>
                        <input type="text" id="subject" name="subject" required maxlength="160"
                               placeholder="e.g., Account update or response to inquiry"
                               value="<c:out value='${prefillSubject}'/>"
                               data-error="subject-error">
                        <div id="subject-error" class="error-msg <c:if test='${not empty fieldErrors.subject}'>visible</c:if>">
                            <c:out value="${empty fieldErrors.subject ? 'Please enter a subject.' : fieldErrors.subject}"/>
                        </div>
                    </div>

                    <div class="field full">
                        <label for="body">Message Body</label>
                        <textarea id="body" name="body" required maxlength="4000" rows="4"
                                  placeholder="Write your message to the business owner..."
                                  data-error="body-error"><c:out value="${prefillBody}"/></textarea>
                        <div id="body-error" class="error-msg <c:if test='${not empty fieldErrors.body}'>visible</c:if>">
                            <c:out value="${empty fieldErrors.body ? 'Please enter a message.' : fieldErrors.body}"/>
                        </div>
                    </div>
                </div>

                <button type="submit" class="btn btn-primary">Send Message &amp; Email</button>
            </form>
        </section>

        <section class="card">
            <div class="card-header">
                <h2 class="card-title">
                    <c:choose>
                        <c:when test="${not empty selectedBusinessId}">Business Conversation</c:when>
                        <c:otherwise>All Business Messages</c:otherwise>
                    </c:choose>
                </h2>
                <div class="page-actions">
                    <c:if test="${not empty selectedBusinessId}">
                        <a href="${pageContext.request.contextPath}/admin/messages" class="btn btn-secondary btn-sm">Show All</a>
                    </c:if>
                    <span class="badge badge-neutral"><c:out value="${messages.size()}"/> message(s)</span>
                </div>
            </div>

            <c:choose>
                <c:when test="${empty messages}">
                    <div class="empty-state">No messages in this view yet.</div>
                </c:when>
                <c:otherwise>
                    <div class="message-list">
                        <c:forEach var="m" items="${messages}">
                            <article class="message-item ${m.senderRole eq 'ADMIN' ? 'message-from-admin' : 'message-from-owner'}">
                                <div class="message-meta">
                                    <div>
                                        <span class="badge ${m.senderRole eq 'ADMIN' ? 'badge-info' : 'badge-success'}">
                                            <c:out value="${m.senderRole eq 'ADMIN' ? 'Admin' : 'Business Owner'}"/>
                                        </span>
                                        <strong><c:out value="${m.senderName}"/></strong>
                                        (<c:out value="${m.businessName}"/>)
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

                                    <div class="actions-cell">
                                        <c:if test="${m.senderRole eq 'OWNER'}">
                                            <c:url var="replyUrl" value="/admin/messages">
                                                <c:param name="businessId" value="${m.businessId}"/>
                                                <c:param name="subject" value="Re: ${m.subject}"/>
                                            </c:url>
                                            <a href="${replyUrl}" class="btn btn-secondary btn-sm">Reply</a>
                                        </c:if>
                                        <c:if test="${m.emailStatus ne 'SENT' and m.emailStatus ne 'RECEIVED'}">
                                            <form method="post" action="${pageContext.request.contextPath}/admin/messages/resend" class="inline-form">
                                                <input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}'/>">
                                                <input type="hidden" name="messageId" value="${m.id}">
                                                <c:if test="${not empty selectedBusinessId}">
                                                    <input type="hidden" name="businessId" value="${selectedBusinessId}">
                                                </c:if>
                                                <button type="submit" class="btn btn-secondary btn-sm">Retry Email</button>
                                            </form>
                                        </c:if>
                                    </div>
                                </div>
                            </article>
                        </c:forEach>
                    </div>
                </c:otherwise>
            </c:choose>
        </section>
    </div>

    <aside class="card">
        <div class="card-header">
            <h2 class="card-title">Business Threads</h2>
            <c:if test="${totalUnread > 0}">
                <span class="badge badge-danger"><c:out value="${totalUnread}"/> unread</span>
            </c:if>
        </div>

        <div class="thread-list">
            <a href="${pageContext.request.contextPath}/admin/messages"
               class="thread-link ${empty selectedBusinessId ? 'active' : ''}">
                <div>
                    <strong>All Businesses</strong>
                    <div style="font-size: 0.78rem; color: var(--text-subtle);">View every conversation</div>
                </div>
                <span class="badge badge-neutral"><c:out value="${threads.size()}"/></span>
            </a>

            <c:forEach var="t" items="${threads}">
                <a href="${pageContext.request.contextPath}/admin/messages?businessId=${t.businessId}"
                   class="thread-link ${selectedBusinessId eq t.businessId ? 'active' : ''}">
                    <div>
                        <strong><c:out value="${t.businessName}"/></strong>
                        <div style="font-size: 0.76rem; color: var(--text-subtle);"><c:out value="${t.ownerEmail}"/></div>
                        <c:if test="${not empty t.formattedLastMessageAt}">
                            <div style="font-size: 0.72rem; color: var(--text-subtle);">Last: <c:out value="${t.formattedLastMessageAt}"/></div>
                        </c:if>
                    </div>
                    <div style="text-align: end;">
                        <c:if test="${t.unreadFromOwner > 0}">
                            <span class="badge badge-danger"><c:out value="${t.unreadFromOwner}"/> new</span>
                        </c:if>
                        <c:if test="${t.unreadFromOwner == 0}">
                            <span class="badge badge-neutral"><c:out value="${t.totalMessages}"/></span>
                        </c:if>
                    </div>
                </a>
            </c:forEach>
        </div>
    </aside>
</div>

<%@ include file="/WEB-INF/views/layout/footer.jspf" %>
