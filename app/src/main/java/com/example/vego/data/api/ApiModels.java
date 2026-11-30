package com.example.vego.data.api;

import androidx.annotation.Nullable;

import java.util.List;
import java.util.Map;

/**
 * Các lớp dữ liệu gửi / nhận với REST API (Gson tự chuyển JSON <-> đối tượng).
 * Tên trường trùng với tên trong JSON của server.
 */
public final class ApiModels {

    private ApiModels() { }

    // ---------- Gửi lên ----------

    public static class LoginRequest {
        public final String account, password, device;

        public LoginRequest(String account, String password, String device) {
            this.account = account;
            this.password = password;
            this.device = device;
        }
    }

    public static class RegisterRequest {
        public final String fullName, phone, email, password;

        public RegisterRequest(String fullName, String phone, String email, String password) {
            this.fullName = fullName;
            this.phone = phone;
            this.email = email;
            this.password = password;
        }
    }

    public static class RefreshRequest {
        public final String refreshToken;

        public RefreshRequest(String refreshToken) {
            this.refreshToken = refreshToken;
        }
    }

    public static class ForgotPasswordRequest {
        public final String account;

        public ForgotPasswordRequest(String account) {
            this.account = account;
        }
    }

    public static class UpdateProfileRequest {
        public final String fullName, phone, email;
        /** yyyy-MM-dd hoặc null. */
        @Nullable public final String birthDate;

        public UpdateProfileRequest(String fullName, String phone, String email, @Nullable String birthDate) {
            this.fullName = fullName;
            this.phone = phone;
            this.email = email;
            this.birthDate = birthDate;
        }
    }

    public static class ChangePasswordRequest {
        public final String currentPassword, newPassword, device;

        public ChangePasswordRequest(String currentPassword, String newPassword, String device) {
            this.currentPassword = currentPassword;
            this.newPassword = newPassword;
            this.device = device;
        }
    }

    public static class CreateBookingRequest {
        public final String tripId, travelDate, seat, passengerName, passengerPhone, pickupLabel, dropoffLabel;

        public CreateBookingRequest(String tripId, String travelDate, String seat, String passengerName,
                                    String passengerPhone, String pickupLabel, String dropoffLabel) {
            this.tripId = tripId;
            this.travelDate = travelDate;
            this.seat = seat;
            this.passengerName = passengerName;
            this.passengerPhone = passengerPhone;
            this.pickupLabel = pickupLabel;
            this.dropoffLabel = dropoffLabel;
        }
    }

    /** Body của POST /api/v1/suggestions/click (số liệu "Báo cáo đề xuất" cho web admin). */
    public static class SuggestionClick {
        public final String tripId;

        public SuggestionClick(String tripId) {
            this.tripId = tripId;
        }
    }

    public static class CodeRequest {
        public final String code;

        public CodeRequest(String code) {
            this.code = code;
        }
    }

    public static class CreatePaymentRequest {
        /** VNPAY */
        public final String method;

        public CreatePaymentRequest(String method) {
            this.method = method;
        }
    }

    // ---------- Nhận về ----------

    public static class User {
        public long id;
        public String fullName;
        public String givenName;
        /** 10 chữ số, vd "0901234567". */
        public String phone;
        public String email;
        /** yyyy-MM-dd, có thể null. */
        @Nullable public String birthDate;
        @Nullable public String avatarUrl;
        public String role;
    }

    public static class AuthResponse {
        public String accessToken;
        public String refreshToken;
        public String tokenType;
        public long expiresIn;
        public User user;
    }

    public static class MessageResponse {
        public String message;
    }

    /** Lỗi server trả về (xem ApiError ở backend). */
    public static class ApiError {
        public int status;
        public String code;
        public String message;
        @Nullable public Map<String, String> fieldErrors;

        public static ApiError of(int status, String code, String message) {
            ApiError e = new ApiError();
            e.status = status;
            e.code = code;
            e.message = message;
            return e;
        }

        public boolean is(String code) {
            return code.equals(this.code);
        }

        @Nullable
        public String field(String name) {
            return fieldErrors == null ? null : fieldErrors.get(name);
        }
    }

    public static class Home {
        public boolean loggedIn;
        @Nullable public String greetingName;
        public SearchDefaults searchDefaults;
        public List<Promotion> promotions;
        public List<PopularRoute> popularRoutes;
        @Nullable public SuggestedTrip suggestedTrip;
    }

    public static class SearchDefaults {
        public String origin;
        public String destination;
        /** yyyy-MM-dd */
        public String date;
    }

    public static class Promotion {
        public String code, badge, title, description;
        @Nullable public String note;
        @Nullable public String imageKey;
        public int discountPercent;
    }

    public static class PopularRoute {
        public int routeId;
        public String origin, destination;
        public int fromPrice;
        public int tripsPerDay;
    }

    public static class SuggestedTrip {
        public String reason;
        public TripDto trip;
    }

