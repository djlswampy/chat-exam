package com.example.chatexam;

import androidx.appcompat.app.AppCompatActivity;

import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.Scanner;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;

public class MainActivity extends AppCompatActivity {
    TextView receiveMsg;
    EditText sendMsg;
    Button sendBtn;

    Socket socket = null;
    BufferedReader in = null;
    PrintWriter out = null;
    private boolean done = false;
//    private ExecutorService executorService = Executors.newSingleThreadExecutor();
//    private ExecutorService executorService = Executors.newFixedThreadPool(1);
    //android.os.NetworkOnMainThreadException 오류는 안드로이드에서 메인 스레드(또는 UI 스레드)에서 네트워크 작업을 수행할 때 발생
    //네트워크 작업이 메인 스레드를 차단할 수 있기 때문에 메인 스레드에서 네트워크 작업을 수행하지 못함
    //ExecutorService는 자바에서 제공하는 동시성(concurrency) 유틸리티의 일부로서, 스레드 풀을 관리하고 비동기적으로 태스크를 실행하는 서비스입니다.
    // 안드로이드 앱 개발 시, 주 스레드(main thread)가 아닌 별도의 스레드에서 작업을 실행하고 싶을 때 유용합니다. 주로 네트워크 작업, 긴 계산 작업 등을 백그라운드에서 처리할 때 사용됩니다.
    //
    //기본적으로 ExecutorService는 다음과 같은 기능을 제공합니다:
    //
    //스레드 풀을 만들고 관리합니다. 이 풀에서 스레드들은 필요에 따라 재사용됩니다.
    //Callable 또는 Runnable 인터페이스를 구현하는 태스크를 받아서 실행합니다.
    //실행 중이거나 대기 중인 태스크를 취소하거나 종료할 수 있습니다.
    //모든 태스크가 완료될 때까지 기다리거나, 특정 태스크가 완료되었는지 확인할 수 있습니다.

    private BlockingQueue<String> messageQueue = new LinkedBlockingQueue<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        receiveMsg = findViewById(R.id.receiveMsg);
        sendMsg = findViewById(R.id.sendMsg);
        sendBtn = findViewById(R.id.sendBtn);

        //서버 연결
        startConnection("10.0.2.2", 8000);

        sendBtn.setOnClickListener(v -> {
            String msg = sendMsg.getText().toString();
            try {
                messageQueue.put(msg); // 메시지를 큐에 넣습니다.
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
    }


    public void startConnection(String ip, int port) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    socket = new Socket(ip, port);
                    out = new PrintWriter(socket.getOutputStream(), true);
                    in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                    Log.e("Connection", "채팅서버와 연결 성공");

                    // 메시지 수신 대기를 위한 스레드 실행
                    receiveMessages();
                    //메시지 전송을 위한 스레드 실행
                    sendMessage();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }).start();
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
                        receiveMsg.setText("서버로부터 받은 메시지: " + msg);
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

    public void sendMessage() {
        new Thread(new Runnable() {
            @Override
            public void run() {

                // 최초1회는 client의 id값을 서버에 전송
                int userId = (int)(Math.random()*10);

                Log.e("sendMessage", "userId : " + userId);
                while (!Thread.currentThread().isInterrupted()) {
                    try {
                        String msg = messageQueue.take(); // 큐에서 메시지를 가져옵니다.
//                        sendMessage(msg); // 메시지를 전송합니다.
                        Log.e("sendMessage", "메시지 전송 msg : " + msg);
                        JSONObject jsonObject = new JSONObject();
                        jsonObject.put("user", userId);
                        jsonObject.put("msg", msg);
                        String jsonStr = jsonObject.toString();

                        out.println(jsonStr);  // 메시지 전송
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    } catch (JSONException e) {
                        throw new RuntimeException(e);
                    }
                }

            }
        }).start();

    }


    @Override
    protected void onDestroy() {
        super.onDestroy();
//        if (executorService != null) {
//            executorService.shutdownNow();
//        }
    }
}

