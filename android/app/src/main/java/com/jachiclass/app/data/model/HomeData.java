package com.jachiclass.app.data.model;

import java.util.List;
import java.util.Map;

/** GET /api/home */
public class HomeData {
    public List<PostSummary> notices;
    public Map<String, List<PostSummary>> latest;   // TIP, FREE, QNA, RECIPE
    public List<PostSummary> hot;
    public int hotWindowHours;
    public Stats stats;
    public int welcomePostNum;

    public static class Stats {
        public int memberCount;
        public int todayVisitorCount;
    }
}
