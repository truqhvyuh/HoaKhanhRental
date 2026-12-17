package com.hoakhanh.rental.controller.improvement;

import com.hoakhanh.rental.model.entity.account.Role;
import com.hoakhanh.rental.model.entity.account.User;
import com.hoakhanh.rental.service.account.CurrentUserService;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

@RestController
@RequestMapping("/api/v1")
public class ImprovementController {
    private final JdbcTemplate jdbc;
    private final CurrentUserService currentUser;

    public ImprovementController(JdbcTemplate jdbc, CurrentUserService currentUser) {
        this.jdbc = jdbc;
        this.currentUser = currentUser;
    }

    public record ReasonRequest(String reason) {}
    public record EmailRequest(String email) {}
    public record ConversationRequest(Long roomId, String message) {}
    public record MessageRequest(String body) {}
    public record ReviewRequest(Long tenancyId, Integer rating, String comment) {}
    public record ExpenseRequest(Long areaId, String category, BigDecimal amount,
                                 LocalDate expenseMonth, String note) {}
    public record OnlinePaymentRequest(Long invoiceId, BigDecimal amount) {}

    private ResponseStatusException err(HttpStatus s, String m) {
        return new ResponseStatusException(s, m);
    }
    private Map<String, Object> one(String sql, Object... args) {
        var rows = jdbc.queryForList(sql, args);
        if (rows.isEmpty()) throw err(HttpStatus.NOT_FOUND, "Không tìm thấy dữ liệu");
        return rows.get(0);
    }
    private void notify(Long userId, String type, String title, String body, String link) {
        if (userId == null) return;
        jdbc.update("INSERT INTO notifications(user_id,type,title,body,link) VALUES (?,?,?,?,?)",
                userId, type, title, body, link);
    }
    private boolean managerOfArea(Long userId, Long areaId) {
        Long n = jdbc.queryForObject(
            "SELECT count(*) FROM area_managers WHERE manager_id=? AND area_id=? AND active=TRUE",
            Long.class, userId, areaId);
        return n != null && n > 0;
    }

    // FR-11 gia han tin
    @PostMapping("/landlord/rooms/{id}/renew")
    @Transactional
    public Map<String, Object> renew(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        User user = currentUser.requireRole(jwt, Role.LANDLORD);
        int updated = jdbc.update(
            "UPDATE rooms SET listing_expires_at=GREATEST(COALESCE(listing_expires_at,now()),now())+interval '30 days', " +
            "visibility_status=CASE WHEN moderation_status='APPROVED' AND occupancy_status='AVAILABLE' THEN 'VISIBLE' ELSE visibility_status END, listing_reminded_at=NULL " +
            "WHERE id=? AND landlord_id=? AND deleted_at IS NULL AND removed_at IS NULL", id, user.getId());
        if (updated == 0) throw err(HttpStatus.NOT_FOUND, "Không tìm thấy tin đăng");
        return one("SELECT id, listing_expires_at, visibility_status FROM rooms WHERE id=?", id);
    }

    // FR-10 go tin vi pham khong khoi phuc
    @PostMapping("/admin/rooms/{id}/remove")
    @Transactional
    public Map<String, Object> remove(@PathVariable Long id, @RequestBody ReasonRequest req,
                                      @AuthenticationPrincipal Jwt jwt) {
        currentUser.requireRole(jwt, Role.ADMIN);
        if (req.reason() == null || req.reason().isBlank())
            throw err(HttpStatus.BAD_REQUEST, "Cần nhập lý do gỡ tin");
        var room = one("SELECT landlord_id,title FROM rooms WHERE id=? AND deleted_at IS NULL", id);
        jdbc.update("UPDATE rooms SET moderation_status='REMOVED', visibility_status='HIDDEN', removed_at=now(), removal_reason=? WHERE id=?",
                req.reason().trim(), id);
        notify(((Number) room.get("landlord_id")).longValue(), "LISTING_REMOVED",
                "Tin đăng đã bị gỡ", "Tin \"" + room.get("title") + "\" bị gỡ. Lý do: " + req.reason().trim(),
                "/landlord/rooms/" + id);
        return Map.of("id", id, "moderationStatus", "REMOVED", "reason", req.reason().trim());
    }

