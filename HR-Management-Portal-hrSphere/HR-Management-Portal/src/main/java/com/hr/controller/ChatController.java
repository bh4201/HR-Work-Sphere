package com.hr.controller;

import com.hr.entity.Message;
import com.hr.repository.MessageRepo;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.stereotype.Controller;

@Controller
public class ChatController {

    private final MessageRepo messageRepo;

    public ChatController(MessageRepo messageRepo) {
        this.messageRepo = messageRepo;
    }

    @MessageMapping("/chat.send")
    @SendTo("/topic/public")
    public Message sendMessage(@Payload Message message) {
        message.setTimestamp(java.time.LocalDateTime.now());
        messageRepo.save(message);
        return message;
    }

    @MessageMapping("/chat.newUser")
    @SendTo("/topic/public")
    public Message newUser(@Payload Message message) {
        message.setMessageType(Message.MessageType.JOIN);
        message.setTimestamp(java.time.LocalDateTime.now());
        messageRepo.save(message);
        return message;
    }
}

