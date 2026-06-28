package rs.ac.uns.ftn.sitapp.security;

import java.security.Principal;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.lang.NonNull;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Component;

import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;
import rs.ac.uns.ftn.sitapp.repository.ConversationParticipantRepository;

@Component
@RequiredArgsConstructor
public class WebSocketAuthInterceptor implements ChannelInterceptor {

    private static final Pattern CONVERSATION_TOPIC_PATTERN =
            Pattern.compile("^/topic/conversation/(\\d+)$");
    private static final Pattern USER_CONVERSATIONS_TOPIC_PATTERN =
            Pattern.compile("^/topic/user/(\\d+)/conversations$");
    private static final Pattern USER_CONVERSATION_TOPIC_PATTERN =
            Pattern.compile("^/topic/user/(\\d+)/conversation/(\\d+)$");

    private final JwtService jwtService;
    private final UserDetailsService userDetailsService;
    private final ConversationParticipantRepository conversationParticipantRepository;

    @Override
    public Message<?> preSend(@NonNull Message<?> message, @NonNull MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null) {
            return message;
        }

        if (StompCommand.CONNECT.equals(accessor.getCommand())) {
            authenticateConnect(accessor);
        }

        if (StompCommand.SUBSCRIBE.equals(accessor.getCommand())) {
            authorizeSubscribe(accessor);
        }

        return message;
    }

    private void authenticateConnect(StompHeaderAccessor accessor) {
        String authorization = accessor.getFirstNativeHeader("Authorization");
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            throw new IllegalArgumentException("Missing WebSocket authorization");
        }

        String token = authorization.substring(7);

        try {
            String username = jwtService.parseToken(token).getSubject();
            UserDetails userDetails = userDetailsService.loadUserByUsername(username);

            UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                    userDetails,
                    null,
                    userDetails.getAuthorities());
            accessor.setUser(authentication);
        } catch (JwtException | UsernameNotFoundException ex) {
            throw new IllegalArgumentException("Invalid WebSocket token");
        }
    }

    private void authorizeSubscribe(StompHeaderAccessor accessor) {
        Principal principal = accessor.getUser();
        if (!(principal instanceof UsernamePasswordAuthenticationToken authentication)) {
            throw new IllegalArgumentException("Unauthorized WebSocket subscription");
        }

        if (!(authentication.getPrincipal() instanceof CustomUserDetails userDetails)) {
            throw new IllegalArgumentException("Unauthorized WebSocket subscription");
        }

        String destination = accessor.getDestination();
        if (destination == null) {
            throw new IllegalArgumentException("Forbidden WebSocket subscription");
        }

        Matcher matcher = CONVERSATION_TOPIC_PATTERN.matcher(destination);
        if (matcher.matches()) {
            Long conversationId = Long.parseLong(matcher.group(1));
            if (!conversationParticipantRepository.existsByConversationIdAndUserId(
                    conversationId,
                    userDetails.getUser().getId())) {
                throw new IllegalArgumentException("Forbidden conversation subscription");
            }
            return;
        }

        Matcher userMatcher = USER_CONVERSATIONS_TOPIC_PATTERN.matcher(destination);
        if (userMatcher.matches()) {
            Long userId = Long.parseLong(userMatcher.group(1));
            if (!userId.equals(userDetails.getUser().getId())) {
                throw new IllegalArgumentException("Forbidden user subscription");
            }
            return;
        }

        Matcher userConversationMatcher = USER_CONVERSATION_TOPIC_PATTERN.matcher(destination);
        if (userConversationMatcher.matches()) {
            Long userId = Long.parseLong(userConversationMatcher.group(1));
            Long conversationId = Long.parseLong(userConversationMatcher.group(2));
            if (!userId.equals(userDetails.getUser().getId())) {
                throw new IllegalArgumentException("Forbidden user subscription");
            }
            if (!conversationParticipantRepository.existsByConversationIdAndUserId(
                    conversationId,
                    userDetails.getUser().getId())) {
                throw new IllegalArgumentException("Forbidden conversation subscription");
            }
            return;
        }

        throw new IllegalArgumentException("Forbidden WebSocket subscription");
    }

}
