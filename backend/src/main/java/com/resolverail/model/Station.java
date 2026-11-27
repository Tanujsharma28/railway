package com.resolverail.model;

import jakarta.persistence.*;

@Entity
@Table(name = "stations")
public class Station {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String code;

    @Column(nullable = false)
    private String name;

    private double latitude;
    private double longitude;
    private int totalPlatforms;
    private int availablePlatforms;
    private double mapX; // Normalized 0-1000 for schematic control board
    private double mapY; // Normalized 0-500 for schematic control board

    public Station() {}

    public Station(String code, String name, double latitude, double longitude, int totalPlatforms, double mapX, double mapY) {
        this.code = code;
        this.name = name;
        this.latitude = latitude;
        this.longitude = longitude;
        this.totalPlatforms = totalPlatforms;
        this.availablePlatforms = totalPlatforms;
        this.mapX = mapX;
        this.mapY = mapY;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public double getLatitude() { return latitude; }
    public void setLatitude(double latitude) { this.latitude = latitude; }
    public double getLongitude() { return longitude; }
    public void setLongitude(double longitude) { this.longitude = longitude; }
    public int getTotalPlatforms() { return totalPlatforms; }
    public void setTotalPlatforms(int totalPlatforms) { this.totalPlatforms = totalPlatforms; }
    public int getAvailablePlatforms() { return availablePlatforms; }
    public void setAvailablePlatforms(int availablePlatforms) { this.availablePlatforms = availablePlatforms; }
    public double getMapX() { return mapX; }
    public void setMapX(double mapX) { this.mapX = mapX; }
    public double getMapY() { return mapY; }
    public void setMapY(double mapY) { this.mapY = mapY; }
}
