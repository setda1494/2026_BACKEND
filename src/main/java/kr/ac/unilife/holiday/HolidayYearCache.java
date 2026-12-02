package kr.ac.unilife.holiday;

import jakarta.persistence.*;
import java.time.Instant;

/** One complete annual snapshot; source is part of the primary key. */
@Entity
@Table(name = "holiday_year_cache")
public class HolidayYearCache {
    @Id @Column(length = 20) private String id;
    @Column(nullable = false) private int cacheYear;
    @Column(nullable = false, length = 10) private String source;
    @Lob @Column(nullable = false) private String eventsJson;
    @Column(nullable = false) private Instant fetchedAt;
    protected HolidayYearCache() {}
    public HolidayYearCache(int year, String source, String json) {
        this.id = source + ":" + year; this.cacheYear = year; this.source = source;
        this.eventsJson = json; this.fetchedAt = Instant.now();
    }
    public int getCacheYear() { return cacheYear; }
    public String getSource() { return source; }
    public String getEventsJson() { return eventsJson; }
    public Instant getFetchedAt() { return fetchedAt; }
}
