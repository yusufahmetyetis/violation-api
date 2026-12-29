package com.yusuf.jwt_demo.passage;

// Olayın eşleşme durumu. DB'de yazı olarak tutulur. V11'deki CHECK kuralıyla aynı değerler olmalı.
public enum PassageEventStatus {
    PENDING,     // eşini bekliyor
    MATCHED,     // girişi ve çıkışı bulundu, geçiş yazıldı
    UNMATCHED    // süresi içinde eşi bulunamadı
}
