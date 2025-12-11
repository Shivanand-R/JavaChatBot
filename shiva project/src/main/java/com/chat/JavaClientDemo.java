
package com.chat;

import com.chat.model.ChatMessage;
import org.springframework.messaging.converter.MappingJackson2MessageConverter;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaders;
import org.springframework.messaging.simp.stomp.StompSession;
import org.springframework.messaging.simp.stomp.StompSessionHandler;
import org.springframework.messaging.simp.stomp.StompSessionHandlerAdapter;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;

import java.lang.reflect.Type;
import java.util.Scanner;

/**
 * A simple Console-based Java Client to demonstrate sending/receiving messages.
 */
public class JavaClientDemo {

    public static void main(String[] args) {
        WebSocketStompClient stompClient = new WebSocketStompClient(new StandardWebSocketClient());
        stompClient.setMessageConverter(new MappingJackson2MessageConverter());

        String url = "ws://localhost:9090/ws/websocket";
        StompSessionHandler sessionHandler = new ChatStompSessionHandler();

        System.out.println("Connecting to " + url + "...");
        stompClient.connectAsync(url, sessionHandler);

        // Keep running until user types exit
        Scanner scanner = new Scanner(System.in);
        System.out.println("Press Enter to exit...");
        scanner.nextLine();
    }

    static class ChatStompSessionHandler extends StompSessionHandlerAdapter {
        @Override
        public void afterConnected(StompSession session, StompHeaders connectedHeaders) {
            System.out.println("Connected! Subscribing to /topic/public");

            session.subscribe("/topic/public", new StompSessionHandlerAdapter() {
                @Override
                public Type getPayloadType(StompHeaders headers) {
                    return ChatMessage.class;
                }

                @Override
                public void handleFrame(StompHeaders headers, Object payload) {
                    ChatMessage msg = (ChatMessage) payload;
                    System.out.println("[BROADCAST] " + msg.getSender() + ": " + msg.getContent());
                }
            });

            // Send a JOIN message
            ChatMessage joinMsg = ChatMessage.builder()
                    .type(ChatMessage.MessageType.JOIN)
                    .sender("JavaClient")
                    .build();
            session.send("/app/chat.register", joinMsg);

            // Send a test hello message
            ChatMessage chatMsg = ChatMessage.builder()
                    .type(ChatMessage.MessageType.CHAT)
                    .sender("JavaClient")
                    .content("Hello from Java Console Client!")
                    .build();
            session.send("/app/chat.send", chatMsg);
        }

        @Override
        public void handleException(StompSession session, StompCommand command, StompHeaders headers, byte[] payload,
                Throwable exception) {
            exception.printStackTrace();
        }
    }
}
