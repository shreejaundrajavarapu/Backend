
package com.reloop.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.reloop.entity.EmailOtp;
import com.reloop.repository.EmailOtpRepository;

@Service
public class EmailOtpService {

    private final EmailOtpRepository emailOtpRepository;
    private final JavaMailSender mailSender;
    private final SecureRandom secureRandom = new SecureRandom();

    @Value("${app.otp.secret}")
    private String otpSecret;

    @Value("${app.otp.expiration-minutes:5}")
    private int expirationMinutes;

    @Value("${app.otp.max-attempts:5}")
    private int maxAttempts;

    @Value("${spring.mail.username}")
    private String senderEmail;

    public EmailOtpService(
            EmailOtpRepository emailOtpRepository,
            JavaMailSender mailSender) {
        this.emailOtpRepository = emailOtpRepository;
        this.mailSender = mailSender;
    }

    @Transactional
    public void generateAndSendOtp(String email) {

        List<EmailOtp> previousOtps =
                emailOtpRepository.findByEmailAndIsUsedFalse(email);

        for (EmailOtp previousOtp : previousOtps) {
            previousOtp.setIsUsed(true);
        }

        emailOtpRepository.saveAll(previousOtps);

        String otp = String.valueOf(
                100000 + secureRandom.nextInt(900000));

        EmailOtp emailOtp = new EmailOtp();
        emailOtp.setEmail(email);
        emailOtp.setOtpHash(hashOtp(otp));
        emailOtp.setExpiresAt(
                LocalDateTime.now().plusMinutes(expirationMinutes));
        emailOtp.setAttempts(0);
        emailOtp.setIsUsed(false);

        emailOtpRepository.save(emailOtp);

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(senderEmail);
        message.setTo(email);
        message.setSubject("Your ReLoop Market Registration OTP");
        message.setText(
                "Your verification code is: " + otp
                + "\nThis code expires in " + expirationMinutes
                + " minutes.\nDo not share this code with anyone.");

        try {
            mailSender.send(message);
        } catch (Exception exception) {

            emailOtp.setIsUsed(true);
            emailOtpRepository.save(emailOtp);

            exception.printStackTrace();

            throw new IllegalStateException(
                    "Unable to send OTP email: "
                    + exception.getMessage());
        }
    }

    @Transactional
    public boolean verifyOtp(String email, String submittedOtp) {

        if (submittedOtp == null ||
                !submittedOtp.matches("\\d{6}")) {
            return false;
        }

        List<EmailOtp> otps =
                emailOtpRepository.findActiveOtpsForUpdate(email);

        if (otps.isEmpty()) {
            return false;
        }

        EmailOtp otpRecord = otps.get(0);

        for (int i = 1; i < otps.size(); i++) {
            otps.get(i).setIsUsed(true);
        }

        if (otpRecord.getExpiresAt().isBefore(LocalDateTime.now()) ||
                otpRecord.getAttempts() >= maxAttempts) {
            otpRecord.setIsUsed(true);
            emailOtpRepository.saveAll(otps);
            return false;
        }

        String submittedHash = hashOtp(submittedOtp);

        boolean matches = MessageDigest.isEqual(
                otpRecord.getOtpHash().getBytes(StandardCharsets.UTF_8),
                submittedHash.getBytes(StandardCharsets.UTF_8));

        if (!matches) {
            otpRecord.setAttempts(otpRecord.getAttempts() + 1);

            if (otpRecord.getAttempts() >= maxAttempts) {
                otpRecord.setIsUsed(true);
            }

            emailOtpRepository.saveAll(otps);
            return false;
        }

        otpRecord.setIsUsed(true);
        emailOtpRepository.saveAll(otps);
        return true;
    }

    private String hashOtp(String otp) {
        try {
            byte[] keyBytes = Base64.getDecoder().decode(otpSecret);

            SecretKeySpec key =
                    new SecretKeySpec(keyBytes, "HmacSHA256");

            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(key);

            byte[] hash = mac.doFinal(
                    otp.getBytes(StandardCharsets.UTF_8));

            return HexFormat.of().formatHex(hash);

        } catch (Exception exception) {
            throw new IllegalStateException(
                    "Could not securely hash OTP", exception);
        }
    }
}
