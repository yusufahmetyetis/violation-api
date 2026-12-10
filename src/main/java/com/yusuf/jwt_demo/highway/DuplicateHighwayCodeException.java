package com.yusuf.jwt_demo.highway;

// Aynı kodla ikinci otoyol eklenmeye çalışılınca fırlatılır. 4. adımda 409'a çevrilecek.
// Kullanıcının gönderdiği kodu mesaja yazmıyoruz: girdiyi cevaba geri yansıtmak gereksiz risk.
public class DuplicateHighwayCodeException extends RuntimeException {

    public DuplicateHighwayCodeException() {
        super("Bu kod başka bir otoyolda kullanılıyor");
    }
}