    @GetMapping("/admin/login-logs")
    public List<Map<String, Object>> loginLogs(@AuthenticationPrincipal Jwt jwt) {
        currentUser.requireRole(jwt, Role.ADMIN);
        return jdbc.queryForList(
            "SELECT id,user_id AS \"userId\",email,success,reason,created_at AS \"createdAt\" FROM login_logs ORDER BY created_at DESC LIMIT 200");
    }

    // FR-02 giao quan ly khu
    @GetMapping("/landlord/areas/{areaId}/managers")
    public List<Map<String, Object>> managers(@PathVariable Long areaId, @AuthenticationPrincipal Jwt jwt) {
        User user = currentUser.requireRole(jwt, Role.LANDLORD);
        one("SELECT id FROM rental_areas WHERE id=? AND landlord_id=?", areaId, user.getId());
        return jdbc.queryForList(
            "SELECT am.id, am.manager_id AS \"managerId\", u.full_name AS \"fullName\", u.email, am.active, am.created_at " +
            "FROM area_managers am JOIN users u ON u.id=am.manager_id WHERE am.area_id=? ORDER BY am.created_at DESC", areaId);
    }

    @PostMapping("/landlord/areas/{areaId}/managers")
    @Transactional
    public Map<String, Object> assignManager(@PathVariable Long areaId, @RequestBody EmailRequest req,
                                             @AuthenticationPrincipal Jwt jwt) {
        User landlord = currentUser.requireRole(jwt, Role.LANDLORD);
        one("SELECT id FROM rental_areas WHERE id=? AND landlord_id=?", areaId, landlord.getId());
        if (req.email() == null || req.email().isBlank())
            throw err(HttpStatus.BAD_REQUEST, "Cần nhập email quản lý");
        var rows = jdbc.queryForList("SELECT id, role FROM users WHERE lower(email)=lower(?) AND is_active=TRUE", req.email().trim());
        if (rows.isEmpty()) throw err(HttpStatus.NOT_FOUND, "Không tìm thấy tài khoản với email này");
        Long managerId = ((Number) rows.get(0).get("id")).longValue();
        if (managerId.equals(landlord.getId()))
            throw err(HttpStatus.BAD_REQUEST, "Không giao khu cho chính chủ trọ");
        jdbc.update("UPDATE users SET role='MANAGER' WHERE id=? AND role='STUDENT'", managerId);
        String role = jdbc.queryForObject("SELECT role FROM users WHERE id=?", String.class, managerId);
        if (!"MANAGER".equals(role))
            throw err(HttpStatus.CONFLICT, "Tài khoản này không thể làm quản lý");
        jdbc.update("INSERT INTO area_managers(area_id,manager_id,landlord_id) VALUES (?,?,?) " +
                    "ON CONFLICT (area_id,manager_id) DO UPDATE SET active=TRUE",
                areaId, managerId, landlord.getId());
        notify(managerId, "AREA_MANAGER_ASSIGNED", "Bạn được giao quản lý khu trọ",
                "Chủ trọ đã giao một khu trọ cho bạn quản lý kiêm kế toán.", "/billing");
        return one("SELECT am.id, am.manager_id AS \"managerId\", u.full_name AS \"fullName\", u.email, am.active FROM area_managers am JOIN users u ON u.id=am.manager_id WHERE am.area_id=? AND am.manager_id=?", areaId, managerId);
    }

    @DeleteMapping("/landlord/areas/{areaId}/managers/{managerId}")
    @Transactional
    public Map<String, Object> revokeManager(@PathVariable Long areaId, @PathVariable Long managerId,
                                             @AuthenticationPrincipal Jwt jwt) {
        User landlord = currentUser.requireRole(jwt, Role.LANDLORD);
        int n = jdbc.update("UPDATE area_managers SET active=FALSE WHERE area_id=? AND manager_id=? AND landlord_id=?",
                areaId, managerId, landlord.getId());
        if (n == 0) throw err(HttpStatus.NOT_FOUND, "Không tìm thấy quản lý của khu");
        return Map.of("areaId", areaId, "managerId", managerId, "active", false);
    }

    @GetMapping("/manager/areas")
    public List<Map<String, Object>> managerAreas(@AuthenticationPrincipal Jwt jwt) {
        User user = currentUser.requireRole(jwt, Role.MANAGER);
        return jdbc.queryForList(
            "SELECT a.id,a.name,a.address,a.latitude,a.longitude FROM rental_areas a " +
            "JOIN area_managers am ON am.area_id=a.id AND am.active=TRUE WHERE am.manager_id=?", user.getId());
    }

