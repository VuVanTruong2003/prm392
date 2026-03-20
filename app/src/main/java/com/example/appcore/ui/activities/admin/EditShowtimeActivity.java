package com.example.appcore.ui.activities.admin;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.example.appcore.R;
import com.example.appcore.data.models.ShowTime;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;

public class EditShowtimeActivity extends AppCompatActivity {

    private Spinner spinnerMovie, spinnerRoom;
    private EditText edtDate, edtTime;
    private Button btnUpdate;

    private ShowTime showTime;

    private List<String> movieNames = new ArrayList<>();
    private List<String> movieIds = new ArrayList<>();

    private List<String> roomNames = new ArrayList<>();
    private List<String> roomIds = new ArrayList<>();

    private DatabaseReference showTimeRef;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_showtime);

        spinnerMovie = findViewById(R.id.spinnerMovie);
        spinnerRoom = findViewById(R.id.spinnerRoom);
        btnUpdate = findViewById(R.id.btnUpdateShowtime);
        edtDate = findViewById(R.id.edtDate);
        edtTime = findViewById(R.id.edtTime);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        getSupportActionBar().setTitle("Cập nhật suất chiếu");
        toolbar.setNavigationOnClickListener(v -> finish());

        showTime = (ShowTime) getIntent().getSerializableExtra("showTime");
        if (showTime == null) {
            Toast.makeText(this, "Dữ liệu lịch chiếu không tồn tại", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        showTimeRef = FirebaseDatabase.getInstance().getReference("ShowTimes").child(showTime.getShowtimeId());

        loadMovies();
        loadRooms();

        if (showTime != null) {
            long timestamp = showTime.getShowDateTime();
            Date date = new Date(timestamp);
            SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy");
            SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm");
            edtDate.setText(dateFormat.format(date));
            edtTime.setText(timeFormat.format(date));
        }

        edtDate.setOnClickListener(v -> {
            Calendar calendar = Calendar.getInstance();
            new DatePickerDialog(EditShowtimeActivity.this, (view, year, month, dayOfMonth) -> {
                String dateStr = String.format("%02d/%02d/%04d", dayOfMonth, month + 1, year);
                edtDate.setText(dateStr);
            }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)).show();
        });

        edtTime.setOnClickListener(v -> {
            Calendar calendar = Calendar.getInstance();
            new TimePickerDialog(EditShowtimeActivity.this, (view, hourOfDay, minute) -> {
                String timeStr = String.format("%02d:%02d", hourOfDay, minute);
                edtTime.setText(timeStr);
            }, calendar.get(Calendar.HOUR_OF_DAY), calendar.get(Calendar.MINUTE), true).show();
        });

        btnUpdate.setOnClickListener(view -> {
            int selectedMovieIndex = spinnerMovie.getSelectedItemPosition();
            int selectedRoomIndex = spinnerRoom.getSelectedItemPosition();

            String selectedMovieId = movieIds.get(selectedMovieIndex);
            String selectedRoomId = roomIds.get(selectedRoomIndex);

            String dateStr = edtDate.getText().toString();
            String timeStr = edtTime.getText().toString();
            String dateTimeStr = dateStr + " " + timeStr;

            SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm");
            try {
                Date date = sdf.parse(dateTimeStr);
                long startTimestamp = date.getTime();

                // Lấy duration từ Firebase theo movieId
                DatabaseReference movieRef = FirebaseDatabase.getInstance().getReference("Movies").child(selectedMovieId);
                movieRef.addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        Integer duration = snapshot.child("durationInMinutes").getValue(Integer.class);
                        if (duration == null) {
                            Toast.makeText(EditShowtimeActivity.this, "Không tìm thấy thời lượng phim!", Toast.LENGTH_SHORT).show();
                            return;
                        }

                        long endTimestamp = startTimestamp + duration * 60 * 1000L;

                        // Gán lại thông tin mới
                        showTime.setMovieId(selectedMovieId);
                        showTime.setMovieName(movieNames.get(selectedMovieIndex));
                        showTime.setRoomId(selectedRoomId);
                        showTime.setRoomName(roomNames.get(selectedRoomIndex));
                        showTime.setShowDateTime(startTimestamp);

                        // Kiểm tra trùng suất chiếu
                        checkDuplicateShowtime(startTimestamp, endTimestamp, selectedRoomId);
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        Toast.makeText(EditShowtimeActivity.this, "Lỗi lấy phim", Toast.LENGTH_SHORT).show();
                    }
                });

            } catch (Exception e) {
                Toast.makeText(this, "Định dạng ngày giờ không hợp lệ!", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void checkDuplicateShowtime(long newStart, long newEnd, String roomId) {
        DatabaseReference showtimesRef = FirebaseDatabase.getInstance().getReference("ShowTimes");

        showtimesRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<DataSnapshot> conflictList = new ArrayList<>();

                List<DataSnapshot> showtimes = new ArrayList<>();
                for (DataSnapshot snap : snapshot.getChildren()) {
                    ShowTime other = snap.getValue(ShowTime.class);
                    if (other == null) continue;
                    if (other.getShowtimeId().equals(showTime.getShowtimeId())) continue;
                    if (!other.getRoomId().equals(roomId)) continue;
                    showtimes.add(snap);
                }

                // Nếu không có suất chiếu nào khác -> cập nhật luôn
                if (showtimes.isEmpty()) {
                    updateShowtimeInFirebase();
                    return;
                }

                // Đếm các lượt kiểm tra duration
                final int[] checkedCount = {0};
                final boolean[] isConflict = {false};

                for (DataSnapshot otherSnap : showtimes) {
                    ShowTime other = otherSnap.getValue(ShowTime.class);
                    if (other == null) continue;

                    long existingStart = other.getShowDateTime();

                    DatabaseReference movieRef = FirebaseDatabase.getInstance().getReference("Movies").child(other.getMovieId());
                    movieRef.addListenerForSingleValueEvent(new ValueEventListener() {
                        @Override
                        public void onDataChange(@NonNull DataSnapshot movieSnap) {
                            Integer duration = movieSnap.child("durationInMinutes").getValue(Integer.class);
                            if (duration != null) {
                                long existingEnd = existingStart + duration * 60 * 1000L;
                                if (newStart < existingEnd && newEnd > existingStart) {
                                    isConflict[0] = true;
                                }
                            }

                            checkedCount[0]++;
                            if (checkedCount[0] == showtimes.size()) {
                                // Sau khi kiểm tra hết
                                if (isConflict[0]) {
                                    Toast.makeText(EditShowtimeActivity.this, "❌ Trùng thời gian với suất chiếu khác!", Toast.LENGTH_LONG).show();
                                } else {
                                    updateShowtimeInFirebase(); // ✅ Chỉ cập nhật nếu không trùng
                                }
                            }
                        }

                        @Override
                        public void onCancelled(@NonNull DatabaseError error) {}
                    });
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(EditShowtimeActivity.this, "Lỗi khi kiểm tra trùng suất chiếu", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void updateShowtimeInFirebase() {
        showTimeRef.setValue(showTime)
                .addOnSuccessListener(unused -> {
                    Toast.makeText(EditShowtimeActivity.this, "Cập nhật thành công", Toast.LENGTH_SHORT).show();
                    Intent resultIntent = new Intent();
                    resultIntent.putExtra("isUpdated", true);
                    setResult(RESULT_OK, resultIntent);
                    finish();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(EditShowtimeActivity.this, "Lỗi cập nhật: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void loadMovies() {
        DatabaseReference moviesRef = FirebaseDatabase.getInstance().getReference("Movies");
        moviesRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                movieNames.clear();
                movieIds.clear();
                for (DataSnapshot movieSnap : snapshot.getChildren()) {
                    String id = movieSnap.getKey();
                    String name = movieSnap.child("movieName").getValue(String.class);
                    movieIds.add(id);
                    movieNames.add(name);
                }
                ArrayAdapter<String> adapter = new ArrayAdapter<>(EditShowtimeActivity.this, android.R.layout.simple_spinner_item, movieNames);
                adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                spinnerMovie.setAdapter(adapter);
                int index = movieNames.indexOf(showTime.getMovieName());
                if (index >= 0) spinnerMovie.setSelection(index);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(EditShowtimeActivity.this, "Không thể tải phim", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void loadRooms() {
        DatabaseReference roomsRef = FirebaseDatabase.getInstance().getReference("MovieRooms");
        roomsRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                roomNames.clear();
                roomIds.clear();
                for (DataSnapshot roomSnap : snapshot.getChildren()) {
                    String id = roomSnap.getKey();
                    String name = roomSnap.child("roomName").getValue(String.class);
                    roomIds.add(id);
                    roomNames.add(name);
                }
                ArrayAdapter<String> adapter = new ArrayAdapter<>(EditShowtimeActivity.this, android.R.layout.simple_spinner_item, roomNames);
                adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                spinnerRoom.setAdapter(adapter);
                int index = roomNames.indexOf(showTime.getRoomName());
                if (index >= 0) spinnerRoom.setSelection(index);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(EditShowtimeActivity.this, "Không thể tải phòng", Toast.LENGTH_SHORT).show();
            }
        });
    }
}
