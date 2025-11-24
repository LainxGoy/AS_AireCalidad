package com.example.as_airecalidad.model;

import java.io.Serializable;

public enum AirQualityLevel implements Serializable {
    BUENO(0, 12, "Bueno", 0),
    MODERADO(13, 35, "Moderado", 1),
    DANINO_SENSIBLES(36, 55, "Dañino para grupos sensibles", 2),
    DANINO(56, 150, "Dañino", 3),
    MUY_DANINO(151, 250, "Muy dañino", 4),
    PELIGROSO(251, Integer.MAX_VALUE, "Peligroso", 5);
    
    private final int minValue;
    private final int maxValue;
    private final String description;
    private final int severity;
    
    AirQualityLevel(int minValue, int maxValue, String description, int severity) {
        this.minValue = minValue;
        this.maxValue = maxValue;
        this.description = description;
        this.severity = severity;
    }
    
    public static AirQualityLevel fromPM25(double pm25) {
        for (AirQualityLevel level : values()) {
            if (pm25 >= level.minValue && pm25 <= level.maxValue) {
                return level;
            }
        }
        return PELIGROSO;
    }
    
    public static AirQualityLevel fromDescription(String description) {
        if (description == null) return null;
        for (AirQualityLevel level : values()) {
            if (level.description.equals(description)) {
                return level;
            }
        }
        return null;
    }
    
    public String getDescription() {
        return description;
    }
    
    public int getSeverity() {
        return severity;
    }
    
    public String getRecommendation() {
        switch (this) {
            case BUENO:
                return "La calidad del aire es satisfactoria. Puedes realizar actividades al aire libre con normalidad.";
            case MODERADO:
                return "La calidad del aire es aceptable. Personas sensibles pueden experimentar síntomas leves.";
            case DANINO_SENSIBLES:
                return "Grupos sensibles deben evitar ejercicio prolongado al aire libre. Otras personas pueden continuar con precaución.";
            case DANINO:
                return "Evitar hacer ejercicio al aire libre. Usar barbijo si tienes problemas respiratorios.";
            case MUY_DANINO:
                return "Todos deben evitar actividades al aire libre. Permanecer en interiores si es posible.";
            case PELIGROSO:
                return "Emergencia de salud pública. Todos deben evitar cualquier actividad al aire libre.";
            default:
                return "";
        }
    }
}

