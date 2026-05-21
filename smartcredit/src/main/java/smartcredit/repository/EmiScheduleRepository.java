package smartcredit.repository;

import smartcredit.model.EmiSchedule;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface EmiScheduleRepository extends JpaRepository<EmiSchedule, Long> {
    List<EmiSchedule> findByUserIdOrderByMonthNumber(Long userId);
    List<EmiSchedule> findByLoanDecisionId(Long loanDecisionId);
}