    @GetMapping("/manager/rooms")
    public List<Map<String, Object>> managerRooms(@AuthenticationPrincipal Jwt jwt) {
        User user = currentUser.requireRole(jwt, Role.MANAGER);
        return jdbc.queryForList(
            "SELECT r.id,r.title,r.address,r.price,r.occupancy_status,r.moderation_status,r.visibility_status,r.rental_area_id,r.room_number,r.listing_expires_at " +
            "FROM rooms r JOIN area_managers am ON am.area_id=r.rental_area_id AND am.active=TRUE " +
            "WHERE am.manager_id=? AND r.deleted_at IS NULL ORDER BY r.id DESC", user.getId());
    }

    // FR-13 uoc tinh chi phi thang dau
    @GetMapping("/rooms/{id}/estimate")
    public Map<String, Object> estimate(@PathVariable Long id) {
        var room = one("SELECT price, rental_area_id, max_occupants FROM rooms WHERE id=? AND deleted_at IS NULL", id);
        BigDecimal rent = (BigDecimal) room.get("price");
        BigDecimal deposit = rent;
        BigDecimal electric = new BigDecimal("350000");
        BigDecimal water = new BigDecimal("120000");
        BigDecimal services = BigDecimal.ZERO;
        if (room.get("rental_area_id") != null) {
            services = jdbc.queryForObject(
                "SELECT COALESCE(SUM(p.price),0) FROM area_services s JOIN area_service_prices p ON p.service_id=s.id " +
                "WHERE s.rental_area_id=? AND s.is_active=TRUE AND p.effective_from<=CURRENT_DATE AND (p.effective_to IS NULL OR p.effective_to>=CURRENT_DATE) " +
                "AND lower(s.name) NOT LIKE '%điện%' AND lower(s.name) NOT LIKE '%nước%'",
                BigDecimal.class, room.get("rental_area_id"));
            if (services == null) services = BigDecimal.ZERO;
        }
        BigDecimal total = rent.add(deposit).add(electric).add(water).add(services);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("roomId", id); out.put("monthlyRent", rent); out.put("deposit", deposit);
        out.put("estimatedElectric", electric); out.put("estimatedWater", water);
        out.put("serviceFees", services); out.put("firstMonthTotal", total);
        out.put("note", "Ước tính tháng đầu gồm tiền phòng, cọc một tháng, điện nước dự kiến và dịch vụ của khu. Số thực tế theo chỉ số và hợp đồng.");
        return out;
    }

    // FR-41 nhan tin
    @GetMapping("/conversations")
    public List<Map<String, Object>> conversations(@AuthenticationPrincipal Jwt jwt) {
        User user = currentUser.requireUser(jwt);
        return jdbc.queryForList(
            "SELECT c.id,c.room_id,r.title AS \"roomTitle\",c.student_id,c.landlord_id,c.updated_at, " +
            "(SELECT body FROM messages m WHERE m.conversation_id=c.id ORDER BY m.created_at DESC LIMIT 1) AS \"lastMessage\", " +
            "(SELECT count(*) FROM messages m WHERE m.conversation_id=c.id AND m.sender_id<>? AND m.read_at IS NULL) AS \"unreadCount\", " +
            "CASE WHEN c.student_id=? THEN lu.full_name ELSE su.full_name END AS \"otherName\" " +
            "FROM conversations c JOIN rooms r ON r.id=c.room_id " +
            "JOIN users su ON su.id=c.student_id JOIN users lu ON lu.id=c.landlord_id " +
            "WHERE c.student_id=? OR c.landlord_id=? ORDER BY c.updated_at DESC",
            user.getId(), user.getId(), user.getId(), user.getId());
    }

