package com.amine.taskflow.realtime;

import com.amine.taskflow.board.BoardAccess;
import com.amine.taskflow.common.exception.ApiException;
import com.amine.taskflow.member.Role;
import java.security.Principal;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

/**
 * Guards everything a client sends: the access token is verified on CONNECT, the right to see the
 * board on SUBSCRIBE, and clients never publish (the broker would relay a forged event as ours).
 */
@Component
@RequiredArgsConstructor
class StompSecurityInterceptor implements ChannelInterceptor {

    private static final String USER_NOTIFICATIONS = "/user" + Destinations.NOTIFICATIONS;

    private final JwtDecoder jwtDecoder;
    private final BoardAccess boardAccess;
    private final SessionRegistry sessions;

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null || accessor.getCommand() == null) {
            return message;
        }
        StompCommand command = accessor.getCommand();
        if (command == StompCommand.CONNECT || command == StompCommand.STOMP) {
            authenticate(accessor);
        } else if (command == StompCommand.SUBSCRIBE) {
            authorize(accessor.getUser(), accessor.getDestination());
        } else if (command == StompCommand.SEND) {
            throw ApiException.forbidden("Les clients ne publient pas de messages");
        }
        return message;
    }

    private void authenticate(StompHeaderAccessor accessor) {
        String header = accessor.getFirstNativeHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            throw ApiException.unauthorized("Jeton absent");
        }
        try {
            JwtAuthenticationToken user = new JwtAuthenticationToken(jwtDecoder.decode(header.substring(7)));
            accessor.setUser(user);
            sessions.authenticated(accessor.getSessionId(), Long.valueOf(user.getName()));
        } catch (JwtException e) {
            throw ApiException.unauthorized("Jeton invalide ou expiré");
        }
    }

    private void authorize(Principal user, String destination) {
        if (user == null) {
            throw ApiException.unauthorized("Connexion non authentifiée");
        }
        if (USER_NOTIFICATIONS.equals(destination)) {
            return;
        }
        // an exact match: the broker would accept patterns such as /topic/**
        Long boardId = Destinations.boardOf(destination)
                .orElseThrow(() -> ApiException.forbidden("Destination inconnue"));
        boardAccess.require(boardId, Long.valueOf(user.getName()), Role.VIEWER);
    }
}
