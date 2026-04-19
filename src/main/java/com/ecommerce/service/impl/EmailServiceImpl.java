package com.ecommerce.service.impl;

import com.ecommerce.entity.Order;
import com.ecommerce.service.EmailService;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

/**
 * Gmail SMTP implementation of {@link EmailService}.
 *
 * <p>Configure in {@code application-local.properties}:
 * <pre>
 *   spring.mail.username=your@gmail.com
 *   spring.mail.password=your-app-password   # 16-char Google App Password
 * </pre>
 *
 * <p>If the SMTP credentials are missing/invalid, sending fails gracefully
 * (logged as ERROR) and the OTP is also printed to the console so you can
 * test locally without a real email account.
 *
 * <p>To switch to Brevo / SendGrid in the future, implement a new class
 * that implements {@link EmailService} and swap the {@code @Primary} bean.
 */
@Service
@Slf4j
public class EmailServiceImpl implements EmailService {

    private final JavaMailSender mailSender;
    private final String fromAddress;
    private final String appBaseUrl;

    public EmailServiceImpl(
            JavaMailSender mailSender,
            @Value("${spring.mail.username:}") String mailUsername,
            @Value("${email.from-name:ShopZone}") String fromName,
            @Value("${app.base-url:http://localhost:3000}") String appBaseUrl) {
        this.mailSender  = mailSender;
        this.fromAddress = fromName + " <" + mailUsername + ">";
        this.appBaseUrl  = appBaseUrl;
    }

    // â”€â”€ OTP â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€

    @Override
    @Async
    public void sendOtpEmail(String toEmail, String otp) {
        String html = """
            <!DOCTYPE html>
            <html>
            <body style="margin:0;padding:0;font-family:'Segoe UI',Arial,sans-serif;background:#f8fafc;">
              <div style="max-width:480px;margin:40px auto;background:#fff;border-radius:16px;overflow:hidden;
                          box-shadow:0 4px 24px rgba(0,0,0,0.08);">
                <div style="background:linear-gradient(135deg,#4f46e5,#7c3aed);padding:36px 40px;text-align:center;">
                  <h1 style="color:#fff;margin:0;font-size:28px;font-weight:700;">ðŸ›ï¸ ShopZone</h1>
                </div>
                <div style="padding:40px;text-align:center;">
                  <h2 style="color:#1e293b;margin:0 0 8px;">Verify Your Email</h2>
                  <p style="color:#64748b;margin:0 0 32px;">Use the code below to complete your registration.</p>
                  <div style="background:#f0f4ff;border:2px dashed #4f46e5;border-radius:12px;
                              padding:24px;display:inline-block;min-width:200px;">
                    <p style="color:#6366f1;font-size:11px;font-weight:700;letter-spacing:2px;
                               margin:0 0 8px;text-transform:uppercase;">Your OTP</p>
                    <p style="color:#1e293b;font-size:40px;font-weight:800;letter-spacing:12px;margin:0;">%s</p>
                  </div>
                  <p style="color:#94a3b8;font-size:13px;margin:24px 0 0;">
                    This code expires in <strong>5 minutes</strong>.<br>
                    If you didn't request this, you can safely ignore this email.
                  </p>
                  <hr style="border:none;border-top:1px solid #e2e8f0;margin:32px 0 16px;">
                  <p style="color:#cbd5e1;font-size:11px;margin:0;">Â© 2026 ShopZone â€” Do not share this code.</p>
                </div>
              </div>
            </body>
            </html>
            """.formatted(otp);

        // Also log OTP so local dev works without real Gmail credentials
        log.info("OTP for {} â†’ {} (check email if SMTP is configured)", toEmail, otp);
        send(toEmail, "Your ShopZone verification code: " + otp, html);
    }

    // â”€â”€ Welcome â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€