    @PostMapping("/conversations")
    @Transactional
    public Map<String, Object> startConversation(@RequestBody ConversationRequest req,
                                                 @AuthenticationPrincipal Jwt jwt) {
        User user = currentUser.requireUser(jwt);
        var room = one("SELECT landlord_id,title FROM rooms WHERE id=? AND deleted_at IS NULL AND removed_at IS NULL", req.roomId());
        Long landlordId = ((Number) room.get("landlord_id")).longValue();
        if (landlordId.equals(user.getId()))
            throw err(HttpStatus.BAD_REQUEST, "Chủ trọ không nhắn tin cho chính phòng của mình");
        Long convId = jdbc.queryForObject(
            "INSERT INTO conversations(room_id,student_id,landlord_id) VALUES (?,?,?) " +
            "ON CONFLICT (room_id,student_id) DO UPDATE SET updated_at=now() RETURNING id",
            Long.class, req.roomId(), user.getId(), landlordId);
        if (req.message() != null && !req.message().isBlank()) {
            jdbc.update("INSERT INTO messages(conversation_id,sender_id,body) VALUES (?,?,?)",
                    convId, user.getId(), req.message().trim());
            notify(landlordId, "MESSAGE", "Tin nhắn mới về phòng trọ",
                    user.getFullName() + " nhắn về phòng \"" + room.get("title") + "\"", "/messages");
        }
        return Map.of("id", convId, "roomId", req.roomId());
    }

    private Map<String, Object> requireConversation(Long id, User user) {
        var c = one("SELECT * FROM conversations WHERE id=?", id);
        Long student = ((Number) c.get("student_id")).longValue();
        Long landlord = ((Number) c.get("landlord_id")).longValue();
        if (!student.equals(user.getId()) && !landlord.equals(user.getId()))
            throw err(HttpStatus.NOT_FOUND, "Không tìm thấy cuộc trò chuyện");
        return c;
    }

    @GetMapping("/conversations/{id}/messages")
    @Transactional
    public List<Map<String, Object>> messages(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        User user = currentUser.requireUser(jwt);
        requireConversation(id, user);
        jdbc.update("UPDATE messages SET read_at=now() WHERE conversation_id=? AND sender_id<>? AND read_at IS NULL",
                id, user.getId());
        return jdbc.queryForList(
            "SELECT m.id,m.sender_id,u.full_name AS sender_name,m.body,m.read_at,m.created_at " +
            "FROM messages m JOIN users u ON u.id=m.sender_id WHERE m.conversation_id=? ORDER BY m.created_at", id);
    }

    @PostMapping("/conversations/{id}/messages")
    @Transactional
    public Map<String, Object> sendMessage(@PathVariable Long id, @RequestBody MessageRequest req,
                                           @AuthenticationPrincipal Jwt jwt) {
        User user = currentUser.requireUser(jwt);
        var c = requireConversation(id, user);
        if (req.body() == null || req.body().isBlank())
            throw err(HttpStatus.BAD_REQUEST, "Tin nhắn không được trống");
        Long msgId = jdbc.queryForObject(
            "INSERT INTO messages(conversation_id,sender_id,body) VALUES (?,?,?) RETURNING id",
            Long.class, id, user.getId(), req.body().trim());
        jdbc.update("UPDATE conversations SET updated_at=now() WHERE id=?", id);
        Long other = Long.valueOf(((Number) c.get("student_id")).longValue()).equals(user.getId())
                ? ((Number) c.get("landlord_id")).longValue()
                : ((Number) c.get("student_id")).longValue();
        notify(other, "MESSAGE", "Tin nhắn mới", user.getFullName() + " đã gửi tin nhắn cho bạn.", "/messages");
        return one("SELECT id,sender_id,body,created_at FROM messages WHERE id=?", msgId);
    }

    @GetMapping("/conversations/unread-count")
    public Map<String, Object> unread(@AuthenticationPrincipal Jwt jwt) {
        User user = currentUser.requireUser(jwt);
        Long n = jdbc.queryForObject(
            "SELECT count(*) FROM messages m JOIN conversations c ON c.id=m.conversation_id " +
            "WHERE (c.student_id=? OR c.landlord_id=?) AND m.sender_id<>? AND m.read_at IS NULL",
            Long.class, user.getId(), user.getId(), user.getId());
        return Map.of("unreadCount", n == null ? 0 : n);
    }

    // FR-43 danh gia sau luot thue
    @GetMapping("/rooms/{id}/reviews")
    public Map<String, Object> roomReviews(@PathVariable Long id) {
        var items = jdbc.queryForList(
            "SELECT rv.id,rv.rating,rv.comment,rv.created_at,u.full_name AS \"tenantName\" " +
            "FROM room_reviews rv JOIN users u ON u.id=rv.tenant_id WHERE rv.room_id=? ORDER BY rv.created_at DESC", id);
        var agg = one("SELECT COALESCE(AVG(rating),0) AS average_rating, count(*) AS review_count FROM room_reviews WHERE room_id=?", id);
        return Map.of("averageRating", agg.get("average_rating"),
                "reviewCount", agg.get("review_count"), "items", items);
    }

