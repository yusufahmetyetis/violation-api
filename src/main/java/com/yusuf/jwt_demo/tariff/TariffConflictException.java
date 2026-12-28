package com.yusuf.jwt_demo.tariff;

// İstek düzgün ama mevcut durumla çelişiyor (ör. gişeler farklı otoyollarda). ApiExceptionHandler 409'a çevirir.
public class TariffConflictException extends RuntimeException {

    public TariffConflictException(String message) {
        super(message);
    }
}
