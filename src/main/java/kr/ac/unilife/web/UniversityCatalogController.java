package kr.ac.unilife.web;

import kr.ac.unilife.service.UniversityCatalogService;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
public class UniversityCatalogController {
    private final UniversityCatalogService catalog;
    public UniversityCatalogController(UniversityCatalogService catalog) { this.catalog=catalog; }
    @GetMapping("/api/universities")
    List<UniversityResult> search(@RequestParam(defaultValue="") String q,@RequestParam(defaultValue="") String region,@RequestParam(defaultValue="") String schoolType) {
        return catalog.search(q,region,schoolType).stream().map(u -> new UniversityResult(u.getId(),u.getName(),u.getCampusName(),u.getRegion(),u.getCalendarSupportStatus(),u.getSchoolType())).toList();
    }
    record UniversityResult(Long id,String name,String campusName,String region,String calendarSupportStatus,String schoolType) {}
}
