package model;

public class Vertex {
    public String label;
    public boolean wasVisited;
    public double lat, lng; // Koordinat GPS (Latitude & Longitude)

    public Vertex(String label, double lat, double lng) {
        this.label = label;
        this.wasVisited = false;
        this.lat = lat;
        this.lng = lng;
    }
}