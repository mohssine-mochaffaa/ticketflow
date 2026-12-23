
package com.ticketflow.notificationservice.services;

import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private final JavaMailSender mailSender;

    public EmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    public void sendBookingConfirmation(
            String recipient,
            String clientId,
            Long bookingId,
            String eventName
    ) {
        SimpleMailMessage message = new SimpleMailMessage();

        message.setTo(recipient);
        message.setSubject("Confirmation de votre réservation TicketFlow");

        message.setText("""
                Bonjour,

                Nous vous confirmons que votre paiement a été effectué avec succès.

                Votre réservation est maintenant confirmée.

                Informations de réservation :
                - Client ID : %s
                - Événement : %s
                - Référence : %d

                Merci d'avoir choisi TicketFlow !

                À bientôt.
                """.formatted(clientId, eventName, bookingId));

        mailSender.send(message);
    }
}