    @GetMapping("/reviews/eligible")
    public List<Map<String, Object>> eligibleReviews(@AuthenticationPrincipal Jwt jwt) {
        User user = currentUser.requireUser(jwt);
        return jdbc.queryForList(
            "SELECT t.id AS \"tenancyId\",t.room_id AS \"roomId\",r.title AS \"roomTitle\",t.move_in_date,t.move_out_date " +
            "FROM tenancies t JOIN rooms r ON r.id=t.room_id " +
            "WHERE t.tenant_id=? AND t.status='ENDED' AND NOT EXISTS (SELECT 1 FROM room_reviews rv WHERE rv.tenancy_id=t.id)",
            user.getId());
    }

    @PostMapping("/reviews")
    @Transactional
    public Map<String, Object> createReview(@RequestBody ReviewRequest req, @AuthenticationPrincipal Jwt jwt) {
        User user = currentUser.requireUser(jwt);
        if (req.rating() == null || req.rating() < 1 || req.rating() > 5)
            throw err(HttpStatus.BAD_REQUEST, "Điểm đánh giá từ 1 đến 5 sao");
        var t = one("SELECT t.room_id, r.landlord_id, t.status FROM tenancies t JOIN rooms r ON r.id=t.room_id WHERE t.id=? AND t.tenant_id=?",
                req.tenancyId(), user.getId());
        if (!"ENDED".equals(t.get("status")))
            throw err(HttpStatus.CONFLICT, "Chỉ đánh giá sau khi kết thúc lượt thuê");
        Long id;
        try {
            id = jdbc.queryForObject(
                "INSERT INTO room_reviews(tenancy_id,room_id,tenant_id,landlord_id,rating,comment) VALUES (?,?,?,?,?,?) RETURNING id",
                Long.class, req.tenancyId(), t.get("room_id"), user.getId(), t.get("landlord_id"),
                req.rating(), req.comment());
        } catch (Exception ex) {
            throw err(HttpStatus.CONFLICT, "Lượt thuê này đã được đánh giá");
        }
        return one("SELECT id,tenancy_id,room_id,rating,comment,created_at FROM room_reviews WHERE id=?", id);
    }

    // FR-44 chi phi van hanh
    private void requireExpenseArea(User user, Long areaId) {
        var area = one("SELECT landlord_id FROM rental_areas WHERE id=?", areaId);
        Long landlordId = ((Number) area.get("landlord_id")).longValue();
        boolean ok = user.getRole() == Role.ADMIN
                || (user.getRole() == Role.LANDLORD && landlordId.equals(user.getId()))
                || (user.getRole() == Role.MANAGER && managerOfArea(user.getId(), areaId));
        if (!ok) throw err(HttpStatus.NOT_FOUND, "Không tìm thấy khu trọ");
    }

    @GetMapping("/operating-expenses")
    public List<Map<String, Object>> expenses(@AuthenticationPrincipal Jwt jwt) {
        User user = currentUser.requireUser(jwt);
        if (user.getRole() == Role.ADMIN)
            return jdbc.queryForList("SELECT e.*,a.name AS \"areaName\" FROM operating_expenses e JOIN rental_areas a ON a.id=e.area_id ORDER BY expense_month DESC,id DESC LIMIT 200");
        if (user.getRole() == Role.LANDLORD)
            return jdbc.queryForList("SELECT e.*,a.name AS \"areaName\" FROM operating_expenses e JOIN rental_areas a ON a.id=e.area_id WHERE a.landlord_id=? ORDER BY expense_month DESC,id DESC LIMIT 200", user.getId());
        if (user.getRole() == Role.MANAGER)
            return jdbc.queryForList("SELECT e.*,a.name AS \"areaName\" FROM operating_expenses e JOIN rental_areas a ON a.id=e.area_id JOIN area_managers am ON am.area_id=a.id AND am.active=TRUE WHERE am.manager_id=? ORDER BY expense_month DESC,id DESC LIMIT 200", user.getId());
        throw err(HttpStatus.FORBIDDEN, "Tài khoản không có quyền xem chi phí vận hành");
    }

