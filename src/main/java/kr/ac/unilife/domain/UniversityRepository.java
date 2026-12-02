package kr.ac.unilife.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.*;

public interface UniversityRepository extends JpaRepository<University,Long> {
    Optional<University> findByCatalogKey(String catalogKey);
    @Query("select u from University u where (:region is null or u.region = :region) and (:schoolType is null or u.schoolType = :schoolType) and (lower(u.name) like :term escape '!' or lower(u.campusName) like :term escape '!' or lower(u.region) like :term escape '!') order by u.name,u.campusName,u.id")
    List<University> search(@Param("term") String term,@Param("region") String region,@Param("schoolType") String schoolType,Pageable pageable);
    default List<University> search(String term,Pageable pageable) { return search(term,null,null,pageable); }
}
