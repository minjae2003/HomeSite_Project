<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ page import="util.HtmlUtil" %>
<%@ page import="board.BoardDAO, board.BoardVO, upload.BoardFileDAO, upload.BoardFileVO, java.util.List" %>

<%
    request.setCharacterEncoding("UTF-8");
    String numStr = request.getParameter("num");
    String pageNum = request.getParameter("pageNum");
    String category = request.getParameter("category");
    if (pageNum == null || !pageNum.matches("\\d{1,9}")) pageNum = "1";
    category = (category == null) ? "ALL" : category.trim().toUpperCase();
    if (!java.util.Arrays.asList("ALL", "FIX", "NORMAL", "EVENT").contains(category)) category = "ALL";

    if (numStr == null || !numStr.trim().matches("\\d{1,9}")) {
        out.println("<script>alert('잘못된 접근입니다.'); history.go(-1);</script>");
        return;
    }

    int num = Integer.parseInt(numStr.trim());
    BoardDAO dao = BoardDAO.getInstance();
    BoardVO board = dao.getBoardDetail(num);
    if (board == null) {
        out.println("<script>alert('존재하지 않는 게시글입니다.'); location.href='list.jsp';</script>");
        return;
    }
    List<BoardFileVO> existingFiles = BoardFileDAO.getInstance().getFiles(num);

    String sessionUserId = (String) session.getAttribute("id");
    String sessionRole = (String) session.getAttribute("role");

    if (!"ADMIN".equals(sessionRole)) {
        out.println("<script>alert('수정 권한이 없습니다.'); history.go(-1);</script>");
        return;
    }
    String editorHtml = util.RichText.isHtml(board.getContent())
            ? util.RichText.sanitize(util.RichText.body(board.getContent()))
            : util.RichText.legacyToHtml(board.getContent(), existingFiles, request.getContextPath());
%>

<!DOCTYPE html>
<html>
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>공지사항 수정</title>
    <link rel="stylesheet" href="../css/noticeboard/update.css">
    <link rel="stylesheet" href="../lib/summernote/summernote-lite.min.css">
    <link rel="stylesheet" href="../css/editor.css">
    <link rel="stylesheet" href="../css/mobile.css">
    <link rel="icon" href="${pageContext.request.contextPath}/favicon.ico" sizes="any">
    <link rel="icon" href="${pageContext.request.contextPath}/favicon.svg" type="image/svg+xml">
    <link rel="apple-touch-icon" href="${pageContext.request.contextPath}/apple-touch-icon.png">
</head>
<body>

<div class="container">
    <h2>공지사항 수정</h2>
    <form action="${pageContext.request.contextPath}/board/upload?_csrf=<%= util.CsrfUtil.token(session) %>" method="post" enctype="multipart/form-data"><input type="hidden" name="_csrf" value="<%= util.CsrfUtil.token(session) %>">
        <input type="hidden" name="num" value="<%= num %>">
        <input type="hidden" name="pageNum" value="<%= pageNum %>">
        <input type="hidden" name="category" value="<%= category %>">
        <input type="hidden" name="redirectBoard" value="noticeboard">

        <div class="form-group">
            <label>공지 유형</label>
            <input type="hidden" name="noticeType" value="NORMAL">
            <div class="notice-type-group">
                <label><input type="radio" name="noticeKind" value="NOTICE" <%= board.isEvent() ? "" : "checked" %>> 📝 공지사항</label>
                <label><input type="radio" name="noticeKind" value="EVENT" <%= board.isEvent() ? "checked" : "" %>> 🎉 이벤트공지</label>
            </div>
            <label class="notice-pin-check">
                <input type="checkbox" name="noticePin" value="Y" <%= board.isNoticePinned() ? "checked" : "" %>> 📌 목록 맨 위에 고정
            </label>
        </div>

        <div class="form-group">
            <label>제목</label>
            <input type="text" name="subject" value="<%= HtmlUtil.esc(board.getSubject()) %>" required>
        </div>

        <div class="form-group">
            <label>내용</label>
            <input type="hidden" name="contentFormat" value="html">
                <textarea id="editor" name="content" data-upload-url="${pageContext.request.contextPath}/board/editor-image" data-csrf="<%= util.CsrfUtil.token(session) %>" placeholder="내용을 입력해 주세요."><%= HtmlUtil.esc(editorHtml) %></textarea>
                <p class="editor-help">사진은 툴바의 🖼 버튼, 드래그, 붙여넣기(Ctrl+V)로 원하는 위치에 넣을 수 있어요. 넣은 사진을 클릭하면 크기(100/50/25%)와 정렬(왼쪽/오른쪽)을 바꿀 수 있고, 끌어서 옮길 수도 있어요.</p>
        </div>

        <%
            List<BoardFileVO> attachFiles = new java.util.ArrayList<BoardFileVO>();
            for (BoardFileVO f : existingFiles) if (!f.isImage()) attachFiles.add(f);
            if (!attachFiles.isEmpty()) { %>
        <div class="form-group">
            <label>기존 첨부파일 (사진은 본문 에디터에서 관리)</label>
            <p style="font-size: 13px; color: #666; margin: 0;">
                <% for (int i = 0; i < attachFiles.size(); i++) {
                       BoardFileVO f = attachFiles.get(i); %>
                    <%= f.isImage() ? "🖼" : (f.isVideo() ? "🎬" : "📎") %> <%= HtmlUtil.esc(f.getOriginalName()) %><%= i < attachFiles.size() - 1 ? ", " : "" %>
                <% } %>
            </p>
        </div>
        <% } %>

        <div class="form-group">
            <label>동영상 / 파일 추가 첨부</label>
            <input type="file" name="files" accept="image/*,video/*,.hwp,.hwpx,.pdf,.doc,.docx,.xls,.xlsx,.ppt,.pptx,.txt,.csv,.zip,.rar,.7z" multiple>
        </div>

        <div class="btn-box">
            <button type="submit" class="btn btn-submit">수정 완료</button>
            <button type="button" class="btn btn-cancel" onclick="location.href='content.jsp?num=<%= num %>&pageNum=<%= pageNum %>&category=<%= category %>'">취소</button>
        </div>
    </form>
</div>

<script src="../lib/jquery/jquery.min.js"></script>
<script src="../lib/summernote/summernote-lite.min.js"></script>
<script src="../lib/summernote/lang/summernote-ko-KR.min.js"></script>
<script src="../js/editor.js?v=20261111"></script>
</body>
</html>