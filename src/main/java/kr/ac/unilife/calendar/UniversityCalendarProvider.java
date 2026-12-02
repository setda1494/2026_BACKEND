package kr.ac.unilife.calendar;
import java.time.*;
import java.net.URI;
import java.util.List;
import kr.ac.unilife.domain.University;
public interface UniversityCalendarProvider {
 record Period(LocalDate from,LocalDate to) { public Period { if(from==null||to==null||to.isBefore(from)||to.isAfter(from.plusYears(2)))throw new IllegalArgumentException("Invalid sync period"); } }
 record Event(String externalKey,String title,String description,LocalDate startDate,LocalDate endDate,LocalTime startTime,LocalTime endTime,boolean allDay,String category,String sourceUrl) {
  public Event { if(externalKey==null||externalKey.isBlank()||title==null||title.isBlank()||title.length()>500||startDate==null||endDate==null||endDate.isBefore(startDate)||endDate.isAfter(startDate.plusYears(1)))throw new IllegalArgumentException("Invalid official event"); }
 }
 record SourceMetadata(String providerId,String universityKey,String providerType,URI sourceUrl,URI fetchUrl,URI robotsUrl,Instant verifiedAt,String limitations) {}
 boolean supports(University university);
 List<Event> fetchEvents(University university,Period period) throws Exception;
 boolean validateSource() throws Exception;
 SourceMetadata getSourceMetadata();
}
