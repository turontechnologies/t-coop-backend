package com.turontechnologies.tcoop.cooperative;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "cooperatives")
public class Cooperative {

  @Id private String id;

  private String name;

  @Column(name = "admin_name")
  private String adminName;

  @Column(name = "contact_email")
  private String contactEmail;

  @Column(name = "contact_phone")
  private String contactPhone;

  private String address;
  private String country;
  private String state;
  private String city;
  private String status;
  private String currency;

  @Column(name = "subscription_fee")
  private BigDecimal subscriptionFee;

  @Column(name = "withdrawal_fee_amount")
  private BigDecimal withdrawalFeeAmount;

  /** Fixed or Percentage — decides how {@link #withdrawalFeeAmount} is applied, same shape as
   * PlatformSettings' savings/loans charge type. */
  @Column(name = "withdrawal_fee_type")
  private String withdrawalFeeType;

  /** This co-op's own cut of every savings deposit — combined with PlatformSettings'
   * savingsChargeAmount at deposit time, same "co-op rate + platform rate" mechanics as
   * {@link #withdrawalFeeAmount}. */
  @Column(name = "savings_charge_amount")
  private BigDecimal savingsChargeAmount;

  @Column(name = "savings_charge_type")
  private String savingsChargeType;

  /** Same idea as {@link #savingsChargeAmount}, deducted from a loan's disbursement instead. */
  @Column(name = "loans_charge_amount")
  private BigDecimal loansChargeAmount;

  @Column(name = "loans_charge_type")
  private String loansChargeType;

  @Column(name = "subscription_cycle")
  private String subscriptionCycle;

  @Column(name = "subscription_expires_at")
  private LocalDate subscriptionExpiresAt;

  /** The co-op's own receiving account — distinct from its admin's personal payout account
   * (Member.bankCode/accountNumber/accountName), which is a different, unrelated field. */
  @Column(name = "bank_code")
  private String bankCode;

  @Column(name = "account_number")
  private String accountNumber;

  @Column(name = "account_name")
  private String accountName;

  /** The co-op's own branding — shown on its admin/members' dashboard sidebar. Null until the
   * admin uploads one via Settings -> Co-operative. */
  @Column(name = "logo_url")
  private String logoUrl;

  /** How this co-op's own admin generates the next member id (Members Directory "Add Member") —
   * defaults match the platform-wide co-op id format's own defaults, but each co-op can set its
   * own via Settings -> Co-operative -> Member ID Format, independent of every other co-op's. */
  @Column(name = "member_id_prefix")
  private String memberIdPrefix;

  @Column(name = "member_id_padding")
  private int memberIdPadding;

  /** NUMERIC (0-9), ALPHA (A-Z), or ALPHANUMERIC (0-9 then A-Z) — see
   * CooperativeController.nextGeneratedId for how this drives the base-N suffix encoding. */
  @Column(name = "member_id_type")
  private String memberIdType;

  /** Every new member needs at least this many guarantors (see CooperativeController.addMember —
   * also enforces that at least one of them is an existing member of this same co-op). Each
   * co-op's own admin sets this via Settings -> Co-operative -> Membership Rules. */
  /** When on, adding a member requires their guarantor (CooperativeController.addMember). */
  @Column(name = "require_member_guarantors")
  private boolean requireMemberGuarantors;

  @Column(name = "min_guarantors")
  private int minGuarantors;

  /** Where new-member guarantors may come from (V52): Any, CoopOnly or Mix. */
  @Column(name = "member_guarantor_source")
  private String memberGuarantorSource = "Any";

  /** With Mix: at least this many guarantors must be members of the co-op. */
  @Column(name = "member_guarantors_from_coop")
  private int memberGuarantorsFromCoop;

  /** With Mix: at least this many guarantors must be from outside the co-op. */
  @Column(name = "member_guarantors_from_outside")
  private int memberGuarantorsFromOutside;

  // Loan rules (V48), set by the co-op's admin in Settings -> Loans.
  @Column(name = "loan_min_amount")
  private BigDecimal loanMinAmount = BigDecimal.ZERO;

