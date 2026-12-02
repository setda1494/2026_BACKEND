package kr.ac.unilife.domain;
import org.springframework.data.jpa.repository.JpaRepository;
public interface ReceiptRepository extends JpaRepository<NotificationReceipt,Long> {
    java.util.List<NotificationReceipt> findByUserId(Long userId);
    boolean existsByUserIdAndEventKey(Long userId,String eventKey);
}
