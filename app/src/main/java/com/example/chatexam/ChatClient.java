package com.example.chatexam;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;

public class ChatClient {

    private Socket socket;
    private PrintWriter out;
    private BufferedReader in;
    private boolean done = false;

    public void startConnection(String ip, int port) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    socket = new Socket(ip, port);
                    out = new PrintWriter(socket.getOutputStream(), true);
                    in = new BufferedReader(new InputStreamReader(socket.getInputStream()));

                    // 메시지 수신 대기를 위한 스레드 실행
                    receiveMessages();

                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }).start();
    }

    public void sendMessage(String msg) {
        // 메시지 전송
        if (out != null && !out.checkError()) {
            out.println(msg);
        }
    }

    private void receiveMessages() {
        new Thread(new Runnable() {
            @Override
            public void run() {
                String msg;
                try {
                    while (!done && (msg = in.readLine()) != null) {
                        // 서버로부터 받은 메시지 처리
                        System.out.println("서버로부터 받은 메시지: " + msg);
                    }
                } catch (IOException e) {
                    e.printStackTrace();
                    done = true;
                }
            }
        }).start();
    }

    public void stopConnection() {
        try {
            done = true;
            in.close();
            out.close();
            socket.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}