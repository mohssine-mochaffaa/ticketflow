package com.ticketflow.eventservice.dtos;

/**
 * Représente la disponibilité d'un événement pour les réservations.
 */
public enum EventAvailability {
    /**
     * L'événement est disponible pour réservation avec des places libres.
     */
    AVAILABLE,
    
    /**
     * L'événement est complet, toutes les places sont réservées.
     */
    SOLD_OUT,
    
    /**
     * L'événement est fermé, plus de réservations possibles.
     */
    CLOSED
}