  /** A "Times two" loan can be up to this many times the member's savings. */
  @Column(name = "loan_savings_multiplier")
  private BigDecimal loanSavingsMultiplier = BigDecimal.valueOf(2);

  /** A "Within" loan can be up to this percentage of the member's savings. */
  @Column(name = "loan_within_percent")
  private BigDecimal loanWithinPercent = BigDecimal.valueOf(100);

  @Column(name = "loan_min_membership_months")
  private int loanMinMembershipMonths;

  @Column(name = "loan_min_savings")
  private BigDecimal loanMinSavings = BigDecimal.ZERO;

  /** Off: a member with a loan running or in progress cannot apply for another. */
  @Column(name = "loan_allow_concurrent")
  private boolean loanAllowConcurrent = true;

  @Column(name = "loan_min_guarantors")
  private int loanMinGuarantors = 2;

  /** "SavingsPercent", "InterestShare" or "None" (see DividendCalculator). */
  @Column(name = "dividend_method")
  private String dividendMethod = "SavingsPercent";

  @Column(name = "dividend_rate")
  private BigDecimal dividendRate = BigDecimal.valueOf(2);

  @Column(name = "dividend_frequency")
  private String dividendFrequency = "Annually";

  /** Paid online before the loan form opens (V49); 0 means no fee. */
  @Column(name = "loan_application_fee")
  private BigDecimal loanApplicationFee = BigDecimal.ZERO;

  /** "General" (one fee for every loan) or "PerType" (each loan type's own fee) — V50. */
  @Column(name = "loan_fee_mode")
  private String loanFeeMode = "General";

  // The platform's own cut from this co-op (V55), set by the super admin per co-op. Charged on
  // top of the co-op's own charges above.
  @Column(name = "platform_savings_charge_type")
  private String platformSavingsChargeType = "Percentage";

  @Column(name = "platform_savings_charge_amount")
  private BigDecimal platformSavingsChargeAmount = BigDecimal.ZERO;

  @Column(name = "platform_loans_charge_type")
  private String platformLoansChargeType = "Percentage";

  @Column(name = "platform_loans_charge_amount")
  private BigDecimal platformLoansChargeAmount = BigDecimal.ZERO;

  @Column(name = "platform_withdrawal_fee_type")
  private String platformWithdrawalFeeType = "Percentage";

  @Column(name = "platform_withdrawal_fee_amount")
  private BigDecimal platformWithdrawalFeeAmount = BigDecimal.ZERO;

  /**
   * The platform's share of every loan application fee this co-op collects (V56): a fixed amount
   * (capped at the fee itself) or a percentage of it.
   */
  @Column(name = "platform_loan_fee_type")
  private String platformLoanFeeType = "Percentage";

  @Column(name = "platform_loan_fee_amount")
  private BigDecimal platformLoanFeeAmount = BigDecimal.ZERO;

  /** Days this co-op keeps working after its subscription expires (V56), set by the super admin. */
  @Column(name = "subscription_grace_days")
  private int subscriptionGraceDays;

  public int getSubscriptionGraceDays() {
    return subscriptionGraceDays;
  }

  public void setSubscriptionGraceDays(int subscriptionGraceDays) {
    this.subscriptionGraceDays = Math.max(subscriptionGraceDays, 0);
  }

  public String getPlatformSavingsChargeType() {
    return platformSavingsChargeType;
  }

  public BigDecimal getPlatformSavingsChargeAmount() {
    return platformSavingsChargeAmount;
  }

  public String getPlatformLoansChargeType() {
    return platformLoansChargeType;
  }

  public BigDecimal getPlatformLoansChargeAmount() {
    return platformLoansChargeAmount;
  }

  public String getPlatformWithdrawalFeeType() {
    return platformWithdrawalFeeType;
  }

  public BigDecimal getPlatformWithdrawalFeeAmount() {
    return platformWithdrawalFeeAmount;
  }

  public String getPlatformLoanFeeType() {
    return platformLoanFeeType;
  }

  public BigDecimal getPlatformLoanFeeAmount() {
    return platformLoanFeeAmount;
  }

