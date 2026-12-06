package ro.unitbv.chatsystem.chat.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

import ro.unitbv.chatsystem.chat.exception.ForbiddenException;
import ro.unitbv.chatsystem.chat.service.ConversationService;

import java.security.Principal;
import java.util.UUID;

@Configuration
public class SecurityConfig
        implements WebSocketMessageBrokerConfigurer {

    private final ConversationService conversationService;

    public SecurityConfig(
            ConversationService conversationService) {

        this.conversationService = conversationService;
    }

    @Override
    public void configureClientInboundChannel(
            ChannelRegistration registration) {

        registration.interceptors(new ChannelInterceptor() {

            @Override
            public Message<?> preSend(
                    Message<?> message,
                    MessageChannel channel) {

                StompHeaderAccessor accessor =
                        MessageHeaderAccessor.getAccessor(
                                message,
                                StompHeaderAccessor.class
                        );

                if (accessor == null) {
                    return message;
                }

                StompCommand command = accessor.getCommand();

                if (StompCommand.CONNECT.equals(command)) {
                    getUserId(accessor);
                }

                if (StompCommand.SUBSCRIBE.equals(command)) {

                    UUID userId = getUserId(accessor);

                    String destination =
                            accessor.getDestination();

                    UUID conversationId =
                            getConversationId(destination);

                    conversationService.validateParticipant(
                            conversationId,
                            userId
                    );
                }

                if (StompCommand.SEND.equals(command)) {

                    getUserId(accessor);

                    String destination =
                            accessor.getDestination();

                    if (!"/app/chat.send".equals(destination)
                            && !"/app/chat.receipt".equals(destination)) {

                        throw new ForbiddenException(
                                "Invalid message destination");
                    }
                }

                return message;
            }
        });
    }

    private UUID getUserId(StompHeaderAccessor accessor) {

        Principal principal = accessor.getUser();

        if (principal == null) {
            throw new ForbiddenException(
                    "Unauthenticated WebSocket user");
        }

        try {
            return UUID.fromString(principal.getName());
        } catch (IllegalArgumentException exception) {
            throw new ForbiddenException("Invalid user identity");
        }
    }

    private UUID getConversationId(String destination) {

        String prefix = "/topic/conversations/";

        if (destination == null
                || !destination.startsWith(prefix)) {

            throw new ForbiddenException(
                    "Invalid subscription destination");
        }

        String value = destination.substring(prefix.length());

        if (value.endsWith("/receipts")) {
            value = value.substring(
                    0,
                    value.length() - "/receipts".length()
            );
        }

        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException exception) {
            throw new ForbiddenException(
                    "Invalid conversation destination");
        }
    }
}