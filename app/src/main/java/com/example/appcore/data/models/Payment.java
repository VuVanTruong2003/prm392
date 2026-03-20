package com.example.appcore.data.models;

import java.io.Serializable;
import java.util.Date;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Payment implements Serializable {
    private String paymentId;
    private String transactionId;
    private double amount;
    private Date paymentTime;
    private String paymentStatus; // Success, Failed, Pending
    private String paymentMethod; // VNPay, Cash, etc.
    private String orderId;
    private String orderInfo;
    private String responseCode;
    private String userId;
    private String movieId;
    private String showtimeId;
    
    // Constructor for VNPay payment
    public Payment(String transactionId, double amount, String paymentStatus, 
                  String paymentMethod, String orderId, String orderInfo, 
                  String responseCode, String userId, String movieId, String showtimeId) {
        this.transactionId = transactionId;
        this.amount = amount;
        this.paymentTime = new Date();
        this.paymentStatus = paymentStatus;
        this.paymentMethod = paymentMethod;
        this.orderId = orderId;
        this.orderInfo = orderInfo;
        this.responseCode = responseCode;
        this.userId = userId;
        this.movieId = movieId;
        this.showtimeId = showtimeId;
    }
} 