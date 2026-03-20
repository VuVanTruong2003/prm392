package com.example.appcore.service;

import android.util.Log;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import java.util.Iterator;
public class FirebaseService {
    private static final String TAG = "FirebaseService";
    private static final String FIREBASE_URL = "https://book-movie-tickets-892c9-default-rtdb.firebaseio.com";
    private OkHttpClient httpClient;

    public interface FirebaseCallback {
        void onSuccess(String result);
        void onError(String error);
    }

    public FirebaseService() {
        httpClient = new OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .build();
    }

    // Lấy danh sách phim đang chiếu
    public void getNowShowingMovies(FirebaseCallback callback) {
        String url = FIREBASE_URL + "/Movies.json";
        makeRequest(url, new FirebaseCallback() {
            @Override
            public void onSuccess(String response) {
                try {
                    JSONObject movies = new JSONObject(response);
                    StringBuilder result = new StringBuilder("🎬 **Phim đang chiếu:**\n\n");

                    Iterator<String> keys = movies.keys();
                    while (keys.hasNext()) {
                        String key = keys.next();
                        // ...

                        JSONObject movie = movies.getJSONObject(key);
                        String status = movie.optString("status", "");
                        if ("now_showing".equals(status)) {
                            String name = movie.optString("movieName", "");
                            int price = movie.optInt("price", 0);
                            String director = movie.optString("director", "");
                            int duration = movie.optInt("durationInMinutes", 0);

                            result.append("🎭 **").append(name).append("**\n");
                            result.append("👨‍🎬 Đạo diễn: ").append(director).append("\n");
                            result.append("⏱️ Thời lượng: ").append(duration).append(" phút\n");
                            result.append("💰 Giá vé: ").append(String.format("%,d", price)).append(" VNĐ\n\n");
                        }
                    }

                    if (result.toString().equals("🎬 **Phim đang chiếu:**\n\n")) {
                        callback.onSuccess("Hiện tại không có phim nào đang chiếu.");
                    } else {
                        callback.onSuccess(result.toString());
                    }
                } catch (Exception e) {
                    callback.onError("Lỗi khi xử lý dữ liệu phim: " + e.getMessage());
                }
            }

            @Override
            public void onError(String error) {
                callback.onError(error);
            }
        });
    }

    // Lấy thông tin phim theo tên
    public void getMovieByName(String movieName, FirebaseCallback callback) {
        String url = FIREBASE_URL + "/Movies.json";
        makeRequest(url, new FirebaseCallback() {
            @Override
            public void onSuccess(String response) {
                try {
                    JSONObject movies = new JSONObject(response);
                    JSONObject foundMovie = null;
                    String foundKey = null;

                    // Tìm phim theo tên (không phân biệt hoa thường)
                    Iterator<String> keys = movies.keys();
                    while (keys.hasNext()) {
                        String key = keys.next();
                        // ...

                        JSONObject movie = movies.getJSONObject(key);
                        String name = movie.optString("movieName", "").toLowerCase();
                        if (name.contains(movieName.toLowerCase())) {
                            foundMovie = movie;
                            foundKey = key;
                            break;
                        }
                    }

                    if (foundMovie != null) {
                        String name = foundMovie.optString("movieName", "");
                        String description = foundMovie.optString("description", "");
                        String director = foundMovie.optString("director", "");
                        int price = foundMovie.optInt("price", 0);
                        int duration = foundMovie.optInt("durationInMinutes", 0);
                        String status = foundMovie.optString("status", "");

                        StringBuilder result = new StringBuilder();
                        result.append("🎬 **").append(name).append("**\n\n");
                        result.append("📝 **Mô tả:** ").append(description).append("\n\n");
                        result.append("👨‍🎬 **Đạo diễn:** ").append(director).append("\n");
                        result.append("⏱️ **Thời lượng:** ").append(duration).append(" phút\n");
                        result.append("💰 **Giá vé:** ").append(String.format("%,d", price)).append(" VNĐ\n");
                        result.append("📊 **Trạng thái:** ").append(getStatusText(status)).append("\n");

                        // Lấy thông tin diễn viên
                        if (foundMovie.has("cast")) {
                            JSONArray cast = foundMovie.getJSONArray("cast");
                            if (cast.length() > 0) {
                                result.append("🎭 **Diễn viên:** ");
                                for (int i = 0; i < cast.length(); i++) {
                                    JSONObject actor = cast.getJSONObject(i);
                                    result.append(actor.optString("actorName", ""));
                                    if (i < cast.length() - 1) result.append(", ");
                                }
                                result.append("\n");
                            }
                        }

                        callback.onSuccess(result.toString());
                    } else {
                        callback.onSuccess("Không tìm thấy phim có tên \"" + movieName + "\". Bạn có thể kiểm tra lại tên phim hoặc xem danh sách phim đang chiếu.");
                    }
                } catch (Exception e) {
                    callback.onError("Lỗi khi tìm kiếm phim: " + e.getMessage());
                }
            }

            @Override
            public void onError(String error) {
                callback.onError(error);
            }
        });
    }

