package com.chat.controller;

import com.chat.model.ChatMessage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

import java.io.File;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Controller
public class ChatController {

    @Autowired
    private SimpMessagingTemplate messagingTemplate;

    @MessageMapping("/chat.register")
    @SendTo("/topic/public")
    public ChatMessage register(@Payload ChatMessage chatMessage, SimpMessageHeaderAccessor headerAccessor) {
        headerAccessor.getSessionAttributes().put("username", chatMessage.getSender());
        return chatMessage;
    }

    @MessageMapping("/chat.send")
    @SendTo("/topic/public") // Broadcasts the user's message
    public ChatMessage sendMessage(@Payload ChatMessage chatMessage) {
        String content = chatMessage.getContent().trim(); // Case sensitive or not?

        // Process commands asynchronously/independently so we can return the user's
        // message immediately
        // But for simplicity, we'll check and send a system message after this returns
        // (or just send it now via template)

        processCommand(content);

        return chatMessage;
    }

    private void processCommand(String content) {
        String lowerContent = content.toLowerCase();
        String response = null;

        if (lowerContent.equals("date")) {
            response = "Current Date: " + LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE);
        } else if (lowerContent.equals("time")) {
            response = "Current Time: " + LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_TIME);
        } else if (lowerContent.startsWith("file ")) {
            String fileName = content.substring(5).trim();
            File file = new File(fileName); // Simple check in current directory
            // Security Node: In a real app, sanitize this path!
            if (file.exists()) {
                response = "File '" + fileName + "' exists. Size: " + file.length() + " bytes";
            } else {
                response = "File '" + fileName + "' not found.";
            }
        }

        if (response != null) {
            ChatMessage systemMessage = ChatMessage.builder()
                    .type(ChatMessage.MessageType.SYSTEM)
                    .sender("Server")
                    .content(response)
                    .build();

            // Send the system response to the public topic
            // We use a separate thread or just send it here. sending via template works.
            messagingTemplate.convertAndSend("/topic/public", systemMessage);
        }
    }
}