    @PostMapping("/operating-expenses")
    @Transactional
    public Map<String, Object> createExpense(@RequestBody ExpenseRequest req, @AuthenticationPrincipal Jwt jwt) {
        User user = currentUser.requireUser(jwt);
        requireExpenseArea(user, req.areaId());
        if (req.category() == null || req.category().isBlank() || req.amount() == null || req.amount().signum() <= 0)
            throw err(HttpStatus.BAD_REQUEST, "Cần nhập loại chi phí và số tiền lớn hơn 0");
        LocalDate month = req.expenseMonth() == null ? LocalDate.now().withDayOfMonth(1)
                : req.expenseMonth().withDayOfMonth(1);
        Long id = jdbc.queryForObject(
            "INSERT INTO operating_expenses(area_id,created_by,category,amount,expense_month,note) VALUES (?,?,?,?,?,?) RETURNING id",
            Long.class, req.areaId(), user.getId(), req.category().trim(), req.amount(), month, req.note());
        return one("SELECT * FROM operating_expenses WHERE id=?", id);
    }

    @GetMapping("/operating-expenses/summary")
    public List<Map<String, Object>> expenseSummary(@AuthenticationPrincipal Jwt jwt) {
        User user = currentUser.requireUser(jwt);
        String scope = user.getRole() == Role.ADMIN ? "TRUE"
                : user.getRole() == Role.LANDLORD ? "a.landlord_id=" + user.getId()
                : user.getRole() == Role.MANAGER
                    ? "EXISTS (SELECT 1 FROM area_managers am WHERE am.area_id=a.id AND am.manager_id=" + user.getId() + " AND am.active=TRUE)"
                    : "FALSE";
        return jdbc.queryForList(
            "SELECT e.expense_month AS \"expenseMonth\", a.id AS \"areaId\", a.name AS \"areaName\", SUM(e.amount) AS \"totalAmount\", count(*) AS \"itemCount\" " +
            "FROM operating_expenses e JOIN rental_areas a ON a.id=e.area_id WHERE " + scope +
            " GROUP BY e.expense_month,a.id,a.name ORDER BY e.expense_month DESC,a.name");
    }


    // FR-42 thanh toan truc tuyen: ban trinh dien mo phong trang thai giao dich,
    // khong thu tien that, khong ghi nhan thanh toan vao hoa don.
    private Map<String, Object> simulationRow(Long id) {
        var row = one("SELECT id, invoice_id AS \"invoiceId\", amount, status, " +
            "provider_ref AS \"providerRef\" FROM online_payment_simulations WHERE id=?", id);
        row.put("simulation", true);
        return row;
    }

    @PostMapping("/online-payments/simulate")
    @Transactional
    public Map<String, Object> simulateOnlinePayment(
            @RequestBody OnlinePaymentRequest req, @AuthenticationPrincipal Jwt jwt) {
        User user = currentUser.requireRole(jwt, Role.STUDENT);
        if (req.invoiceId() == null || req.amount() == null
                || req.amount().compareTo(BigDecimal.ZERO) <= 0)
            throw err(HttpStatus.BAD_REQUEST, "Cần hóa đơn và số tiền mô phỏng hợp lệ");
        var invoice = one("SELECT i.id, i.status, i.total_amount, i.paid_amount " +
            "FROM invoices i JOIN tenancies t ON t.id=i.tenancy_id " +
            "WHERE i.id=? AND t.tenant_id=?", req.invoiceId(), user.getId());
        if (!List.of("ISSUED", "PARTIALLY_PAID").contains(String.valueOf(invoice.get("status"))))
            throw err(HttpStatus.BAD_REQUEST, "Hóa đơn không ở trạng thái chờ thanh toán");
        BigDecimal outstanding = ((BigDecimal) invoice.get("total_amount"))
            .subtract((BigDecimal) invoice.get("paid_amount"));
        if (req.amount().compareTo(outstanding) > 0)
            throw err(HttpStatus.BAD_REQUEST, "Số tiền mô phỏng vượt số còn phải trả");
        String ref = "SIM-" + java.util.UUID.randomUUID().toString()
            .replace("-", "").substring(0, 16).toUpperCase();
        Long id = jdbc.queryForObject(
            "INSERT INTO online_payment_simulations(invoice_id,payer_id,amount,provider_ref) " +
            "VALUES (?,?,?,?) RETURNING id",
            Long.class, req.invoiceId(), user.getId(), req.amount(), ref);
        return simulationRow(id);
    }

