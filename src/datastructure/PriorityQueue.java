package datastructure;

public class PriorityQueue {
    private static class Element {
        int vertex;
        int distance;

        Element(int vertex, int distance) {
            this.vertex = vertex;
            this.distance = distance;
        }
    }

    private Element[] heap;
    private int size;

    public PriorityQueue(int capacity) {
        heap = new Element[capacity];
        size = 0;
    }

    public void insert(int vertex, int distance) {
        heap[size] = new Element(vertex, distance);
        trickleUp(size++);
    }

    public int removeMin() {
        Element root = heap[0];
        heap[0] = heap[--size];
        trickleDown(0);
        return root.vertex;
    }

    public boolean isEmpty() { return size == 0; }

    // Salinan isi heap menurut urutan array: tiap baris {simpul, jarak}.
    // Dipakai untuk visualisasi langkah algoritma; heap-nya sendiri tidak diubah.
    public int[][] snapshot() {
        int[][] isi = new int[size][2];
        for (int i = 0; i < size; i++) {
            isi[i][0] = heap[i].vertex;
            isi[i][1] = heap[i].distance;
        }
        return isi;
    }

    private void trickleUp(int index) {
        int parent = (index - 1) / 2;
        Element bottom = heap[index];
        while (index > 0 && heap[parent].distance > bottom.distance) {
            heap[index] = heap[parent];
            index = parent;
            parent = (parent - 1) / 2;
        }
        heap[index] = bottom;
    }

    private void trickleDown(int index) {
        int smallerChild;
        Element top = heap[index];
        while (index < size / 2) {
            int leftChild = 2 * index + 1;
            int rightChild = leftChild + 1;
            if (rightChild < size && heap[leftChild].distance > heap[rightChild].distance)
                smallerChild = rightChild;
            else
                smallerChild = leftChild;

            if (top.distance <= heap[smallerChild].distance) break;

            heap[index] = heap[smallerChild];
            index = smallerChild;
        }
        heap[index] = top;
    }
}