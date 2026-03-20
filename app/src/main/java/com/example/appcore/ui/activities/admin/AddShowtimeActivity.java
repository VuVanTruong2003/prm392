package com.example.appcore.ui.activities.admin;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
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
import com.example.appcore.data.models.Movie;
import com.example.appcore.data.models.Room;
import com.example.appcore.data.models.ShowTime;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.*;

public class AddShowtimeActivity extends AppCompatActivity {

    Spinner spinnerMovie, spinnerRoom;
    EditText edtDate, edtTime;
    Button btnAddShowtime;

    List<Movie> movieList = new ArrayList<>();
    List<Room> roomList = new ArrayList<>();

    DatabaseReference showtimeRef, movieRef, roomRef;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_showtime);

        spinnerMovie = findViewById(R.id.spinnerMovie);
        spinnerRoom = findViewById(R.id.spinnerRoom);
        edtDate = findViewById(R.id.edtDate);
        edtTime = findViewById(R.id.edtTime);
        btnAddShowtime = findViewById(R.id.btnAddShowtime);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        getSupportActionBar().setTitle("Tạo suất chiếu");
        toolbar.setNavigationOnClickListener(v -> finish());

        showtimeRef = FirebaseDatabase.getInstance().getReference("ShowTimes");
        movieRef = FirebaseDatabase.getInstance().getReference("Movies");
        roomRef = FirebaseDatabase.getInstance().getReference("MovieRooms");

        loadMovies();
        loadRooms();

        edtDate.setOnClickListener(v -> showDatePicker());
        edtTime.setOnClickListener(v -> showTimePicker());
        btnAddShowtime.setOnClickListener(v -> validateAndAddShowtime());
    }

    private void showDatePicker() {
        Calendar calendar = Calendar.getInstance();
        new DatePickerDialog(this, (view, year, month, dayOfMonth) ->
                edtDate.setText(String.format(Locale.getDefault(), "%02d/%02d/%d", dayOfMonth, month + 1, year)),
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void showTimePicker() {
        Calendar calendar = Calendar.getInstance();
        new TimePickerDialog(this, (view, hourOfDay, minute) ->
                edtTime.setText(String.format(Locale.getDefault(), "%02d:%02d", hourOfDay, minute)),
                calendar.get(Calendar.HOUR_OF_DAY),
                calendar.get(Calendar.MINUTE), true).show();
    }

    private void loadMovies() {
        movieRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                movieList.clear();
                for (DataSnapshot data : snapshot.getChildren()) {
                    Movie movie = data.getValue(Movie.class);
                    movieList.add(movie);
                }

                List<String> movieNames = new ArrayList<>();
                for (Movie movie : movieList) {
                    movieNames.add(movie.getMovieName());
                }

                ArrayAdapter<String> adapter = new ArrayAdapter<>(AddShowtimeActivity.this,
                        android.R.layout.simple_spinner_item, movieNames);
                adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                spinnerMovie.setAdapter(adapter);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void loadRooms() {
        roomRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                roomList.clear();
                for (DataSnapshot data : snapshot.getChildren()) {
                    Room room = data.getValue(Room.class);
                    roomList.add(room);
                }

                List<String> roomNames = new ArrayList<>();
                for (Room room : roomList) {
                    roomNames.add(room.getRoomName());
                }

                ArrayAdapter<String> adapter = new ArrayAdapter<>(AddShowtimeActivity.this,
                        android.R.layout.simple_spinner_item, roomNames);
                adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                spinnerRoom.setAdapter(adapter);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void validateAndAddShowtime() {
        btnAddShowtime.setEnabled(false);

        int movieIndex = spinnerMovie.getSelectedItemPosition();
        int roomIndex = spinnerRoom.getSelectedItemPosition();

        if (movieIndex < 0 || roomIndex < 0 ||
                edtDate.getText().toString().isEmpty() || edtTime.getText().toString().isEmpty()) {
            Toast.makeText(this, "Vui lòng điền đầy đủ thông tin", Toast.LENGTH_SHORT).show();
            btnAddShowtime.setEnabled(true);
            return;
        }

        Movie selectedMovie = movieList.get(movieIndex);
        Room selectedRoom = roomList.get(roomIndex);

        String dateStr = edtDate.getText().toString();
        String timeStr = edtTime.getText().toString();
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault());

        try {
            Date dateTime = sdf.parse(dateStr + " " + timeStr);
            long startTime = dateTime.getTime();
            long endTime = startTime + selectedMovie.getDurationInMinutes() * 60 * 1000;

            String selectedRoomId = selectedRoom.getRoomId();
            String selectedDateOnly = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(dateTime);

            showtimeRef.orderByChild("roomId").equalTo(selectedRoomId)
                    .addListenerForSingleValueEvent(new ValueEventListener() {
                        @Override
                        public void onDataChange(@NonNull DataSnapshot snapshot) {
                            boolean isOverlapping = false;
                            for (DataSnapshot data : snapshot.getChildren()) {
                                ShowTime existing = data.getValue(ShowTime.class);
                                if (existing == null) continue;

                                String existingDateOnly = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                                        .format(new Date(existing.getShowDateTime()));
                                if (!selectedDateOnly.equals(existingDateOnly)) continue;

                                Movie existingMovie = findMovieById(existing.getMovieId());
                                if (existingMovie == null) continue;

                                long existingStart = existing.getShowDateTime();
                                long existingEnd = existingStart + existingMovie.getDurationInMinutes() * 60 * 1000;

                                if (startTime <= existingEnd && endTime >= existingStart) {
                                    isOverlapping = true;
                                    break;
                                }
                            }

                            if (isOverlapping) {
                                Toast.makeText(AddShowtimeActivity.this,
                                        "Suất chiếu bị trùng với suất khác trong cùng phòng!", Toast.LENGTH_LONG).show();
                                btnAddShowtime.setEnabled(true);
                            } else {
                                saveShowtime(startTime, selectedMovie, selectedRoom);
                            }
                        }

                        @Override
                        public void onCancelled(@NonNull DatabaseError error) {
                            Toast.makeText(AddShowtimeActivity.this, "Lỗi khi kiểm tra suất chiếu", Toast.LENGTH_SHORT).show();
                            btnAddShowtime.setEnabled(true);
                        }
                    });

        } catch (ParseException e) {
            Toast.makeText(this, "Định dạng ngày/giờ không hợp lệ", Toast.LENGTH_SHORT).show();
            btnAddShowtime.setEnabled(true);
        }
    }

    private Movie findMovieById(String movieId) {
        for (Movie movie : movieList) {
            if (movie.getMovieId().equals(movieId)) return movie;
        }
        return null;
    }

    private void saveShowtime(long startTime, Movie movie, Room room) {
        String newId = showtimeRef.push().getKey();
        ShowTime showTime = new ShowTime(
                newId,
                movie.getImage(),
                movie.getMovieId(),
                room.getRoomId(),
                startTime,
                movie.getMovieName(),
                room.getRoomName()
        );

        showtimeRef.child(newId).setValue(showTime).addOnCompleteListener(task -> {
            btnAddShowtime.setEnabled(true);
            if (task.isSuccessful()) {
                Toast.makeText(this, "Thêm suất chiếu thành công", Toast.LENGTH_SHORT).show();
                finish();
            } else {
                Toast.makeText(this, "Lỗi khi thêm suất chiếu", Toast.LENGTH_SHORT).show();
            }
        });
    }
}
