package smartcredit.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "loan_decisions")
public class LoanDecision {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @OneToOne @JoinColumn(name = "application_id") private LoanApplication application;
    private Double riskScore;
    private Double dtiRatio;
    private Double ltiRatio;
    private Double emi;
    private String decision;
    private String riskCategory;
    private Boolean fraudFlag = false;
    private Integer creditScore;
    private String loanAccountNumber;
    private String disbursementStatus = "PENDING";
    private Double creditLimit;
    private String badge;
    private LocalDateTime decidedAt = LocalDateTime.now();
    @Column(columnDefinition = "TEXT") private String reason;
    @Column(columnDefinition = "TEXT") private String improvementTips;
    @Column(columnDefinition = "TEXT") private String recommendation;

    public Long getId(){return id;} public void setId(Long id){this.id=id;}
    public LoanApplication getApplication(){return application;} public void setApplication(LoanApplication a){this.application=a;}
    public Double getRiskScore(){return riskScore;} public void setRiskScore(Double r){this.riskScore=r;}
    public Double getDtiRatio(){return dtiRatio;} public void setDtiRatio(Double d){this.dtiRatio=d;}
    public Double getLtiRatio(){return ltiRatio;} public void setLtiRatio(Double l){this.ltiRatio=l;}
    public Double getEmi(){return emi;} public void setEmi(Double e){this.emi=e;}
    public String getDecision(){return decision;} public void setDecision(String d){this.decision=d;}
    public String getReason(){return reason;} public void setReason(String r){this.reason=r;}
    public String getImprovementTips(){return improvementTips;} public void setImprovementTips(String t){this.improvementTips=t;}
    public String getRiskCategory(){return riskCategory;} public void setRiskCategory(String r){this.riskCategory=r;}
    public Boolean getFraudFlag(){return fraudFlag;} public void setFraudFlag(Boolean f){this.fraudFlag=f;}
    public Integer getCreditScore(){return creditScore;} public void setCreditScore(Integer c){this.creditScore=c;}
    public String getRecommendation(){return recommendation;} public void setRecommendation(String r){this.recommendation=r;}
    public String getLoanAccountNumber(){return loanAccountNumber;} public void setLoanAccountNumber(String l){this.loanAccountNumber=l;}
    public String getDisbursementStatus(){return disbursementStatus;} public void setDisbursementStatus(String d){this.disbursementStatus=d;}
    public Double getCreditLimit(){return creditLimit;} public void setCreditLimit(Double c){this.creditLimit=c;}
    public String getBadge(){return badge;} public void setBadge(String b){this.badge=b;}
    public LocalDateTime getDecidedAt(){return decidedAt;} public void setDecidedAt(LocalDateTime d){this.decidedAt=d;}
}