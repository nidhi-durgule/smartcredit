package smartcredit.repository;

import smartcredit.model.LoanDecision;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface LoanDecisionRepository extends JpaRepository<LoanDecision, Long> {
    Optional<LoanDecision> findByApplicationId(Long applicationId);
    List<LoanDecision> findByApplicationUserId(Long userId);
}