package com.example.ersimulator.pattern.state;

import com.example.ersimulator.model.Patient;

// =========================================================================================
// 🔄 TASARIM DESENİ: STATE (DURUM) DESENİ - HASTA YAŞAM DÖNGÜSÜ 🔄
// =========================================================================================
// TASARIM KARARI:
// Bir hastanın hastanedeki durumu sürekli değişir (Bekliyor -> Tedavide -> Taburcu vb.).
// Eğer bu geçişleri if(durum == "BEKLİYOR") şeklinde yapsaydık, kod spagettiye dönerdi
// ve yeni bir durum eklemek (örn: Karantina) mevcut kodu bozabilirdi (Open/Closed Prensibine aykırı).
// 
// ÇÖZÜM: STATE DESENİ
// Bu interface, tüm durumların uyması gereken kuralları (Sözleşme) belirler.
// 4 adet Concrete State sınıfımız var: WaitingState, QuarantinedState, InTreatmentState, DischargedState.
// Context (Hasta nesnesi) kendi durumunu bilmez, state nesnesine ".nextState()" diyerek işi ona devreder.
// Böylece if-else bloklarından tamamen kurtulduk ve nesne yönelimli (OOP) temiz bir yapı kurduk.
// =========================================================================================
public interface PatientState {
    void nextState(Patient patient);  // Hastayı bir sonraki duruma geçir
    void printStatus();               // Hastanın mevcut durumunu konsola yazdır
}