    @PatchMapping("/online-payments/{id}/confirm")
    @Transactional
    public Map<String, Object> confirmOnlinePayment(
            @PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        User user = currentUser.requireRole(jwt, Role.STUDENT);
        int updated = jdbc.update(
            "UPDATE online_payment_simulations SET status='SIMULATED_SUCCESS', updated_at=now() " +
            "WHERE id=? AND payer_id=? AND status='PENDING_SIMULATION'", id, user.getId());
        if (updated == 0) throw err(HttpStatus.NOT_FOUND, "Không tìm thấy giao dịch mô phỏng đang chờ");
        return simulationRow(id);
    }

    @PatchMapping("/online-payments/{id}/cancel")
    @Transactional
    public Map<String, Object> cancelOnlinePayment(
            @PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        User user = currentUser.requireRole(jwt, Role.STUDENT);
        int updated = jdbc.update(
            "UPDATE online_payment_simulations SET status='SIMULATED_CANCELLED', updated_at=now() " +
            "WHERE id=? AND payer_id=? AND status='PENDING_SIMULATION'", id, user.getId());
        if (updated == 0) throw err(HttpStatus.NOT_FOUND, "Không tìm thấy giao dịch mô phỏng đang chờ");
        return simulationRow(id);
    }

    // FR-11 + FR-40 nhac viec tu dong, chong gui trung bang reminder_logs
    private boolean remind(String key, String type, Long userId, String title, String body, String link) {
        int inserted = jdbc.update(
            "INSERT INTO reminder_logs(dedupe_key,reminder_type,user_id) VALUES (?,?,?) ON CONFLICT (dedupe_key) DO NOTHING",
            key, type, userId);
        if (inserted == 0) return false;
        notify(userId, type, title, body, link);
        return true;
    }

    @Scheduled(fixedDelay = 3600000)
    @Transactional
    public void scheduledReminders() { runReminders(); }

    @PostMapping("/admin/reminders/run")
    @Transactional
    public Map<String, Object> runRemindersEndpoint(@AuthenticationPrincipal Jwt jwt) {
        currentUser.requireRole(jwt, Role.ADMIN);
        return Map.of("sent", runReminders());
    }

