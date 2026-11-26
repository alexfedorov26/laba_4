package org.atv.club.model;

import lombok.Getter;
import lombok.ToString;
import org.atv.club.exception.InvalidPromoCodeException;
import org.atv.club.exception.PromoCodeExpiredException;
import java.time.LocalDate;

@Getter
@ToString
public class PromoCode {
    private final String code;
    private final double discount;
    private final LocalDate expirationDate;

    public PromoCode(String code, double discount, LocalDate expirationDate) {
        if (code == null || !code.matches("[A-Za-z0-9_-]+")
                || !Double.isFinite(discount) || discount < 0 || discount > 100
                || expirationDate == null) {
            throw new InvalidPromoCodeException("Некорректный промокод");
        }
        this.code = code;
        this.discount = discount;
        this.expirationDate = expirationDate;
    }

    public void checkExpiration() throws PromoCodeExpiredException {
        if (expirationDate.isBefore(LocalDate.now())) {
            throw new PromoCodeExpiredException("Промокод просрочен: " + code);
        }
    }
}
