package com.example.appcore.service;

import java.util.regex.Pattern;

public class QueryProcessor {

    public enum QueryType {
        NOW_SHOWING_MOVIES,
        MOVIE_INFO,
        MOVIE_SHOWTIMES,
        MOVIES_BY_CATEGORY,
        MOVIE_ROOMS,
        BOOKING_INFO,
        GENERAL_HELP,
        UNKNOWN
    }

    public static class QueryResult {
        public QueryType type;
        public String parameter;

        public QueryResult(QueryType type, String parameter) {
            this.type = type;
            this.parameter = parameter;
        }
    }

    public static QueryResult processQuery(String userMessage) {
        String message = userMessage.toLowerCase().trim();

        // Phim đang chiếu
        if (containsAny(message, "phim gì đang chiếu", "phim đang chiếu", "có phim gì", "danh sách phim", "phim nào đang chiếu")) {
            return new QueryResult(QueryType.NOW_SHOWING_MOVIES, null);
        }

        // Thông tin phim cụ thể
        if (containsAny(message, "thông tin phim", "phim", "về phim") && !containsAny(message, "suất chiếu", "chiếu lúc nào", "lịch chiếu")) {
            String movieName = extractMovieName(message);
            if (movieName != null) {
                return new QueryResult(QueryType.MOVIE_INFO, movieName);
            }
        }

        // Suất chiếu phim
        if (containsAny(message, "suất chiếu", "chiếu lúc nào", "lịch chiếu", "giờ chiếu", "chiếu khi nào")) {
            String movieName = extractMovieName(message);
            if (movieName != null) {
                return new QueryResult(QueryType.MOVIE_SHOWTIMES, movieName);
            }
        }

        // Phim theo thể loại
        if (containsAny(message, "thể loại", "phim hành động", "phim hài", "phim kinh dị", "phim tình cảm", "phim phiêu lưu")) {
            String category = extractCategory(message);
            if (category != null) {
                return new QueryResult(QueryType.MOVIES_BY_CATEGORY, category);
            }
        }

        // Thông tin phòng chiếu
        if (containsAny(message, "phòng chiếu", "có bao nhiêu phòng", "danh sách phòng", "phòng nào")) {
            return new QueryResult(QueryType.MOVIE_ROOMS, null);
        }

        // Thông tin đặt vé
        if (containsAny(message, "đặt vé", "booking", "mua vé", "làm sao để đặt", "cách đặt vé")) {
            return new QueryResult(QueryType.BOOKING_INFO, null);
        }

        // Trợ giúp chung
        if (containsAny(message, "giúp", "help", "hướng dẫn", "làm gì được", "có thể làm gì")) {
            return new QueryResult(QueryType.GENERAL_HELP, null);
        }

        return new QueryResult(QueryType.UNKNOWN, null);
    }

    private static boolean containsAny(String text, String... keywords) {
        for (String keyword : keywords) {
            if (text.contains(keyword)) {
                return true;
            }
        }
        return false;
    }

    private static String extractMovieName(String message) {
        // Tìm tên phim trong câu hỏi
        String[] commonMovieKeywords = {
                "dune", "bad boys", "kung fu panda", "atlas", "rebel moon",
                "godzilla", "kong", "immaculate", "fall guy", "ordinary angels",
                "three musketeers", "damaged", "fly me to the moon", "meo meo"
        };

        for (String movie : commonMovieKeywords) {
            if (message.contains(movie)) {
                return movie;
            }
        }

        // Tìm pattern "phim [tên phim]"
        Pattern pattern = Pattern.compile("phim\\s+([a-zA-Z0-9\\s:]+?)(?:\\s|$|\\?|\\.|,)");
        java.util.regex.Matcher matcher = pattern.matcher(message);
        if (matcher.find()) {
            return matcher.group(1).trim();
        }

        return null;
    }

    private static String extractCategory(String message) {
        if (message.contains("hành động") || message.contains("action") || message.contains("adventure")) {
            return "Adventure";
        }
        if (message.contains("hài") || message.contains("comedy")) {
            return "Comedy";
        }
        if (message.contains("tình cảm") || message.contains("drama")) {
            return "Drama";
        }
        if (message.contains("kinh dị") || message.contains("thriller")) {
            return "Thriller";
        }
        if (message.contains("viễn tưởng") || message.contains("fantasy")) {
            return "Fantasy";
        }
        if (message.contains("tội phạm") || message.contains("crime")) {
            return "Crime";
        }

        return null;
    }

    public static String getHelpMessage() {
        return "🤖 **Tôi có thể giúp bạn với các câu hỏi sau:**\n\n" +
                "🎬 **Về phim:**\n" +
                "• \"Có những phim gì đang chiếu?\"\n" +
                "• \"Thông tin phim [tên phim]\"\n" +
                "• \"Phim [tên phim] có giá vé bao nhiêu?\"\n" +
                "• \"Phim thể loại hài/hành động/kinh dị\"\n\n" +
                "🕐 **Về suất chiếu:**\n" +
                "• \"Phim [tên phim] chiếu lúc nào?\"\n" +
                "• \"Lịch chiếu phim [tên phim]\"\n\n" +
                "🏛️ **Về phòng chiếu:**\n" +
                "• \"Có bao nhiêu phòng chiếu?\"\n" +
                "• \"Danh sách phòng chiếu\"\n\n" +
                "🎫 **Về đặt vé:**\n" +
                "• \"Làm sao để đặt vé?\"\n" +
                "• \"Cách mua vé xem phim\"\n\n" +
                "Hãy thử hỏi tôi bất kỳ câu hỏi nào về rạp chiếu phim! 😊";
    }

    public static String getBookingInfo() {
        return "🎫 **Hướng dẫn đặt vé xem phim:**\n\n" +
                "1️⃣ **Chọn phim:** Xem danh sách phim đang chiếu\n" +
                "2️⃣ **Chọn suất chiếu:** Kiểm tra lịch chiếu của phim\n" +
                "3️⃣ **Chọn phòng và ghế:** Chọn phòng chiếu và vị trí ghế mong muốn\n" +
                "4️⃣ **Thanh toán:** Hoàn tất thanh toán để nhận vé\n\n" +
                "💡 **Lưu ý:**\n" +
                "• Vé có thể được đặt trực tiếp tại ứng dụng\n" +
                "• Kiểm tra kỹ thông tin trước khi thanh toán\n" +
                "• Đến rạp trước giờ chiếu 15-30 phút\n\n" +
                "Bạn có muốn xem danh sách phim đang chiếu không? 🎬";
    }
}

