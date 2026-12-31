package com.jachiclass.app.data.model;

import java.util.List;

/** GET /api/notifications */
public class NotificationPage {
    public int page;
    public int pageSize;
    public int total;
    public boolean hasNext;
    public int unreadCount;
    public List<NotificationItem> items;
}
