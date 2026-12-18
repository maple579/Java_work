package com.campus.delivery.common.model;

import com.campus.delivery.common.enums.ReviewTarget;

import java.time.LocalDateTime;

/**
 * 订单评价（商家端/骑手端得分来源，本工作区只预留实体与表）。
 */
public class Review {

    private long id;
    private long orderId;
    private long userId;
    private ReviewTarget target;
    private int rating;
    private String content;
    private LocalDateTime createdAt;

    public Review() {
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getOrderId() {
        return orderId;
    }

    public void setOrderId(long orderId) {
        this.orderId = orderId;
    }

    public long getUserId() {
        return userId;
    }

    public void setUserId(long userId) {
        this.userId = userId;
    }

    public ReviewTarget getTarget() {
        return target;
    }

    public void setTarget(ReviewTarget target) {
        this.target = target;
    }

    public int getRating() {
        return rating;
    }

    public void setRating(int rating) {
        this.rating = rating;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