    @Override
    @Async
    public void sendWelcomeEmail(String toEmail, String firstName) {
        String html = """
            <!DOCTYPE html>
            <html>
            <body style="margin:0;padding:0;font-family:'Segoe UI',Arial,sans-serif;background:#f8fafc;">
              <div style="max-width:600px;margin:40px auto;background:#fff;border-radius:16px;overflow:hidden;
                          box-shadow:0 4px 24px rgba(0,0,0,0.08);">
                <div style="background:linear-gradient(135deg,#4f46e5,#7c3aed);padding:48px 40px;text-align:center;">
                  <h1 style="color:#fff;margin:0;font-size:32px;font-weight:700;">ðŸ›ï¸ ShopZone</h1>
                  <p style="color:#c7d2fe;margin:8px 0 0;">Your one-stop shopping destination</p>
                </div>
                <div style="padding:40px;">
                  <h2 style="color:#1e293b;margin:0 0 16px;">Welcome, %s! ðŸŽ‰</h2>
                  <p style="color:#475569;line-height:1.7;">We're thrilled to have you join ShopZone. Your account is verified and ready to go.</p>
                  <div style="background:#f0fdf4;border:2px dashed #22c55e;border-radius:12px;
                              padding:20px;text-align:center;margin:24px 0;">
                    <p style="color:#166534;font-size:14px;margin:0 0 8px;font-weight:600;">WELCOME COUPON</p>
                    <p style="color:#16a34a;font-size:28px;font-weight:800;margin:0;letter-spacing:4px;">WELCOME10</p>
                    <p style="color:#166534;font-size:13px;margin:8px 0 0;">10%% off on your first order</p>
                  </div>
                  <div style="text-align:center;margin:32px 0;">
                    <a href="%s/products"
                       style="background:linear-gradient(135deg,#4f46e5,#7c3aed);color:#fff;padding:14px 36px;
                              border-radius:50px;text-decoration:none;font-weight:600;font-size:16px;
                              display:inline-block;">Start Shopping â†’</a>
                  </div>
                  <hr style="border:none;border-top:1px solid #e2e8f0;margin:32px 0;">
                  <p style="color:#94a3b8;font-size:12px;text-align:center;margin:0;">
                    Â© 2026 ShopZone. You received this because you created an account.
                  </p>
                </div>
              </div>
            </body>
            </html>
            """.formatted(firstName, appBaseUrl);

        send(toEmail, "Welcome to ShopZone! ðŸŽ‰", html);
    }

    // â”€â”€ Order Emails â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€

    @Override
    @Async
    public void sendOrderConfirmationEmail(Order order) {
        String itemsHtml = order.getItems().stream()
                .map(item -> """
                    <tr>
                      <td style="padding:12px 0;color:#1e293b;border-bottom:1px solid #f1f5f9;">%s</td>
                      <td style="padding:12px 0;color:#64748b;border-bottom:1px solid #f1f5f9;text-align:center;">Ã—%d</td>
                      <td style="padding:12px 0;color:#1e293b;border-bottom:1px solid #f1f5f9;
                                 text-align:right;font-weight:600;">â‚¹%.2f</td>
                    </tr>
                    """.formatted(item.getProduct().getName(), item.getQuantity(), item.getSubtotal()))
                .reduce("", String::concat);

        String discountRow = order.getDiscountAmount() != null
                && order.getDiscountAmount().compareTo(BigDecimal.ZERO) > 0
                ? """
                  <tr>
                    <td colspan="2" style="padding:8px 0;color:#16a34a;">Coupon Discount (%s)</td>
                    <td style="padding:8px 0;color:#16a34a;text-align:right;font-weight:600;">-â‚¹%.2f</td>
                  </tr>
                  """.formatted(
                        order.getCouponCode() != null ? order.getCouponCode() : "",
                        order.getDiscountAmount())
                : "";

        String html = """
            <!DOCTYPE html><html>
            <body style="margin:0;padding:0;font-family:'Segoe UI',Arial,sans-serif;background:#f8fafc;">
              <div style="max-width:600px;margin:40px auto;background:#fff;border-radius:16px;overflow:hidden;
                          box-shadow:0 4px 24px rgba(0,0,0,0.08);">
                <div style="background:linear-gradient(135deg,#4f46e5,#7c3aed);padding:48px 40px;text-align:center;">
                  <h1 style="color:#fff;margin:0;font-size:32px;font-weight:700;">ðŸ›ï¸ ShopZone</h1>
                </div>
                <div style="padding:40px;">
                  <div style="text-align:center;margin-bottom:32px;">
                    <h2 style="color:#1e293b;margin:16px 0 8px;">Order Confirmed!</h2>
                    <p style="color:#64748b;margin:0;">Order #%d has been placed successfully.</p>
                  </div>
                  <div style="background:#f8fafc;border-radius:12px;padding:24px;margin-bottom:24px;">
                    <table width="100%%" cellpadding="0" cellspacing="0">
                      %s%s
                      <tr>
                        <td colspan="2" style="padding:12px 0;font-weight:700;color:#1e293b;">Total</td>
                        <td style="padding:12px 0;font-weight:700;color:#4f46e5;font-size:18px;
                                   text-align:right;">â‚¹%.2f</td>
                      </tr>
                    </table>
                  </div>
                  <div style="text-align:center;">
                    <a href="%s/orders/%d"
                       style="background:linear-gradient(135deg,#4f46e5,#7c3aed);color:#fff;padding:14px 36px;
                              border-radius:50px;text-decoration:none;font-weight:600;
                              font-size:16px;display:inline-block;">Track Your Order â†’</a>
                  </div>
                </div>
              </div>
            </body></html>
            """.formatted(
                order.getId(), itemsHtml, discountRow, order.getTotalAmount(),
                appBaseUrl, order.getId());

        send(order.getUser().getEmail(),
             "Order #%d Confirmed ðŸŽ‰".formatted(order.getId()), html);
    }

