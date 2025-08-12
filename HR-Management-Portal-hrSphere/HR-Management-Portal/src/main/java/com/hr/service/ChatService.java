package com.hr.service;

import com.hr.entity.Message;
import com.hr.repository.MessageRepo;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ChatService {

    private final MessageRepo messageRepo;

    public ChatService(MessageRepo messageRepo) {
        this.messageRepo = messageRepo;
    }

    public Message saveMessage(Message message) {
        message.setTimestamp(LocalDateTime.now());
        return messageRepo.save(message);
    }

    public List<Message> getMessagesBetweenUsers(Long userId1, Long userId2) {
        return messageRepo.findMessagesBetweenUsers(userId1, userId2);
    }

    public List<Message> getGlobalMessages() {
        return messageRepo.findGlobalMessages();
    }

    public List<Message> getMessagesByUser(Long userId) {
        return messageRepo.findMessagesByUser(userId);
    }
}
