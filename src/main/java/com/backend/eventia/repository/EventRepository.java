package com.backend.eventia.repository;

import com.backend.eventia.model.Event;
import com.backend.eventia.model.enums.EventStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface EventRepository extends JpaRepository<Event, Long> {

    // Consultas del modulo Admin

    @Query("""
            SELECT DISTINCT e FROM Event e
            JOIN FETCH e.category c
            JOIN FETCH e.organizer o
            LEFT JOIN FETCH e.ticketTypes
            WHERE e.active = true
            AND c.active = true
            AND o.active = true
            AND e.status = com.backend.eventia.model.enums.EventStatus.PUBLISHED
            ORDER BY e.date ASC, e.startTime ASC
            """)
    List<Event> findActiveEventsWithDetails();

    List<Event> findByOrganizerIdAndActiveTrue(Long organizerId);


    Page<Event> findByOrganizerId(Long organizerId, Pageable pageable);

    Page<Event> findByOrganizerIdAndActiveTrue(Long organizerId, Pageable pageable);

    Page<Event> findByOrganizerIdAndActiveTrueAndStatusNot(Long organizerId, EventStatus status, Pageable pageable);

    Page<Event> findByActiveTrueAndStatus(EventStatus status, Pageable pageable);

    Page<Event> findByActiveTrueAndStatusAndCategoryActiveTrue(EventStatus status, Pageable pageable);

    Page<Event> findByStatus(EventStatus status, Pageable pageable);

    boolean existsByTitleIgnoreCaseAndOrganizerId(String title, Long organizerId);
}
