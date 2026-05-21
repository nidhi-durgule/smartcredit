package smartcredit.service;

import smartcredit.model.*;
import smartcredit.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.time.LocalDate;
import java.util.*;

@Service
public class LoanService {
    @Autowired private LoanApplicationRepository loanApplicationRepository;
    @Autowired private LoanDecisionRepository loanDecisionRepository;
    @Autowired private EmiScheduleRepository emiScheduleRepository;

    public LoanDecision applyForLoan(LoanApplication application) {
        loanApplicationRepository.save(application);
        double monthlyIncome = application.getAnnualIncome() / 12;
        double emiRate = 0.01;
        double emi = application.getLoanAmount() * emiRate;
        double dti = (application.getMonthlyDebt() + emi) / monthlyIncome * 100;
        double lti = application.getLoanAmount() / application.getAnnualIncome();

        // WEIGHTED CREDIT SCORE (rule-based, inspired by real systems)
        int creditScore = calculateWeightedCreditScore(application, dti, lti);
        application.setCreditScore(creditScore);
        loanApplicationRepository.save(application);

        boolean isSuspicious = detectFraud(application, dti, monthlyIncome);
        double riskScore = computeRiskScore(creditScore, dti, lti, application.getEmploymentStatus(), isSuspicious);
        String riskCategory = riskScore >= 70 ? "LOW RISK" : riskScore >= 40 ? "MEDIUM RISK" : "HIGH RISK";
        double creditLimit = calculateCreditLimit(application.getAnnualIncome(), dti, riskScore);

        List<LoanApplication> pastLoans = loanApplicationRepository.findByUserId(application.getUser().getId());
        String badge = calculateBadge(pastLoans, riskScore, creditScore);

        List<String> rejectionReasons = new ArrayList<>();
        List<String> improvementTips = new ArrayList<>();
        List<String> explanations = new ArrayList<>();

        if (dti > 50) {
            rejectionReasons.add("DTI ratio of " + String.format("%.1f", dti) + "% exceeds maximum 50%");
            improvementTips.add("Reduce monthly debts to bring DTI below 40%");
            explanations.add("High DTI (" + String.format("%.1f", dti) + "%)");
        }
        if (creditScore < 550) {
            rejectionReasons.add("AI credit score of " + creditScore + " below minimum threshold of 550");
            improvementTips.add("Clear existing debts and maintain steady employment");
            explanations.add("Low AI credit score (" + creditScore + ")");
        }
        if (lti > 6) {
            rejectionReasons.add("Loan is " + String.format("%.1f", lti) + "x your annual income (max 6x)");
            improvementTips.add("Apply for ₹" + String.format("%.0f", application.getAnnualIncome() * 4) + " for better chances");
            explanations.add("LTI ratio " + String.format("%.1f", lti) + "x too high");
        }
        if (application.getEmploymentStatus().equalsIgnoreCase("unemployed")) {
            rejectionReasons.add("Unemployed — stable income required");
            improvementTips.add("Secure employment for 6 months before reapplying");
            explanations.add("No stable income");
        }
        if (isSuspicious) {
            rejectionReasons.add("Suspicious financial patterns detected");
            improvementTips.add("Visit branch with supporting documents");
        }

        String recommendation = "";
        if (riskScore < 70 && riskScore >= 30) {
            double rec = application.getAnnualIncome() * 3;
            if (rec < application.getLoanAmount())
                recommendation = "Try ₹" + String.format("%.0f", rec) + " instead for better approval chances";
        }

        String decision; String reason;
        if (riskScore >= 70) { decision = "APPROVED"; reason = "Strong financial profile — good income stability, low debt ratio, healthy credit score"; }
        else if (riskScore >= 40) { decision = "UNDER REVIEW"; reason = "Moderate risk: " + (explanations.isEmpty() ? "borderline profile" : String.join("; ", explanations)); }
        else { decision = "REJECTED"; reason = rejectionReasons.isEmpty() ? "High risk profile" : String.join(" | ", rejectionReasons); }

        String tips = improvementTips.isEmpty() ? "Maintain your excellent financial profile" : String.join(" | ", improvementTips);
        String accountNumber = null; String disbursementStatus = "PENDING";
        if (decision.equals("APPROVED")) {
            accountNumber = "SC" + String.format("%04d", application.getUser().getId()) + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
            disbursementStatus = "PROCESSING";
        }

        LoanDecision d = new LoanDecision();
        d.setApplication(application); d.setRiskScore(riskScore); d.setDtiRatio(dti);
        d.setLtiRatio(lti); d.setEmi(emi); d.setDecision(decision); d.setReason(reason);
        d.setImprovementTips(tips); d.setRiskCategory(riskCategory); d.setRecommendation(recommendation);
        d.setFraudFlag(isSuspicious); d.setCreditScore(creditScore); d.setLoanAccountNumber(accountNumber);
        d.setDisbursementStatus(disbursementStatus); d.setCreditLimit(creditLimit); d.setBadge(badge);
        LoanDecision saved = loanDecisionRepository.save(d);

        // Generate EMI schedule if approved
        if (decision.equals("APPROVED")) {
            generateEmiSchedule(saved, application.getLoanAmount(), emi, application.getUser().getId());
        }
        return saved;
    }

