<%@ page language="java" contentType="text/html; charset=UTF-8"
	pageEncoding="UTF-8"%>
<%@ page import="util.HtmlUtil" %>
<%@ page
	import="board.BoardDAO, board.BoardVO, java.util.List, java.text.SimpleDateFormat"%>

<%
request.setCharacterEncoding("UTF-8");

String sessionUserId = (String) session.getAttribute("id");
String sessionUserNick = (String) session.getAttribute("nickname");
if (sessionUserNick == null)
	sessionUserNick = (String) session.getAttribute("name");

String category = request.getParameter("category");
category = (category == null) ? "ALL" : category.trim().toUpperCase();
if (!java.util.Arrays.asList("ALL", "BEST", "FREE", "TIP", "QNA", "RECIPE").contains(category)) {
	category = "ALL";
}
String writeQuery = java.util.Arrays.asList("FREE", "TIP", "QNA", "RECIPE").contains(category)
		? "?category=" + category : "";
String keyword = request.getParameter("keyword");
if (keyword != null)
	keyword = keyword.trim();
int pageSize = 10;
String pageNum = request.getParameter("pageNum");
if (pageNum == null || !pageNum.matches("\\d{1,9}"))
	pageNum = "1";

int currentPage = Math.max(1, Integer.parseInt(pageNum));
int startRow = (currentPage - 1) * pageSize;

BoardDAO dao = BoardDAO.getInstance();
String queryCategory = category;
if ("ALL".equalsIgnoreCase(category))
	queryCategory = "FREE_ALL";
else if ("BEST".equalsIgnoreCase(category))
	queryCategory = "FREE_BEST";

int totalCount = dao.getArticleCount(queryCategory, keyword);

List<BoardVO> articleList = null;
if (totalCount > 0) {
	articleList = dao.getArticles(startRow, pageSize, queryCategory, keyword);
}
String keywordQuery = "";
if (keyword != null && !keyword.isEmpty()) {
	try {
		keywordQuery = "&keyword=" + java.net.URLEncoder.encode(keyword, "UTF-8");
	} catch (java.io.UnsupportedEncodingException e) {
		keywordQuery = "";
	}
}
// 검색창에 값 채워넣을 때 쓰는 이스케이프 처리 (XSS 방지)
String escapedKeyword = "";
if (keyword != null) {
	escapedKeyword = keyword.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")
	.replace("'", "&#39;");
}

SimpleDateFormat sdf = new SimpleDateFormat("yyyy.MM.dd");
%>

<!DOCTYPE html>
<html lang="ko">
<head>
<meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
<title>자취게시판 - 자취의 품격</title>
    <meta name="description" content="자취의 품격 생활 꿀팁/자유 게시판 - 자취 꿀팁, 질문/답변, 일상, 자취 요리 레시피를 나누는 공간입니다.">
    <meta property="og:site_name" content="자취의 품격">
    <meta property="og:title" content="자취게시판 - 자취의 품격">
    <meta property="og:description" content="자취의 품격 생활 꿀팁/자유 게시판 - 자취 꿀팁, 질문/답변, 일상, 자취 요리 레시피를 나누는 공간입니다.">
<link rel="stylesheet" href="../css/freeboard/list.css">
    <link rel="icon" href="${pageContext.request.contextPath}/favicon.ico" sizes="any">
    <link rel="icon" href="${pageContext.request.contextPath}/favicon.svg" type="image/svg+xml">
    <link rel="apple-touch-icon" href="${pageContext.request.contextPath}/apple-touch-icon.png">
