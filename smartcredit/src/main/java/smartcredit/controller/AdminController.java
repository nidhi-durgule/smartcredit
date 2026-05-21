package smartcredit.controller;

import smartcredit.model.LoanApplication;
import smartcredit.model.LoanDecision;
import smartcredit.repository.LoanApplicationRepository;
import smartcredit.repository.LoanDecisionRepository;
import smartcredit.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@CrossOrigin(origins = "*")
public class AdminController {
    @Autowired
    private LoanApplicationRepository loanApplicationRepository;
    @Autowired
    private LoanDecisionRepository loanDecisionRepository;
    @Autowired
    private UserRepository userRepository;

    @GetMapping("/applications")
    public ResponseEntity<List<LoanApplication>> getAllApplications() {
        return ResponseEntity.ok(loanApplicationRepository.findAll());
    }

    @GetMapping("/decisions")
    public ResponseEntity<List<LoanDecision>> getAllDecisions() {
        return ResponseEntity.ok(loanDecisionRepository.findAll());
    }

    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> getStats() {
        Map<String, Object> stats = new HashMap<>();
        List<LoanDecision> decisions = loanDecisionRepository.findAll();
        long approved = decisions.stream().filter(d -> "APPROVED".equals(d.getDecision())).count();
        long rejected = decisions.stream().filter(d -> "REJECTED".equals(d.getDecision())).count();
        long review = decisions.stream().filter(d -> "UNDER REVIEW".equals(d.getDecision())).count();
        long fraud = decisions.stream().filter(d -> Boolean.TRUE.equals(d.getFraudFlag())).count();
        stats.put("totalUsers", userRepository.count());
        stats.put("totalApplications", loanApplicationRepository.count());
        stats.put("approved", approved);
        stats.put("rejected", rejected);
        stats.put("underReview", review);
        stats.put("fraudCount", fraud);
        return ResponseEntity.ok(stats);
    }

    @PostMapping("/decide/{applicationId}")
    public ResponseEntity<?> manualDecide(@PathVariable Long applicationId, @RequestParam String decision) {
        return loanDecisionRepository.findByApplicationId(applicationId)
                .map(d -> {
                    d.setDecision(decision);
                    d.setReason("Manual decision by admin: " + decision);
                    if (decision.equals("APPROVED")) {
                        d.setDisbursementStatus("PROCESSING");
                        if (d.getLoanAccountNumber() == null) {
                            d.setLoanAccountNumber("SC" + String.format("%04d", applicationId) + "ADM" + applicationId);
                        }
                    } else if (decision.equals("REJECTED")) {
                        d.setDisbursementStatus("CANCELLED");
                    }
                    loanDecisionRepository.save(d);
                    return ResponseEntity.ok(Map.of("message", "Decision updated", "decision", decision));
                })
                .orElse(ResponseEntity.notFound().build());
    }
}