    @Transactional
    public int runReminders() {
        int sent = 0;
        // Tin het han: tu an va thong bao
        var expired = jdbc.queryForList(
            "SELECT id,landlord_id,title,listing_expires_at FROM rooms WHERE moderation_status='APPROVED' AND visibility_status='VISIBLE' AND listing_expires_at IS NOT NULL AND listing_expires_at<=now() AND deleted_at IS NULL");
        for (var r : expired) {
            jdbc.update("UPDATE rooms SET visibility_status='HIDDEN' WHERE id=?", r.get("id"));
            if (remind("LISTING_EXPIRED:" + r.get("id") + ":" + r.get("listing_expires_at"),
                    "LISTING_EXPIRED", ((Number) r.get("landlord_id")).longValue(),
                    "Tin đăng đã hết hạn", "Tin \"" + r.get("title") + "\" đã hết hạn 30 ngày và tự ẩn. Gia hạn để hiển thị lại.",
                    "/landlord/rooms/" + r.get("id"))) sent++;
        }
        // Tin sap het han 3 ngay
        var expiring = jdbc.queryForList(
            "SELECT id,landlord_id,title,listing_expires_at FROM rooms WHERE moderation_status='APPROVED' AND visibility_status='VISIBLE' AND listing_expires_at BETWEEN now() AND now()+interval '3 days' AND deleted_at IS NULL");
        for (var r : expiring) {
            if (remind("LISTING_EXPIRING:" + r.get("id") + ":" + r.get("listing_expires_at"),
                    "LISTING_EXPIRING", ((Number) r.get("landlord_id")).longValue(),
                    "Tin đăng sắp hết hạn", "Tin \"" + r.get("title") + "\" sắp hết hạn, hãy gia hạn nếu còn phòng.",
                    "/landlord/rooms/" + r.get("id"))) sent++;
        }
        // Hoa don sap den han / qua han
        var invoices = jdbc.queryForList(
            "SELECT i.id,i.due_date,i.total_amount,i.paid_amount,t.tenant_id,r.landlord_id,r.title " +
            "FROM invoices i JOIN tenancies t ON t.id=i.tenancy_id JOIN rooms r ON r.id=t.room_id " +
            "WHERE i.status IN ('ISSUED','PARTIALLY_PAID') AND i.due_date IS NOT NULL AND i.due_date<=CURRENT_DATE+3");
        for (var i : invoices) {
            boolean overdue = ((java.sql.Date) i.get("due_date")).toLocalDate().isBefore(LocalDate.now());
            String kind = overdue ? "INVOICE_OVERDUE" : "INVOICE_DUE_SOON";
            if (remind(kind + ":" + i.get("id") + ":" + i.get("due_date"), kind,
                    ((Number) i.get("tenant_id")).longValue(),
                    overdue ? "Hóa đơn đã quá hạn" : "Hóa đơn sắp đến hạn",
                    "Hóa đơn phòng \"" + i.get("title") + "\" hạn " + i.get("due_date") + ".", "/billing")) sent++;
            if (remind(kind + ":LANDLORD:" + i.get("id") + ":" + i.get("due_date"), kind,
                    ((Number) i.get("landlord_id")).longValue(),
                    overdue ? "Có hóa đơn quá hạn" : "Có hóa đơn sắp đến hạn",
                    "Hóa đơn phòng \"" + i.get("title") + "\" hạn " + i.get("due_date") + ".", "/billing")) sent++;
        }
        // Hop dong sap het han 30 ngay
        var contracts = jdbc.queryForList(
            "SELECT c.id,c.end_date,c.tenant_id,r.landlord_id,r.title FROM contracts c JOIN rooms r ON r.id=c.room_id " +
            "WHERE c.status='ACTIVE' AND c.end_date BETWEEN CURRENT_DATE AND CURRENT_DATE+30");
        for (var c : contracts) {
            if (remind("CONTRACT_EXPIRING:" + c.get("id") + ":" + c.get("end_date"), "CONTRACT_EXPIRING",
                    ((Number) c.get("landlord_id")).longValue(), "Hợp đồng sắp hết hạn",
                    "Hợp đồng phòng \"" + c.get("title") + "\" hết hạn " + c.get("end_date") + ".", "/billing")) sent++;
            if (remind("CONTRACT_EXPIRING:TENANT:" + c.get("id") + ":" + c.get("end_date"), "CONTRACT_EXPIRING",
                    ((Number) c.get("tenant_id")).longValue(), "Hợp đồng sắp hết hạn",
                    "Hợp đồng phòng \"" + c.get("title") + "\" hết hạn " + c.get("end_date") + ".", "/billing")) sent++;
        }
        // Tam tru sap het han 7 ngay
        var stays = jdbc.queryForList(
            "SELECT ts.id,ts.end_date,ts.guest_name,t.tenant_id,r.landlord_id FROM temporary_stays ts " +
            "JOIN tenancies t ON t.id=ts.tenancy_id JOIN rooms r ON r.id=t.room_id " +
            "WHERE ts.status='APPROVED' AND ts.end_date BETWEEN CURRENT_DATE AND CURRENT_DATE+7");
        for (var s : stays) {
            if (remind("TEMP_STAY_EXPIRING:" + s.get("id") + ":" + s.get("end_date"), "TEMP_STAY_EXPIRING",
                    ((Number) s.get("landlord_id")).longValue(), "Tạm trú sắp hết hạn",
                    "Tạm trú của " + s.get("guest_name") + " hết hạn " + s.get("end_date") + ".", "/rental-operations")) sent++;
        }
        // Su co tre hon 3 ngay
        var incidents = jdbc.queryForList(
            "SELECT i.id,i.title,i.created_at,r.landlord_id FROM tenancy_incidents i " +
            "JOIN tenancies t ON t.id=i.tenancy_id JOIN rooms r ON r.id=t.room_id " +
            "WHERE i.status IN ('OPEN','ASSIGNED','IN_PROGRESS') AND i.created_at < now()-interval '3 days'");
        for (var i : incidents) {
            String day = LocalDate.now().toString();
            if (remind("INCIDENT_LATE:" + i.get("id") + ":" + day, "INCIDENT_LATE",
                    ((Number) i.get("landlord_id")).longValue(), "Sự cố chưa xử lý xong",
                    "Sự cố \"" + i.get("title") + "\" đã quá 3 ngày chưa xử lý xong.", "/rental-operations")) sent++;
        }
        return sent;
    }
}
