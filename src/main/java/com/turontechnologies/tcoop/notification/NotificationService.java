package com.turontechnologies.tcoop.notification;

import com.turontechnologies.tcoop.member.Member;
import com.turontechnologies.tcoop.member.MemberRepository;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * The single place any module reaches to notify someone. Every call ends up as one row per
 * recipient — see the {@code notifications} table comment (V19) for why fan-out happens here
 * rather than a shared broadcast row: it keeps tenant isolation structural. A co-op's admin and
 * members only ever receive rows this service explicitly addressed to their own member id; the
 * only way a message reaches more than one co-op is a caller (Notice Board's creation flow, today
 * the only one) explicitly looping this service once per target co-op.
 */
@Service
public class NotificationService {

  private final NotificationRepository notificationRepository;
  private final MemberRepository memberRepository;
  private final PushNotificationService pushNotificationService;

  private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(NotificationService.class);

  private final org.springframework.transaction.support.TransactionTemplate separateTransaction;

  public NotificationService(
      NotificationRepository notificationRepository,
      MemberRepository memberRepository,
      PushNotificationService pushNotificationService,
      org.springframework.transaction.PlatformTransactionManager transactionManager) {
    this.notificationRepository = notificationRepository;
    this.memberRepository = memberRepository;
    this.pushNotificationService = pushNotificationService;
    // Each notification is written in its own transaction, so a failed notification can never
    // undo or block the withdrawal, loan or repayment that triggered it.
    this.separateTransaction = new org.springframework.transaction.support.TransactionTemplate(transactionManager);
    this.separateTransaction.setPropagationBehavior(
        org.springframework.transaction.TransactionDefinition.PROPAGATION_REQUIRES_NEW);
  }

  /** The general-purpose entry point every convenience method below funnels through — every
   * notification in the app becomes both an in-app row here AND, best-effort, a real device push
   * to whichever devices this member has registered.
   *
   * <p>Called inside a caller's transaction, the notification is written just after that
   * transaction commits. Writing it straight away would use a second connection that can wait on
   * rows the caller has locked but not committed yet (a member it just created, say) while the
   * caller waits for this call to return — a deadlock the database can't see, which once held every
   * connection in the pool. It also means a rolled-back action never sends a notification. */
  public void notify(
      String recipientMemberId,
      String type,
      String title,
      String message,
      String link,
      String relatedCooperativeId,
      LocalDate relatedExpiresAt) {
    if (org.springframework.transaction.support.TransactionSynchronizationManager.isSynchronizationActive()) {
      org.springframework.transaction.support.TransactionSynchronizationManager.registerSynchronization(
          new org.springframework.transaction.support.TransactionSynchronization() {
            @Override
            public void afterCommit() {
              write(recipientMemberId, type, title, message, link, relatedCooperativeId, relatedExpiresAt);
            }
          });
      return;
    }
    write(recipientMemberId, type, title, message, link, relatedCooperativeId, relatedExpiresAt);
  }

  private void write(
      String recipientMemberId,
      String type,
      String title,
      String message,
      String link,
      String relatedCooperativeId,
      LocalDate relatedExpiresAt) {
    try {
      Notification saved =
          separateTransaction.execute(
              status ->
                  notificationRepository.save(
                      new Notification(
                          recipientMemberId, type, title, message, link, relatedCooperativeId, relatedExpiresAt)));
      // The badge on the app icon is the member's unread count, including this one.
      long unread = notificationRepository.countByRecipientMemberIdAndReadFalse(recipientMemberId);
      pushNotificationService.sendToMember(recipientMemberId, saved.getId(), type, title, message, link, unread);
    } catch (RuntimeException e) {
      log.warn("Couldn't notify {} ({}): {}", recipientMemberId, type, e.getMessage());
    }
  }

  public void notify(String recipientMemberId, String type, String title, String message, String link) {
    notify(recipientMemberId, type, title, message, link, null, null);
  }

  /** A co-op's admin IS the member row whose id equals the co-op's own id. */
  public void notifyCoopAdmin(String cooperativeId, String type, String title, String message, String link) {
    notify(cooperativeId, type, title, message, link, cooperativeId, null);
  }

  /** Same as {@link #notifyCoopAdmin} but carries the expiry-dedup context the reminder job needs. */
  public void notifyCoopAdminAboutExpiry(
      String cooperativeId, String type, String title, String message, String link, LocalDate expiresAt) {
    notify(cooperativeId, type, title, message, link, cooperativeId, expiresAt);
  }

  public boolean alreadyNotifiedForExpiry(String cooperativeId, String type, LocalDate expiresAt) {
    return notificationRepository
        .existsByRecipientMemberIdAndTypeAndRelatedCooperativeIdAndRelatedExpiresAt(
            cooperativeId, type, cooperativeId, expiresAt);
  }

  public void notifyAllSuperAdmins(String type, String title, String message, String link) {
    List<Member> superAdmins = memberRepository.findAllByRoleOrderByInvitedAtDesc("super_admin");
    for (Member superAdmin : superAdmins) {
      notify(superAdmin.getId(), type, title, message, link);
    }
  }
}