    private void generateEmiSchedule(LoanDecision decision, double loanAmount, double monthlyEmi, Long userId) {
        double r = 10.0 / 12 / 100;
        double balance = loanAmount;
        LocalDate startDate = LocalDate.now().plusMonths(1).withDayOfMonth(1);

        for (int month = 1; month <= 12; month++) {
            double interest = balance * r;
            double principal = monthlyEmi - interest;
            balance = Math.max(0, balance - principal);

            EmiSchedule emi = new EmiSchedule();
            emi.setLoanDecisionId(decision.getId());
            emi.setUserId(userId);
            emi.setMonthNumber(month);
            emi.setDueDate(startDate.plusMonths(month - 1));
            emi.setEmiAmount(Math.round(monthlyEmi * 100.0) / 100.0);
            emi.setPrincipal(Math.round(principal * 100.0) / 100.0);
            emi.setInterestAmount(Math.round(interest * 100.0) / 100.0);
            emi.setRemainingBalance(Math.round(balance * 100.0) / 100.0);
            emi.setStatus(month <= 0 ? "PAID" : "PENDING");
            emiScheduleRepository.save(emi);
        }
    }

    // WEIGHTED CREDIT SCORE — rule-based, inspired by real credit bureaus
    private int calculateWeightedCreditScore(LoanApplication app, double dti, double lti) {
        double score = 0;

        // Income weight: 40%
        double incomeScore;
        if (app.getAnnualIncome() >= 1500000) incomeScore = 100;
        else if (app.getAnnualIncome() >= 1000000) incomeScore = 85;
        else if (app.getAnnualIncome() >= 600000) incomeScore = 70;
        else if (app.getAnnualIncome() >= 300000) incomeScore = 50;
        else if (app.getAnnualIncome() >= 150000) incomeScore = 30;
        else incomeScore = 10;
        score += incomeScore * 0.40;

        // Debt ratio weight: 30%
        double debtScore;
        if (dti < 10) debtScore = 100;
        else if (dti < 20) debtScore = 90;
        else if (dti < 30) debtScore = 75;
        else if (dti < 40) debtScore = 55;
        else if (dti < 50) debtScore = 30;
        else debtScore = 5;
        score += debtScore * 0.30;

        // Employment weight: 20%
        double empScore;
        String emp = app.getEmploymentStatus().toLowerCase();
        if (emp.equals("employed")) empScore = 100;
        else if (emp.equals("self-employed")) empScore = 75;
        else if (emp.equals("part-time")) empScore = 40;
        else empScore = 0;
        score += empScore * 0.20;

        // Loan amount weight: 10%
        double loanScore;
        if (lti < 1) loanScore = 100;
        else if (lti < 2) loanScore = 85;
        else if (lti < 3) loanScore = 70;
        else if (lti < 4) loanScore = 50;
        else if (lti < 6) loanScore = 25;
        else loanScore = 5;
        score += loanScore * 0.10;

        // Map 0-100 to 300-900
        return (int) Math.round(300 + (score / 100.0) * 600);
    }

    private double calculateCreditLimit(double annualIncome, double dti, double riskScore) {
        double base = annualIncome * 0.5;
        double dtiM = dti < 20 ? 1.0 : dti < 35 ? 0.75 : dti < 50 ? 0.5 : 0.25;
        double riskM = riskScore >= 70 ? 1.0 : riskScore >= 50 ? 0.7 : 0.4;
        return Math.round(base * dtiM * riskM / 1000) * 1000;
    }

    private String calculateBadge(List<LoanApplication> pastLoans, double riskScore, int creditScore) {
        int count = pastLoans.size();
        if (riskScore >= 80 && creditScore >= 800) return "PLATINUM";
        if (riskScore >= 70 && creditScore >= 700) return "GOLD";
        if (riskScore >= 55 && count >= 2) return "SILVER";
        if (count >= 1) return "BRONZE";
        return "NEW_MEMBER";
    }

