package com.example.appcore.ui.activities;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.example.appcore.BuildConfig;
import com.example.appcore.R;
import com.example.appcore.data.models.BookedSeat;
import com.example.appcore.data.models.Movie;
import com.example.appcore.data.models.Payment;
import com.example.appcore.data.models.ShowTime;
import com.example.appcore.data.models.TransactionHistory;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

public class PaymentActivity extends AppCompatActivity {
    private static final String TAG = "PaymentActivity";
    
    // UI Components
    private Toolbar toolbar;
    private TextView tvAmount, tvContent, tvMovieInfo, tvSelectedSeats, tvMessage;
    private Button btnVnpayPayment, btnBack;
    private WebView webView;

    // VNPay config
    private static final String VNPAY_URL = "https://sandbox.vnpayment.vn/paymentv2/vpcpay.html";
    private static final String VNPAY_RETURN_URL = "https://appcore.com/return";

    // Data
    private String movieId, showtimeId, userId;
    private Movie currentMovie;
    private ShowTime currentShowTime;
    private ArrayList<String> selectedSeatKeys;
    private int totalPrice;
    private String movieName, showDate, showTime, roomName;

    // Firebase
    private DatabaseReference movieRef, bookedSeatRef, transactionRef, paymentRef;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_payment);

        initViews();
        initFirebase();
        getUserId();
        getDataFromIntent();
        setupToolbar();
        setupClickListeners();
        loadMovieAndShowTimeInfo();
    }

    private void initViews() {
        toolbar = findViewById(R.id.toolbar);
        tvAmount = findViewById(R.id.tv_payment_amount);
        tvContent = findViewById(R.id.tv_payment_content);
        tvMovieInfo = findViewById(R.id.tv_movie_info);
        tvSelectedSeats = findViewById(R.id.tv_selected_seats);
        tvMessage = findViewById(R.id.tv_message);
        btnVnpayPayment = findViewById(R.id.btn_vnpay_payment);
        btnBack = findViewById(R.id.btn_back);
        webView = findViewById(R.id.webview_payment);

        // Configure WebView
        webView.getSettings().setJavaScriptEnabled(true);
        webView.getSettings().setMediaPlaybackRequiresUserGesture(true);
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                if (url.startsWith(VNPAY_RETURN_URL)) {
                    handleReturnUrl(Uri.parse(url));
                    return true;
                }
                return false;
            }
        });
    }

    private void initFirebase() {
        FirebaseDatabase database = FirebaseDatabase.getInstance();
        movieRef = database.getReference("Movies");
        bookedSeatRef = database.getReference("BookedSeats");
        transactionRef = database.getReference("TransactionHistory");
        paymentRef = database.getReference("Payments");
    }

    private void getUserId() {
        SharedPreferences prefs = getSharedPreferences("login_prefs", Context.MODE_PRIVATE);
        userId = prefs.getString("userId", "");
        if (userId.isEmpty()) {
            Toast.makeText(this, "Vui lòng đăng nhập để tiếp tục", Toast.LENGTH_SHORT).show();
            finish();
        }
    }

    private void getDataFromIntent() {
        Intent intent = getIntent();
        if (intent != null) {
            movieId = intent.getStringExtra("MOVIE_ID");
            showtimeId = intent.getStringExtra("SHOWTIME_ID");
            selectedSeatKeys = intent.getStringArrayListExtra("SELECTED_SEATS");
            totalPrice = intent.getIntExtra("TOTAL_PRICE", 0);
            movieName = intent.getStringExtra("MOVIE_NAME");
            showDate = intent.getStringExtra("SHOW_DATE");
            showTime = intent.getStringExtra("SHOW_TIME");
            roomName = intent.getStringExtra("ROOM_NAME");

            if (movieId == null || showtimeId == null || selectedSeatKeys == null || selectedSeatKeys.isEmpty()) {
                Toast.makeText(this, "Thông tin thanh toán không hợp lệ", Toast.LENGTH_SHORT).show();
                finish();
                return;
            }

            updateUI();
        } else {
            finish();
        }
    }

    private void updateUI() {
        tvAmount.setText(String.format(Locale.getDefault(), "Tổng tiền: %,d VND", totalPrice));
        tvContent.setText("Thanh toán vé xem phim: " + movieName);
        tvMovieInfo.setText(String.format("%s - %s %s - %s", movieName, showDate, showTime, roomName));
        
        StringBuilder seatStr = new StringBuilder("Ghế đã chọn: ");
        for (int i = 0; i < selectedSeatKeys.size(); i++) {
            seatStr.append(selectedSeatKeys.get(i));
            if (i < selectedSeatKeys.size() - 1) {
                seatStr.append(", ");
            }
        }
        tvSelectedSeats.setText(seatStr.toString());
    }

    private void setupToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Thanh toán");
        }
    }

    private void setupClickListeners() {
        btnVnpayPayment.setOnClickListener(v -> requestPayment("ORDER_" + System.currentTimeMillis()));
        btnBack.setOnClickListener(v -> finish());
    }

    private void loadMovieAndShowTimeInfo() {
        // Load movie info
        movieRef.child(movieId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    currentMovie = snapshot.getValue(Movie.class);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e(TAG, "Error loading movie: " + error.getMessage());
            }
        });

        // Load showtime info
        DatabaseReference showTimeRef = FirebaseDatabase.getInstance().getReference("ShowTimes");
        showTimeRef.child(showtimeId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    currentShowTime = snapshot.getValue(ShowTime.class);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e(TAG, "Error loading showtime: " + error.getMessage());
            }
        });
    }

    private void requestPayment(String orderId) {
        try {
            Map<String, String> vnpParams = new HashMap<>();
            vnpParams.put("vnp_Version", "2.1.0");
            vnpParams.put("vnp_Command", "pay");
            vnpParams.put("vnp_TmnCode", BuildConfig.VNPAY_TMN_CODE);
            vnpParams.put("vnp_Amount", String.valueOf(totalPrice * 100)); // VNPay requires amount * 100
            vnpParams.put("vnp_CurrCode", "VND");
            vnpParams.put("vnp_TxnRef", orderId);
            vnpParams.put("vnp_OrderInfo", "Thanh toan ve xem phim: " + movieName);
            vnpParams.put("vnp_OrderType", "billpayment");
            vnpParams.put("vnp_Locale", "vn");
            vnpParams.put("vnp_ReturnUrl", VNPAY_RETURN_URL);
            vnpParams.put("vnp_IpAddr", "192.168.1.1");
            vnpParams.put("vnp_CreateDate", new SimpleDateFormat("yyyyMMddHHmmss", Locale.getDefault()).format(Calendar.getInstance().getTime()));

            // Sort parameters alphabetically
            StringBuilder hashData = new StringBuilder();
            StringBuilder query = new StringBuilder();
            ArrayList<String> fieldNames = new ArrayList<>(vnpParams.keySet());
            Collections.sort(fieldNames);
            
            for (String fieldName : fieldNames) {
                String fieldValue = vnpParams.get(fieldName);
                if (fieldValue != null && !fieldValue.isEmpty()) {
                    hashData.append(fieldName).append('=').append(URLEncoder.encode(fieldValue, StandardCharsets.UTF_8.toString())).append('&');
                    query.append(fieldName).append('=').append(URLEncoder.encode(fieldValue, StandardCharsets.UTF_8.toString())).append('&');
                }
            }
            
            // Remove last '&'
            if (hashData.length() > 0) {
                hashData.setLength(hashData.length() - 1);
                query.setLength(query.length() - 1);
            }

            // Create secure hash
            String secureHash = hmacSHA512(BuildConfig.VNPAY_HASH_SECRET, hashData.toString());
            query.append("&vnp_SecureHash=").append(secureHash);

            // Create payment URL
            String paymentUrl = VNPAY_URL + "?" + query.toString();

            // Load URL in WebView
            webView.setVisibility(View.VISIBLE);
            webView.loadUrl(paymentUrl);
            
        } catch (UnsupportedEncodingException e) {
            e.printStackTrace();
            Toast.makeText(this, "Lỗi tạo URL thanh toán", Toast.LENGTH_SHORT).show();
        }
    }

    private String hmacSHA512(String key, String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA512");
            SecretKeySpec secretKey = new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), "HmacSHA512");
            mac.init(secretKey);
            byte[] hmacData = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : hmacData) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException | InvalidKeyException e) {
            e.printStackTrace();
            return "";
        }
    }

    private void handleReturnUrl(Uri returnUrl) {
        if (returnUrl != null) {
            String vnpResponseCode = returnUrl.getQueryParameter("vnp_ResponseCode");
            String vnpTransactionNo = returnUrl.getQueryParameter("vnp_TransactionNo");
            String vnpAmount = returnUrl.getQueryParameter("vnp_Amount");
            String vnpOrderInfo = returnUrl.getQueryParameter("vnp_OrderInfo");
            String vnpTxnRef = returnUrl.getQueryParameter("vnp_TxnRef");

            if ("00".equals(vnpResponseCode)) {
                // Payment successful
                processSuccessfulPayment(vnpTransactionNo, vnpAmount, vnpOrderInfo, vnpTxnRef);
            } else {
                // Payment failed
                showError("Thanh toán thất bại. Mã lỗi: " + vnpResponseCode);
            }
        } else {
            showError("Không nhận được phản hồi từ VNPay");
        }
    }

    private void processSuccessfulPayment(String transactionNo, String amount, String orderInfo, String orderId) {
        // Save booked seats to Firebase
        saveBookedSeats();
        
        // Save payment info
        savePaymentInfo(transactionNo, amount, orderInfo, orderId);
        
        // Save transaction history
        saveTransactionHistory(transactionNo, amount);
        
        // Navigate to success screen
        Intent intent = new Intent(PaymentActivity.this, SuccessPaymentActivity.class);
        intent.putExtra("transaction_no", transactionNo != null ? transactionNo : "N/A");
        intent.putExtra("amount", amount != null ? String.valueOf(Integer.parseInt(amount) / 100) : "N/A");
        intent.putExtra("order_info", orderInfo != null ? orderInfo : "N/A");
        intent.putExtra("movie_name", movieName);
        intent.putExtra("show_date", showDate);
        intent.putExtra("show_time", showTime);
        intent.putExtra("room_name", roomName);
        intent.putExtra("selected_seats", selectedSeatKeys);
        startActivity(intent);
        finish();
    }

    private void saveBookedSeats() {
        for (String seatKey : selectedSeatKeys) {
            // Create BookedSeat object
            BookedSeat bookedSeat = new BookedSeat();
            bookedSeat.setShowtimeId(showtimeId);
            bookedSeat.setRoomId(currentShowTime != null ? currentShowTime.getRoomId() : "");
            bookedSeat.setRow(String.valueOf(seatKey.charAt(0)));
            bookedSeat.setNumber(Integer.parseInt(seatKey.substring(1)));
            bookedSeat.setUserId(userId);
            bookedSeat.setBookingTime(System.currentTimeMillis());

            // Save to Firebase
            String bookedSeatId = bookedSeatRef.push().getKey();
            if (bookedSeatId != null) {
                bookedSeatRef.child(bookedSeatId).setValue(bookedSeat);
            }
        }
    }

    private void savePaymentInfo(String transactionNo, String amount, String orderInfo, String orderId) {
        Payment payment = new Payment(
            transactionNo != null ? transactionNo : "N/A",
            amount != null ? Integer.parseInt(amount) / 100.0 : 0.0,
            "Success",
            "VNPay",
            orderId,
            orderInfo != null ? orderInfo : "N/A",
            "00",
            userId,
            movieId,
            showtimeId
        );

        String paymentId = paymentRef.push().getKey();
        if (paymentId != null) {
            payment.setPaymentId(paymentId);
            paymentRef.child(paymentId).setValue(payment);
        }
    }

    private void saveTransactionHistory(String transactionNo, String amount) {
        TransactionHistory transaction = new TransactionHistory();
        transaction.setMovieName(movieName);
        transaction.setShowDate(showDate);
        transaction.setShowTime(showTime);
        transaction.setRoomName(roomName);
        transaction.setSelectedSeats(selectedSeatKeys);
        transaction.setTotalPrice(totalPrice);
        transaction.setTimestamp(System.currentTimeMillis());
        transaction.setPoster(currentMovie != null ? currentMovie.getImage() : "");
        transaction.setPaymentMethod("VNPay");
        transaction.setTransactionId(transactionNo != null ? transactionNo : "N/A");
        transaction.setPaymentStatus("Success");

        String transactionId = transactionRef.push().getKey();
        if (transactionId != null) {
            DatabaseReference userTransactionRef = transactionRef.child(transactionId);
            userTransactionRef.setValue(transaction);
            userTransactionRef.child("userId").setValue(userId);
        }
    }

    private void showError(String message) {
        Log.e(TAG, message);
        tvMessage.setText(message);
        tvMessage.setVisibility(View.VISIBLE);
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
        webView.setVisibility(View.GONE);
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
} 