</head>
<body>
	<jsp:include page="../module/header.jsp" flush="false" />

	<div class="container">
		<div class="board-header">
			<h1 class="board-title">💭 생활 꿀팁/자유 게시판</h1>
			<p class="board-subtitle">자취생들과 다양한 소식, 고민, 꿀팁, 요리레시피를 나누는 공간입니다.</p>
		</div>
		<form class="search-box" action="list.jsp" method="get">
			<input type="hidden" name="category" value="<%=category%>">
			<input type="text" name="keyword" placeholder="제목/내용으로 검색"
				value="<%=escapedKeyword%>">
			<button type="submit">🔍 검색</button>
		</form>
		<%
		if (keyword != null && !keyword.isEmpty()) {
		%>
		<div class="search-result-info">
			'<b><%=escapedKeyword%></b>' 검색 결과 <b><%=totalCount%></b>건 <a
				href="list.jsp?category=<%=category%>"
				style="margin-left: 8px; color: #94a3b8; text-decoration: underline;">검색
				초기화</a>
		</div>
		<%
		}
		%>
		<div class="tab-slider">
		<button type="button" class="tab-arrow prev" aria-label="이전 카테고리" hidden>‹</button>
		<div class="category-tabs">
			<a href="list.jsp?category=ALL<%=keywordQuery%>"
				class="tab-item <%="ALL".equals(category) ? "active" : ""%>">전체보기</a>
			<a href="list.jsp?category=BEST<%=keywordQuery%>"
				class="tab-item <%="BEST".equals(category) ? "active" : ""%>">🔥
				인기글</a> <a href="list.jsp?category=TIP<%=keywordQuery%>"
				class="tab-item <%="TIP".equals(category) ? "active" : ""%>">💡
				자취꿀팁</a> <a href="list.jsp?category=QNA<%=keywordQuery%>"
				class="tab-item <%="QNA".equals(category) ? "active" : ""%>">❓
				질문/답변</a> <a href="list.jsp?category=FREE<%=keywordQuery%>"
				class="tab-item <%="FREE".equals(category) ? "active" : ""%>">🏫
				일상/수다</a> <a href="list.jsp?category=RECIPE<%=keywordQuery%>"
				class="tab-item <%="RECIPE".equals(category) ? "active" : ""%>">🍳
				요리레시피</a>
		</div>
		<button type="button" class="tab-arrow next" aria-label="다음 카테고리" hidden>›</button>
		</div>

		<div class="top-bar">
			<span style="font-size: 14px; color: #666;"> 총 <b><%=totalCount%></b>개의
				게시글 <%="BEST".equals(category) ? "(최근 " + BoardDAO.HOT_WINDOW_HOURS + "시간 조회·추천·댓글 기준)" : ""%>
			</span> <a href="writeForm.jsp<%=writeQuery%>" class="btn-write">✏️ 글쓰기</a>
		</div>

		<div class="board-card">
			<table class="board-table">
				<thead>
					<tr>
						<th style="width: 58%;">제목</th>
						<th style="width: 16%;">작성자</th>
						<th style="width: 16%;">작성일</th>
						<th style="width: 10%; text-align: center;">조회수</th>
					</tr>
				</thead>
				<tbody>
					<%
					if (totalCount == 0 || articleList == null) {
					%>
					<tr>
						<td colspan="4"
							style="text-align: center; padding: 40px; color: #999;"><%=(keyword != null && !keyword.isEmpty()) ? "검색 결과가 없습니다." : "게시글이 존재하지 않습니다."%>
						</td>
					</tr>
					<%
					} else {
					for (BoardVO article : articleList) {
						String catCode = article.getCategory();
						String catName = "일상";
						if ("TIP".equals(catCode))
							catName = "꿀팁";
						else if ("QNA".equals(catCode))
							catName = "질문";
						else if ("RECIPE".equals(catCode))
							catName = "레시피";

						String dateStr = article.getRegDate() != null ? sdf.format(article.getRegDate()) : "";
					%>
					<tr class="<%= article.isPinned() && !"BEST".equals(category) ? "pinned-row" : "" %>">
						<td><% if (article.isPinned() && !"BEST".equals(category)) { %><span class="pin-badge">📌 고정</span><% } %><span class="cat-badge <%=catCode%>"><%=catName%></span>
							<a
							href="content.jsp?num=<%=article.getNum()%>&pageNum=<%=pageNum%>&category=<%=category%><%=keywordQuery%>"
							class="subject-link"> <%=HtmlUtil.esc(article.getSubject())%>
						</a> <%
 if (article.getCommentCount() > 0) {
 %> <span
							class="comment-cnt">[💬 <%=article.getCommentCount()%>]
						</span> <%
 }
 %> <%
 if (article.getLikeCount() > 0) {
 %> <span
							style="font-size: 12px; color: #e53935; font-weight: 700; margin-left: 4px;">[❤️
								<%=article.getLikeCount()%>]
						</span> <%
 }
 %></td>
						<% String listWriter = article.getWriterNickname() != null ? article.getWriterNickname() : article.getWriter(); %>
						<td><span class="writer-cell"><%= util.Avatar.html(request.getContextPath(), article.getWriterProfileImg(), listWriter, "sm") %><span class="writer-name"><%= HtmlUtil.esc(listWriter) %></span></span></td>
						<td><%=dateStr%></td>
						<td style="text-align: center;"><span
							class="<%="BEST".equals(category) ? "readcount-text" : ""%>">
								👁️ <%=article.getReadcount()%>
						</span></td>
					</tr>
					<%
					}
					}
					%>
				</tbody>
			</table>
		</div>

		<%
		if (totalCount > 0) {
			int pageCount = totalCount / pageSize + (totalCount % pageSize == 0 ? 0 : 1);
			int pageBlock = 5;
			int startPage = ((currentPage - 1) / pageBlock) * pageBlock + 1;
			int endPage = startPage + pageBlock - 1;
			if (endPage > pageCount)
				endPage = pageCount;
		%>
		<div class="pagination">
			<%
			if (startPage > pageBlock) {
			%>
			<a
				href="list.jsp?pageNum=<%=startPage - pageBlock%>&category=<%=category%><%=keywordQuery%>"
				class="page-link">이전</a>
			<%
			}
			%>

			<%
			for (int i = startPage; i <= endPage; i++) {
			%>
			<a href="list.jsp?pageNum=<%=i%>&category=<%=category%><%=keywordQuery%>"
				class="page-link <%=(i == currentPage) ? "active" : ""%>"><%=i%></a>
			<%
			}
			%>

			<%
			if (endPage < pageCount) {
			%>
			<a href="list.jsp?pageNum=<%=startPage + pageBlock%>&category=<%=category%><%=keywordQuery%>"
			class="page-link">다음</a>
			<%
			}
			%>
		</div>
		<%
		}
		%>
	</div>

<script src="../js/category-slider.js"></script>
<jsp:include page="/module/footer.jsp" flush="false"/>
</body>
</html>