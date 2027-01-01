package com.davidepinna.ticketstream.repository;

import com.davidepinna.ticketstream.model.Event;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EventRepository extends JpaRepository<Event, Long> {}
