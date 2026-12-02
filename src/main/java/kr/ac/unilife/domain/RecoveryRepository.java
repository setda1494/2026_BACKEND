package kr.ac.unilife.domain;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
public interface RecoveryRepository extends JpaRepository<AccountRecovery,Long> {
    Optional<AccountRecovery> findByUserId(Long userId);
    Optional<AccountRecovery> findByRecoveryCodeHash(String hash);
    Optional<AccountRecovery> findByResetTokenHash(String hash);
}
