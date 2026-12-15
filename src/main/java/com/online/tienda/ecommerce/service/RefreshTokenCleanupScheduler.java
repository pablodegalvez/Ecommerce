package com.online.tienda.ecommerce.service;


import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class RefreshTokenCleanupScheduler {

    private final RefreshTokenService refreshTokenService;

    @Scheduled(cron = "${app.refresh-token.cleanup-cron:0 0 3 * * *}") //Elimina tokens expirados cada día a las 3:00
    public void purgeExpiredRefreshTokens() {
        int deleted = refreshTokenService.purgeExpiredRefreshTokens();
        log.info("Refresh token cleanup completed. Deleted {} expired tokens", deleted);
    }

}
