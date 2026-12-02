package kr.ac.unilife.domain;
import org.springframework.data.jpa.repository.JpaRepository;
public interface UserRepository extends JpaRepository<AppUser, Long> {
    @org.springframework.data.jpa.repository.EntityGraph(attributePaths="university")
    java.util.Optional<AppUser> findByEmail(String email);
    boolean existsByEmail(String email);
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select u from AppUser u where u.id = :id")
    java.util.Optional<AppUser> lockById(@org.springframework.data.repository.query.Param("id") Long id);
}
