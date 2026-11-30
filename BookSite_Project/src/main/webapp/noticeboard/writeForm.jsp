<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ page import="util.HtmlUtil" %>
<%
    request.setCharacterEncoding("UTF-8");

    String sessionUserId = (String) session.getAttribute("id");

    if (sessionUserId == null) {
        out.println("<script>alert('로그인이 필요합니다.'); location.href='../member/loginForm.jsp';</script>");
        return;
    }

    String sessionUserNick = (String) session.getAttribute("nickname");
    if (sessionUserNick == null) sessionUserNick = (String) session.getAttribute("name");
    if (sessionUserNick == null) sessionUserNick = sessionUserId;
    if (sessionUserNick == null) sessionUserNick = "익명";

    String sessionRole = (String) session.getAttribute("role");

    if (!"ADMIN".equals(sessionRole)) {
        out.println("<script>alert('공지사항은 관리자만 작성할 수 있습니다.'); location.href='list.jsp';</script>");
        return;
    }
%>

<!DOCTYPE html>
<html lang="ko">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>공지사항 작성 - 자취의 품격</title>
    <link rel="stylesheet" href="../css/noticeboard/write.css">
    <link rel="stylesheet" href="../lib/summernote/summernote-lite.min.css">
    <link rel="stylesheet" href="../css/editor.css">
    <link rel="icon" href="${pageContext.request.contextPath}/favicon.ico" sizes="any">
    <link rel="icon" href="${pageContext.request.contextPath}/favicon.svg" type="image/svg+xml">
    <link rel="apple-touch-icon" href="${pageContext.request.contextPath}/apple-touch-icon.png">
</head>
<body>

<jsp:include page="../module/header.jsp" flush="false" />

<div class="container">
    <div class="card">
        <div class="form-header">
            <h1 class="form-title">📢 공지사항 작성</h1>
            <p class="form-subtitle">회원들에게 전달할 안내 사항을 작성해 주세요.</p>
        </div>

        <form action="${pageContext.request.contextPath}/board/upload?_csrf=<%= util.CsrfUtil.token(session) %>" method="post" enctype="multipart/form-data"><input type="hidden" name="_csrf" value="<%= util.CsrfUtil.token(session) %>">
            <input type="hidden" name="redirectBoard" value="noticeboard">
            <div class="form-group">
                <label class="form-label">공지 유형</label>
                <% boolean wfEvent = "EVENT".equalsIgnoreCase(request.getParameter("type")); %>
                <input type="hidden" name="noticeType" value="NORMAL">
                <div class="category-select-group">
                    <label>
                        <input type="radio" name="noticeKind" value="NOTICE" <%= wfEvent ? "" : "checked" %>>
                        <span class="cat-btn">📝 공지사항</span>
                    </label>
                    <label>
                        <input type="radio" name="noticeKind" value="EVENT" <%= wfEvent ? "checked" : "" %>>
                        <span class="cat-btn">🎉 이벤트공지</span>
                    </label>
                </div>
                <label class="notice-pin-check">
                    <input type="checkbox" name="noticePin" value="Y"> 📌 목록 맨 위에 고정
                </label>
            </div>

            <div class="form-group">
                <label class="form-label">작성자</label>
                <input type="text" class="input-control input-readonly" value="<%= HtmlUtil.esc(sessionUserNick) %>" readonly>
            </div>

            <div class="form-group">
                <label class="form-label">제목</label>
                <input type="text" name="subject" class="input-control" placeholder="제목을 입력해 주세요." required autofocus>
            </div>

            <div class="form-group">
                <label class="form-label">내용</label>
                <input type="hidden" name="contentFormat" value="html">
                <textarea id="editor" name="content" data-upload-url="${pageContext.request.contextPath}/board/editor-image" data-csrf="<%= util.CsrfUtil.token(session) %>" placeholder="공지 내용을 작성해 주세요."></textarea>
                <p class="editor-help">사진은 툴바의 🖼 버튼, 드래그, 붙여넣기(Ctrl+V)로 원하는 위치에 넣을 수 있어요. 넣은 사진을 클릭하면 크기(100/50/25%)와 정렬(왼쪽/오른쪽)을 바꿀 수 있고, 끌어서 옮길 수도 있어요.</p>
            </div>

            <div class="form-group">
                <label class="form-label">동영상 / 파일 첨부</label>
                <input type="file" name="files" class="input-control" accept="image/*,video/*,.hwp,.hwpx,.pdf,.doc,.docx,.xls,.xlsx,.ppt,.pptx,.txt,.csv,.zip,.rar,.7z" multiple>
            </div>

            <div class="btn-group">
                <button type="button" class="btn btn-cancel" onclick="location.href='list.jsp'">취소</button>
                <button type="submit" class="btn btn-submit">게시글 등록</button>
            </div>
        </form>
    </div>
</div>

<script src="../lib/jquery/jquery.min.js"></script>
<script src="../lib/summernote/summernote-lite.min.js"></script>
<script src="../lib/summernote/lang/summernote-ko-KR.min.js"></script>
<script src="../js/editor.js?v=20261111"></script>
<jsp:include page="/module/footer.jsp" flush="false"/>
</body>
</html>