  public void setPlatformFees(
      String savingsChargeType,
      BigDecimal savingsChargeAmount,
      String loansChargeType,
      BigDecimal loansChargeAmount,
      String withdrawalFeeType,
      BigDecimal withdrawalFeeAmount,
      String loanFeeType,
      BigDecimal loanFeeAmount) {
    this.platformSavingsChargeType = savingsChargeType;
    this.platformSavingsChargeAmount = savingsChargeAmount;
    this.platformLoansChargeType = loansChargeType;
    this.platformLoansChargeAmount = loansChargeAmount;
    this.platformWithdrawalFeeType = withdrawalFeeType;
    this.platformWithdrawalFeeAmount = withdrawalFeeAmount;
    this.platformLoanFeeType = loanFeeType;
    this.platformLoanFeeAmount = loanFeeAmount;
  }

  /** The co-op's own short name for finding it, e.g. "unity" (V65). Lower case, unique. */
  @Column(name = "short_code")
  private String shortCode;

  /** "#rrggbb", or null for the T-Coop green (V65). */
  @Column(name = "brand_color")
  private String brandColor;

  public String getShortCode() {
    return shortCode;
  }

  public String getBrandColor() {
    return brandColor;
  }

  public void setIdentity(String shortCode, String brandColor) {
    this.shortCode = shortCode;
    this.brandColor = brandColor;
  }

  /** What this co-op calls the alternative ID (V51); null = "Alternative ID". */
  @Column(name = "alternative_id_label")
  private String alternativeIdLabel;

  public String getAlternativeIdLabel() {
    return alternativeIdLabel == null || alternativeIdLabel.isBlank() ? "Alternative ID" : alternativeIdLabel;
  }

  public void setAlternativeIdLabel(String alternativeIdLabel) {
    this.alternativeIdLabel =
        alternativeIdLabel == null || alternativeIdLabel.isBlank() ? null : alternativeIdLabel.trim();
  }

  public String getLoanFeeMode() {
    return loanFeeMode == null ? "General" : loanFeeMode;
  }

  public void setLoanFeeMode(String loanFeeMode) {
    this.loanFeeMode = loanFeeMode;
  }

  public boolean isLoanFeePerType() {
    return "PerType".equals(getLoanFeeMode());
  }

  public BigDecimal getLoanApplicationFee() {
    return loanApplicationFee == null ? BigDecimal.ZERO : loanApplicationFee;
  }

  public void setLoanApplicationFee(BigDecimal loanApplicationFee) {
    this.loanApplicationFee = loanApplicationFee;
  }

  protected Cooperative() {
    // JPA
  }

  /** Creates a new co-operative — id/status/subscriptionFee follow the platform's onboarding
   * defaults (see CooperativeController); currency is the super admin's choice at creation time
   * (the co-op's own admin can change it later from their own Settings). */
  public Cooperative(
      String id,
      String name,
      String adminName,
      String contactEmail,
      String contactPhone,
      String address,
      String country,
      String state,
      String city,
      String currency) {
    this.id = id;
    this.name = name;
    this.adminName = adminName;
    this.contactEmail = contactEmail;
    this.contactPhone = contactPhone;
    this.address = address;
    this.country = country;
    this.state = state;
    this.city = city;
    this.status = "Active";
    this.currency = currency;
    this.subscriptionFee = new BigDecimal("150000");
    this.withdrawalFeeAmount = BigDecimal.ZERO;
    this.withdrawalFeeType = "Percentage";
    this.savingsChargeAmount = BigDecimal.ZERO;
    this.savingsChargeType = "Percentage";
    this.loansChargeAmount = BigDecimal.ZERO;
    this.loansChargeType = "Percentage";
    this.memberIdPrefix = "MB";
    this.memberIdPadding = 4;
    this.memberIdType = "NUMERIC";
    this.minGuarantors = 2;
  }

  public String getId() {
    return id;
  }

  public String getName() {
    return name;
  }

  public String getAdminName() {
    return adminName;
  }

  public String getContactEmail() {
    return contactEmail;
  }

  public String getContactPhone() {
    return contactPhone;
  }

  public String getAddress() {
    return address;
  }

  public String getCountry() {
    return country;
  }

  public String getState() {
    return state;
  }

