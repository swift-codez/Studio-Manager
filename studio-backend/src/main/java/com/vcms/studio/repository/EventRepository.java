package com.vcms.studio.repository;

import com.vcms.studio.entity.Event;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface EventRepository extends JpaRepository<Event, Long> {

    List<Event> findByClientId(Long clientId);
}
