package com.medrecord.seed;

import com.medrecord.domain.ConsentPolicy;
import com.medrecord.domain.ConsentPolicyRepository;
import com.medrecord.domain.PatientRecord;
import com.medrecord.domain.PatientRecordRepository;
import com.medrecord.domain.RecordVersion;
import com.medrecord.domain.RecordVersionRepository;
import com.medrecord.security.AppUser;
import com.medrecord.security.AppUserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Component
public class DataSeeder implements CommandLineRunner {
    private final AppUserRepository users;
    private final PatientRecordRepository patients;
    private final RecordVersionRepository versions;
    private final ConsentPolicyRepository consents;
    private final PasswordEncoder encoder;

    public DataSeeder(
            AppUserRepository users,
            PatientRecordRepository patients,
            RecordVersionRepository versions,
            ConsentPolicyRepository consents,
            PasswordEncoder encoder) {
        this.users = users;
        this.patients = patients;
        this.versions = versions;
        this.consents = consents;
        this.encoder = encoder;
    }

    @Override
    public void run(String... args) {
        if (users.count() == 0) {
            String hash = encoder.encode("MedRecord!2026");
            users.save(new AppUser("provider@medrecord.local", hash, "Dr. Priya Nair", "PROVIDER", "ORG-GENERAL-HOSP", "Metro General Hospital"));
            users.save(new AppUser("partner@medrecord.local", hash, "Dr. Arjun Mehta", "EXTERNAL_PROVIDER", "ORG-CITY-CLINIC", "City Diagnostic Clinic"));
            users.save(new AppUser("admin@medrecord.local", hash, "HIM Privacy Officer", "ADMIN", "ORG-GENERAL-HOSP", "Metro General Hospital"));
        }

        if (patients.count() == 0) {
            PatientRecord p1 = new PatientRecord();
            p1.setFhirId("pat-1001");
            p1.setGivenName("Ananya");
            p1.setFamilyName("Rao");
            p1.setBirthDate("1988-04-12");
            p1.setGender("female");
            p1.setBloodType("O+");
            p1.setAllergiesJson("[\"Penicillin\"]");
            p1.setConditionsJson("[\"Type 2 Diabetes\", \"Mild Hypertension\"]");
            p1.setMedicationsJson("[\"Metformin 500mg\", \"Lisinopril 10mg\"]");
            p1.setCustodianOrgId("ORG-GENERAL-HOSP");
            p1.setCurrentVersion(1);
            PatientRecord saved1 = patients.save(p1);
            versions.save(new RecordVersion(saved1.getId(), 1, "{\"resourceType\":\"Patient\",\"id\":\"pat-1001\"}",
                    "Initial intake summary", "provider@medrecord.local", "Metro General Hospital"));

            ConsentPolicy policy = new ConsentPolicy();
            policy.setPatientRecordId(saved1.getId());
            policy.setGranteeOrgId("ORG-CITY-CLINIC");
            policy.setGranteeOrgName("City Diagnostic Clinic");
            policy.setScope("EXPORT");
            policy.setStatus("ACTIVE");
            policy.setExpiresAt(Instant.now().plus(90, ChronoUnit.DAYS));
            policy.setGrantedByEmail("provider@medrecord.local");
            consents.save(policy);

            PatientRecord p2 = new PatientRecord();
            p2.setFhirId("pat-1002");
            p2.setGivenName("Vikram");
            p2.setFamilyName("Desai");
            p2.setBirthDate("1975-11-03");
            p2.setGender("male");
            p2.setBloodType("B+");
            p2.setAllergiesJson("[\"Sulfa drugs\"]");
            p2.setConditionsJson("[\"Atrial Fibrillation\"]");
            p2.setMedicationsJson("[\"Apixaban 5mg\"]");
            p2.setCustodianOrgId("ORG-GENERAL-HOSP");
            p2.setCurrentVersion(1);
            PatientRecord saved2 = patients.save(p2);
            versions.save(new RecordVersion(saved2.getId(), 1, "{\"resourceType\":\"Patient\",\"id\":\"pat-1002\"}",
                    "Cardiology baseline record", "provider@medrecord.local", "Metro General Hospital"));
        }
    }
}
