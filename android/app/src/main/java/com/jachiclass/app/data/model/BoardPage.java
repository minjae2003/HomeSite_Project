package com.jachiclass.app.data.model;

import java.util.List;

/** GET /api/boards */
public class BoardPage {
    public String board;
    public String tab;
    public String keyword;
    public int page;
    public int pageSize;
    public int total;
    public boolean hasNext;
    public List<PostSummary> items;
}
