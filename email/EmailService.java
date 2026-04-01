package com.foodorder.email;

import com.foodorder.entity.EmailLog;
import com.foodorder.entity.Order;
import com.foodorder.entity.OrderItem;
import com.foodorder.entity.User;
import com.foodorder.repository.EmailLogRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class EmailService {

    private static final Logger logger = LoggerFactory.getLogger(EmailService.class);

    private final JavaMailSender mailSender;
    private final EmailLogRepository emailLogRepository;

    @Value("${spring.mail.username}")
    private String fromEmail;

    @Value("${app.delivery.partner.email}")
    private String deliveryPartnerEmail;

    // ─── REGISTRATION SUCCESS EMAIL ────────────────────────────────────────────
    public void sendRegistrationEmail(User user) {
        String subject = "Welcome to FoodOrder! Registration Successful";
        String body = buildRegistrationEmailBody(user);
        sendEmail(user.getEmail(), subject, body, "REGISTRATION");
    }

    // ─── ORDER CONFIRMATION EMAIL (USER) ────────────────────────────────────────
    public void sendOrderConfirmationEmail(User user, Order order) {
        String subject = "Order Confirmed! Order #" + order.getId();
        String body = buildOrderConfirmationBody(user, order);
        sendEmail(user.getEmail(), subject, body, "ORDER_CONFIRMATION");
    }

    // ─── ORDER CANCELLATION EMAIL (USER) ─────────────────────────────────────────
    public void sendOrderCancellationEmail(User user, Order order) {
        String subject = "Order Cancelled - Order #" + order.getId();
        String body = buildOrderCancellationBody(user, order);
        sendEmail(user.getEmail(), subject, body, "ORDER_CANCELLATION");
    }

    // ─── DELIVERY PARTNER EMAIL ────────────────────────────────────────────────
    public void sendDeliveryPartnerEmail(User user, Order order) {
        String subject = "New Delivery Request - Order #" + order.getId();
        String body = buildDeliveryPartnerBody(user, order);
        sendEmail(deliveryPartnerEmail, subject, body, "DELIVERY_PARTNER");
    }

    // ─── CORE SEND METHOD WITH LOGGING ─────────────────────────────────────────
    private void sendEmail(String to, String subject, String body, String type) {
        EmailLog log = EmailLog.builder()
                .recipient(to)
                .subject(subject)
                .type(type)
                .success(true)
                .build();
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromEmail);
            message.setTo(to);
            message.setSubject(subject);
            message.setText(body);
            mailSender.send(message);
            logger.info("Email sent successfully to {} | Type: {}", to, type);
        } catch (MailException e) {
            log.setSuccess(false);
            log.setErrorMessage(e.getMessage());
            logger.error("Failed to send email to {} | Type: {} | Error: {}", to, type, e.getMessage());
        } finally {
            emailLogRepository.save(log);
        }
    }

    // ─── EMAIL BODY BUILDERS ────────────────────────────────────────────────────
    private String buildRegistrationEmailBody(User user) {
        return String.format("""
                Dear %s,

                Welcome to FoodOrder! 🍽️

                Your account has been successfully created.

                Account Details:
                ─────────────────
                Name    : %s
                Email   : %s
                Phone   : %s

                You can now log in and start ordering your favorite food!

                Happy Eating! 🎉
                Team FoodOrder
                """,
                user.getName(), user.getName(), user.getEmail(), user.getPhone());
    }

    private String buildOrderConfirmationBody(User user, Order order) {
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("""
                Dear %s,

                Your order has been placed successfully! 🎉

                Order Details:
                ─────────────────
                Order ID        : #%d
                Status          : %s
                Delivery Address: %s
                Total Amount    : ₹%.2f

                Items Ordered:
                ─────────────────
                """,
                user.getName(), order.getId(), order.getStatus(),
                order.getDeliveryAddress(), order.getTotalAmount()));

        List<OrderItem> items = order.getOrderItems();
        for (OrderItem item : items) {
            sb.append(String.format("• %s x%d  ₹%.2f%n",
                    item.getMenuItem().getName(), item.getQuantity(),
                    item.getPrice().multiply(new java.math.BigDecimal(item.getQuantity()))));
        }

        sb.append("""
                
                Your food is being prepared. Thank you for ordering!
                
                Team FoodOrder 🍕
                """);
        return sb.toString();
    }

    private String buildOrderCancellationBody(User user, Order order) {
        return String.format("""
                Dear %s,

                Your order #%d has been cancelled successfully.

                Cancellation Details:
                ─────────────────────
                Order ID        : #%d
                Total Amount    : ₹%.2f
                Status          : CANCELLED

                If this was a mistake or you need assistance, please contact support.

                Team FoodOrder
                """,
                user.getName(), order.getId(), order.getId(), order.getTotalAmount());
    }

    private String buildDeliveryPartnerBody(User user, Order order) {
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("""
                🚴 NEW DELIVERY REQUEST — Order #%d

                Customer Details:
                ─────────────────
                Name    : %s
                Email   : %s
                Phone   : %s
                Address : %s

                Order Items:
                ─────────────────
                """,
                order.getId(), user.getName(), user.getEmail(),
                user.getPhone(), order.getDeliveryAddress()));

        for (OrderItem item : order.getOrderItems()) {
            sb.append(String.format("• %s x%d%n", item.getMenuItem().getName(), item.getQuantity()));
        }

        sb.append(String.format("""
                
                Total Amount: ₹%.2f
                
                Please ensure timely delivery.
                — FoodOrder System
                """, order.getTotalAmount()));
        return sb.toString();
    }
}
