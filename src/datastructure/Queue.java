package datastructure;

public class Queue {
    private final int SIZE = 50;
    private int[] qArray;
    private int front;
    private int rear;

    public Queue() {
        qArray = new int[SIZE];
        front = 0;
        rear = -1;
    }

    public void insert(int j) {
        if (rear == SIZE - 1) rear = -1;
        qArray[++rear] = j;
    }

    public int remove() {
        int temp = qArray[front++];
        if (front == SIZE) front = 0;
        return temp;
    }

    public boolean isEmpty() {
        return (rear + 1 == front || (front + SIZE - 1 == rear));
    }
}