    public static class TripDto {
        public String id, operator, busName, busType;
        public double rating;
        /** Nhà xe của chuyến và số đánh giá của nhà xe (điểm rating là điểm trung bình của các đánh giá đó). */
        public int operatorId, reviewCount;
        /** yyyy-MM-dd */
        public String departureDate;
        public String departTime, arriveTime;
        public int arriveDayOffset, departMinutes, durationMinutes, price, seatsLeft, totalSeats;
        public String origin, destination;
        public String pickupStation, pickupAddress, dropoffStation, dropoffAddress;
    }

    /** Đơn đặt vé. status: HOLDING | PAID | EXPIRED | CANCELLED. */
    public static class Booking {
        public String code;
        public String status;
        public TripDto trip;
        public String travelDate;
        public String seat;
        public String passengerName, passengerPhone, pickupLabel, dropoffLabel;
        public int fare, discount, total;
        @Nullable public String voucherCode;
        @Nullable public String voucherTitle;
        @Nullable public String paymentMethod;
        public long holdRemainingSeconds;
        @Nullable public LastPayment lastPayment;

        public boolean is(String s) {
            return s.equals(status);
        }
    }

    public static class LastPayment {
        public String txnRef, provider, method, status;
        @Nullable public String message;
    }

    public static class Payment {
        public String txnRef, bookingCode, provider, method;
        public int amount;
        public String payUrl;
        /** WebView chuyển tới địa chỉ bắt đầu bằng resultUrl = cổng đã trả kết quả. */
        public String resultUrl;
    }

    public static class Voucher {
        public String code, title, description;
        @Nullable public String origin, destination;
        /** PROMOTION (khuyến mãi chung) | WALLET (voucher đổi bằng xu). */
        @Nullable public String source;
        /** ISO-8601, có thể null. */
        @Nullable public String expiresAt;

        public boolean fromWallet() {
            return "WALLET".equals(source);
        }
    }

    // ---------- Tìm chuyến & sơ đồ ghế ----------

    public static class TripSearch {
        /** Tên chuẩn của điểm đi / đến (vd gõ "da lat" -> "Đà Lạt"). */
        public String origin, destination;
        public String date;
        public boolean routeFound;
        public int total;
        public List<TripDto> trips;
        public List<String> operators;
        @Nullable public Integer minPrice, maxPrice;
    }

    public static class SeatMap {
        public String tripId, date, busType;
        public int totalSeats, seatsLeft, price;
        public List<Deck> decks;
        public List<String> taken;
    }

    public static class Deck {
        /** A = tầng dưới / khoang, B = tầng trên. */
        public String code, name;
        public List<List<Seat>> rows;
    }

    public static class Seat {
        public String code;
        public boolean available;
    }

    /** Một nhà xe (GET /api/v1/operators): rating là điểm trung bình, cùng con số ở danh sách chuyến. */
    public static class OperatorSummary {
        public int id;
        public String code, name;
        @Nullable public String hotline;
        public double rating;
        public int reviewCount;
    }

    /** Nhà xe kèm số lượng đánh giá theo sao: distribution[0] = số đánh giá 5 sao ... distribution[4] = 1 sao. */
    public static class OperatorDetail extends OperatorSummary {
        public int[] distribution;
    }

    /** Một đánh giá của khách đã đi chuyến của nhà xe. author đã được rút gọn tên. */
    public static class OperatorReview {
        public long id;
        public String author;
        public int rating;
        @Nullable public List<String> tags;
        @Nullable public String comment;
        @Nullable public String route;
        /** yyyy-MM-dd */
        @Nullable public String travelDate;
        /** ISO-8601, vd 2026-11-20T08:15:30Z */
        public String createdAt;
    }

    /** Một trang đánh giá (GET /api/v1/operators/{id}/reviews), mới nhất trước. stars 0 = tất cả. */
    public static class OperatorReviews {
        public OperatorDetail operator;
        public int stars, page, size;
        public long total;
        public boolean hasMore;
        public List<OperatorReview> items;
    }

    /** Một tuyến đang bán (GET /api/v1/routes). */
    public static class RoutePair {
        public String origin, destination;
    }

    public static class Station {
        public int id;
        public String city, name, address;
    }

    public static class TripStops {
        public String tripId;
        public List<Station> pickups, dropoffs;
    }

    public static class Suggestion {
        @Nullable public BasedOn basedOn;
        public String date;
        public TripDto main;
        public List<TripDto> more;
    }

    public static class BasedOn {
        public String ticketCode, origin, destination, travelDate, operator, slot;
        public int departMinutes;
    }

    // ---------- Vé của tôi ----------

    /** status: UPCOMING | COMPLETED | CANCELLED. */
    public static class Ticket {
        public String code, status;
        public TripDto trip;
        public String travelDate, seat, passengerName, passengerPhone, pickupLabel, dropoffLabel;
        public int fare, discount, total;
        @Nullable public String voucherCode, paymentMethod, paymentMethodLabel;
        public boolean cancellable, canReview, exchangeable;
        public int refundPercent, refundAmount, coinsEarned, exchangeCount;
        @Nullable public ReviewInfo review;
        public String qrData;
    }

