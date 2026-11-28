package com.college.events;

import com.college.events.model.*;
import com.college.events.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

/**
 * Seeds default categories and the admin account on every start (if missing),
 * plus a realistic demo data set when app.seed-demo-data=true. Four upcoming demo
 * events are ensured on every start so an older database still has events to browse.
 */
@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;
    private final EventRepository eventRepository;
    private final EventApprovalRepository approvalRepository;
    private final EventRegistrationRepository registrationRepository;
    private final AttendanceRepository attendanceRepository;
    private final CertificateRepository certificateRepository;
    private final FeedbackRepository feedbackRepository;
    private final NotificationRepository notificationRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.seed-demo-data:true}")
    private boolean seedDemoData;

    public DataInitializer(CategoryRepository categoryRepository, UserRepository userRepository,
                           EventRepository eventRepository, EventApprovalRepository approvalRepository,
                           EventRegistrationRepository registrationRepository, AttendanceRepository attendanceRepository,
                           CertificateRepository certificateRepository, FeedbackRepository feedbackRepository,
                           NotificationRepository notificationRepository, PasswordEncoder passwordEncoder) {
        this.categoryRepository = categoryRepository;
        this.userRepository = userRepository;
        this.eventRepository = eventRepository;
        this.approvalRepository = approvalRepository;
        this.registrationRepository = registrationRepository;
        this.attendanceRepository = attendanceRepository;
        this.certificateRepository = certificateRepository;
        this.feedbackRepository = feedbackRepository;
        this.notificationRepository = notificationRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        seedCategories();
        User admin = seedAdminUser();
        if (seedDemoData) {
            if (eventRepository.count() == 0) seedDemoData(admin);
            seedUpcomingDemoEvents(admin);
        }
    }

    private void seedCategories() {
        if (categoryRepository.count() == 0) {
            List<Category> categories = List.of(
                    Category.builder().name("Technical").description("Technical events, hackathons, and coding competitions").build(),
                    Category.builder().name("Cultural").description("Cultural events, fests, and performances").build(),
                    Category.builder().name("Sports").description("Sports tournaments and athletic events").build(),
                    Category.builder().name("Workshops").description("Skill-building workshops and training sessions").build(),
                    Category.builder().name("Seminars").description("Academic seminars and guest lectures").build()
            );
            categoryRepository.saveAll(categories);
            log.info("Seeded {} default categories", categories.size());
        }
    }

    private User seedAdminUser() {
        return userRepository.findByEmail("admin@college.edu").orElseGet(() -> {
            log.info("Default admin created: admin@college.edu / Admin@123");
            return userRepository.save(User.builder()
                    .name("System Admin")
                    .email("admin@college.edu")
                    .password(passwordEncoder.encode("Admin@123"))
                    .department("Administration")
                    .role(User.Role.ADMIN)
                    .build());
        });
    }

    private User user(String name, String email, String password, String dept, String phone, User.Role role) {
        return userRepository.findByEmail(email).orElseGet(() -> userRepository.save(User.builder()
                .name(name).email(email).password(passwordEncoder.encode(password))
                .department(dept).phone(phone).role(role).build()));
    }

    private Category category(String name) {
        return categoryRepository.findByName(name)
                .orElseGet(() -> categoryRepository.save(Category.builder().name(name).build()));
    }

    private Event event(String title, String description, LocalDate date, int startHour, int endHour, String venue,
                        int capacity, String category, User organizer, Event.EventStatus status,
                        EventApproval.ApprovalStatus approval, User admin) {
        Event e = eventRepository.save(Event.builder()
                .title(title).description(description).eventDate(date)
                .startTime(LocalTime.of(startHour, 0)).endTime(LocalTime.of(endHour, 0))
                .venue(venue).maxCapacity(capacity)
                .registrationDeadline(date)
                .status(status).category(category(category)).organizer(organizer).build());
        boolean reviewed = approval != EventApproval.ApprovalStatus.PENDING;
        approvalRepository.save(EventApproval.builder()
                .event(e).status(approval)
                .reviewedBy(reviewed ? admin : null)
                .reviewedAt(reviewed ? LocalDateTime.now() : null)
                .reviewComments(reviewed ? "Looks good, approved." : null)
                .build());
        return e;
    }

    private EventRegistration register(User student, Event event) {
        return registrationRepository.save(EventRegistration.builder()
                .student(student).event(event).status(EventRegistration.RegistrationStatus.REGISTERED).build());
    }

    private void present(EventRegistration r, User coordinator) {
        attendanceRepository.save(Attendance.builder()
                .eventRegistration(r).status(Attendance.AttendanceStatus.PRESENT)
                .markedAt(LocalDateTime.now()).markedBy(coordinator)
                .checkInMethod(Attendance.CheckInMethod.MANUAL).build());
    }

    private void notify(User to, String title, String message, Notification.NotificationType type) {
        notificationRepository.save(Notification.builder().recipient(to).title(title).message(message).type(type).build());
    }

    private void seedUpcomingDemoEvents(User admin) {
        LocalDate today = LocalDate.now();
        User coordinator = user("Priya Sharma", "coordinator@college.edu", "Coord@123",
                "Computer Science", "9876543210", User.Role.COORDINATOR);

        ensureUpcomingDemoEvent("Campus Live Quiz Challenge",
                "A fast-paced live quiz covering technology, science, campus life, and general knowledge.\n\n"
                        + "ROUNDS: Warm-up, visual clues, rapid-fire, and a final buzzer round. Scores appear on a live leaderboard after each round.\n"
                        + "HOW TO JOIN: Register individually; teams of up to three are formed at check-in. Bring your student ID and a phone or laptop for the answer platform. A practice round explains how to play.\n"
                        + "No specialist knowledge is required. Students from every department are welcome.",
                today.plusDays(5), 15, 17, "Central Lecture Hall", 90, "Technical", coordinator, admin);
        ensureUpcomingDemoEvent("Web Design Sprint",
                "A friendly, team-based design sprint: turn a campus-life problem into a clear, clickable website prototype.\n\n"
                        + "FORMAT: Brief problem introduction, guided sketching, prototype-building time, and short team presentations. Judges will consider usability, clarity, and originality.\n"
                        + "BRING: A laptop if you have one. Design experience is not required, and teams can be formed at check-in. All departments are welcome.",
                today.plusDays(12), 10, 13, "Innovation Lab, Block B", 60, "Workshops", coordinator, admin);
        ensureUpcomingDemoEvent("Campus Photography Walk",
                "Explore campus through a guided photo walk and capture student life, architecture, nature, or everyday campus moments.\n\n"
                        + "FORMAT: A short briefing is followed by a guided photography walk and a closing gallery review. Phone cameras are welcome; no special equipment is required.\n"
                        + "Bring your student ID and a charged phone or camera. Participants should follow campus access and photography guidelines.",
                today.plusDays(19), 9, 12, "Meet at the Main Gate", 50, "Cultural", coordinator, admin);
        ensureUpcomingDemoEvent("Startup Idea Pitch Day",
                "Share a practical idea that could improve student life, campus services, or the wider community.\n\n"
                        + "FORMAT: Each participant or team gives a short pitch, followed by questions and feedback from a review panel. You may present with slides, a sketch, or a simple prototype.\n"
                        + "Open to students from all courses and years. Early-stage ideas are encouraged; a finished business plan is not required.",
                today.plusDays(26), 14, 17, "Seminar Hall 1", 80, "Seminars", coordinator, admin);
    }

    private void ensureUpcomingDemoEvent(String title, String description, LocalDate date,
                                        int startHour, int endHour, String venue, int capacity,
                                        String categoryName, User coordinator, User admin) {
        Event event = eventRepository.findByTitle(title).orElse(null);
        if (event == null) {
            event(title, description, date, startHour, endHour, venue, capacity, categoryName,
                    coordinator, Event.EventStatus.UPCOMING, EventApproval.ApprovalStatus.APPROVED, admin);
            log.info("Seeded upcoming demo event: {}", title);
            return;
        }

        // These named records are demo-only. Move expired examples forward so they
        // remain useful in a long-lived demo database, without changing real events.
        if (event.getStatus() == Event.EventStatus.CANCELLED) return;
        EventApproval approval = approvalRepository.findByEventId(event.getId()).orElse(null);
        if (approval != null && approval.getStatus() == EventApproval.ApprovalStatus.REJECTED) return;

        if (event.getEventDate().isBefore(LocalDate.now())
                || event.getStatus() == Event.EventStatus.COMPLETED) {
            event.setEventDate(date);
            event.setRegistrationDeadline(date);
            event.setStatus(Event.EventStatus.UPCOMING);
            eventRepository.save(event);
        }

        if (approval == null) {
            approval = EventApproval.builder().event(event)
                    .status(EventApproval.ApprovalStatus.APPROVED)
                    .reviewedBy(admin).reviewedAt(LocalDateTime.now())
                    .reviewComments("Approved demo event.").build();
        } else if (approval.getStatus() == EventApproval.ApprovalStatus.PENDING) {
            approval.setStatus(EventApproval.ApprovalStatus.APPROVED);
            approval.setReviewedBy(admin);
            approval.setReviewedAt(LocalDateTime.now());
            approval.setReviewComments("Approved demo event.");
        }
        approvalRepository.save(approval);
    }

    private void seedDemoData(User admin) {
        LocalDate today = LocalDate.now();
        var A = EventApproval.ApprovalStatus.APPROVED;
        var UP = Event.EventStatus.UPCOMING;

        User coordinator = user("Priya Sharma", "coordinator@college.edu", "Coord@123",
                "Computer Science", "9876543210", User.Role.COORDINATOR);
        User rahul = user("Rahul Kumar", "student@college.edu", "Student@123",
                "Computer Science", "9123456780", User.Role.STUDENT);
        User anita = user("Anita Rao", "anita@college.edu", "Student@123",
                "Electronics", "9988776655", User.Role.STUDENT);

        Event hackathon = event("CodeSprint Hackathon 2026",
                "A 10-hour, hands-on team hackathon focused on solving a real campus problem.\n\n"
                        + "CHALLENGE: Choose a problem in campus life, sustainability, accessibility, or student services and build a working software or hardware prototype.\n"
                        + "FORMAT: Teams of 2-4 students. The day includes team check-in, a short idea pitch, build time, mentor check-ins, and final demos to the judging panel.\n"
                        + "JUDGING: Projects are reviewed for usefulness, originality, execution, and presentation. Awards go to the top three teams.\n"
                        + "BRING: Your laptop, charger, student ID, and any specialist equipment your team needs. Wi-Fi and meals are provided. Open to students from all departments; beginners are welcome.",
                today.plusDays(14), 9, 19, "Main Computer Lab, Block A", 60, "Technical", coordinator, UP, A, admin);
        event("Utsav - Annual Cultural Fest",
                "A full day celebrating student creativity, music, dance, theatre, and visual art. Open to all departments and year groups.\n\n"
                        + "PROGRAM: Morning opening ceremony and performances, followed by dance and music showcases. Afternoon features drama, spoken word, and the student art exhibition. The day closes with a campus-wide finale.\n"
                        + "PARTICIPATE: Register as a performer or attend as an audience member. Group acts should have one student representative for coordination.\n"
                        + "VENUE: Open Air Auditorium. Please arrive early for seating; performers should check in with the event desk before their slot.",
                today.plusDays(21), 10, 18, "Open Air Auditorium", 300, "Cultural", coordinator, UP, A, admin);
        event("Inter-Department Cricket Tournament",
                "A one-day T10 knockout tournament bringing college departments together for a day of cricket.\n\n"
                        + "FORMAT: Register as an individual player. Teams are formed from the department entries, and matches follow a knockout bracket. Each match is limited to 10 overs per side.\n"
                        + "CHECK-IN: Players must arrive before the opening draw so teams and the match schedule can be confirmed. Bring your student ID and cricket gear.\n"
                        + "Spectators are welcome in the marked viewing area. The tournament will follow the referee's safety and match-day instructions.",
                today.plusDays(10), 8, 16, "College Sports Ground", 44, "Sports", coordinator, UP, A, admin);
        Event workshop = event("Cloud Computing Hands-on Workshop",
                "A beginner-friendly, instructor-led lab where you will prepare, deploy, and verify a small web application in a cloud environment.\n\n"
                        + "AGENDA: Cloud basics and service models; create and configure a starter application; deploy it; review access, monitoring, and cleanup. Time is reserved for questions and troubleshooting.\n"
                        + "PREPARATION: Bring a laptop and charger. Basic familiarity with web applications is helpful, but no cloud experience is required. Follow the instructor's account and security guidance during the lab.\n"
                        + "You will leave with a deployment checklist and links to continue learning.",
                today, 10, 13, "Seminar Hall 2", 40, "Workshops", coordinator, UP, A, admin);
        Event lecture = event("AI in Healthcare - Guest Lecture",
                "An industry guest lecture exploring how machine learning supports healthcare teams, from medical-image analysis to clinical decision support.\n\n"
                        + "SESSION: The speaker will introduce practical diagnostic use cases, discuss how models are evaluated, and examine data quality, privacy, bias, and the role of clinicians. A question-and-answer period follows the talk.\n"
                        + "SUITABLE FOR: Students interested in computing, medicine, life sciences, and responsible AI. No machine-learning background is required. Please arrive a few minutes early for seating.",
                today.minusDays(7), 14, 16, "Main Auditorium", 150, "Seminars", coordinator,
                Event.EventStatus.COMPLETED, A, admin);
        event("Campus Live Quiz Challenge",
                "A fast-paced, live, team-based quiz covering technology, science, campus life, and general knowledge. Questions appear round by round, and teams submit answers before the timer ends.\n\n"
                        + "ROUNDS: Warm-up, visual clues, rapid-fire, and a final buzzer round. Scores are shown on the live leaderboard after each round.\n"
                        + "HOW TO JOIN: Register individually; teams of up to three are formed at check-in. Bring your student ID and a phone or laptop for the answer platform. A short practice round will explain how it works.\n"
                        + "The top-scoring teams will be recognized at the closing. No specialist knowledge is required; all students are welcome.",
                today.plusDays(7), 15, 17, "Central Lecture Hall", 90, "Technical", coordinator, UP, A, admin);
        event("Robotics Expo",
                "A student showcase of robots and automation projects, including line followers, assistive devices, and demonstration drones.\n\n"
                        + "WHAT TO SEE: Live project demonstrations, short team presentations, and a visitor question-and-answer session. Project teams will explain the design choices and challenges behind their builds.\n"
                        + "VISITORS: Open to all departments. Please follow floor markings and stay behind demonstration barriers. Drone demonstrations will take place only in the designated area and under organizer supervision.\n"
                        + "This event is awaiting admin approval; its listing and registration will become available after approval.",
                today.plusDays(30), 10, 17, "Exhibition Hall", 80, "Technical", coordinator, UP,
                EventApproval.ApprovalStatus.PENDING, admin);

        // Upcoming: Rahul is registered for the hackathon
        register(rahul, hackathon);

        // Today: both students registered - coordinator can mark attendance live in the demo
        register(rahul, workshop);
        register(anita, workshop);

        // Completed: both attended; Rahul already has a certificate and gave feedback,
        // Anita is waiting for her certificate (coordinator can issue it in the demo)
        EventRegistration rahulLecture = register(rahul, lecture);
        EventRegistration anitaLecture = register(anita, lecture);
        present(rahulLecture, coordinator);
        present(anitaLecture, coordinator);
        String certNo = "CERT-" + lecture.getId() + "-" + rahul.getId() + "-DEMO0001";
        certificateRepository.save(Certificate.builder()
                .eventRegistration(rahulLecture).certificateNumber(certNo).issueDate(today.minusDays(6))
                .filePath("/api/certificates/" + certNo + "/pdf").build());
        feedbackRepository.save(Feedback.builder()
                .student(rahul).event(lecture).rating(5)
                .comments("Very insightful session, loved the real-world case studies!").build());

        notify(rahul, "Welcome to College Events!", "Browse upcoming events and register with one click.",
                Notification.NotificationType.REGISTRATION_SUCCESS);
        notify(rahul, "Certificate issued: " + lecture.getTitle(),
                "Your participation certificate is ready. Certificate No: " + certNo,
                Notification.NotificationType.CERTIFICATE_ISSUED);
        notify(admin, "New event awaiting approval: Robotics Expo",
                coordinator.getName() + " submitted \"Robotics Expo\". Please review it.",
                Notification.NotificationType.SCHEDULE_CHANGED);

        log.info("Demo data created. Logins: coordinator@college.edu / Coord@123, "
                + "student@college.edu / Student@123, anita@college.edu / Student@123");
    }
}
