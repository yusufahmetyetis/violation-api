package com.yusuf.jwt_demo.tariff;

// Aynı giriş, çıkış ve sınıf için ikinci tarife istenince fırlatılır. ApiExceptionHandler 409'a çevirir.
public class DuplicateTariffException extends RuntimeException {

    public DuplicateTariffException() {
        super("Bu giriş, çıkış ve araç sınıfı için zaten tarife var");
    }
}