  public String getCity() {
    return city;
  }

  public String getStatus() {
    return status;
  }

  public String getCurrency() {
    return currency;
  }

  public BigDecimal getSubscriptionFee() {
    return subscriptionFee;
  }

  public BigDecimal getWithdrawalFeeAmount() {
    return withdrawalFeeAmount;
  }

  public String getWithdrawalFeeType() {
    return withdrawalFeeType;
  }

  public BigDecimal getSavingsChargeAmount() {
    return savingsChargeAmount;
  }

  public String getSavingsChargeType() {
    return savingsChargeType;
  }

  public BigDecimal getLoansChargeAmount() {
    return loansChargeAmount;
  }

  public String getLoansChargeType() {
    return loansChargeType;
  }

  public String getSubscriptionCycle() {
    return subscriptionCycle;
  }

  public LocalDate getSubscriptionExpiresAt() {
    return subscriptionExpiresAt;
  }

  public String getBankCode() {
    return bankCode;
  }

  public String getAccountNumber() {
    return accountNumber;
  }

  public String getAccountName() {
    return accountName;
  }

  public String getLogoUrl() {
    return logoUrl;
  }

  public void setLogoUrl(String logoUrl) {
    this.logoUrl = logoUrl;
  }

  /**
   * True while the subscription period itself is running — null (never subscribed) and a past
   * date (lapsed) are treated identically. Whether the co-op may still act also depends on the
   * co-op's grace period: see {@link #canOperate()}.
   */
  public boolean hasActiveSubscription() {
    return subscriptionExpiresAt != null && !subscriptionExpiresAt.isBefore(LocalDate.now());
  }

  /** True when the subscription has expired but is still within this co-op's grace days. */
  public boolean isInGracePeriod() {
    return subscriptionExpiresAt != null
        && subscriptionExpiresAt.isBefore(LocalDate.now())
        && !subscriptionExpiresAt.plusDays(Math.max(subscriptionGraceDays, 0)).isBefore(LocalDate.now());
  }

  /** Active, or expired but still within the grace period. See SubscriptionGateFilter. */
  public boolean canOperate() {
    return hasActiveSubscription() || isInGracePeriod();
  }

  /** The last day the co-op can still work; null if it has never subscribed. */
  public LocalDate graceEndsAt() {
    return subscriptionExpiresAt == null ? null : subscriptionExpiresAt.plusDays(Math.max(subscriptionGraceDays, 0));
  }

  /** Applied whenever a subscription payment is recorded — extends/starts the current period. */
  public void recordSubscriptionPayment(String cycle, LocalDate newExpiresAt) {
    this.subscriptionCycle = cycle;
    this.subscriptionExpiresAt = newExpiresAt;
  }

  /** Editable profile fields — never touches id/status/currency/subscriptionFee. */
  public void updateDetails(
      String name,
      String adminName,
      String contactEmail,
      String contactPhone,
      String address,
      String country,
      String state,
      String city) {
    this.name = name;
    this.adminName = adminName;
    this.contactEmail = contactEmail;
    this.contactPhone = contactPhone;
    this.address = address;
    this.country = country;
    this.state = state;
    this.city = city;
  }

  public void setStatus(String status) {
    this.status = status;
  }

  public void setCurrency(String currency) {
    this.currency = currency;
  }

  public void setWithdrawalFee(BigDecimal withdrawalFeeAmount, String withdrawalFeeType) {
    this.withdrawalFeeAmount = withdrawalFeeAmount;
    this.withdrawalFeeType = withdrawalFeeType;
  }

  public void setSavingsCharge(BigDecimal savingsChargeAmount, String savingsChargeType) {
    this.savingsChargeAmount = savingsChargeAmount;
    this.savingsChargeType = savingsChargeType;
  }

  public void setLoansCharge(BigDecimal loansChargeAmount, String loansChargeType) {
    this.loansChargeAmount = loansChargeAmount;
    this.loansChargeType = loansChargeType;
  }

  public void updateBankAccount(String bankCode, String accountNumber, String accountName) {
    this.bankCode = bankCode;
    this.accountNumber = accountNumber;
    this.accountName = accountName;
  }

