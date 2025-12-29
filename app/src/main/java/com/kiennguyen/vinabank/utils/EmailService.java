package com.kiennguyen.vinabank.utils;

import android.os.Handler;
import android.os.Looper;

import com.kiennguyen.vinabank.BuildConfig;

import java.util.Properties;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import javax.mail.Authenticator;
import javax.mail.Message;
import javax.mail.MessagingException;
import javax.mail.PasswordAuthentication;
import javax.mail.Session;
import javax.mail.Transport;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeMessage;

public class EmailService {
    
    // Credentials are now read from local.properties via BuildConfig
    private static final String SMTP_HOST = "smtp.gmail.com";
    private static final String SMTP_PORT = "587";
    private static final String SENDER_EMAIL = BuildConfig.SENDER_EMAIL;
    private static final String SENDER_PASSWORD = BuildConfig.SENDER_PASSWORD;
    private static final String SENDER_NAME = "VinaBank";
    
    private final ExecutorService executorService;
    private final Handler mainHandler;
    
    public EmailService() {
        this.executorService = Executors.newSingleThreadExecutor();
        this.mainHandler = new Handler(Looper.getMainLooper());
    }
    
    public interface EmailCallback {
        void onSuccess();
        void onFailure(String error);
    }
    
    /**
     * Gửi email thông thường
     */
    public void sendEmail(String recipientEmail, String subject, String body, EmailCallback callback) {
        executorService.execute(() -> {
            try {
                Properties props = new Properties();
                props.put("mail.smtp.auth", "true");
                props.put("mail.smtp.starttls.enable", "true");
                props.put("mail.smtp.host", SMTP_HOST);
                props.put("mail.smtp.port", SMTP_PORT);
                props.put("mail.smtp.ssl.trust", SMTP_HOST);

                Session session = Session.getInstance(props, new Authenticator() {
                    @Override
                    protected PasswordAuthentication getPasswordAuthentication() {
                        return new PasswordAuthentication(SENDER_EMAIL, SENDER_PASSWORD);
                    }
                });

                Message message = new MimeMessage(session);
                message.setFrom(new InternetAddress(SENDER_EMAIL, SENDER_NAME));
                message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(recipientEmail));
                message.setSubject(subject);
                message.setText(body); // Simple text email

                Transport.send(message);

                mainHandler.post(() -> callback.onSuccess());

            } catch (Exception e) {
                e.printStackTrace();
                mainHandler.post(() -> callback.onFailure(e.getMessage()));
            }
        });
    }

    /**
     * Gửi OTP qua email
     */
    public void sendOtpEmail(String recipientEmail, String otp, EmailCallback callback) {
        executorService.execute(() -> {
            try {
                Properties props = new Properties();
                props.put("mail.smtp.auth", "true");
                props.put("mail.smtp.starttls.enable", "true");
                props.put("mail.smtp.host", SMTP_HOST);
                props.put("mail.smtp.port", SMTP_PORT);
                props.put("mail.smtp.ssl.trust", SMTP_HOST);
                
                Session session = Session.getInstance(props, new Authenticator() {
                    @Override
                    protected PasswordAuthentication getPasswordAuthentication() {
                        return new PasswordAuthentication(SENDER_EMAIL, SENDER_PASSWORD);
                    }
                });
                
                Message message = new MimeMessage(session);
                message.setFrom(new InternetAddress(SENDER_EMAIL, SENDER_NAME));
                message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(recipientEmail));
                message.setSubject("Mã xác thực OTP - VinaBank");
                
                String emailContent = buildOtpEmailHtml(otp);
                message.setContent(emailContent, "text/html; charset=utf-8");
                
                Transport.send(message);
                
                // Callback on main thread
                mainHandler.post(() -> callback.onSuccess());
                
            } catch (Exception e) {
                e.printStackTrace();
                mainHandler.post(() -> callback.onFailure(e.getMessage()));
            }
        });
    }
    
    /**
     * Tạo nội dung HTML cho email OTP
     */
    private String buildOtpEmailHtml(String otp) {
        return "<!DOCTYPE html>" +
                "<html>" +
                "<head>" +
                "<meta charset='UTF-8'>" +
                "<style>" +
                "body { font-family: Arial, sans-serif; background-color: #f4f4f4; margin: 0; padding: 20px; }" +
                ".container { max-width: 600px; margin: 0 auto; background-color: #ffffff; padding: 30px; border-radius: 10px; box-shadow: 0 2px 10px rgba(0,0,0,0.1); }" +
                ".header { text-align: center; padding-bottom: 20px; border-bottom: 2px solid #1565C0; }" +
                ".header h1 { color: #1565C0; margin: 0; }" +
                ".content { padding: 30px 0; text-align: center; }" +
                ".otp-code { font-size: 32px; font-weight: bold; color: #1565C0; letter-spacing: 5px; padding: 20px; background-color: #E3F2FD; border-radius: 8px; margin: 20px 0; }" +
                ".footer { text-align: center; color: #666; font-size: 12px; padding-top: 20px; border-top: 1px solid #ddd; }" +
                "</style>" +
                "</head>" +
                "<body>" +
                "<div class='container'>" +
                "<div class='header'>" +
                "<h1>🏦 VinaBank</h1>" +
                "</div>" +
                "<div class='content'>" +
                "<h2>Mã xác thực OTP</h2>" +
                "<p>Vui lòng sử dụng mã OTP sau để hoàn tất xác thực:</p>" +
                "<div class='otp-code'>" + otp + "</div>" +
                "<p style='color: #666;'>Mã OTP có hiệu lực trong <strong>5 phút</strong>.</p>" +
                "<p style='color: #FF5252; font-size: 14px;'>⚠️ Không chia sẻ mã này với bất kỳ ai!</p>" +
                "</div>" +
                "<div class='footer'>" +
                "<p>Email này được gửi tự động từ hệ thống VinaBank.</p>" +
                "<p>Nếu bạn không thực hiện yêu cầu này, vui lòng bỏ qua email.</p>" +
                "</div>" +
                "</div>" +
                "</body>" +
                "</html>";
    }
    
    /**
     * Shutdown executor when done
     */
    public void shutdown() {
        executorService.shutdown();
    }
}
