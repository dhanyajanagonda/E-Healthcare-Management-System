package com.ehealthcare.config;

import com.ehealthcare.entity.Plan;
import com.ehealthcare.entity.Role;
import com.ehealthcare.entity.User;
import com.ehealthcare.repository.PlanRepository;
import com.ehealthcare.repository.UserRepository;
import com.ehealthcare.service.SlotService;
import com.ehealthcare.util.AppTime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Start-up data, so the website looks alive without adding anything by hand:
 *  - the 6 subscription plans (only if there are none),
 *  - when app.seed.demo is true: 30 demo doctors in 15 specializations (doctor1@ehealth.com ... doctor30@ehealth.com,
 *    password doctor123). A doctor that already exists is left alone, so restarting never creates duplicates.
 *  - every start also tops up the demo doctors' slots for the next 7 days, so there are always free slots to book.
 */
@Component
@Order(2)
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    // name, email, specialization, qualification, years of experience, fee, bio
    private static final String[][] DOCTORS = {
            {"Dr. Anita Sharma", "doctor1@ehealth.com", "Cardiology", "MBBS, MD (Cardiology)", "12", "800", "Experienced cardiologist focused on preventive heart care."},
            {"Dr. Suresh Reddy", "doctor2@ehealth.com", "General Physician", "MBBS, MD (General Medicine)", "9", "400", "Family physician for everyday illnesses and health checkups."},
            {"Dr. Meera Nair", "doctor3@ehealth.com", "Dermatology", "MBBS, MD (Dermatology)", "7", "600", "Skin, hair and nail specialist."},
            {"Dr. Karthik Rao", "doctor4@ehealth.com", "Orthopedics", "MBBS, MS (Orthopedics)", "15", "700", "Joint, bone and sports-injury specialist."},
            {"Dr. Priya Singh", "doctor5@ehealth.com", "Pediatrics", "MBBS, DCH", "10", "500", "Child health and vaccination specialist."},
            {"Dr. Rohit Menon", "doctor6@ehealth.com", "Cardiology", "MBBS, MD, DM (Cardiology)", "14", "900", "Heart rhythm problems, blood pressure and cholesterol care."},
            {"Dr. Lakshmi Prasad", "doctor7@ehealth.com", "General Physician", "MBBS, MD (General Medicine)", "11", "350", "Fever, diabetes, thyroid and lifestyle disease management."},
            {"Dr. Arjun Kapoor", "doctor8@ehealth.com", "Dermatology", "MBBS, MD (Dermatology)", "8", "650", "Acne, pigmentation and allergy-related skin problems."},
            {"Dr. Sunita Joshi", "doctor9@ehealth.com", "Orthopedics", "MBBS, MS (Orthopedics)", "10", "750", "Back pain, arthritis and fracture care."},
            {"Dr. Imran Qureshi", "doctor10@ehealth.com", "Pediatrics", "MBBS, MD (Pediatrics)", "13", "550", "Newborn care, growth and childhood infections."},
            {"Dr. Kavitha Iyer", "doctor11@ehealth.com", "Gynecology", "MBBS, MS (Obstetrics & Gynecology)", "14", "700", "Pregnancy care, PCOS and women's health."},
            {"Dr. Sneha Deshmukh", "doctor12@ehealth.com", "Gynecology", "MBBS, DGO", "8", "650", "Antenatal checkups and menstrual health."},
            {"Dr. Vivek Agarwal", "doctor13@ehealth.com", "Neurology", "MBBS, MD, DM (Neurology)", "16", "1000", "Headache, epilepsy and nerve disorders."},
            {"Dr. Nandini Rao", "doctor14@ehealth.com", "Neurology", "MBBS, MD, DM (Neurology)", "9", "900", "Stroke recovery, migraine and memory problems."},
            {"Dr. Harish Babu", "doctor15@ehealth.com", "ENT", "MBBS, MS (ENT)", "12", "500", "Ear, nose and throat conditions, sinus and hearing."},
            {"Dr. Pooja Mehta", "doctor16@ehealth.com", "ENT", "MBBS, DNB (ENT)", "6", "450", "Tonsil, voice and allergy-related problems."},
            {"Dr. Ramesh Naidu", "doctor17@ehealth.com", "Ophthalmology", "MBBS, MS (Ophthalmology)", "18", "600", "Cataract, glaucoma and general eye care."},
            {"Dr. Farah Khan", "doctor18@ehealth.com", "Ophthalmology", "MBBS, MD (Ophthalmology)", "7", "550", "Vision correction and eye strain."},
            {"Dr. Aditya Verma", "doctor19@ehealth.com", "Psychiatry", "MBBS, MD (Psychiatry)", "11", "800", "Stress, anxiety, depression and sleep problems."},
            {"Dr. Shalini Das", "doctor20@ehealth.com", "Psychiatry", "MBBS, DPM", "9", "750", "Counselling and mental wellness."},
            {"Dr. Manoj Kumar", "doctor21@ehealth.com", "Dentistry", "BDS, MDS", "10", "400", "Root canal, braces and dental implants."},
            {"Dr. Divya Reddy", "doctor22@ehealth.com", "Dentistry", "BDS", "6", "350", "Cleaning, fillings and routine dental care."},
            {"Dr. Prakash Rao", "doctor23@ehealth.com", "Urology", "MBBS, MS, MCh (Urology)", "17", "850", "Kidney stones, prostate and urinary problems."},
            {"Dr. Sandeep Gill", "doctor24@ehealth.com", "Urology", "MBBS, MS (Urology)", "12", "800", "Urinary infections and men's health."},
            {"Dr. Anjali Bose", "doctor25@ehealth.com", "Gastroenterology", "MBBS, MD, DM (Gastroenterology)", "13", "900", "Acidity, liver and digestive disorders."},
            {"Dr. Venkat Raman", "doctor26@ehealth.com", "Gastroenterology", "MBBS, MD, DM (Gastroenterology)", "15", "950", "Stomach pain, IBS and endoscopy."},
            {"Dr. Rekha Pillai", "doctor27@ehealth.com", "Endocrinology", "MBBS, MD, DM (Endocrinology)", "12", "850", "Diabetes, thyroid and hormone disorders."},
            {"Dr. Tarun Malhotra", "doctor28@ehealth.com", "Endocrinology", "MBBS, MD (Medicine), DM", "10", "800", "Weight management and metabolic health."},
            {"Dr. Ibrahim Syed", "doctor29@ehealth.com", "Pulmonology", "MBBS, MD (Pulmonology)", "14", "800", "Asthma, COPD and breathing problems."},
            {"Dr. Geeta Chowdhury", "doctor30@ehealth.com", "Pulmonology", "MBBS, DTCD", "11", "750", "Chronic cough, allergies and sleep apnea."},
    };

    private static final String[] CLINICS = {
            "City Care Clinic, Main Road", "Sunrise Health Centre, Gandhi Nagar", "Apollo Care Point, Station Road",
            "Lotus Medical Centre, Market Street", "Green Cross Clinic, College Road"
    };

    private final PlanRepository plans;
    private final UserRepository users;
    private final SlotService slotService;
    private final PasswordEncoder encoder;
    private final AppTime time;
    private final boolean seedDemo;

    public DataSeeder(PlanRepository plans, UserRepository users, SlotService slotService, PasswordEncoder encoder,
                      AppTime time, @Value("${app.seed.demo}") boolean seedDemo) {
        this.plans = plans;
        this.users = users;
        this.slotService = slotService;
        this.encoder = encoder;
        this.time = time;
        this.seedDemo = seedDemo;
    }

    @Override
    public void run(String... args) {
        if (plans.count() == 0) {
            addPlan("Starter Plan", 199, 15, 1, "Try us out with a single consultation.");
            addPlan("Basic Plan", 499, 30, 3, "Ideal for occasional consultations.");
            addPlan("Standard Plan", 749, 60, 6, "A balanced plan for regular checkups.");
            addPlan("Premium Plan", 999, 90, 10, "Best value for regular healthcare needs.");
            addPlan("Family Plus Plan", 1499, 180, 20, "Plenty of consultations for the whole family.");
            addPlan("Annual Elite Plan", 2499, 365, 40, "A full year of worry-free healthcare.");
            log.info("Created the default subscription plans");
        }
        if (!seedDemo) {
            return;
        }
        int created = 0;
        for (int i = 0; i < DOCTORS.length; i++) {
            String[] d = DOCTORS[i];
            User doctor = users.findByEmailIgnoreCase(d[1]).orElse(null);
            if (doctor == null) {
                doctor = addDoctor(d, i);
                created++;
            }
            if (doctor.getRole() == Role.DOCTOR) {
                topUpSlots(doctor.getId());
            }
        }
        log.info("Demo doctors ready ({} new, password doctor123); slots filled for the next 7 days", created);
    }

    private void addPlan(String name, double price, int days, int limit, String description) {
        Plan p = new Plan();
        p.setName(name);
        p.setPrice(price);
        p.setValidityDays(days);
        p.setConsultationLimit(limit);
        p.setDescription(description);
        p.setActive(true);
        plans.save(p);
    }

    private User addDoctor(String[] d, int index) {
        User u = new User();
        u.setName(d[0]);
        u.setEmail(d[1]);
        u.setPassword(encoder.encode("doctor123"));
        u.setPhone("90000" + String.format("%05d", 10 + index));
        u.setRole(Role.DOCTOR);
        u.setActive(true);
        u.setSpecialization(d[2]);
        u.setQualification(d[3]);
        u.setExperienceYears(Integer.valueOf(d[4]));
        u.setConsultationFee(Double.valueOf(d[5]));
        u.setBio(d[6]);
        u.setClinicAddress(CLINICS[index % CLINICS.length]);
        return users.save(u);
    }

    /** Morning and evening slots for today and the next 6 days. Existing or overlapping slots are skipped. */
    private void topUpSlots(Long doctorId) {
        LocalDate today = time.today();
        for (int i = 0; i < 7; i++) {
            LocalDate day = today.plusDays(i);
            slotService.generate(doctorId, day, LocalTime.of(10, 0), LocalTime.of(13, 0), 30);
            slotService.generate(doctorId, day, LocalTime.of(16, 0), LocalTime.of(18, 0), 30);
        }
    }
}