    @Override
    @Async
    public void sendOrderStatusUpdateEmail(Order order) {
        String emoji = switch (order.getStatus()) {
            case CONFIRMED -> "âœ…";
            case SHIPPED   -> "ðŸšš";
            case DELIVERED -> "ðŸ“¦";
            case CANCELLED -> "âŒ";
            default        -> "ðŸ“‹";
        };
        String msg = switch (order.getStatus()) {
            case CONFIRMED -> "Your order has been confirmed and is being prepared.";
            case SHIPPED   -> "Great news! Your order is on its way.";
            case DELIVERED -> "Your order has been delivered. Enjoy!";
            case CANCELLED -> "Your order has been cancelled. Any payment will be refunded.";
            default        -> "Your order status has been updated.";
        };

        String html = """
            <!DOCTYPE html><html>
            <body style="margin:0;padding:0;font-family:'Segoe UI',Arial,sans-serif;background:#f8fafc;">
              <div style="max-width:600px;margin:40px auto;background:#fff;border-radius:16px;overflow:hidden;
                          box-shadow:0 4px 24px rgba(0,0,0,0.08);">
                <div style="background:linear-gradient(135deg,#4f46e5,#7c3aed);padding:48px 40px;text-align:center;">
                  <h1 style="color:#fff;margin:0;font-size:32px;font-weight:700;">ðŸ›ï¸ ShopZone</h1>
                </div>
                <div style="padding:40px;text-align:center;">
                  <div style="font-size:64px;margin-bottom:16px;">%s</div>
                  <h2 style="color:#1e293b;margin:0 0 12px;">Order #%d â€” %s</h2>
                  <p style="color:#475569;line-height:1.7;max-width:400px;margin:0 auto 32px;">%s</p>
                  <a href="%s/orders/%d"
                     style="background:linear-gradient(135deg,#4f46e5,#7c3aed);color:#fff;padding:14px 36px;
                            border-radius:50px;text-decoration:none;font-weight:600;
                            font-size:16px;display:inline-block;">View Order â†’</a>
                </div>
              </div>
            </body></html>
            """.formatted(emoji, order.getId(), order.getStatus().name(), msg,
                          appBaseUrl, order.getId());

        send(order.getUser().getEmail(),
             "%s Order #%d Status Update".formatted(emoji, order.getId()), html);
    }

    // â”€â”€ Password Reset â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€

    @Override
    @Async
    public void sendPasswordResetEmail(String toEmail, String firstName, String resetToken) {
        String resetUrl = appBaseUrl + "/auth/reset-password?token=" + resetToken;
        String html = """
            <!DOCTYPE html><html>
            <body style="margin:0;padding:0;font-family:'Segoe UI',Arial,sans-serif;background:#f8fafc;">
              <div style="max-width:600px;margin:40px auto;background:#fff;border-radius:16px;overflow:hidden;
                          box-shadow:0 4px 24px rgba(0,0,0,0.08);">
                <div style="background:linear-gradient(135deg,#4f46e5,#7c3aed);padding:48px 40px;text-align:center;">
                  <h1 style="color:#fff;margin:0;font-size:32px;font-weight:700;">ðŸ›ï¸ ShopZone</h1>
                </div>
                <div style="padding:40px;">
                  <h2 style="color:#1e293b;margin:0 0 16px;">Reset Your Password ðŸ”</h2>
                  <p style="color:#475569;line-height:1.7;">Hi %s,</p>
                  <p style="color:#475569;line-height:1.7;">
                    We received a request to reset your password. Click below â€” the link expires in
                    <strong>15 minutes</strong>.
                  </p>
                  <div style="text-align:center;margin:32px 0;">
                    <a href="%s"
                       style="background:linear-gradient(135deg,#4f46e5,#7c3aed);color:#fff;padding:14px 36px;
                              border-radius:50px;text-decoration:none;font-weight:600;
                              font-size:16px;display:inline-block;">Reset Password â†’</a>
                  </div>
                  <p style="color:#94a3b8;font-size:13px;">
                    If you didn't request this, ignore this email. Your password will not change.
                  </p>
                  <hr style="border:none;border-top:1px solid #e2e8f0;margin:24px 0;">
                  <p style="color:#94a3b8;font-size:12px;text-align:center;margin:0;">Â© 2026 ShopZone</p>
                </div>
              </div>
            </body></html>
            """.formatted(firstName, resetUrl);

        send(toEmail, "Reset Your ShopZone Password ðŸ”", html);
    }

    // â”€â”€ Internal send â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€

    private void send(String to, String subject, String html) {
        try {
            MimeMessage msg = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(msg, "UTF-8");
            helper.setFrom(fromAddress);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(html, true);   // true = html
            mailSender.send(msg);
            log.info("Email sent â†’ to={} subject={}", to, subject);
        } catch (MessagingException | MailException e) {
            log.error("Failed to send email to {}: {}", to, e.getMessage());
        }
    }
}
