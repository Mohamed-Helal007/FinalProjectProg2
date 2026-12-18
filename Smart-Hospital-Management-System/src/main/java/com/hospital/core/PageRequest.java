package com.hospital.core;

public final class PageRequest {

    private final int page;
    private final int pageSize;
    private final String sortBy;
    private final boolean ascending;

    private PageRequest(int page, int pageSize, String sortBy, boolean ascending) {
        if (page < 0) {
            throw new IllegalArgumentException("Page index must be >= 0.");
        }
        if (pageSize <= 0) {
            throw new IllegalArgumentException("Page size must be > 0.");
        }
        this.page = page;
        this.pageSize = pageSize;
        this.sortBy = sortBy == null ? "" : sortBy.trim();
        this.ascending = ascending;
    }

    public static PageRequest of(int page, int pageSize) {
        return new PageRequest(page, pageSize, "", true);
    }

    public static PageRequest of(int page, int pageSize, String sortBy, boolean ascending) {
        return new PageRequest(page, pageSize, sortBy, ascending);
    }

    public int getPage() {
        return page;
    }

    public int getPageSize() {
        return pageSize;
    }

    public String getSortBy() {
        return sortBy;
    }

    public boolean isAscending() {
        return ascending;
    }
}