    // Lấy suất chiếu của phim
    public void getShowtimesByMovie(String movieName, FirebaseCallback callback) {
        String url = FIREBASE_URL + "/ShowTimes.json";
        makeRequest(url, new FirebaseCallback() {
            @Override
            public void onSuccess(String response) {
                try {
                    JSONObject showtimes = new JSONObject(response);
                    StringBuilder result = new StringBuilder();
                    boolean found = false;
                    Iterator<String> keys = showtimes.keys();
                    while (keys.hasNext()) {
                        String key = keys.next();

                        JSONObject showtime = showtimes.getJSONObject(key);
                        String name = showtime.optString("movieName", "").toLowerCase();

                        if (name.contains(movieName.toLowerCase())) {
                            if (!found) {
                                result.append("🎬 **Suất chiếu phim \"").append(showtime.optString("movieName", "")).append("\":**\n\n");
                                found = true;
                            }

                            long timestamp = showtime.optLong("showDateTime", 0);
                            String roomName = showtime.optString("roomName", "");

                            Date date = new Date(timestamp);
                            SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
                            SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm", Locale.getDefault());

                            result.append("📅 **Ngày:** ").append(dateFormat.format(date)).append("\n");
                            result.append("🕐 **Giờ:** ").append(timeFormat.format(date)).append("\n");
                            result.append("🏛️ **Phòng:** ").append(roomName).append("\n\n");
                        }
                    }

                    if (!found) {
                        callback.onSuccess("Không tìm thấy suất chiếu cho phim \"" + movieName + "\". Phim có thể chưa có lịch chiếu hoặc tên phim không chính xác.");
                    } else {
                        callback.onSuccess(result.toString());
                    }
                } catch (Exception e) {
                    callback.onError("Lỗi khi tìm kiếm suất chiếu: " + e.getMessage());
                }
            }

            @Override
            public void onError(String error) {
                callback.onError(error);
            }
        });
    }

    // Lấy danh sách phòng chiếu
    public void getMovieRooms(FirebaseCallback callback) {
        String url = FIREBASE_URL + "/MovieRooms.json";
        makeRequest(url, new FirebaseCallback() {
            @Override
            public void onSuccess(String response) {
                try {
                    JSONObject rooms = new JSONObject(response);
                    StringBuilder result = new StringBuilder("🏛️ **Danh sách phòng chiếu:**\n\n");
                    Iterator<String> keys = rooms.keys();
                    while (keys.hasNext()) {
                        String key = keys.next();

                        JSONObject room = rooms.getJSONObject(key);
                        String name = room.optString("roomName", "");
                        int seatCount = room.optInt("seatCount", 0);

                        result.append("🎭 **").append(name).append("**\n");
                        result.append("💺 Số ghế: ").append(seatCount).append(" ghế\n\n");
                    }

                    callback.onSuccess(result.toString());
                } catch (Exception e) {
                    callback.onError("Lỗi khi lấy thông tin phòng chiếu: " + e.getMessage());
                }
            }

            @Override
            public void onError(String error) {
                callback.onError(error);
            }
        });
    }

