package com.hr.repository;

import com.hr.entity.Message;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MessageRepo extends JpaRepository<Message, Long> {
    
    @Query("SELECT m FROM Message m WHERE " +
           "(m.senderId = :userId1 AND m.receiverId = :userId2) OR " +
           "(m.senderId = :userId2 AND m.receiverId = :userId1) " +
           "ORDER BY m.timestamp ASC")
    List<Message> findMessagesBetweenUsers(@Param("userId1") Long userId1, @Param("userId2") Long userId2);
    
    @Query("SELECT m FROM Message m WHERE m.receiverId IS NULL ORDER BY m.timestamp DESC")
    List<Message> findGlobalMessages();
    
    @Query("SELECT m FROM Message m WHERE m.receiverId = :userId OR m.senderId = :userId ORDER BY m.timestamp DESC")
    List<Message> findMessagesByUser(@Param("userId") Long userId);
}
