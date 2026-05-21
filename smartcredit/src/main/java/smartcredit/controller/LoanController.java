package smartcredit.controller;

import smartcredit.model.*;
import smartcredit.service.LoanService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/loans")
@CrossOrigin(origins = "*")
public class LoanController {
    @Autowired private LoanService loanService;

    @PostMapping("/apply/{userId}")
    public ResponseEntity<LoanDecision> apply(@PathVariable Long userId, @RequestBody LoanApplication application) {
        User user = new User(); user.setId(userId); application.setUser(user);
        return ResponseEntity.ok(loanService.applyForLoan(application));
    }

    @GetMapping("/history/{userId}")
    public ResponseEntity<List<LoanApplication>> history(@PathVariable Long userId) {
        return ResponseEntity.ok(loanService.getUserLoans(userId));
    }

    @GetMapping("/decisions/{userId}")
    public ResponseEntity<List<LoanDecision>> decisions(@PathVariable Long userId) {
        return ResponseEntity.ok(loanService.getUserDecisions(userId));
    }

    @PostMapping("/simulate")
    public ResponseEntity<Map<String, Object>> simulate(@RequestBody Map<String, Object> input) {
        return ResponseEntity.ok(loanService.simulateLoan(input));
    }

    @GetMapping("/emi/{userId}")
    public ResponseEntity<List<EmiSchedule>> getEmiSchedule(@PathVariable Long userId) {
        return ResponseEntity.ok(loanService.getUserEmiSchedule(userId));
    }

    @PostMapping("/emi/pay/{emiId}")
    public ResponseEntity<EmiSchedule> markPaid(@PathVariable Long emiId) {
        EmiSchedule result = loanService.markEmiPaid(emiId);
        return result != null ? ResponseEntity.ok(result) : ResponseEntity.notFound().build();
    }
}