    private double computeRiskScore(int creditScore, double dti, double lti, String employment, boolean fraud) {
        double rs = 0;
        if (creditScore >= 750) rs += 40; else if (creditScore >= 650) rs += 25;
        else if (creditScore >= 550) rs += 15; else rs += 5;
        if (dti < 20) rs += 35; else if (dti < 35) rs += 25; else if (dti < 50) rs += 15;
        if (lti < 2) rs += 20; else if (lti < 4) rs += 12; else if (lti < 6) rs += 5;
        if (employment.equalsIgnoreCase("employed")) rs += 5;
        else if (employment.equalsIgnoreCase("self-employed")) rs += 3;
        if (fraud) rs -= 20;
        return rs;
    }

    private boolean detectFraud(LoanApplication app, double dti, double monthlyIncome) {
        if (app.getMonthlyDebt() > monthlyIncome * 0.9) return true;
        if (app.getLoanAmount() > app.getAnnualIncome() * 20) return true;
        if (app.getAnnualIncome() < 10000 && app.getLoanAmount() > 0) return true;
        return false;
    }

    public Map<String, Object> simulateLoan(Map<String, Object> input) {
        double loanAmount = Double.parseDouble(input.get("loanAmount").toString());
        double annualIncome = Double.parseDouble(input.get("annualIncome").toString());
        double monthlyDebt = Double.parseDouble(input.get("monthlyDebt").toString());
        String employment = input.get("employmentStatus").toString();
        String purpose = input.getOrDefault("loanPurpose", "personal").toString();
        double monthlyIncome = annualIncome / 12;
        double emi = loanAmount * 0.01;
        double dti = (monthlyDebt + emi) / monthlyIncome * 100;
        double lti = loanAmount / annualIncome;
        LoanApplication temp = new LoanApplication();
        temp.setAnnualIncome(annualIncome); temp.setMonthlyDebt(monthlyDebt);
        temp.setLoanAmount(loanAmount); temp.setEmploymentStatus(employment);
        temp.setLoanPurpose(purpose); temp.setCreditScore(0);
        int creditScore = calculateWeightedCreditScore(temp, dti, lti);
        boolean fraud = detectFraud(temp, dti, monthlyIncome);
        double riskScore = computeRiskScore(creditScore, dti, lti, employment, fraud);
        String decision = riskScore >= 70 ? "APPROVED" : riskScore >= 40 ? "UNDER REVIEW" : "REJECTED";
        String riskCategory = riskScore >= 70 ? "LOW RISK" : riskScore >= 40 ? "MEDIUM RISK" : "HIGH RISK";
        double creditLimit = calculateCreditLimit(annualIncome, dti, riskScore);
        String recommendation = "";
        if (riskScore < 70) { double rec = annualIncome * 3; if (rec < loanAmount) recommendation = "Try ₹" + String.format("%.0f", rec) + " for better approval chances"; }
        double r10=(10.0/12)/100, r12=(12.0/12)/100, r15=(15.0/12)/100;
        double emi5yr=loanAmount*r10*Math.pow(1+r10,60)/(Math.pow(1+r10,60)-1);
        double emi3yr=loanAmount*r12*Math.pow(1+r12,36)/(Math.pow(1+r12,36)-1);
        double emi7yr=loanAmount*r15*Math.pow(1+r15,84)/(Math.pow(1+r15,84)-1);
        Map<String,Object> result=new HashMap<>();
        result.put("riskScore",Math.round(riskScore)); result.put("decision",decision);
        result.put("dtiRatio",Math.round(dti*10.0)/10.0); result.put("emi",Math.round(emi));
        result.put("ltiRatio",Math.round(lti*100.0)/100.0); result.put("creditScore",creditScore);
        result.put("riskCategory",riskCategory); result.put("fraudFlag",fraud);
        result.put("recommendation",recommendation); result.put("creditLimit",creditLimit);
        result.put("emiPlan3yr",Math.round(emi3yr)); result.put("emiPlan5yr",Math.round(emi5yr));
        result.put("emiPlan7yr",Math.round(emi7yr));
        return result;
    }

    public List<LoanApplication> getUserLoans(Long userId) { return loanApplicationRepository.findByUserId(userId); }
    public List<LoanDecision> getUserDecisions(Long userId) { return loanDecisionRepository.findByApplicationUserId(userId); }
    public List<EmiSchedule> getUserEmiSchedule(Long userId) { return emiScheduleRepository.findByUserIdOrderByMonthNumber(userId); }

    public EmiSchedule markEmiPaid(Long emiId) {
        return emiScheduleRepository.findById(emiId).map(emi -> {
            emi.setStatus("PAID");
            emi.setPaidDate(LocalDate.now());
            // Check late fee
            if (LocalDate.now().isAfter(emi.getDueDate())) {
                double lateFee = emi.getEmiAmount() * 0.02; // 2% late fee
                emi.setLateFee(lateFee);
            }
            return emiScheduleRepository.save(emi);
        }).orElse(null);
    }
}