package model;

public class Edge {
    public int targetVertex;
    public int weight; // Jarak/waktu tempuh

    public Edge(int targetVertex, int weight) {
        this.targetVertex = targetVertex;
        this.weight = weight;
    }
}