    /** Body của POST /api/v1/tickets/{code}/exchange. */
    public static class ExchangeRequest {
        public final String tripId, travelDate, seat;

        public ExchangeRequest(String tripId, String travelDate, String seat) {
            this.tripId = tripId;
            this.travelDate = travelDate;
            this.seat = seat;
        }
    }

    public static class ReviewInfo {
        public int rating;
        @Nullable public List<String> tags;
        @Nullable public String comment;
    }

    public static class ReviewRequest {
        public final int rating;
        public final List<String> tags;
        @Nullable public final String comment;

        public ReviewRequest(int rating, List<String> tags, @Nullable String comment) {
            this.rating = rating;
            this.tags = tags;
            this.comment = comment;
        }
    }

    // ---------- Thông báo ----------

    public static class Inbox {
        public long unreadCount;
        public List<NotificationItem> items;
    }

    /** kind: REMINDER | TICKET | PROMO | REVIEW | WALLET. createdAt: ISO-8601. */
    public static class NotificationItem {
        public long id;
        public String kind, title, body;
        @Nullable public String ticketCode;
        public boolean read;
        public String createdAt;
    }

    public static class UnreadCount {
        public long unreadCount;
    }

    // ---------- Ví xu ----------

    public static class Wallet {
        public int balance;
        public boolean checkedInToday;
        public int gameTurnsLeft, gameTurnsPerDay, bestScore, availableVouchers;
        public List<CoinTx> history;
    }

    /** source: WELCOME | CHECK_IN | GAME | BOOKING | VOUCHER | REFUND. */
    public static class CoinTx {
        public long id;
        public String source, label;
        public int amount;
        @Nullable public String note, ref;
        public String createdAt;
    }

    public static class CheckInStatus {
        public String today;
        public boolean checkedInToday;
        public int streak, todayIndex, todayReward, daysToBonus, balance;
        public List<CheckInDay> days;
    }

    /** state: CHECKED | TODAY | LOCKED. */
    public static class CheckInDay {
        public int index, reward;
        public String date, state;
    }

    public static class CheckInResult {
        public int reward;
        public CheckInStatus status;
    }

    public static class GameStart {
        public long playId;
        public int turnsLeft, turnsPerDay, bestScore;
    }

    public static class ScoreRequest {
        public final int score;

        public ScoreRequest(int score) {
            this.score = score;
        }
    }

    public static class GameResult {
        public int score, coins, bestScore, balance, turnsLeft, maxCoinsPerGame;
        public boolean newBest;
    }

    public static class WalletVouchers {
        public int balance;
        public List<VoucherOffer> offers;
        public List<MyVoucher> mine;
    }

    public static class VoucherOffer {
        public String id;
        public int discount, minOrder, cost, validDays, owned;
        public boolean affordable;
    }

    /** status: AVAILABLE | USED | EXPIRED. */
    public static class MyVoucher {
        public String code, title, status;
        public int discount, minOrder;
        @Nullable public String expiresAt;
    }

    public static class Redeemed {
        public MyVoucher voucher;
        public int balance;
    }

    // ---------- Hỗ trợ AI ----------

    /** Một lượt trò chuyện đã qua, role = "user" | "bot". */
    public static class SupportTurn {
        public final String role, text;
        /** "AGENT" khi câu trả lời của bot thuộc một cuộc đặt / hủy / đổi vé đang làm dở, còn lại null. */
        @Nullable public final String mode;

        public SupportTurn(String role, String text) {
            this(role, text, null);
        }

        public SupportTurn(String role, String text, @Nullable String mode) {
            this.role = role;
            this.text = text;
            this.mode = mode;
        }
    }

    public static class SupportRequest {
        public final String message;
        public final List<SupportTurn> history;

        public SupportRequest(String message, List<SupportTurn> history) {
            this.message = message;
            this.history = history;
        }
    }

    public static class SupportReply {
        public String title, source, mode;
        public List<String> paragraphs;
        public boolean contactButton, escalate;
        public List<Ticket> tickets;
        /** Thao tác chờ khách bấm Xác nhận (đặt / hủy / đổi vé), null nếu không có. */
        @Nullable public SupportAction action;
        /** Gợi ý bấm để gửi (vd chọn chuyến). */
        @Nullable public List<String> suggestions;
    }

    /** kind: BOOK | CANCEL | EXCHANGE. Chỉ khi gọi confirm với token này server mới thực hiện. */
    public static class SupportAction {
        public String token, kind, title, summary, confirmLabel;
    }

    /** Kết quả sau khi xác nhận. booking có khi BOOK (đang giữ ghế, chờ thanh toán); ticket có khi CANCEL / EXCHANGE. */
    public static class ActionResult {
        public String kind, message;
        @Nullable public Booking booking;
        @Nullable public Ticket ticket;
    }
}
