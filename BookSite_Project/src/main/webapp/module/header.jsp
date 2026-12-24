<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%
    String id = (String) session.getAttribute("id");
    String hdrNick = (String) session.getAttribute("nickname");
    if (hdrNick == null || hdrNick.isEmpty()) hdrNick = (String) session.getAttribute("name");
    if (hdrNick == null || hdrNick.isEmpty()) hdrNick = id;
    if (hdrNick != null) {
        hdrNick = hdrNick.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    boolean hdrNeedVisit = !visit.VisitServlet.countedToday(session) && !"ADMIN".equals(session.getAttribute("role"));

    int hdrUnread = 0;
    java.util.List<notification.NotificationVO> hdrNotis = null;
    String hdrReturnUrl = "";
    if (id != null) {
        notification.NotificationDAO hdrNotiDao = notification.NotificationDAO.getInstance();
        hdrUnread = hdrNotiDao.getUnreadCount(id);
        hdrNotis = hdrNotiDao.getList(id, 0, 5);

        hdrReturnUrl = request.getRequestURI();
        if (request.getQueryString() != null) hdrReturnUrl += "?" + request.getQueryString();
        hdrReturnUrl = hdrReturnUrl.replace("&", "&amp;").replace("\"", "&quot;").replace("<", "&lt;").replace(">", "&gt;");
    }
%>

<link rel="stylesheet" href="${pageContext.request.contextPath}/css/header.css?v=20261117d">
<link rel="stylesheet" href="${pageContext.request.contextPath}/css/layout.css">
<link rel="stylesheet" href="${pageContext.request.contextPath}/css/mobile.css">
<link rel="stylesheet" href="${pageContext.request.contextPath}/css/avatar.css?v=20261130">

<header id="siteHeader">
    <div class="logo"><a href="${pageContext.request.contextPath}/main/index.jsp">🏠 자취의 품격</a></div>
    <button type="button" class="nav-toggle" id="navToggle" aria-label="메뉴 열기" aria-expanded="false" onclick="hdrToggleMenu()">☰</button>
    <nav>
        <ul>
            <li><a href="${pageContext.request.contextPath}/main/index.jsp">HOME</a></li>
            <li><a href="${pageContext.request.contextPath}/noticeboard/list.jsp">NOTICE<small>공지사항</small></a></li>
            <li><a href="${pageContext.request.contextPath}/freeboard/list.jsp">TIPS/BOARD<small>생활 꿀팁/자유게시판</small></a></li>
            <li><a href="${pageContext.request.contextPath}/mypage/index.jsp">MY PAGE<small>마이페이지</small></a></li>
        </ul>
    </nav>

    <div class="header-auth">
        <form class="header-search" action="${pageContext.request.contextPath}/main/search.jsp" method="get" role="search">
            <span class="header-search-icon">🔍</span>
            <input type="text" name="keyword" placeholder="검색어를 입력하세요" aria-label="검색어">
        </form>

        <% if (id == null) { %>
        <a href="${pageContext.request.contextPath}/member/loginForm.jsp" class="btn-mini-login">로그인</a>
        <% } %>

        <div class="notif-wrap">
            <button type="button" class="notif-bell" onclick="hdrToggleNotif(event)" aria-label="알림">
                🔔
                <% if (hdrUnread > 0) { %>
                <span class="notif-badge"><%= hdrUnread > 99 ? "99+" : String.valueOf(hdrUnread) %></span>
                <% } %>
            </button>
            <div class="notif-panel" id="notifPanel">
                <div class="notif-panel-head">
                    <h4>알림</h4>
                    <% if (hdrUnread > 0) { %>
                    <form method="post" action="${pageContext.request.contextPath}/mypage/notiReadAll.jsp" style="margin:0;"><input type="hidden" name="_csrf" value="<%= util.CsrfUtil.token(session) %>">
                        <input type="hidden" name="returnUrl" value="<%= hdrReturnUrl %>">
                        <button type="submit" class="notif-mark-read">모두 읽음 처리</button>
                    </form>
                    <% } %>
                </div>
                <div class="notif-list">
                <% if (id == null) { %>
                    <div class="notif-empty">
                        로그인하면 내 글의 댓글·추천 소식과<br>새 공지사항 알림을 받을 수 있어요.
                        <a class="notif-login" href="${pageContext.request.contextPath}/member/loginForm.jsp">로그인하기</a>
                    </div>
                <% } else if (hdrNotis == null || hdrNotis.isEmpty()) { %>
                    <div class="notif-empty">새로운 알림이 없어요</div>
                <% } else {
                       for (notification.NotificationVO hdrN : hdrNotis) { %>
                    <a class="notif-item <%= hdrN.isRead() ? "" : "unread" %>"
                       href="${pageContext.request.contextPath}/mypage/notiRead.jsp?num=<%= hdrN.getNotiNum() %>">
                        <div class="notif-icon"><%= hdrN.getIcon() %></div>
                        <div class="notif-text">
                            <div class="notif-title"><%= hdrN.getMessageHtml() %></div>
                            <div class="notif-time"><%= hdrN.getTimeAgo() %></div>
                        </div>
                        <% if (!hdrN.isRead()) { %><div class="notif-dot"></div><% } %>
                    </a>
                <%     }
                   } %>
                </div>
                <% if (id != null) { %>
                <a class="notif-footer" href="${pageContext.request.contextPath}/mypage/notifications.jsp">전체 알림 보기</a>
                <% } %>
            </div>
        </div>

    <% if (id == null) { %>
        <a href="${pageContext.request.contextPath}/member/loginForm.jsp" class="btn-auth btn-login">로그인</a>
        <a href="${pageContext.request.contextPath}/member/memberForm.jsp" class="btn-auth btn-signup">회원가입</a>
    <% } else { %>
        <a href="${pageContext.request.contextPath}/member/LogoutPro.jsp" class="btn-auth btn-logout">로그아웃</a>
        <a href="${pageContext.request.contextPath}/mypage/index.jsp" class="user-nickname"><strong><%= util.HtmlUtil.esc(hdrNick) %></strong> 님</a>
    <% } %>
    </div>
</header>

<script>
    function hdrToggleNotif(e) {
        e.stopPropagation();
        var panel = document.getElementById('notifPanel');
        if (panel) panel.classList.toggle('open');
    }
    function hdrToggleMenu() {
        var header = document.getElementById('siteHeader');
        var btn = document.getElementById('navToggle');
        var open = header.classList.toggle('menu-open');
        btn.setAttribute('aria-expanded', open ? 'true' : 'false');
        btn.setAttribute('aria-label', open ? '메뉴 닫기' : '메뉴 열기');
        btn.textContent = open ? '✕' : '☰';
    }
    document.addEventListener('click', function (e) {
        var panel = document.getElementById('notifPanel');
        if (panel && panel.classList.contains('open') && !e.target.closest('.notif-wrap')) {
            panel.classList.remove('open');
        }
    });
    <% if (hdrNeedVisit) { %>
    // 방문자 수: 실제로 화면을 보는 사람만 (스크롤·클릭·터치 또는 4초 이상 화면 표시 시 1회 기록)
    (function () {
        var sent = false, evs = ['pointerdown', 'scroll', 'keydown', 'touchstart', 'mousemove'];
        function ping() {
            if (sent) return;
            sent = true;
            evs.forEach(function (t) { window.removeEventListener(t, ping, true); });
            try {
                fetch('${pageContext.request.contextPath}/visit', { method: 'POST', credentials: 'same-origin', keepalive: true,
                    headers: { 'X-CSRF-Token': '<%= util.CsrfUtil.token(session) %>' } });
            } catch (e) {}
        }
        evs.forEach(function (t) { window.addEventListener(t, ping, { capture: true, passive: true }); });
        setTimeout(function () { if (document.visibilityState === 'visible') ping(); }, 4000);
    })();
    <% } %>
    // 헤더를 한 줄로 유지: 자리가 모자라면 검색창부터 숨기고, 그래도 모자라면 게시판 메뉴를 ☰ 안으로
    // + 고정 헤더 높이만큼 페이지 안 링크 이동 위치를 내림
    (function () {
        var header = document.getElementById('siteHeader');
        if (!header) return;
        var logo = header.querySelector('.logo');
        var auth = header.querySelector('.header-auth');
        function wrapped() {
            return auth.getBoundingClientRect().top >= logo.getBoundingClientRect().bottom;
        }
        function layout() {
            header.classList.remove('no-search', 'no-nav');
            if (window.innerWidth > 760 && logo && auth) {
                if (wrapped()) header.classList.add('no-search');
                if (wrapped()) header.classList.add('no-nav');
            }
            if (!header.classList.contains('no-nav') && window.innerWidth > 760 && header.classList.contains('menu-open')) {
                hdrToggleMenu();
            }
            if (!header.classList.contains('menu-open')) {
                document.documentElement.style.scrollPaddingTop = (header.offsetHeight + 12) + 'px';
            }
        }
        layout();
        window.addEventListener('resize', layout);
        window.addEventListener('load', layout);
    })();
</script>
