package com.example.as_airecalidad.model;

public class AlertItem {
    private long id;
    private String city;
    private String country;
    private String threshold;
    private boolean active;
    private long createdDate;
    private String lastNotifiedLevel;

    public AlertItem() {}

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public String getCountry() {
        return country;
    }

    public void setCountry(String country) {
        this.country = country;
    }

    public String getThreshold() {
        return threshold;
    }

    public void setThreshold(String threshold) {
        this.threshold = threshold;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public long getCreatedDate() {
        return createdDate;
    }

    public void setCreatedDate(long createdDate) {
        this.createdDate = createdDate;
    }

    public String getLastNotifiedLevel() {
        return lastNotifiedLevel;
    }

    public void setLastNotifiedLevel(String lastNotifiedLevel) {
        this.lastNotifiedLevel = lastNotifiedLevel;
    }
}