    // Lấy phim theo thể loại
    public void getMoviesByCategory(String categoryName, FirebaseCallback callback) {
        // Trước tiên lấy danh sách categories để tìm categoryId
        String categoriesUrl = FIREBASE_URL + "/Categories.json";
        makeRequest(categoriesUrl, new FirebaseCallback() {
            @Override
            public void onSuccess(String categoriesResponse) {
                try {
                    JSONObject categories = new JSONObject(categoriesResponse);
                    String targetCategoryId = null;

                    // Tìm categoryId theo tên
                    Iterator<String> keys = categories.keys();
                    while (keys.hasNext()) {
                        String key = keys.next();

                        JSONObject category = categories.getJSONObject(key);
                        String name = category.optString("categoryName", "").toLowerCase();
                        if (name.contains(categoryName.toLowerCase())) {
                            targetCategoryId = category.optString("categoryId", "");
                            break;
                        }
                    }

                    if (targetCategoryId == null) {
                        callback.onSuccess("Không tìm thấy thể loại \"" + categoryName + "\". Các thể loại có sẵn: Adventure, Comedy, Drama, Thriller, Fantasy, Crime.");
                        return;
                    }

                    // Lấy phim theo categoryId
                    String moviesUrl = FIREBASE_URL + "/Movies.json";
                    final String finalCategoryId = targetCategoryId;
                    makeRequest(moviesUrl, new FirebaseCallback() {
                        @Override
                        public void onSuccess(String moviesResponse) {
                            try {
                                JSONObject movies = new JSONObject(moviesResponse);
                                StringBuilder result = new StringBuilder("🎬 **Phim thể loại \"" + categoryName + "\":**\n\n");
                                boolean found = false;

                                Iterator<String> keys = movies.keys();
                                while (keys.hasNext()) {
                                    String key = keys.next();
                                    // ...

                                    JSONObject movie = movies.getJSONObject(key);
                                    String movieCategoryId = movie.optString("categoryId", "");

                                    if (finalCategoryId.equals(movieCategoryId)) {
                                        found = true;
                                        String name = movie.optString("movieName", "");
                                        String status = movie.optString("status", "");
                                        int price = movie.optInt("price", 0);

                                        result.append("🎭 **").append(name).append("**\n");
                                        result.append("📊 Trạng thái: ").append(getStatusText(status)).append("\n");
                                        result.append("💰 Giá vé: ").append(String.format("%,d", price)).append(" VNĐ\n\n");
                                    }
                                }

                                if (!found) {
                                    callback.onSuccess("Hiện tại không có phim nào thuộc thể loại \"" + categoryName + "\".");
                                } else {
                                    callback.onSuccess(result.toString());
                                }
                            } catch (Exception e) {
                                callback.onError("Lỗi khi lấy danh sách phim: " + e.getMessage());
                            }
                        }

                        @Override
                        public void onError(String error) {
                            callback.onError(error);
                        }
                    });

                } catch (Exception e) {
                    callback.onError("Lỗi khi tìm kiếm thể loại: " + e.getMessage());
                }
            }

            @Override
            public void onError(String error) {
                callback.onError(error);
            }
        });
    }

    private void makeRequest(String url, FirebaseCallback callback) {
        Request request = new Request.Builder()
                .url(url)
                .build();

        httpClient.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                Log.e(TAG, "Firebase request failed", e);
                callback.onError("Không thể kết nối với cơ sở dữ liệu. Vui lòng kiểm tra kết nối internet.");
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                String responseBody = response.body().string();
                if (response.isSuccessful()) {
                    callback.onSuccess(responseBody);
                } else {
                    callback.onError("Lỗi từ server: " + response.code());
                }
            }
        });
    }

    private String getStatusText(String status) {
        switch (status) {
            case "now_showing":
                return "Đang chiếu";
            case "upcoming":
                return "Sắp chiếu";
            default:
                return "Không xác định";
        }
    }
}