  public String getMemberIdPrefix() {
    return memberIdPrefix;
  }

  public int getMemberIdPadding() {
    return memberIdPadding;
  }

  public String getMemberIdType() {
    return memberIdType;
  }

  public void updateMemberIdFormat(String memberIdPrefix, int memberIdPadding, String memberIdType) {
    this.memberIdPrefix = memberIdPrefix;
    this.memberIdPadding = memberIdPadding;
    this.memberIdType = memberIdType;
  }

  public boolean isRequireMemberGuarantors() {
    return requireMemberGuarantors;
  }

  public void setRequireMemberGuarantors(boolean requireMemberGuarantors) {
    this.requireMemberGuarantors = requireMemberGuarantors;
  }

  public int getMinGuarantors() {
    return minGuarantors;
  }

  public BigDecimal getLoanMinAmount() {
    return loanMinAmount;
  }

  public BigDecimal getLoanSavingsMultiplier() {
    return loanSavingsMultiplier;
  }

  public BigDecimal getLoanWithinPercent() {
    return loanWithinPercent;
  }

  public int getLoanMinMembershipMonths() {
    return loanMinMembershipMonths;
  }

  public BigDecimal getLoanMinSavings() {
    return loanMinSavings;
  }

  public boolean isLoanAllowConcurrent() {
    return loanAllowConcurrent;
  }

  public int getLoanMinGuarantors() {
    return loanMinGuarantors;
  }

  public String getDividendMethod() {
    return dividendMethod;
  }

  public BigDecimal getDividendRate() {
    return dividendRate;
  }

  public String getDividendFrequency() {
    return dividendFrequency;
  }

  public void setLoanRules(
      BigDecimal minAmount,
      BigDecimal savingsMultiplier,
      BigDecimal withinPercent,
      int minMembershipMonths,
      BigDecimal minSavings,
      boolean allowConcurrent,
      int minGuarantors) {
    this.loanMinAmount = minAmount;
    this.loanSavingsMultiplier = savingsMultiplier;
    this.loanWithinPercent = withinPercent;
    this.loanMinMembershipMonths = minMembershipMonths;
    this.loanMinSavings = minSavings;
    this.loanAllowConcurrent = allowConcurrent;
    this.loanMinGuarantors = minGuarantors;
  }

  public void setDividendRules(String method, BigDecimal rate, String frequency) {
    this.dividendMethod = method;
    this.dividendRate = rate;
    this.dividendFrequency = frequency;
  }

  public void setMinGuarantors(int minGuarantors) {
    this.minGuarantors = minGuarantors;
  }

  public String getMemberGuarantorSource() {
    return memberGuarantorSource == null ? "Any" : memberGuarantorSource;
  }

  public int getMemberGuarantorsFromCoop() {
    return memberGuarantorsFromCoop;
  }

  public int getMemberGuarantorsFromOutside() {
    return memberGuarantorsFromOutside;
  }

  public void setMemberGuarantorRules(String source, int fromCoop, int fromOutside) {
    this.memberGuarantorSource = source;
    this.memberGuarantorsFromCoop = "Mix".equals(source) ? fromCoop : 0;
    this.memberGuarantorsFromOutside = "Mix".equals(source) ? fromOutside : 0;
  }

  /** The password new members of this co-op start with (V62); null means the platform default. */
  @Column(name = "default_member_password")
  private String defaultMemberPassword;

  public String getDefaultMemberPassword() {
    return defaultMemberPassword;
  }

  public void setDefaultMemberPassword(String defaultMemberPassword) {
    this.defaultMemberPassword =
        defaultMemberPassword == null || defaultMemberPassword.isBlank() ? null : defaultMemberPassword;
  }

  /** The current admin's own Membership ID from before they became admin (V63), sleeping until
   * they hand the role over and go back to it. Null when the admin was never a member here. */
  @Column(name = "admin_previous_member_id")
  private String adminPreviousMemberId;

  public String getAdminPreviousMemberId() {
    return adminPreviousMemberId;
  }

  public void setAdminPreviousMemberId(String adminPreviousMemberId) {
    this.adminPreviousMemberId = adminPreviousMemberId;
  }
}
