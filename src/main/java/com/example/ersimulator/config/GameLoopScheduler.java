package com.example.ersimulator.config;

import com.example.ersimulator.model.Patient;
import com.example.ersimulator.pattern.facade.EmergencyRoomFacade;
import com.example.ersimulator.service.SimulationManager;
import com.example.ersimulator.repository.PatientRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.List;

// =========================================================================================
// 🔄 OTONOM SİMÜLASYON DÖNGÜSÜ (EMERGENCY GAME LOOP) 🔄
// =========================================================================================
// MİMARİ AÇIKLAMA:
// Gerçek zamanlı bir acil servis (ER) simülasyonu yaratmak için Spring'in @Scheduled 
// anotasyonunu kullanarak otonom bir "Game Loop" (Oyun Döngüsü) mimarisi tasarladık.
// Bu döngü sistemin kalbidir ve her 1 saniyede (1000ms) bir otonom olarak çalışır.
// 
// FACADE ENTEGRASYONU:
// Bu sınıf FACADE deseninin 2. Client'ıdır (1. Client = Controller).
// Veritabanı ve iş mantığını yönetmek yerine, karmaşık işlemleri (taburcu etme, atama)
// Facade üzerinden hallederek kod tekrarını önler ve merkezi yönetime sadık kalır.
// 
// DÖNGÜNÜN 3 ANA GÖREVİ:
// 1. (STATE) Tedavideki hastaların sürelerini 1 sn azaltmak, bitince State'i DISCHARGED yapmak.
// 2. (STRATEGY) Bekleyen hastaları triyaj kurallarına göre sıralayıp müsait doktora atamak.
// 3. Dinlenmeye (Resting) geçen doktorların enerjilerini doldurup sisteme geri kazandırmak.
// =========================================================================================
@Service
public class GameLoopScheduler {

    @Autowired
    private PatientRepository patientRepository;

    @Autowired
    private com.example.ersimulator.repository.DoctorRepository doctorRepository;

    // ─── FACADE: GameLoop da Facade'ın client'idir ───
    @Autowired
    private EmergencyRoomFacade facade;

    @Autowired
    private SimulationManager simulationManager;

    // Her 1000ms (1 saniye) = 1 "tick"
    @Scheduled(fixedRate = 1000)
    public void simulationTick() {
        // Simülasyon duraklatıldıysa hiçbir şey yapma
        if (!simulationManager.isSimulationRunning()) {
            return;
        }

        // ========================================================================
        // ⏩ İŞLEM 1: ZAMAN AKIŞI VE TABURCU ETME (STATE GEÇİŞİ TETİKLEME)
        // ========================================================================
        // AÇIKLAMA: Burada "IN_TREATMENT" durumundaki hastaların 
        // tedavi sürelerini simüle ediyoruz. Süre 0'a indiğinde Facade'ın
        // dischargePatient metodunu çağırıyoruz. Facade ise arka planda:
        // - Decorator deseni ile fatura keser.
        // - State deseni ile hastayı "DISCHARGED" (Taburcu) durumuna alır.
        List<Patient> treatingPatients = patientRepository.findByCurrentStateStr("IN_TREATMENT");
        for (Patient p : treatingPatients) {
            int remaining = p.getTreatmentTimeRemaining();
            if (remaining > 0) {
                p.setTreatmentTimeRemaining(remaining - 1); // Simülasyon zamanını ilerlet
                patientRepository.save(p);
            } else {
                // Süre doldu! Karmaşık taburcu işlemleri için Facade'a devret.
                facade.dischargePatient(p.getId());
            }
        }
        
        // ========================================================================
        // 🩺 İŞLEM 2: BEKLEYEN HASTALARA DOKTOR ATAMA (STRATEGY & STATE)
        // ========================================================================
        // AÇIKLAMA: Döngü her saniye bekleyen (WAITING) hasta var mı 
        // diye kontrol eder. Eğer varsa Facade'a haber verir. Facade kendi içinde 
        // Strategy desenini (Triyaj) çalıştırıp doğru hastayı seçer ve 
        // State desenini tetikleyerek hastayı "IN_TREATMENT" durumuna geçirir.
        List<Patient> waitingPatients = patientRepository.findByCurrentStateStr("WAITING");
        if (!waitingPatients.isEmpty()) {
            facade.assignDoctorToNextPatient();
        }
        
        // ========================================================================
        // 🔋 İŞLEM 3: DOKTOR DİNLENME SİSTEMİ (ENERJİ YENİLEME)
        // ========================================================================
        // AÇIKLAMA: Gerçekçiliği artırmak için doktor yorgunluk mekanizması
        // kurduk. Enerjisi biten doktorlar "Resting" (Dinlenme) durumuna geçer.
        // Bu döngü her saniye dinlenen doktorun enerjisini %5 artırır.
        // %100 olunca doktor otomatik uyanır ve hemen bekleyen hasta varsa alır.
        for (com.example.ersimulator.model.Doctor doc : doctorRepository.findAll()) {
            if (doc.isResting()) {
                int newEnergy = Math.min(100, doc.getEnergyLevel() + 5);
                doc.setEnergyLevel(newEnergy);
                if (newEnergy >= 100) {
                    doc.setResting(false);
                    doc.setAvailable(true); // Artık müsait
                    // Uyandığı an boşta hasta varsa hemen ata
                    facade.assignDoctorToNextPatient();
                }
                doctorRepository.save(doc);
            }
        }
    }
}
