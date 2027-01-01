package com.davidepinna.ticketstream.service;

import com.davidepinna.ticketstream.models.SeatStatusMessage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Service
public class SeatService {

    @Autowired
    private StringRedisTemplate redisTemplate;

    @Autowired
    private SimpMessagingTemplate messagingTemplate; // Para enviar WebSockets

    // Intenta bloquear una butaca por 5 minutos
    public boolean lockSeat(String seatId, String username) {
        String redisKey = "seat:lock:" + seatId;

        // setIfAbsent es la clave: Solo se guarda si NO existe (evita colisiones si 2 personas clican a la vez)
        Boolean success = redisTemplate.opsForValue().setIfAbsent(redisKey, username, 5, TimeUnit.MINUTES);

        if (Boolean.TRUE.equals(success)) {
            // ¡Bloqueo exitoso! Avisamos a TODOS los clientes conectados
            messagingTemplate.convertAndSend("/topic/seats",
                    new SeatStatusMessage(seatId, "LOCKED", username));
            return true;
        }
        return false; // Alguien fue más rápido
    }

    // Cuando el usuario paga, confirmamos la compra
    public void confirmPurchase(String seatId, String username) {
        String redisKey = "seat:lock:" + seatId;
        String lockOwner = redisTemplate.opsForValue().get(redisKey);

        if (username.equals(lockOwner)) {
            // 1. Guardar en PostgreSQL (Lógica de BD aquí)

            // 2. Borrar el bloqueo temporal
            redisTemplate.delete(redisKey);

            // 3. Avisar por WebSocket que la butaca está VENDIDA
            messagingTemplate.convertAndSend("/topic/seats",
                    new SeatStatusMessage(seatId, "SOLD", username));
        } else {
            throw new RuntimeException("No tienes el bloqueo de esta butaca o ha expirado");
        }
    }
}
