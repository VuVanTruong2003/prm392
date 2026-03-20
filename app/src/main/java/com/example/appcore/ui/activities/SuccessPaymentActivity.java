package com.example.appcore.ui.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.appcore.R;
import com.example.appcore.TransactionHistoryActivity;

import java.util.ArrayList;

public class SuccessPaymentActivity extends AppCompatActivity {
    private TextView tvSuccessMessage, tvTransactionInfo;
    private Button btnViewTicket, btnHome;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_success_payment);

        initViews();
        displayPaymentInfo();
        setupClickListeners();
    }

    private void initViews() {
        tvSuccessMessage = findViewById(R.id.tv_success_message);
        tvTransactionInfo = findViewById(R.id.tv_transaction_info);
        btnViewTicket = findViewById(R.id.btn_view_ticket);
        btnHome = findViewById(R.id.btn_home);
    }

    private void displayPaymentInfo() {
        Intent intent = getIntent();
        if (intent != null) {
            String transactionNo = intent.getStringExtra("transaction_no");
            String amount = intent.getStringExtra("amount");
            String orderInfo = intent.getStringExtra("order_info");
            String movieName = intent.getStringExtra("movie_name");
            String showDate = intent.getStringExtra("show_date");
            String showTime = intent.getStringExtra("show_time");
            String roomName = intent.getStringExtra("room_name");
            ArrayList<String> selectedSeats = intent.getStringArrayListExtra("selected_seats");

            // Display success message
            String successMessage = "Bạn đã thanh toán thành công vé xem phim!\n\n" +
                    "Phim: " + movieName + "\n" +
                    "Ngày chiếu: " + showDate + "\n" +
                    "Giờ chiếu: " + showTime + "\n" +
                    "Phòng chiếu: " + roomName;
            
            if (selectedSeats != null && !selectedSeats.isEmpty()) {
                StringBuilder seatStr = new StringBuilder("\nGhế: ");
                for (int i = 0; i < selectedSeats.size(); i++) {
                    seatStr.append(selectedSeats.get(i));
                    if (i < selectedSeats.size() - 1) {
                        seatStr.append(", ");
                    }
                }
                successMessage += seatStr.toString();
            }

            tvSuccessMessage.setText(successMessage);

            // Display transaction info
            String transactionInfo = "Mã giao dịch: " + (transactionNo != null ? transactionNo : "N/A") + "\n" +
                    "Số tiền: " + (amount != null ? amount + " VND" : "N/A") + "\n" +
                    "Phương thức: VNPay" + "\n" +
                    "Trạng thái: Thành công";

            tvTransactionInfo.setText(transactionInfo);
        }
    }

    private void setupClickListeners() {
        btnViewTicket.setOnClickListener(v -> {
            // Navigate to ticket/history view
            // For now, go to TransactionHistoryActivity with history fragment
            Intent intent = new Intent(this, TransactionHistoryActivity.class);
            intent.putExtra("show_history", true);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            finish();
        });

        btnHome.setOnClickListener(v -> {
            // Navigate to home
            Intent intent = new Intent(this, TransactionHistoryActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            finish();
        });
    }

    @Override
    public void onBackPressed() {
        super.onBackPressed();
        // Prevent going back to payment screen
        Intent intent = new Intent(this, TransactionHistoryActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
        finish();
    }
} 